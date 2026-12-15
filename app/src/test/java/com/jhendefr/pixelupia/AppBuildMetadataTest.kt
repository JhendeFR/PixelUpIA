package com.jhendefr.pixelupia

import com.jhendefr.pixelupia.ui.about.resolveAppBuildMetadata
import org.junit.Assert.assertEquals
import org.junit.Test

class AppBuildMetadataTest {

    @Test
    fun resolvesArm64ReleaseBuildCorrectly() {
        val meta = resolveAppBuildMetadata(
            versionName = "1.2.0",
            versionCode = 5L,
            supportedAbis = arrayOf("arm64-v8a", "armeabi-v7a"),
            isDebuggable = false
        )
        assertEquals("1.2.0", meta.versionName)
        assertEquals(5L, meta.versionCode)
        assertEquals("ARM64 (arm64-v8a)", meta.architectureLabel)
        assertEquals("Release", meta.buildChannel)
    }

    @Test
    fun resolvesBetaAlphaAndDebugChannelsCorrectly() {
        val beta = resolveAppBuildMetadata("2.0.0-beta.1", 10L, arrayOf("x86_64"), isDebuggable = true)
        assertEquals("x86_64 (64-bit)", beta.architectureLabel)
        assertEquals("Beta", beta.buildChannel)

        val alpha = resolveAppBuildMetadata("2.0.0-alpha.3", 9L, arrayOf("armeabi-v7a"), isDebuggable = false)
        assertEquals("ARM 32-bit (armeabi-v7a)", alpha.architectureLabel)
        assertEquals("Alpha", alpha.buildChannel)

        val debug = resolveAppBuildMetadata("1.1.0", 2L, arrayOf("arm64-v8a"), isDebuggable = true)
        assertEquals("Debug", debug.buildChannel)
    }
}
