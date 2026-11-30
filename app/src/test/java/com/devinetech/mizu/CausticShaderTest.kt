package com.devinetech.mizu

import com.devinetech.mizu.ui.fill.CausticShader
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class CausticShaderTest {

    /** The app quietly skips a shader that won't compile, so only a test can catch a typo in it. */
    @Test
    @Config(sdk = [34])
    fun `the shader compiles on Android 13 and newer`() {
        val shader = CausticShader.create(100f, 120f)
        assertNotNull(shader)
        shader!!.update(1.5f)
    }

    @Test
    @Config(sdk = [30])
    fun `older phones go without it`() = assertNull(CausticShader.create(100f, 120f))
}
