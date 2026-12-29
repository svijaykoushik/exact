package io.github.svijaykoushik.exact

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reads the file the build bundles as the app asset and checks the notice the licenses screen would show. */
class LicenseNoticeTest {
    private val bundled = File(System.getProperty("license.asset.dir"), MICROSOFT_LICENSE_ASSET)

    @Test
    fun bundledAssetExists() {
        assertTrue("asset not generated: $bundled", bundled.isFile)
    }

    @Test
    fun noticeContainsMicrosoftCopyrightAndMitPermission() {
        val text = LicenseNotice { bundled.inputStream() }.text()
        assertTrue(text.contains("Copyright (c) Microsoft Corporation"))
        assertTrue(text.contains("Permission is hereby granted, free of charge"))
        assertTrue(text.contains("MIT License"))
    }
}
