package com.kvrae.faraj.sites

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import java.io.FileDescriptor
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

/**
 * A VPN that only receives DNS lookups. All other traffic uses the normal connection directly, so
 * Faraj never sees page contents. Host names are not logged.
 */
class SiteBlockingService : VpnService() {
    private var tunnel: Tunnel? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        if (tunnel == null) {
            tunnel = open()
            if (tunnel == null) {
                stopSelf()
                return START_NOT_STICKY
            }
            SiteBlocking.mutableState.value = SiteBlockingState.ON
        }
        return START_STICKY
    }

    /** Another VPN took over, or the user disconnected this one in Android's settings. */
    override fun onRevoke() = stopSelf()

    override fun onDestroy() {
        tunnel?.close()
        tunnel = null
        SiteBlocking.mutableState.value = SiteBlockingState.OFF
        super.onDestroy()
    }

    private fun open(): Tunnel? = try {
        val builder = Builder()
            .setSession(getString(R.string.sites_name))
            .addAddress("10.111.222.1", 32)
            .addAddress("fd66:6172:616a::1", 128)
            .addDnsServer(DNS_ADDRESS)
            .addRoute(DNS_ADDRESS, 32)
            .setMtu(MTU)
            .setBlocking(false)
            // Our own lookups must not loop back into the tunnel.
            .addDisallowedApplication(packageName)
        // Apps that ignore the system's DNS server are filtered (IPv4) or cut off (the rest).
        PUBLIC_DNS_V4.forEach { builder.addRoute(it, 32) }
        PUBLIC_DNS_V6.forEach { builder.addRoute(it, 128) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) builder.setMetered(false)
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            builder.setConfigureIntent(PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE))
        }
        builder.establish()?.let { Tunnel(it).apply { start() } }
    } catch (e: IllegalStateException) {
        Log.e(TAG, "Could not start", e)
        null
    } catch (e: SecurityException) {
        Log.e(TAG, "Could not start", e)
        null
    }

    private inner class Tunnel(private val vpn: ParcelFileDescriptor) {
        private val rules = Rules(BlockList.read(assets.open("blocklist.bin")))
        private val resolver = FamilyResolver()
        private val stopPipe = Os.pipe()
        private val failures = AtomicInteger()
        private val writeLock = Any()
        private var closed = false // guarded by writeLock
        private val connectivity = getSystemService(ConnectivityManager::class.java)
        private val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = resolver.onNetworkChanged()
        }
        private val thread = Thread(::run, "faraj-dns")

        fun start() {
            connectivity.registerDefaultNetworkCallback(networkCallback)
            thread.start()
        }

        fun close() {
            connectivity.unregisterNetworkCallback(networkCallback)
            // Closing a descriptor doesn't wake a waiting thread, so signal it instead.
            Os.close(stopPipe[1])
            thread.join(1_000)
            synchronized(writeLock) {
                closed = true
                vpn.close()
            }
            Os.close(stopPipe[0])
            resolver.close()
        }

        private fun run() {
            val buffer = ByteArray(MTU)
            val input = pollFor(vpn.fileDescriptor)
            val stop = pollFor(stopPipe[0])
            try {
                while (true) {
                    Os.poll(arrayOf(input, stop), -1)
                    if (stop.revents.toInt() != 0) return
                    if (input.revents.toInt() and OsConstants.POLLIN == 0) return
                    val length = try {
                        Os.read(vpn.fileDescriptor, buffer, 0, buffer.size)
                    } catch (e: ErrnoException) {
                        if (e.errno == OsConstants.EAGAIN || e.errno == OsConstants.EINTR) continue
                        throw e
                    }
                    UdpPacket.parse(buffer, length)?.let(::handle)
                }
            } catch (e: ErrnoException) {
                Log.e(TAG, "Tunnel failed", e)
                stopSelf()
            }
        }

        private fun pollFor(descriptor: FileDescriptor) = StructPollfd().apply {
            fd = descriptor
            events = OsConstants.POLLIN.toShort()
        }

        private fun handle(packet: UdpPacket) {
            if (packet.targetPort != 53) return
            val query = DnsQuery.parse(packet.payload) ?: return
            when (val decision = rules.decide(query.host)) {
                Decision.Block -> reply(packet, query.reply(NO_SUCH_DOMAIN))
                Decision.Allow -> resolver.resolve(query.bytes) { answer ->
                    track(answer != null)
                    reply(packet, answer ?: query.reply(SERVER_FAILURE))
                }
                is Decision.SafeVersion -> {
                    if (query.type != TYPE_A && query.type != TYPE_AAAA) {
                        // Other record types could reveal the unfiltered servers.
                        reply(packet, query.reply(NO_RECORDS))
                        return
                    }
                    resolver.resolve(query.forHost(decision.host)) { answer ->
                        track(answer != null)
                        reply(
                            packet,
                            if (answer == null) query.reply(SERVER_FAILURE)
                            else query.replyWith(addressesIn(answer, query.type), SAFE_VERSION_TTL)
                        )
                    }
                }
            }
        }

        /** Several failures in a row mean this network blocks the filter, or there is no internet. */
        private fun track(success: Boolean) {
            val unreachable = if (success) {
                failures.set(0)
                false
            } else failures.incrementAndGet() >= MAX_FAILURES
            synchronized(writeLock) {
                if (!closed && (success || unreachable)) {
                    SiteBlocking.mutableState.value =
                        if (unreachable) SiteBlockingState.UNREACHABLE else SiteBlockingState.ON
                }
            }
        }

        private fun reply(query: UdpPacket, answer: ByteArray) {
            if (answer.size > MTU - 28) return
            val bytes = query.replyWith(answer).toBytes()
            synchronized(writeLock) {
                if (closed) return
                try {
                    Os.write(vpn.fileDescriptor, bytes, 0, bytes.size)
                } catch (e: ErrnoException) {
                    Log.w(TAG, "Reply dropped", e)
                } catch (e: IOException) {
                    Log.w(TAG, "Reply dropped", e)
                }
            }
        }
    }

    private fun showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL, getString(R.string.sites_channel), NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_sites_shield)
            .setContentTitle(getString(R.string.sites_notification))
            .setOngoing(true)
        packageManager.getLaunchIntentForPackage(packageName)?.let {
            notification.setContentIntent(
                PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
            )
        }
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED
        } else 0
        ServiceCompat.startForeground(this, 2, notification.build(), type)
    }

    private companion object {
        const val TAG = "FarajSites"
        const val CHANNEL = "sites"
        const val DNS_ADDRESS = "10.111.222.2"
        /** Large enough for any DNS answer in one piece. */
        const val MTU = 16_384
        const val NO_RECORDS = 0
        const val SERVER_FAILURE = 2
        const val NO_SUCH_DOMAIN = 3
        const val SAFE_VERSION_TTL = 300
        const val MAX_FAILURES = 5

        val PUBLIC_DNS_V4 = listOf(
            "8.8.8.8", "8.8.4.4", "1.1.1.1", "1.0.0.1", "9.9.9.9", "149.112.112.112",
            "208.67.222.222", "208.67.220.220", "94.140.14.14", "94.140.15.15",
        )
        val PUBLIC_DNS_V6 = listOf(
            "2001:4860:4860::8888", "2001:4860:4860::8844", "2606:4700:4700::1111",
            "2606:4700:4700::1001", "2620:fe::fe", "2620:fe::9",
        )
    }
}
