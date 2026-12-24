package com.example

import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Daily Tasks", appName)
    assertTrue("Expected launcher icon resource", context.applicationInfo.icon != 0)
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher))
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
    assertNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
    assertNotNull(context.getDrawable(R.drawable.ic_launcher_background))
    assertNotNull(context.getDrawable(R.drawable.ic_notification_6ty))

    // Verify widget RemoteViews layout inflates without disallowed View elements
    val remoteViews = RemoteViews(context.packageName, R.layout.widget_sixty_tasks)
    val parent = FrameLayout(context)
    val inflated = remoteViews.apply(context, parent)
    assertNotNull(inflated)
  }
}
