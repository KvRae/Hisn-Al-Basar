package com.kvrae.hisn.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Asks GitHub for the newest version and downloads it. Tells GitHub nothing about the phone, the user or this version. */
object GithubReleases {
    private const val LATEST = "https://api.github.com/repos/KvRae/hisn-al-basar-website/releases/latest"
    private const val WAIT_MS = 15_000

    /** More than Hisn could ever need. */
    private const val LARGEST = 300_000_000L

    /** The newest version, or null if there is none yet. Throws an [IOException] if GitHub can't be asked. */
    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        val answer = open(LATEST) { connection ->
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) null
            else connection.checked().inputStream.bufferedReader().use { it.readText() }
        }
        answer?.let(::JSONObject)?.let(::releaseIn)
    }

    private fun releaseIn(answer: JSONObject): Release? {
        val files = answer.optJSONArray("assets") ?: JSONArray()
        val file = (0 until files.length()).map(files::getJSONObject)
            .firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
        return Release(
            version = answer.getString("tag_name").removePrefix("v"),
            file = file.getString("browser_download_url"),
            size = file.getLong("size"),
            sha256 = file.optString("digest").removePrefix("sha256:"),
            notes = answer.optString("body").replace("\r", ""),
        ).takeIf { it.file.startsWith(Release.DOWNLOADS) && it.size in 1..LARGEST && it.sha256.length == 64 }
    }

    /** Puts [release] into [target], unless it is already there. [onPart] gets how much has arrived, up to 1. */
    suspend fun download(release: Release, target: File, onPart: (Float) -> Unit) = withContext(Dispatchers.IO) {
        if (target.length() == release.size && target.sha256() == release.sha256) return@withContext
        open(release.file) { connection ->
            connection.checked().inputStream.use { from ->
                target.outputStream().use { to ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        ensureActive()
                        val count = from.read(buffer)
                        if (count < 0) break
                        done += count
                        if (done > release.size) throw IOException("More than GitHub said")
                        to.write(buffer, 0, count)
                        onPart(done.toFloat() / release.size)
                    }
                }
            }
        }
        if (target.sha256() != release.sha256) {
            target.delete()
            throw IOException("Not the file that GitHub described")
        }
    }

    private inline fun <T> open(address: String, use: (HttpURLConnection) -> T): T {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = WAIT_MS
        connection.readTimeout = WAIT_MS
        // Otherwise Android tells which phone this is.
        connection.setRequestProperty("User-Agent", "Hisn-Al-Basar")
        return try {
            use(connection)
        } finally {
            connection.disconnect()
        }
    }

    private fun HttpURLConnection.checked() = apply {
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("GitHub answered $responseCode")
    }

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { from ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = from.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
