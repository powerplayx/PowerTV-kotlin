package com.powerplayx.powertv.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateInstallerTest {
    @Test
    fun createsAReadableInstallIntentForTheFileProviderUri() {
        val context: Context = RuntimeEnvironment.getApplication()
        val uri = Uri.parse(
            "content://${context.packageName}.fileprovider/updates/PowerTV-kotlin-2.93.apk",
        )

        val intent = UpdateInstaller.installIntentForUri(uri)

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(UpdateInstaller.APK_MIME_TYPE, intent.type)
        assertEquals("content", intent.data?.scheme)
        assertEquals("${context.packageName}.fileprovider", intent.data?.authority)
        assertTrue(intent.data?.path.orEmpty().endsWith("updates/PowerTV-kotlin-2.93.apk"))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertNotNull(intent.clipData)
    }
}
