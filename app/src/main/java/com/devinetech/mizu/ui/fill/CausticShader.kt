package com.devinetech.mizu.ui.fill

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ShaderBrush

/**
 * Moving light patterns inside the liquid, like sunlight on a pool floor. This needs AGSL
 * (Android 13+). Older phones get null from [create] and keep the gradients, waves and
 * bubbles, so nothing looks broken there.
 */
class CausticShader private constructor(val brush: Brush, private val setTime: (Float) -> Unit) {

    fun update(time: Float) = setTime(time)

    companion object {
        fun create(width: Float, height: Float): CausticShader? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
            // Some phones ship a driver that rejects shaders. Never crash over a shimmer.
            return runCatching { build(width, height) }.getOrNull()
        }

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        private fun build(width: Float, height: Float): CausticShader {
            val shader = RuntimeShader(SOURCE)
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("time", 0f)
            return CausticShader(ShaderBrush(shader)) { shader.setFloatUniform("time", it) }
        }

        // Three warped sine fields. The thin ridges where one crosses zero read as light.
        private const val SOURCE = """
            uniform float2 size;
            uniform float time;

            half4 main(float2 p) {
                float2 q = p / size.y * 15.0;
                float t = time * 0.55;
                float ridge = 1.0;
                for (int n = 1; n <= 3; n++) {
                    float f = float(n);
                    q += 0.55 * float2(sin(q.y * 1.15 + t * f), cos(q.x * 1.35 - t * 0.8 * f));
                    ridge = min(ridge, abs(sin(q.x * 0.9 + f) * cos(q.y * 0.8 - f)));
                }
                float light = 1.0 - smoothstep(0.0, 0.16, ridge);
                float a = light * 0.26;
                return half4(half3(0.86, 1.0, 1.0) * a, a);
            }
        """
    }
}
