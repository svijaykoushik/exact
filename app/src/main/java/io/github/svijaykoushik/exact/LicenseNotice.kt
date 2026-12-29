package io.github.svijaykoushik.exact

import java.io.InputStream

/** Name of the asset holding the Microsoft Calculator MIT notice (copied from LICENSE-MICROSOFT at build time). */
const val MICROSOFT_LICENSE_ASSET = "LICENSE-MICROSOFT.txt"

/** Loads the notice text from any stream source (Android assets in the app, a file in tests). */
class LicenseNotice(private val open: () -> InputStream) {
    fun text(): String = open().use { it.readBytes().toString(Charsets.UTF_8) }
}
