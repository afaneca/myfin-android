package com.afaneca.myfin.data.common

/** The response header where myfin-api reports its version, such as `5.9.0` or `5.9.0+abc1234`. */
const val API_VERSION_HEADER = "Api-Version"

/**
 * Whether [version] is [minimum] or newer. Build metadata after `+` and pre-release tags after `-` are ignored.
 * A missing or unreadable version counts as older.
 */
fun isApiVersionAtLeast(version: String?, minimum: String): Boolean {
    val actual = parseApiVersion(version) ?: return false
    val required = parseApiVersion(minimum) ?: return false
    for (index in 0 until maxOf(actual.size, required.size)) {
        val a = actual.getOrElse(index) { 0 }
        val r = required.getOrElse(index) { 0 }
        if (a != r) return a > r
    }
    return true
}

private fun parseApiVersion(version: String?): List<Int>? {
    val core = version?.trim()?.removePrefix("v")?.substringBefore('+')?.substringBefore('-')
    if (core.isNullOrBlank()) return null
    return core.split('.').map { it.toIntOrNull() ?: return null }
}
