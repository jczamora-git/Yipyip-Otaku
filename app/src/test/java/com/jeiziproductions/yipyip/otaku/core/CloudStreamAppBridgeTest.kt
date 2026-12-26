package com.jeiziproductions.yipyip.otaku.core

import android.content.Context
import android.content.SharedPreferences
import com.lagradost.cloudstream3.CloudStreamApp
import com.lagradost.cloudstream3.utils.DataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CloudStreamAppBridgeTest {

    @Test
    fun cloudStreamAppCompanionExposesExactRequiredBinarySignatures() {
        val companionField = CloudStreamApp::class.java.getField("Companion")
        assertNotNull(companionField.get(null))

        val companionClass = Class.forName("com.lagradost.cloudstream3.CloudStreamApp\$Companion")
        val getContext = companionClass.getMethod("getContext")
        assertEquals(Context::class.java, getContext.returnType)

        val setKey = companionClass.getMethod("setKey", String::class.java, Any::class.java)
        assertEquals(Void.TYPE, setKey.returnType)
    }

    @Test
    fun dataStoreExposesExactRequiredBinarySignatures() {
        val instanceField = DataStore::class.java.getField("INSTANCE")
        assertNotNull(instanceField.get(null))

        val getSharedPrefs = DataStore::class.java.getMethod("getSharedPrefs", Context::class.java)
        assertEquals(SharedPreferences::class.java, getSharedPrefs.returnType)

        assertEquals("folder/key", DataStore.getFolderName("folder", "key"))
    }
}
