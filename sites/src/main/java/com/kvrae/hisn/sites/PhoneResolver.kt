package com.kvrae.hisn.sites

import android.net.ConnectivityManager
import android.net.DnsResolver
import android.net.LinkProperties
import android.net.Network
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Looks names up the way the phone does without Hisn, so nobody else learns them. Hisn itself is
 * outside its VPN, so this is the real network.
 */
class PhoneResolver(private val connectivity: ConnectivityManager) : Resolver {
    @Volatile private var network: Network? = null
    @Volatile private var link: LinkProperties? = null
    private val udp = UdpResolver { link?.dnsServers.orEmpty() }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            this@PhoneResolver.network = network
        }

        override fun onLinkPropertiesChanged(network: Network, link: LinkProperties) {
            this@PhoneResolver.link = link
        }
    }

    fun start() = connectivity.registerDefaultNetworkCallback(networkCallback)

    fun close() {
        connectivity.unregisterNetworkCallback(networkCallback)
        udp.close()
    }

    override fun resolve(query: ByteArray, done: (ByteArray?) -> Unit) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) askAndroid(query, done) else udp.resolve(query, done)

    /** Android encrypts these where the network allows it. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun askAndroid(query: ByteArray, done: (ByteArray?) -> Unit) = DnsResolver.getInstance().rawQuery(
        network, query, DnsResolver.FLAG_EMPTY, Runnable::run, null,
        object : DnsResolver.Callback<ByteArray> {
            override fun onAnswer(answer: ByteArray, code: Int) = done(answer.takeIf { it.size >= 12 }?.forQuery(query))
            override fun onError(error: DnsResolver.DnsException) = done(null)
        }
    )

    /** Whoever asked recognises the answer by its first two bytes. */
    private fun ByteArray.forQuery(query: ByteArray) = also { query.copyInto(it, 0, 0, 2) }
}
