package dev.kui.components.window

import kotlin.test.Test
import kotlin.test.assertEquals

class KuiWindowFrameTest {
    @Test
    fun withoutNativeCallsEverySystemUsesTheJavaFrame() {
        for (os in listOf("Linux", "Windows 11", "Mac OS X", "FreeBSD")) {
            assertEquals(KuiWindowFrameKind.Java, kuiWindowFrameKind(os, nativeCalls = false), os)
        }
    }

    @Test
    fun withNativeCallsEachSystemUsesItsOwnFrame() {
        assertEquals(KuiWindowFrameKind.Windows, kuiWindowFrameKind("Windows 11", nativeCalls = true))
        assertEquals(KuiWindowFrameKind.Mac, kuiWindowFrameKind("Mac OS X", nativeCalls = true))
        assertEquals(KuiWindowFrameKind.Linux, kuiWindowFrameKind("Linux", nativeCalls = true))
        assertEquals(KuiWindowFrameKind.System, kuiWindowFrameKind("FreeBSD", nativeCalls = true))
    }
}
