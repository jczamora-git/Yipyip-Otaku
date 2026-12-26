package com.jeiziproductions.yipyip.otaku.core

import android.app.Activity
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonActivityBridgeTest {

    @Test
    fun commonActivityExposesExactRequiredBinarySignatures() {
        // Use initialize = false so JVM unit tests inspect the exact compiled binary ABI
        // without triggering Android framework Looper/Handler initialization.
        val cls = Class.forName(
            "com.lagradost.cloudstream3.CommonActivity",
            false,
            CommonActivityBridgeTest::class.java.classLoader
        )

        val instanceField = cls.getField("INSTANCE")
        assertTrue(Modifier.isPublic(instanceField.modifiers))
        assertTrue(Modifier.isStatic(instanceField.modifiers))
        assertEquals(cls, instanceField.type)

        val getActivity = cls.getMethod("getActivity")
        assertTrue(Modifier.isPublic(getActivity.modifiers))
        assertEquals(Activity::class.java, getActivity.returnType)
    }
}
