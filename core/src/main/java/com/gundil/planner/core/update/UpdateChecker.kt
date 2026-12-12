package com.gundil.planner.core.update

import com.gundil.planner.core.weather.httpGet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A release that is newer than the installed app. */
data class AppUpdate(
    val version: String,
    val tag: String,
    val prerelease: Boolean,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val pageUrl: String,
)

/** Checks GitHub releases of this project for a newer phone APK. */
class UpdateChecker(private val repo: String = REPO) {

    /** Returns the newest update, or null if the app is up to date. */
    suspend fun check(currentVersion: String, includePrereleases: Boolean): AppUpdate? = withContext(Dispatchers.IO) {
        val body = httpGet("https://api.github.com/repos/$repo/releases?per_page=30")
        pickUpdate(json.decodeFromString<List<ReleaseDto>>(body), currentVersion, includePrereleases)
    }

    companion object {
        const val REPO = "monarsh/Gundil-Planner"
        private val json = Json { ignoreUnknownKeys = true }

        internal fun pickUpdate(releases: List<ReleaseDto>, current: String, includePrereleases: Boolean): AppUpdate? {
            val currentVersion = SemVer.parse(current) ?: return null
            return releases
                .asSequence()
                .filter { !it.draft && (includePrereleases || !it.prerelease) }
                .mapNotNull { r ->
                    val v = SemVer.parse(r.tagName) ?: return@mapNotNull null
                    val apk = r.assets.firstOrNull { it.name.endsWith(".apk") && it.name.contains("phone") }
                        ?: return@mapNotNull null
                    Triple(v, r, apk)
                }
                .filter { it.first > currentVersion }
                .maxByOrNull { it.first }
                ?.let { (v, r, apk) ->
                    AppUpdate(v.toString(), r.tagName, r.prerelease, r.body.orEmpty(), apk.url, apk.name, r.htmlUrl)
                }
        }

        fun pickUpdateForTest(releases: List<ReleaseDto>, current: String, includePrereleases: Boolean) =
            pickUpdate(releases, current, includePrereleases)

        fun parseReleases(body: String): List<ReleaseDto> = json.decodeFromString(body)
    }
}

@Serializable
data class ReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<AssetDto> = emptyList(),
)

@Serializable
data class AssetDto(
    val name: String,
    @SerialName("browser_download_url") val url: String,
)

/** Semantic version with pre-release ordering (SemVer 2.0.0, build metadata ignored). */
data class SemVer(val major: Int, val minor: Int, val patch: Int, val pre: List<String>) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch }).let { if (it != 0) return it }
        if (pre.isEmpty() && other.pre.isEmpty()) return 0
        if (pre.isEmpty()) return 1
        if (other.pre.isEmpty()) return -1
        for (i in 0 until minOf(pre.size, other.pre.size)) {
            val a = pre[i]
            val b = other.pre[i]
            val an = a.toIntOrNull()
            val bn = b.toIntOrNull()
            val c = when {
                an != null && bn != null -> an.compareTo(bn)
                an != null -> -1
                bn != null -> 1
                else -> a.compareTo(b)
            }
            if (c != 0) return c
        }
        return pre.size.compareTo(other.pre.size)
    }

    override fun toString(): String = "$major.$minor.$patch" + if (pre.isEmpty()) "" else "-" + pre.joinToString(".")

    companion object {
        private val regex = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+.*)?$""")
        fun parse(text: String): SemVer? {
            val m = regex.matchEntire(text.trim()) ?: return null
            return SemVer(
                m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(),
                m.groupValues[4].takeIf { it.isNotEmpty() }?.split(".") ?: emptyList(),
            )
        }
    }
}
