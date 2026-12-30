package com.example.filters

/**
 * OpenGL ES 2.0 shaders for real-time GPU camera preview with:
 * - Face-landmark-driven UV warping (big eyes, tiny/big mouth, wide/small face, alien, baby, wave, fisheye, swirl)
 * - Stylized FX (cartoon/comic cel shading, neon edges, pixel mosaic, rainbow wash, thermal, hologram, matrix, sketch, glitch)
 * - Smooth color grading (brightness, contrast, saturation, warmth, tint, fade, sepia, vignette)
 * - Live filter intensity blending (0.0 -> 1.0)
 */
object FilterShaders {

    const val VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;
        uniform mat4 uTexMatrix;
        uniform int uMirrorX;
        varying vec2 vTexCoord;
        varying vec2 vViewCoord;

        void main() {
            gl_Position = aPosition;
            vec2 viewUv = aTexCoord;
            if (uMirrorX == 1) {
                viewUv.x = 1.0 - viewUv.x;
            }
            vViewCoord = viewUv;
            vec4 transformed = uTexMatrix * vec4(aTexCoord.x, aTexCoord.y, 0.0, 1.0);
            vTexCoord = transformed.xy;
        }
    """

    const val FRAGMENT_SHADER = """
        #extension GL_OES_EGL_image_external : require
        precision highp float;

        uniform samplerExternalOES sTexture;
        uniform mat4 uTexMatrix;
        uniform int uMirrorX;
        uniform float uTime;
        uniform float uIntensity;
        uniform float uAspect; // width / height of preview

        // Warp uniforms (view-normalized coordinates 0..1)
        uniform int uWarpMode;
        uniform float uWarpStrength;
        uniform vec2 uFaceCenter;
        uniform float uFaceRadius;
        uniform vec2 uLeftEye;
        uniform vec2 uRightEye;
        uniform vec2 uMouthCenter;
        uniform int uHasFace;

        // FX & Color grade uniforms
        uniform int uFxStyle;
        uniform float uBrightness;
        uniform float uContrast;
        uniform float uSaturation;
        uniform float uWarmth;
        uniform vec3 uTint;
        uniform float uFade;
        uniform float uVignette;
        uniform float uSepia;

        varying vec2 vViewCoord;

        vec2 warpBulge(vec2 uv, vec2 center, float radius, float strength) {
            vec2 diff = uv - center;
            vec2 scaled = vec2(diff.x * uAspect, diff.y);
            float dist = length(scaled);
            if (dist < radius && dist > 0.0001) {
                float pct = dist / radius;
                float factor = mix(1.0, pow(pct, strength), 1.0 - pct * pct);
                return center + diff * factor;
            }
            return uv;
        }

        vec2 applyWarp(vec2 uv) {
            if (uWarpMode == 0 || uIntensity <= 0.001) return uv;
            float s = uWarpStrength * uIntensity;
            vec2 center = uHasFace == 1 ? uFaceCenter : vec2(0.5, 0.45);
            float radius = uHasFace == 1 ? max(uFaceRadius, 0.14) : 0.28;
            vec2 leftE = uHasFace == 1 ? uLeftEye : (center + vec2(-0.08, -0.05));
            vec2 rightE = uHasFace == 1 ? uRightEye : (center + vec2(0.08, -0.05));
            vec2 mouth = uHasFace == 1 ? uMouthCenter : (center + vec2(0.0, 0.11));

            if (uWarpMode == 1) { // BIG_EYES
                uv = warpBulge(uv, leftE, radius * 0.48, 1.0 - 0.52 * s);
                uv = warpBulge(uv, rightE, radius * 0.48, 1.0 - 0.52 * s);
            } else if (uWarpMode == 2) { // TINY_MOUTH
                uv = warpBulge(uv, mouth, radius * 0.46, 1.0 + 1.35 * s);
            } else if (uWarpMode == 3) { // BIG_MOUTH
                uv = warpBulge(uv, mouth, radius * 0.52, 1.0 - 0.58 * s);
            } else if (uWarpMode == 4) { // FUNNY_FACE_WAVE
                float waveX = sin(uv.y * 18.0 + uTime * 3.0) * 0.025 * s;
                float waveY = cos(uv.x * 16.0 + uTime * 2.5) * 0.018 * s;
                uv += vec2(waveX, waveY);
                uv = warpBulge(uv, leftE, radius * 0.45, 1.0 - 0.38 * s);
                uv = warpBulge(uv, rightE, radius * 0.45, 1.0 - 0.38 * s);
            } else if (uWarpMode == 5) { // WIDE_FACE
                vec2 d = uv - center;
                float dist = length(vec2(d.x * uAspect, d.y));
                if (dist < radius * 1.45) {
                    float t = 1.0 - dist / (radius * 1.45);
                    uv.x = center.x + d.x * (1.0 - 0.38 * s * t * t);
                }
            } else if (uWarpMode == 6) { // SMALL_FACE
                vec2 d = uv - center;
                float dist = length(vec2(d.x * uAspect, d.y));
                if (dist < radius * 1.45) {
                    float t = 1.0 - dist / (radius * 1.45);
                    uv.x = center.x + d.x * (1.0 + 0.58 * s * t * t);
                    uv.y = center.y + d.y * (1.0 + 0.25 * s * t * t);
                }
            } else if (uWarpMode == 7) { // FUNNY_SMILE
                uv = warpBulge(uv, mouth, radius * 0.55, 1.0 - 0.45 * s);
                vec2 d = uv - mouth;
                if (abs(d.x) < radius * 0.65 && abs(d.y) < radius * 0.35) {
                    float lift = (d.x * d.x) * 2.2 * s;
                    uv.y += lift * (1.0 - abs(d.y) / (radius * 0.35));
                }
            } else if (uWarpMode == 8) { // ALIEN_FACE
                uv = warpBulge(uv, leftE, radius * 0.54, 1.0 - 0.6 * s);
                uv = warpBulge(uv, rightE, radius * 0.54, 1.0 - 0.6 * s);
                vec2 d = uv - (center + vec2(0.0, radius * 0.55));
                float dist = length(vec2(d.x * uAspect, d.y));
                if (dist < radius * 1.05) {
                    float t = 1.0 - dist / (radius * 1.05);
                    uv.x = center.x + (uv.x - center.x) * (1.0 + 0.55 * s * t * t);
                }
            } else if (uWarpMode == 9) { // BABY_FACE
                uv = warpBulge(uv, leftE, radius * 0.42, 1.0 - 0.36 * s);
                uv = warpBulge(uv, rightE, radius * 0.42, 1.0 - 0.36 * s);
                uv = warpBulge(uv, center + vec2(0.0, radius * 0.16), radius * 0.9, 1.0 - 0.28 * s);
            } else if (uWarpMode == 10) { // FISHEYE
                vec2 d = uv - vec2(0.5, 0.5);
                vec2 sc = vec2(d.x * uAspect, d.y);
                float r = length(sc);
                float maxR = 0.72;
                if (r < maxR) {
                    float nr = pow(r / maxR, 1.0 - 0.48 * s) * maxR;
                    uv = vec2(0.5, 0.5) + d * (nr / max(r, 0.0001));
                }
            } else if (uWarpMode == 11) { // SWIRL
                vec2 d = uv - center;
                vec2 sc = vec2(d.x * uAspect, d.y);
                float r = length(sc);
                float swirlR = radius * 1.5;
                if (r < swirlR) {
                    float pct = (swirlR - r) / swirlR;
                    float theta = pct * pct * 2.4 * s;
                    float cs = cos(theta);
                    float sn = sin(theta);
                    vec2 rot = vec2(sc.x * cs - sc.y * sn, sc.x * sn + sc.y * cs);
                    uv = center + vec2(rot.x / uAspect, rot.y);
                }
            } else if (uWarpMode == 12) { // CARTOON_PUFF
                uv = warpBulge(uv, leftE, radius * 0.4, 1.0 - 0.3 * s);
                uv = warpBulge(uv, rightE, radius * 0.4, 1.0 - 0.3 * s);
                uv = warpBulge(uv, center, radius * 1.15, 1.0 - 0.2 * s);
            } else if (uWarpMode == 13) { // CRYING_SAD
                uv = warpBulge(uv, leftE, radius * 0.44, 1.0 - 0.32 * s);
                uv = warpBulge(uv, rightE, radius * 0.44, 1.0 - 0.32 * s);
                vec2 md = uv - mouth;
                if (abs(md.x) < radius * 0.65 && abs(md.y) < radius * 0.38) {
                    float droop = (md.x * md.x) * 2.8 * s;
                    uv.y -= droop * (1.0 - abs(md.y) / (radius * 0.38));
                }
            } else if (uWarpMode == 14) { // ANGRY_FIERCE
                uv = warpBulge(uv, center + vec2(0.0, radius * 0.1), radius * 0.72, 1.0 - 0.25 * s);
                vec2 md = uv - mouth;
                if (abs(md.x) < radius * 0.65 && abs(md.y) < radius * 0.32) {
                    uv.y -= (0.04 * s) * (1.0 - abs(md.x) / (radius * 0.65));
                }
                uv = warpBulge(uv, (leftE + rightE) * 0.5, radius * 0.38, 1.0 + 0.85 * s);
            } else if (uWarpMode == 15) { // LIQUID_WARP
                float wx = sin(uv.y * 14.0 + uTime * 2.4) * 0.055 * s;
                float wy = cos(uv.x * 12.0 + uTime * 2.0) * 0.042 * s;
                uv += vec2(wx, wy);
                uv = warpBulge(uv, center, radius * 0.95, 1.0 - 0.36 * s);
            }
            return clamp(uv, 0.002, 0.998);
        }

        vec3 sampleView(vec2 viewUv) {
            vec2 texIn = viewUv;
            if (uMirrorX == 1) {
                texIn.x = 1.0 - texIn.x;
            }
            vec2 finalUv = (uTexMatrix * vec4(texIn.x, texIn.y, 0.0, 1.0)).xy;
            return texture2D(sTexture, clamp(finalUv, 0.001, 0.999)).rgb;
        }

        float luma(vec3 c) {
            return dot(c, vec3(0.299, 0.587, 0.114));
        }

        vec3 applyColorGrade(vec3 color, vec2 uv) {
            // Brightness
            color += uBrightness;
            // Contrast
            color = (color - 0.5) * uContrast + 0.5;
            // Warmth
            color.r += uWarmth * 0.11;
            color.b -= uWarmth * 0.11;
            // Tint
            color *= uTint;
            // Saturation
            float g = luma(color);
            color = mix(vec3(g), color, uSaturation);
            // Sepia
            if (uSepia > 0.001) {
                vec3 sep = vec3(
                    dot(color, vec3(0.393, 0.769, 0.189)),
                    dot(color, vec3(0.349, 0.686, 0.168)),
                    dot(color, vec3(0.272, 0.534, 0.131))
                );
                color = mix(color, sep, uSepia);
            }
            // Matte Fade
            color = mix(color, vec3(0.14, 0.13, 0.14) + color * 0.86, uFade);
            // Vignette
            if (uVignette > 0.001) {
                float d = distance(uv, vec2(0.5, 0.5));
                float vig = smoothstep(0.32, 0.88, d);
                color *= (1.0 - vig * uVignette);
            }
            return clamp(color, 0.0, 1.0);
        }

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
        }

        void main() {
            vec2 baseUv = clamp(vViewCoord, 0.002, 0.998);
            vec3 rawColor = sampleView(baseUv);

            vec2 warpedUv = applyWarp(baseUv);
            vec2 sampleUv = warpedUv;

            if (uFxStyle == 3 && uIntensity > 0.01) { // PIXELATE
                float cells = mix(180.0, 46.0, uIntensity);
                vec2 grid = vec2(cells, cells / uAspect);
                sampleUv = (floor(warpedUv * grid) + 0.5) / grid;
            }

            vec3 fxColor = sampleView(sampleUv);
            vec2 px = vec2(1.0 / 540.0, 1.0 / 960.0);

            if (uFxStyle == 1) { // CARTOON_COMIC
                float c0 = luma(fxColor);
                float cR = luma(sampleView(sampleUv + vec2(px.x * 1.5, 0.0)));
                float cD = luma(sampleView(sampleUv + vec2(0.0, px.y * 1.5)));
                float edge = clamp((abs(c0 - cR) + abs(c0 - cD)) * 7.0, 0.0, 1.0);
                fxColor = floor(fxColor * 5.0 + 0.5) / 5.0;
                fxColor = mix(fxColor, vec3(0.04), smoothstep(0.45, 0.85, edge));
            } else if (uFxStyle == 2) { // NEON_GLOW
                vec3 rC = sampleView(sampleUv + vec2(px.x * 2.0, 0.0));
                vec3 dC = sampleView(sampleUv + vec2(0.0, px.y * 2.0));
                float edge = length(fxColor - rC) + length(fxColor - dC);
                vec3 neon = mix(vec3(0.0, 0.95, 1.0), vec3(1.0, 0.05, 0.82), sin(sampleUv.y * 6.0 + uTime * 2.0) * 0.5 + 0.5);
                fxColor = fxColor * 0.55 + neon * clamp(edge * 4.5, 0.0, 1.4);
            } else if (uFxStyle == 4) { // RAINBOW
                vec3 rb = 0.5 + 0.5 * cos(6.28318 * (sampleUv.x * 0.8 + sampleUv.y * 0.5 + uTime * 0.18 + vec3(0.0, 0.33, 0.67)));
                fxColor = mix(fxColor, rb, 0.32);
            } else if (uFxStyle == 5) { // THERMAL
                float g = luma(fxColor);
                vec3 t1 = vec3(0.08, 0.02, 0.55);
                vec3 t2 = vec3(0.85, 0.05, 0.45);
                vec3 t3 = vec3(1.0, 0.55, 0.0);
                vec3 t4 = vec3(1.0, 1.0, 0.55);
                vec3 heat = g < 0.33 ? mix(t1, t2, g * 3.0)
                          : (g < 0.66 ? mix(t2, t3, (g - 0.33) * 3.0)
                          : mix(t3, t4, (g - 0.66) * 3.0));
                fxColor = heat;
            } else if (uFxStyle == 6) { // HOLOGRAM
                float scan = 0.82 + 0.18 * sin(sampleUv.y * 280.0 + uTime * 8.0);
                float r = sampleView(sampleUv + vec2(0.004, 0.0)).r;
                float b = sampleView(sampleUv - vec2(0.004, 0.0)).b;
                fxColor = vec3(r * 0.45, fxColor.g * 1.1, b * 1.35) * scan;
            } else if (uFxStyle == 7) { // MATRIX
                float g = luma(fxColor);
                float grid = step(0.18, fract(sampleUv.x * 70.0)) * step(0.18, fract(sampleUv.y * 120.0 + uTime * 0.8));
                fxColor = vec3(g * 0.15, g * 1.35 * (0.65 + 0.35 * grid), g * 0.28);
            } else if (uFxStyle == 8) { // SKETCH
                float c0 = luma(fxColor);
                float cR = luma(sampleView(sampleUv + vec2(px.x * 1.5, 0.0)));
                float cD = luma(sampleView(sampleUv + vec2(0.0, px.y * 1.5)));
                float edge = clamp((abs(c0 - cR) + abs(c0 - cD)) * 6.5, 0.0, 1.0);
                float ink = 1.0 - edge;
                fxColor = vec3(ink * (0.85 + 0.15 * c0));
            } else if (uFxStyle == 9) { // CYBER_SPLIT
                float g = luma(fxColor);
                vec3 shadow = vec3(0.0, 0.88, 1.0);
                vec3 high = vec3(1.0, 0.15, 0.52);
                fxColor = mix(fxColor * shadow, fxColor + high * 0.38, smoothstep(0.35, 0.82, g));
            } else if (uFxStyle == 10) { // SOFT_GLOW
                vec3 b1 = sampleView(sampleUv + vec2(px.x * 3.0, 0.0));
                vec3 b2 = sampleView(sampleUv - vec2(px.x * 3.0, 0.0));
                vec3 b3 = sampleView(sampleUv + vec2(0.0, px.y * 3.0));
                vec3 b4 = sampleView(sampleUv - vec2(0.0, px.y * 3.0));
                vec3 blur = (b1 + b2 + b3 + b4) * 0.25;
                fxColor = mix(fxColor, max(fxColor, blur * 1.08), 0.55);
            } else if (uFxStyle == 11) { // ROBOT_METAL
                float g = luma(fxColor);
                float line = 0.92 + 0.08 * sin(sampleUv.y * 160.0);
                fxColor = vec3(g * 0.92, g * 1.02, g * 1.12) * line;
            } else if (uFxStyle == 12) { // FANTASY_AURA
                float sparkle = pow(hash(floor(sampleUv * 120.0) + floor(uTime * 2.0)), 18.0);
                vec3 aura = mix(vec3(0.92, 0.45, 1.0), vec3(0.25, 0.85, 1.0), sampleUv.y);
                fxColor = mix(fxColor, aura, 0.2) + vec3(sparkle * 1.2);
            } else if (uFxStyle == 13) { // NOIR_GRAIN
                float grain = (hash(sampleUv * 400.0 + fract(uTime)) - 0.5) * 0.14;
                fxColor += grain;
            } else if (uFxStyle == 14) { // GLITCH_RGB
                float off = 0.008 * uIntensity;
                float r = sampleView(sampleUv + vec2(off, 0.0)).r;
                float b = sampleView(sampleUv - vec2(off, 0.0)).b;
                fxColor = vec3(r, fxColor.g, b);
            }

            vec3 graded = applyColorGrade(fxColor, baseUv);
            vec3 finalColor = mix(rawColor, graded, clamp(uIntensity, 0.0, 1.0));
            gl_FragColor = vec4(finalColor, 1.0);
        }
    """
}
