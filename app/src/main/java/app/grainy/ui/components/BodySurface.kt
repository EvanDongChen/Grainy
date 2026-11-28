package app.grainy.ui.components

import android.graphics.RuntimeShader
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import app.grainy.film.CameraBody
import app.grainy.film.Material

/**
 * The camera's shell, filling the screen behind the controls: matte plastic,
 * pebbled leatherette or brushed metal, lit softly from above.
 */
@Composable
fun BodySurface(camera: CameraBody, modifier: Modifier = Modifier) {
    val color by animateColorAsState(camera.color, tween(600), label = "body")
    Crossfade(camera.material, modifier, animationSpec = tween(600), label = "material") { material ->
        val shader = remember { RuntimeShader(SOURCE) }
        val brush = remember(shader) { ShaderBrush(shader) }
        Canvas(Modifier.fillMaxSize()) {
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("base", color.red, color.green, color.blue)
            shader.setFloatUniform("kind", material.code)
            shader.setFloatUniform("density", density)
            drawRect(brush)
        }
    }
}

private const val SOURCE = """
uniform float2 resolution;
uniform float3 base;
uniform float kind;
uniform float density;

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + float2(1.0, 0.0));
    float c = hash12(i + float2(0.0, 1.0));
    float d = hash12(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float pebbles(float2 g) {
    return valueNoise(g) + 0.5 * valueNoise(g * 2.3 + 5.0);
}

half4 main(float2 p) {
    float2 q = p / density;
    float shade = 0.0;
    if (kind < 0.5) {
        // Matte plastic: a faint, even speckle.
        shade = (hash12(floor(q * 1.5)) - 0.5) * 0.03;
    } else if (kind < 1.5) {
        // Leatherette: pebbles lit from above (height difference along y).
        float2 g = q / 2.4;
        float h0 = pebbles(g);
        float h1 = pebbles(g + float2(0.0, 0.3));
        shade = (h0 - h1) * 0.20 + (h0 - 0.75) * 0.04;
    } else {
        // Brushed metal: long horizontal streaks.
        float n = valueNoise(float2(q.x * 0.015, q.y * 1.6)) * 0.6 + valueNoise(float2(q.x * 0.04, q.y * 6.0)) * 0.4;
        shade = (n - 0.5) * 0.08;
    }
    float light = 1.0 - (p.y / max(resolution.y, 1.0)) * 0.5;
    float3 col = base * (0.8 + 0.4 * light) + shade;
    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""
