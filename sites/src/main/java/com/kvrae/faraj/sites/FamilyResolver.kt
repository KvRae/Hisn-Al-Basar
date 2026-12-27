package com.kvrae.faraj.sites

import okhttp3.Call
import okhttp3.Callback
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.InetAddress
import java.util.concurrent.TimeUnit

/** Encrypted lookups through Cloudflare for Families, which filters adult sites and searches. */
class FamilyResolver {
    @Volatile private var client = newClient()

    /** Connections made on the previous network are dead. */
    fun onNetworkChanged() {
        val old = client
        client = newClient()
        old.close()
    }

    fun close() = client.close()

    /** Calls [done] once, on a background thread, with null if the lookup failed. */
    fun resolve(query: ByteArray, done: (ByteArray?) -> Unit) {
        val request = Request.Builder().url(URL)
            .header("Accept", "application/dns-message")
            .post(query.toRequestBody(DNS_MESSAGE))
            .build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = done(null)

            override fun onResponse(call: Call, response: Response) {
                val answer = try {
                    response.use { if (it.isSuccessful) it.body?.bytes() else null }
                } catch (_: IOException) {
                    null
                }
                done(answer?.takeIf { it.size >= 12 })
            }
        })
    }

    private fun newClient() = OkHttpClient.Builder()
        .dns(object : Dns {
            override fun lookup(hostname: String) = ADDRESSES
        })
        .dispatcher(Dispatcher().apply {
            maxRequests = 128
            maxRequestsPerHost = 128
        })
        .connectTimeout(3, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    private fun OkHttpClient.close() {
        dispatcher.cancelAll()
        dispatcher.executorService.shutdown()
        // Closing sockets is network work, which Android forbids on the main thread.
        Thread { connectionPool.evictAll() }.start()
    }

    private companion object {
        const val URL = "https://family.cloudflare-dns.com/dns-query"
        val DNS_MESSAGE = "application/dns-message".toMediaType()

        /** Fixed, so the filter never depends on the network's own DNS. */
        val ADDRESSES: List<InetAddress> = listOf(
            "1.1.1.3", "1.0.0.3", "2606:4700:4700::1113", "2606:4700:4700::1003"
        ).map(InetAddress::getByName)
    }
}
