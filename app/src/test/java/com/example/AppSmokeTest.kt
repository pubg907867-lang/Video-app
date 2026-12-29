package com.example

import android.app.Activity
import android.content.Context
import android.view.LayoutInflater
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppSmokeTest {

    @Test
    fun `player layout inflates cleanly as PlayerView`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val view = LayoutInflater.from(activity).inflate(R.layout.view_clip_player, null, false)
        assertTrue("Expected PlayerView", view is PlayerView)
    }

    @Test
    fun `firebase options match provisioned project`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val options = FirebaseOptions.fromResource(context)
        assertNotNull("Expected FirebaseOptions from google-services.json", options)
        assertEquals("gen-lang-client-0638879182", options?.projectId)
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
        assertEquals(
            "ai-studio-android-clippuls-eb6661d0-0180-44f7-b7c5-ed972fa283aa",
            context.getString(R.string.firestore_database_id)
        )
    }
}
