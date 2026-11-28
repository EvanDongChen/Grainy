package app.grainy.film

import android.graphics.RenderEffect
import android.graphics.RuntimeShader

/**
 * The whole "film" look is one AGSL shader. The same code runs on the live
 * viewfinder (as a RenderEffect on the preview) and on the captured photo, so
 * what you see is what you get.
 */
class FilmShader {
    private val shader = RuntimeShader(SOURCE)

    fun effect(look: FilmLook, width: Float, height: Float, time: Float, seed: Float): RenderEffect {
        shader.apply {
            setFloatUniform("resolution", width, height)
            setFloatUniform("time", time)
            setFloatUniform("seed", seed)
            setFloatUniform("exposure", look.exposure)
            setFloatUniform("contrast", look.contrast)
            setFloatUniform("saturation", look.saturation)
            setFloatUniform("fade", look.fade)
            setFloatUniform("warmth", look.warmth)
            setFloatUniform("tint", look.tint)
            setFloatUniform("shadowTint", look.shadowTint.r, look.shadowTint.g, look.shadowTint.b)
            setFloatUniform("highlightTint", look.highlightTint.r, look.highlightTint.g, look.highlightTint.b)
            setFloatUniform("split", look.split)
            setFloatUniform("mono", look.mono)
            setFloatUniform("grain", look.grain)
            setFloatUniform("grainSize", look.grainSize)
            setFloatUniform("vignette", look.vignette)
            setFloatUniform("halation", look.halation)
            setFloatUniform("bloom", look.bloom)
            setFloatUniform("leak", look.leak)
            setFloatUniform("aberration", look.aberration)
        }
        return RenderEffect.createRuntimeShaderEffect(shader, "image")
    }

    private companion object {
        const val SOURCE = """
uniform shader image;
uniform float2 resolution;
uniform float time;
uniform float seed;

uniform float exposure;
uniform float contrast;
uniform float saturation;
uniform float fade;
uniform float warmth;
uniform float tint;
uniform float3 shadowTint;
uniform float3 highlightTint;
uniform float split;
uniform float mono;
uniform float grain;
uniform float grainSize;
uniform float vignette;
uniform float halation;
uniform float bloom;
uniform float leak;
uniform float aberration;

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

float luma(float3 c) { return dot(c, float3(0.2126, 0.7152, 0.0722)); }

float3 tap(float2 q) {
    return image.eval(clamp(q, float2(0.5), resolution - 0.5)).rgb;
}

// Pegtop soft light: 0.5 grey is a no-op.
float3 softLight(float3 a, float3 b) {
    return (1.0 - 2.0 * b) * a * a + 2.0 * b * a;
}

half4 main(float2 p) {
    float scale = min(resolution.x, resolution.y) / 1080.0;
    float2 uv = p / resolution;
    float2 cuv = uv - 0.5;
    float aspect = resolution.x / resolution.y;

    // Lens: colour fringing grows towards the edges.
    float2 fringe = cuv * aberration * 9.0 * scale;
    float3 col = float3(tap(p + fringe).r, tap(p).g, tap(p - fringe).b);

    // Halation + bloom: gather bright light from a ring of samples.
    if (halation + bloom > 0.001) {
        float3 glow = float3(0.0);
        float r = 12.0 * scale;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.7853982 + 0.39;
            float2 o = float2(cos(a), sin(a));
            glow += max(tap(p + o * r) - 0.62, 0.0);
            glow += max(tap(p + o * r * 2.4) - 0.62, 0.0) * 0.7;
        }
        glow /= 8.0;
        col += glow * bloom * 1.6;
        col += float3(1.0, 0.22, 0.06) * luma(glow) * halation * 3.2;
    }

    // Exposure and white balance.
    col *= exp2(exposure);
    col *= float3(1.0 + warmth * 0.10, 1.0 - tint * 0.06, 1.0 - warmth * 0.12);

    // Saturation, then optional black & white with a red-filter style mix.
    float l = luma(col);
    col = mix(float3(l), col, saturation);
    float bw = dot(col, float3(0.30, 0.59, 0.11));
    col = mix(col, float3(bw), mono);

    // Filmic S-curve.
    col = clamp(col, 0.0, 1.0);
    col = mix(col, col * col * (3.0 - 2.0 * col), contrast);

    // Split toning.
    l = luma(col);
    col = mix(col, softLight(col, shadowTint), (1.0 - smoothstep(0.0, 0.55, l)) * split);
    col = mix(col, softLight(col, highlightTint), smoothstep(0.45, 1.0, l) * split);

    // Fade: lift the blacks, dim the whites.
    col = fade * 0.17 + col * (1.0 - fade * 0.17 - fade * 0.07);

    // Light leak, drifting along one edge.
    if (leak > 0.001) {
        float side = fract(seed * 3.71) > 0.5 ? 1.08 : -0.08;
        float t = time * 0.07 + seed;
        float2 c = float2(side, 0.25 + 0.5 * fract(seed * 7.13) + 0.12 * sin(t));
        float2 d = (uv - c) * float2(aspect, 1.0);
        float m = exp(-dot(d, d) * 5.0) * leak;
        float3 leakCol = mix(float3(1.0, 0.32, 0.08), float3(1.0, 0.72, 0.28), 0.5 + 0.5 * sin(t * 1.7));
        col = 1.0 - (1.0 - col) * (1.0 - leakCol * m);
    }

    // Vignette.
    float2 v = cuv * float2(aspect, 1.0);
    float dist = length(v) / length(float2(aspect, 1.0) * 0.5);
    col *= 1.0 - vignette * smoothstep(0.35, 1.1, dist) * 0.85;

    // Grain: two octaves of value noise, re-rolled 24 times a second,
    // strongest in the midtones like real silver halide.
    float gs = max(grainSize * scale, 0.5);
    float2 offset = float2(hash12(float2(floor(time * 24.0), seed)) * 997.0, hash12(float2(seed, floor(time * 24.0))) * 991.0);
    float2 gp = p / gs + offset;
    float n = (valueNoise(gp) + valueNoise(gp * 2.13 + 17.0) * 0.5) / 1.5 - 0.5;
    float lum = luma(col);
    float response = 1.0 - pow(abs(lum - 0.5) * 2.0, 2.0) * 0.6;
    col += n * grain * response * 0.42;

    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""
    }
}
