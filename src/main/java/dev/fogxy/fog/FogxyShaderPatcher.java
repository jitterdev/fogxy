package dev.fogxy.fog;

public final class FogxyShaderPatcher {
    private static final String FOG_SHADER = "voxy:post/blit_texture_depth_cutout.frag";

    private static final String LEGACY_UNIFORM_ANCHOR = "layout(location = 8) uniform float fogDensity;";
    private static final String LEGACY_LERP_ANCHOR = "float fogLerp = smoothstep(fogParams.x, fogParams.y, dist);";

    private static final String MODERN_UNIFORM_ANCHOR = "layout(location = 2) uniform mat4 projMat;";
    private static final String MODERN_MARKER = "uniform vec4 endParams;";
    private static final String MODERN_VEC3_MARKER = "uniform vec3 endParams;";
    // After the alpha discard so Fogxy runs even when voxy's own fog block is compiled out.
    private static final String MODERN_COLOUR_READ = "colour = texture(colourTex, UV.xy);";
    private static final String MODERN_ALPHA_GUARD = "if (colour.a == 0.0) {";

    private static final String DISCARD_ANCHOR = "if (depth == 0.0f || depth == 1.0f) {";
    private static final String DISCARD_ANCHOR_NO_F = "if (depth == 0.0f || depth == 1.0) {";

    private static final String MODERN_HOST_MIX =
            "colour.rgb = mix(colour.rgb, fogColour.rgb, fogLerp*fogColour.a);";
    private static final String MODERN_VEC3_HOST_MIX =
            "colour.rgb = mix(colour.rgb, fogColour, fogLerp);";
    private static final String LEGACY_HOST_MIX =
            "colour.rgb = mix(colour.rgb, fogColor.rgb, clamp(fogLerp * fogIntensity, 0.0, 1.0));";

    static final String DEBUG_MARK =
            "\nvec4 fogxyDebugMark(vec2 huv) {"
                    + "\n    vec4 m = texture(fogxyHoleMask, huv);"
                    + "\n    float hole = m.b;"
                    + "\n    float cov = m.r;"
                    + "\n    vec2 tx = 2.0 / vec2(textureSize(fogxyHoleMask, 0));"
                    + "\n    float hxp = texture(fogxyHoleMask, huv + vec2(tx.x, 0.0)).b;"
                    + "\n    float hxm = texture(fogxyHoleMask, huv - vec2(tx.x, 0.0)).b;"
                    + "\n    float hzp = texture(fogxyHoleMask, huv + vec2(0.0, tx.y)).b;"
                    + "\n    float hzm = texture(fogxyHoleMask, huv - vec2(0.0, tx.y)).b;"
                    + "\n    float holeLine = clamp(abs(hole - hxp) + abs(hole - hxm) + abs(hole - hzp) + abs(hole - hzm), 0.0, 1.0);"
                    + "\n    float outer = (cov > 0.01 && cov < 0.2) ? 1.0 : 0.0;"
                    + "\n    float ring = (cov >= 0.2 && hole < 0.5) ? 1.0 : 0.0;"
                    + "\n    vec3 c = vec3(0.0);"
                    + "\n    float a = 0.0;"
                    + "\n    if (ring > 0.5) { c = vec3(1.0, 0.5, 0.0); a = 0.5; }"
                    + "\n    if (outer > 0.5) { c = vec3(0.6, 0.2, 1.0); a = 0.9; }"
                    + "\n    if (holeLine > 0.05) { c = vec3(1.0, 0.15, 0.7); a = 1.0; }"
                    + "\n    return vec4(c, a);"
                    + "\n}";

    static final String SKY_SAMPLE =
            "\nvec3 fogxySampleSky() {"
                    + "\n    vec2 fogxySkyUv = clamp(gl_FragCoord.xy * fogxySkyScale, vec2(0.0), vec2(1.0));"
                    + "\n    return texture(fogxySkyTex, fogxySkyUv).rgb;"
                    + "\n}";

    static final String HOLE_MASK_HELPERS =
            "\nvec2 fogxyHoleSampleFog(vec4 s, float dist) {"
                    + "\n    float border = s.g * 255.0 * 8.0;"
                    + "\n    float edge = smoothstep(fogxyFogStart, fogxyFogEnd, dist / (dist + border + 1.0));"
                    + "\n    float coverage = smoothstep(0.35, 0.65, s.r);"
                    + "\n    return vec2(edge, coverage);"
                    + "\n}"
                    + "\nvec2 fogxyHoleFog(vec2 world, float dist) {"
                    + "\n    vec2 current = vec2(0.0);"
                    + "\n    vec2 uv = (world - fogxyHoleOrigin) / fogxyHoleSpan;"
                    + "\n    if (uv.x >= 0.0 && uv.x <= 1.0 && uv.y >= 0.0 && uv.y <= 1.0) {"
                    + "\n        current = fogxyHoleSampleFog(texture(fogxyHoleMask, uv), dist);"
                    + "\n    }"
                    + "\n    if (fogxyTween >= 1.0) {"
                    + "\n        return current;"
                    + "\n    }"
                    + "\n    vec2 previous = vec2(0.0);"
                    + "\n    vec2 prevUv = (world - fogxyPrevHoleOrigin) / fogxyPrevHoleSpan;"
                    + "\n    if (prevUv.x >= 0.0 && prevUv.x <= 1.0 && prevUv.y >= 0.0 && prevUv.y <= 1.0) {"
                    + "\n        previous = fogxyHoleSampleFog(texture(fogxyPrevHoleMask, prevUv), dist);"
                    + "\n    }"
                    + "\n    return mix(previous, current, fogxyTween);"
                    + "\n}"
                    + "\nfloat fogxyFillAlpha(vec2 world) {"
                    + "\n    float current = 0.0;"
                    + "\n    vec2 uv = (world - fogxyHoleOrigin) / fogxyHoleSpan;"
                    + "\n    if (uv.x >= 0.0 && uv.x <= 1.0 && uv.y >= 0.0 && uv.y <= 1.0) {"
                    + "\n        current = texture(fogxyHoleMask, uv).a;"
                    + "\n    }"
                    + "\n    if (fogxyTween >= 1.0) {"
                    + "\n        return current;"
                    + "\n    }"
                    + "\n    float previous = 0.0;"
                    + "\n    vec2 prevUv = (world - fogxyPrevHoleOrigin) / fogxyPrevHoleSpan;"
                    + "\n    if (prevUv.x >= 0.0 && prevUv.x <= 1.0 && prevUv.y >= 0.0 && prevUv.y <= 1.0) {"
                    + "\n        previous = texture(fogxyPrevHoleMask, prevUv).a;"
                    + "\n    }"
                    + "\n    return mix(previous, current, fogxyTween);"
                    + "\n}"
                    + "\nvec3 fogxyFogTarget(vec3 base, float background) {"
                    + "\n    float weight = clamp(background, 0.0, 1.0);"
                    + "\n    if (fogxyImprovedFog > 0.5 && weight > 0.0) {"
                    + "\n        return mix(base, fogxySampleSky(), weight);"
                    + "\n    }"
                    + "\n    return base;"
                    + "\n}";

    private static final String UNIFORMS =
            "\nuniform float fogxyActive;"
                    + "\nuniform sampler2D fogxyFrontier;"
                    + "\nuniform float fogxyFogStart;"
                    + "\nuniform float fogxyFogEnd;"
                    + "\nuniform sampler2D fogxyHoleMask;"
                    + "\nuniform sampler2D fogxyPrevHoleMask;"
                    + "\nuniform vec2 fogxyHoleOrigin;"
                    + "\nuniform vec2 fogxyPrevHoleOrigin;"
                    + "\nuniform float fogxyHoleSpan;"
                    + "\nuniform float fogxyPrevHoleSpan;"
                    + "\nuniform float fogxyTween;"
                    + "\nuniform vec3 fogxyCamPos;"
                    + "\nuniform float fogxyDebugGradient;"
                    + "\nuniform float fogxyDebugEdges;"
                    + "\nuniform float fogxyFill;"
                    + "\nuniform float fogxyFillTop;"
                    + "\nuniform float fogxySkyFog;"
                    + "\nuniform float fogxyImprovedFog;"
                    + "\nuniform sampler2D fogxySkyTex;"
                    + "\nuniform vec2 fogxySkyScale;"
                    + "\nuniform vec4 fogxySunTint;"
                    + "\nuniform vec3 fogxySunDir;"
                    + SKY_SAMPLE
                    + HOLE_MASK_HELPERS
                    + DEBUG_MARK;

    private static final String MODERN_UNIFORMS = UNIFORMS
            + "\nuniform vec4 fogxyFogColor;"
            + "\n"
            + "\nvec4 fogxyFog(vec3 point, float dist) {"
            + "\n    if (fogxyActive < 0.5) {"
            + "\n        return vec4(0.0);"
            + "\n    }"
            + "\n    float u = atan(point.z, point.x) * 0.159154943;"
            + "\n    float fogxyLoop = max(32.0, texture(fogxyFrontier, vec2(u, 0.25)).r);"
            + "\n    float fogxyPatch = max(32.0, texture(fogxyFrontier, vec2(u, 0.75)).r);"
            + "\n    vec3 world = fogxyCamPos + point;"
            + "\n    vec2 maskFog = fogxyHoleFog(world.xz, dist);"
            + "\n    float fogxyLerp = max(maskFog.x, maskFog.y);"
            + "\n    float fogxyBackground = smoothstep(0.9, 1.0, maskFog.x);"
            + "\n    return vec4(fogxyLoop, fogxyLerp, fogxyPatch, fogxyBackground);"
            + "\n}";

    private FogxyShaderPatcher() {
    }

    public static boolean isFogShader(String id) {
        return FOG_SHADER.equals(id);
    }

    public static String patch(String source) {
        if (source == null || (!source.contains("USE_ENV_FOG") && !source.contains("HAS_FOG"))) {
            return null;
        }
        if (source.contains(LEGACY_LERP_ANCHOR) && source.contains(LEGACY_UNIFORM_ANCHOR)) {
            return patchLegacy(source);
        }
        if ((source.contains(MODERN_MARKER) || source.contains(MODERN_VEC3_MARKER))
                && source.contains(MODERN_UNIFORM_ANCHOR)
                && modernGuardEnd(source) >= 0) {
            return patchModern(source);
        }
        return null;
    }

    /**
     * Finds the byte just past the alpha discard guard. Roxy 0.5 rewrites that block without indent
     * and appends a colour un-premultiply line, so the insert point has to follow that line too or
     * Fogxy would mix fog into premultiplied colour before Roxy restores it.
     */
    private static int modernGuardEnd(String source) {
        int read = source.indexOf(MODERN_COLOUR_READ);
        int guard = read < 0 ? -1 : source.indexOf(MODERN_ALPHA_GUARD, read);
        int discard = guard < 0 ? -1 : source.indexOf("discard;", guard);
        int close = discard < 0 ? -1 : source.indexOf('}', discard);
        if (close < 0) {
            return -1;
        }
        int end = source.indexOf('\n', close);
        end = end < 0 ? source.length() : end + 1;
        int next = end;
        while (next < source.length() && (source.charAt(next) == ' ' || source.charAt(next) == '\t')) {
            next++;
        }
        if (source.startsWith("if (roxyTerrainFogActive", next)) {
            int lineEnd = source.indexOf('\n', next);
            end = lineEnd < 0 ? source.length() : lineEnd + 1;
        }
        return end;
    }

    private static String patchLegacy(String source) {
        String patched = source.replace(LEGACY_UNIFORM_ANCHOR, LEGACY_UNIFORM_ANCHOR + UNIFORMS);
        patched = patched.replace(LEGACY_LERP_ANCHOR, LEGACY_LERP_ANCHOR + legacyFrontierBlock());
        patched = patched.replace(LEGACY_HOST_MIX, legacyHostMix());
        patched = patched.replace(DISCARD_ANCHOR, voidFill(true, false));
        return patched;
    }

    private static String patchModern(String source) {
        boolean hasDepthUtils = source.contains("NDC2SCREEN_DEPTH");
        String patched = source.replace(MODERN_UNIFORM_ANCHOR, MODERN_UNIFORM_ANCHOR + MODERN_UNIFORMS);
        int guardEnd = modernGuardEnd(patched);
        if (guardEnd >= 0) {
            patched = patched.substring(0, guardEnd) + modernStandaloneFog() + patched.substring(guardEnd);
        }
        if (patched.contains(MODERN_HOST_MIX)) {
            patched = patched.replace(MODERN_HOST_MIX, modernHostMix(true));
        } else if (patched.contains(MODERN_VEC3_HOST_MIX)) {
            patched = patched.replace(MODERN_VEC3_HOST_MIX, modernHostMix(false));
        }
        String fill = voidFill(false, hasDepthUtils);
        if (patched.contains(DISCARD_ANCHOR)) {
            patched = patched.replace(DISCARD_ANCHOR, fill);
        } else {
            patched = patched.replace(DISCARD_ANCHOR_NO_F, fill);
        }
        return patched;
    }

    private static String legacyHostMix() {
        return "if (fogxyDebugGradient < 0.5) {\n"
                + "            vec3 fogxyBase = (fogxyActive > 0.5 && fogxySkyFog > 0.5 ? fogxySkyColour : fogColor.rgb);\n"
                + "            vec3 fogxyTarget = fogxyFogTarget(fogxyBase, fogxyBackground);\n"
                + "            colour.rgb = mix(colour.rgb, fogxyTarget, clamp(fogLerp * fogIntensity, 0.0, 1.0));\n"
                + "        }" + edgeMark(8);
    }

    private static String modernHostMix(boolean alpha) {
        String base = alpha ? "fogColour.rgb" : "fogColour";
        String mix = alpha
                ? "colour.rgb = mix(colour.rgb, fogxyTarget, fogLerp * fogColour.a);"
                : "colour.rgb = mix(colour.rgb, fogxyTarget, fogLerp);";
        return "if (fogxyDebugGradient < 0.5) {\n"
                + "            vec3 fogxyBase = (fogxyActive > 0.5 && fogxySkyFog > 0.5 ? fogxySkyColour : " + base + ");\n"
                + "            float fogxyBg = fogxyActive > 0.5\n"
                + "                    ? smoothstep(0.9, 1.0, clamp(fogLerp, 0.0, 1.0)) : 0.0;\n"
                + "            vec3 fogxyTarget = fogxyFogTarget(fogxyBase, fogxyBg);\n"
                + "            " + mix + "\n"
                + "        }" + edgeMark(8);
    }

    private static String skyColour(String base, String dir, int indent) {
        String pad = " ".repeat(indent);
        return pad + "vec3 fogxySkyColour = " + base + ".rgb;\n"
                + pad + "if (fogxyActive > 0.5 && fogxySkyFog > 0.5) {\n"
                + pad + "    fogxySkyColour = mix(" + base + ".rgb, fogxySunTint.rgb,\n"
                + pad + "            max(0.0, dot(normalize(" + dir + "), fogxySunDir)) * fogxySunTint.a);\n"
                + pad + "}\n";
    }

    private static String edgeMark(int indent) {
        String pad = " ".repeat(indent);
        return "\n" + pad + "if (fogxyActive > 0.5 && fogxyDebugEdges > 0.5) {\n"
                + pad + "    vec3 fogxyWorld = fogxyCamPos + point;\n"
                + pad + "    vec2 fogxyHuv = (fogxyWorld.xz - fogxyHoleOrigin) / fogxyHoleSpan;\n"
                + pad + "    vec4 fogxyMark = fogxyDebugMark(fogxyHuv);\n"
                + pad + "    colour.rgb = mix(colour.rgb, fogxyMark.rgb, fogxyMark.a);\n"
                + pad + "}";
    }

    private static String modernStandaloneFog() {
        return skyColour("fogxyFogColor", "point.xyz", 4)
                + "    if (fogxyActive > 0.5) {\n"
                + "        vec4 fogxy = fogxyFog(point, length(point.xyz));\n"
                + "        if (fogxyDebugGradient > 0.5) {\n"
                + "            colour.rgb = vec3(fogxy.x / 2000.0, fogxy.y, fogxy.z / 2000.0);\n"
                + "            colour.a = 1.0;\n"
                + "        } else {\n"
                + "            vec3 fogxyBase = fogxySkyFog > 0.5 ? fogxySkyColour : fogxyFogColor.rgb;\n"
                + "            vec3 fogxyTarget = fogxyFogTarget(fogxyBase, fogxy.w);\n"
                + "            colour.rgb = mix(colour.rgb, fogxyTarget, clamp(fogxy.y * fogxyFogColor.a, 0.0, 1.0));\n"
                + "        }\n"
                + "    }\n";
    }

    private static String legacyFrontierBlock() {
        return "\n" + skyColour("fogColor", "point.xyz", 8)
                + "        float fogxyBackground = 0.0;\n"
                + "        if (fogxyActive > 0.5) {\n"
                + "            float fogxyU = atan(point.z, point.x) * 0.159154943;\n"
                + "            float fogxyLoop = max(32.0, texture(fogxyFrontier, vec2(fogxyU, 0.25)).r);\n"
                + "            float fogxyPatch = max(32.0, texture(fogxyFrontier, vec2(fogxyU, 0.75)).r);\n"
                + "            vec3 fogxyWorld = fogxyCamPos + point;\n"
                + "            vec2 fogxyMaskFog = fogxyHoleFog(fogxyWorld.xz, dist);\n"
                + "            float fogxyEdge = fogxyMaskFog.x;\n"
                + "            float fogxyCoverage = fogxyMaskFog.y;\n"
                + "            float fogxyLerp = max(fogxyEdge, fogxyCoverage);\n"
                + "            fogxyBackground = max(smoothstep(0.9, 1.0, fogxyEdge),\n"
                + "                    smoothstep(0.9, 1.0, clamp(fogLerp, 0.0, 1.0)));\n"
                + "            if (fogxyDebugGradient > 0.5) {\n"
                + "                colour.rgb = vec3(fogxyLoop / 2000.0, fogxyLerp, fogxyPatch / 2000.0);\n"
                + "                colour.a = 1.0;\n"
                + "            } else {\n"
                + "                fogLerp = max(fogLerp, fogxyLerp);\n"
                + "            }\n"
                + "        }\n";
    }

    // World-space raymarch below fillTop against the inner-hole mask on pixels where voxy drew nothing.
    private static String voidFill(boolean legacy, boolean hasDepthUtils) {
        String empty = hasDepthUtils ? "FAR" : "1.0f";
        String occluded = hasDepthUtils ? "NEAR" : "0.0f";
        String gate = legacy ? "fogxyActive > 0.5 && fogxyFill > 0.5 && fogIntensity > 0.0"
                : "fogxyActive > 0.5 && fogxyFill > 0.5";
        String fogColour = legacy ? "fogColor" : "fogxyFogColor";
        String fillColour = "                    vec4 fogxyFillColour = vec4(" + fogColour + ".rgb, 1.0);\n"
                + "                    if (fogxySkyFog > 0.5) {\n"
                + "                        fogxyFillColour.rgb = mix(" + fogColour + ".rgb, fogxySunTint.rgb,\n"
                + "                                max(0.0, dot(fogxyRay, fogxySunDir)) * fogxySunTint.a);\n"
                + "                    }\n"
                + "                    colour = fogxyDebugEdges > 0.5 ? vec4(0.1, 0.9, 1.0, 1.0) : fogxyFillColour;\n";
        String clamp = !hasDepthUtils
                ? "                    fogxyFillDepth = min(1.0f-(2.0f/((1<<24)-1)), fogxyFillDepth);\n"
                    + "                    fogxyFillDepth = fogxyFillDepth * 0.5f + 0.5f;\n"
                : "                    fogxyFillDepth = REDUCTION2(FAR+CLOSER_SIGN*(2.0f/((1<<24)-1)), fogxyFillDepth);\n"
                    + "                    fogxyFillDepth = NDC2SCREEN_DEPTH(fogxyFillDepth);\n";
        return "if (depth == " + empty + ") {\n"
                + (legacy ? "#ifdef USE_ENV_FOG\n" : "")
                + "        if (" + gate + ") {\n"
                + "            vec3 fogxyRay = normalize(rev3d(vec3(UV.xy, 0.5)));\n"
                + "            float fogxyLo = 16.0;\n"
                + "            float fogxyHi = 1.0e9;\n"
                + "            if (fogxyRay.y > 1.0e-4) {\n"
                + "                fogxyHi = (fogxyFillTop - fogxyCamPos.y) / fogxyRay.y;\n"
                + "            } else if (fogxyRay.y < -1.0e-4) {\n"
                + "                fogxyLo = max(fogxyLo, (fogxyFillTop - fogxyCamPos.y) / fogxyRay.y);\n"
                + "            } else if (fogxyCamPos.y > fogxyFillTop) {\n"
                + "                fogxyHi = -1.0;\n"
                + "            }\n"
                + "            vec2 fogxyInv = 1.0 / fogxyRay.xz;\n"
                + "            vec2 fogxyExit = max((fogxyHoleOrigin - fogxyCamPos.xz) * fogxyInv,\n"
                + "                    (fogxyHoleOrigin + fogxyHoleSpan - fogxyCamPos.xz) * fogxyInv);\n"
                + "            fogxyHi = min(fogxyHi, min(fogxyExit.x, fogxyExit.y));\n"
                + "            vec2 fogxyDir = fogxyRay.xz;\n"
                + "            float fogxyGrid = float(textureSize(fogxyHoleMask, 0).x);\n"
                + "            float fogxyCell = fogxyHoleSpan / fogxyGrid;\n"
                + "            float fogxyT = fogxyLo;\n"
                + "            vec2 fogxyStart = fogxyCamPos.xz + fogxyDir * fogxyT;\n"
                + "            int fogxyCellX = int(floor((fogxyStart.x - fogxyHoleOrigin.x) / fogxyCell));\n"
                + "            int fogxyCellZ = int(floor((fogxyStart.y - fogxyHoleOrigin.y) / fogxyCell));\n"
                + "            int fogxyStepX = fogxyDir.x > 1.0e-5 ? 1 : (fogxyDir.x < -1.0e-5 ? -1 : 0);\n"
                + "            int fogxyStepZ = fogxyDir.y > 1.0e-5 ? 1 : (fogxyDir.y < -1.0e-5 ? -1 : 0);\n"
                + "            float fogxyDeltaX = fogxyStepX == 0 ? 1.0e9 : abs(fogxyCell / fogxyDir.x);\n"
                + "            float fogxyDeltaZ = fogxyStepZ == 0 ? 1.0e9 : abs(fogxyCell / fogxyDir.y);\n"
                + "            float fogxyMaxX = 1.0e9;\n"
                + "            float fogxyMaxZ = 1.0e9;\n"
                + "            if (fogxyStepX > 0) {\n"
                + "                fogxyMaxX = fogxyT + (fogxyHoleOrigin.x + float(fogxyCellX + 1) * fogxyCell - fogxyStart.x) / fogxyDir.x;\n"
                + "            } else if (fogxyStepX < 0) {\n"
                + "                fogxyMaxX = fogxyT + (fogxyHoleOrigin.x + float(fogxyCellX) * fogxyCell - fogxyStart.x) / fogxyDir.x;\n"
                + "            }\n"
                + "            if (fogxyStepZ > 0) {\n"
                + "                fogxyMaxZ = fogxyT + (fogxyHoleOrigin.y + float(fogxyCellZ + 1) * fogxyCell - fogxyStart.y) / fogxyDir.y;\n"
                + "            } else if (fogxyStepZ < 0) {\n"
                + "                fogxyMaxZ = fogxyT + (fogxyHoleOrigin.y + float(fogxyCellZ) * fogxyCell - fogxyStart.y) / fogxyDir.y;\n"
                + "            }\n"
                + "            for (int fogxyStep = 0; fogxyStep < 4096; fogxyStep++) {\n"
                + "                if (fogxyT > fogxyHi || float(fogxyCellX) < 0.0 || float(fogxyCellX) >= fogxyGrid\n"
                + "                        || float(fogxyCellZ) < 0.0 || float(fogxyCellZ) >= fogxyGrid) {\n"
                + "                    break;\n"
                + "                }\n"
                + "                vec2 fogxyCellPos = fogxyHoleOrigin + (vec2(float(fogxyCellX), float(fogxyCellZ)) + 0.5) * fogxyCell;\n"
                + "                if (fogxyFillAlpha(fogxyCellPos) > 0.5) {\n"
                + "                    vec3 fogxyPos = fogxyRay * fogxyT;\n"
                + "                    float fogxyFillDepth = projDepth(fogxyPos);\n"
                + clamp
                + "                    gl_FragDepth = gl_DepthRange.diff * fogxyFillDepth + gl_DepthRange.near;\n"
                + fillColour
                + "                    return;\n"
                + "                }\n"
                + "                if (min(fogxyMaxX, fogxyMaxZ) > fogxyHi) {\n"
                + "                    break;\n"
                + "                }\n"
                + "                if (fogxyMaxX < fogxyMaxZ) {\n"
                + "                    fogxyT = fogxyMaxX;\n"
                + "                    fogxyMaxX += fogxyDeltaX;\n"
                + "                    fogxyCellX += fogxyStepX;\n"
                + "                } else {\n"
                + "                    fogxyT = fogxyMaxZ;\n"
                + "                    fogxyMaxZ += fogxyDeltaZ;\n"
                + "                    fogxyCellZ += fogxyStepZ;\n"
                + "                }\n"
                + "            }\n"
                + "        }\n"
                + (legacy ? "#endif\n" : "")
                + "        discard;\n"
                + "    }\n"
                + "    if (depth == " + occluded + ") {";
    }
}
