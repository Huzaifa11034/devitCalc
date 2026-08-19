package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("Debit Calc", appName)
  }

  @Test
  fun `widget strings and providers are accessible`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val widgetName = context.getString(R.string.widget_name)
    val widgetDesc = context.getString(R.string.widget_description)
    assertEquals("Quick Debit Widget", widgetName)
    assert(widgetDesc.isNotEmpty())
  }
}
