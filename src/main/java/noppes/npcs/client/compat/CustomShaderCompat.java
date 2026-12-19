package noppes.npcs.client.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.blocks.custom.CustomBlockPortal;
import noppes.npcs.shared.common.util.LogWriter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@OnlyIn(Dist.CLIENT)
public final class CustomShaderCompat {

    private static final String COLOR_MARKER = "// cnpcs-portal-colors:";
    private static final Pattern OLD_COLOR = Pattern.compile(
            "vec3\\(\\s*([-+0-9.eE]+)\\s*,\\s*([-+0-9.eE]+)\\s*,\\s*([-+0-9.eE]+)\\s*\\)");
    private static final Pattern COLOR_PLACEHOLDER = Pattern.compile("\\bcolor_\\d+_\\d+\\b");
    private static final Pattern VERSION_LINE = Pattern.compile("(?m)^[\\t ]*#version\\b[^\\r\\n]*");
    private static final Pattern IMPORT_WITHOUT_NAMESPACE = Pattern.compile("#moj_import\\s*<([^:>\\r\\n]+)>");
    private static final Pattern SIMPLE_UNIFORM = Pattern.compile(
            "(?m)^[\\t ]*uniform[\\t ]+([A-Za-z_][A-Za-z0-9_]*)[\\t ]+([A-Za-z_][A-Za-z0-9_]*)[\\t ]*(\\[[^\\]\\r\\n]*\\])?[\\t ]*;");
    private static final Pattern UNHANDLED_UNIFORM = Pattern.compile("(?m)^[\\t ]*uniform[\\t ]+(?!sampler)[A-Za-z_]");

    // 旧 Forge ShaderInstance 单独上传的变量 在 26.1 由这些 UBO 统一提供
    private static final Set<String> DYNAMIC_UNIFORMS = Set.of(
            "ModelViewMat", "ColorModulator", "ModelOffset", "TextureMat", "ProjMat",
            "CameraBlockPos", "CameraOffset", "ScreenSize", "GlintAlpha", "GameTime", "MenuBlurRadius", "UseRgss",
            "FogColor", "FogEnvironmentalStart", "FogEnvironmentalEnd", "FogRenderDistanceStart",
            "FogRenderDistanceEnd", "FogSkyEnd", "FogCloudsEnd", "FogStart", "FogEnd", "FogShape",
            "Light0_Direction", "Light1_Direction");

    private static final Map<String, RenderPipeline> LEGACY_PIPELINES = new LinkedHashMap<>();
    private static final Map<String, RenderPipeline> PORTAL_PIPELINES = new HashMap<>();
    private static final BlendFunction PORTAL_BLEND = new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
    private static boolean prepared;

    // 旧 150 着色器的 FogStart/FogEnd/FogShape 和旧 fog 函数改成 26.1 UBO 字段与兼容重载
    private static final String PREAMBLE = """
            #moj_import <minecraft:dynamictransforms.glsl>
            #moj_import <minecraft:projection.glsl>
            #moj_import <minecraft:globals.glsl>
            #moj_import <minecraft:light.glsl>
            #moj_import <minecraft:fog.glsl>
            #moj_import <minecraft:matrix.glsl>
            #define FogStart FogEnvironmentalStart
            #define FogEnd FogEnvironmentalEnd
            #define FogShape 0
            float fog_distance(mat4 modelViewMat, vec3 pos, int shape) {
                return shape == 0 ? fog_spherical_distance(pos) : fog_cylindrical_distance(pos);
            }
            vec4 apply_fog(vec4 color, float vertexDistance, float fogStart, float fogEnd, vec4 fogColor) {
                float fogValue = linear_fog_value(vertexDistance, fogStart, fogEnd);
                return vec4(mix(color.rgb, fogColor.rgb, fogValue * fogColor.a), color.a);
            }
            """;

    // 与 26.1 原版 rendertype_end_portal.vsh 相同的 UBO、投影和雾距离 只多带旧模板使用的顶点颜色
    private static final String PORTAL_VERTEX_SHADER = """
            #version 330

            #moj_import <minecraft:fog.glsl>
            #moj_import <minecraft:projection.glsl>
            #moj_import <minecraft:dynamictransforms.glsl>
            #moj_import <minecraft:projection.glsl>

            in vec3 Position;
            in vec4 Color;

            out vec4 texProj0;
            out float sphericalVertexDistance;
            out float cylindricalVertexDistance;
            out vec4 vertexColor;

            void main() {
                gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

                texProj0 = projection_from_position(gl_Position);
                sphericalVertexDistance = fog_spherical_distance(Position);
                cylindricalVertexDistance = fog_cylindrical_distance(Position);
                vertexColor = Color;
            }
            """;

    // 结构照搬 26.1 原版 end_portal 着色器 色表和 PortalLayers 循环保持旧模板语义
    private static final String PORTAL_FRAGMENT_SHADER = """
            #version 330
            __MARKER__
            #moj_import <minecraft:fog.glsl>
            #moj_import <minecraft:matrix.glsl>
            #moj_import <minecraft:globals.glsl>

            uniform sampler2D Sampler0;
            uniform sampler2D Sampler1;

            in vec4 texProj0;
            in float sphericalVertexDistance;
            in float cylindricalVertexDistance;
            in vec4 vertexColor;

            const vec3[] COLORS = vec3[](
            __COLORS__
            );

            const mat4 SCALE_TRANSLATE = mat4(
                0.5, 0.0, 0.0, 0.25,
                0.0, 0.5, 0.0, 0.25,
                0.0, 0.0, 1.0, 0.0,
                0.0, 0.0, 0.0, 1.0
            );

            mat4 end_portal_layer(float layer) {
                mat4 translate = mat4(
                    1.0, 0.0, 0.0, 17.0 / layer,
                    0.0, 1.0, 0.0, (2.0 + layer / 1.5) * (GameTime * 1.5),
                    0.0, 0.0, 1.0, 0.0,
                    0.0, 0.0, 0.0, 1.0
                );
                mat2 rotate = mat2_rotate_z(radians((layer * layer * 4321.0 + layer * 9.0) * 2.0));
                mat2 scale = mat2((4.5 - layer / 4.0) * 2.0);
                return mat4(scale * rotate) * translate * SCALE_TRANSLATE;
            }

            out vec4 fragColor;

            void main() {
                vec3 color = textureProj(Sampler0, texProj0).rgb * COLORS[0];
                for (int i = 0; i < PORTAL_LAYERS; i++) {
                    color += textureProj(Sampler1, texProj0 * end_portal_layer(float(i + 1))).rgb * COLORS[i];
                }
                fragColor = apply_fog(vec4(color, vertexColor.a), sphericalVertexDistance,
                        cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd,
                        FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
            }
            """;

    // 旧生成器失败时退回原版末地传送门同款色表
    private static final float[][] DEFAULT_COLORS = {
            {0.022087f, 0.098399f, 0.110818f},
            {0.011892f, 0.095924f, 0.089485f},
            {0.027636f, 0.101689f, 0.100326f},
            {0.046564f, 0.109883f, 0.114838f},
            {0.064901f, 0.117696f, 0.097189f},
            {0.063761f, 0.086895f, 0.123646f},
            {0.084817f, 0.111994f, 0.166380f},
            {0.097489f, 0.154120f, 0.091064f},
            {0.106152f, 0.131144f, 0.195191f},
            {0.097721f, 0.110188f, 0.187229f},
            {0.133516f, 0.138278f, 0.148582f},
            {0.070006f, 0.243332f, 0.235792f},
            {0.196766f, 0.142899f, 0.214696f},
            {0.047281f, 0.315338f, 0.321970f},
            {0.204675f, 0.390010f, 0.302066f},
            {0.080955f, 0.314821f, 0.661491f}
    };

    private CustomShaderCompat() {}

    public static RenderPipeline portalPipelineFor(String name) {
        return PORTAL_PIPELINES.get(name);
    }

    public static RenderPipeline pipelineFor(Identifier id) {
        if (id == null || !CustomNpcs.MODID.equals(id.getNamespace())) { return null; }
        return LEGACY_PIPELINES.get(id.getPath());
    }

    // RegisterRenderPipelinesEvent 在首次资源加载前触发 此时生成 330 源才能被 ShaderManager 读到
    public static void prepare() {
        if (prepared) { return; }
        prepared = true;
        Path packRoot = CustomNpcs.Dir.toPath();
        Path coreDir = packRoot.resolve("assets").resolve(CustomNpcs.MODID).resolve("shaders").resolve("core");
        Path outputDir = coreDir.resolve("cnpcs");

        Map<String, String> portalKeys = new LinkedHashMap<>();
        for (ICustomElement element : CustomBlocks.customblocks.keySet()) {
            if (!(element instanceof CustomBlockPortal portal)) { continue; }
            String name = portal.getCustomName();
            if (!validPortalName(name)) { continue; }
            portalKeys.putIfAbsent(legacyId(name), name);
        }

        Map<String, Descriptor> descriptors = readDescriptors(packRoot, coreDir);
        Set<String> resolvedPortals = new LinkedHashSet<>();
        for (Map.Entry<String, Descriptor> entry : descriptors.entrySet()) {
            String id = entry.getKey();
            String portalName = portalKeys.get(id);
            // 旧框架只按文件名注册 配置目录以外的命名空间资源无法在这里还原
            try {
                Generated generated = translate(entry.getValue());
                Identifier shaderId = Identifier.tryParse(CustomNpcs.MODID + ":core/cnpcs/" + id);
                if (shaderId == null) { throw new IllegalArgumentException("无效着色器标识 " + id); }
                Identifier location = Identifier.tryParse(CustomNpcs.MODID + ":"
                        + (portalName != null ? "portal/" : "shader/") + id);
                if (location == null) { throw new IllegalArgumentException("无效管线标识 " + id); }
                writeGenerated(outputDir, id, generated);
                RenderPipeline pipeline = buildLegacyPipeline(entry.getValue(), shaderId, location);
                LEGACY_PIPELINES.put(id, pipeline);
                if (portalName != null) {
                    PORTAL_PIPELINES.put(portalName, pipeline);
                    resolvedPortals.add(portalName);
                }
            } catch (Exception e) {
                // 用户手写 GLSL 出错只能跳过该份 不能连累其它着色器和资源重载
                LogWriter.error("Skipping legacy custom shader \"" + id + "\"", e);
            }
        }

        for (String name : portalKeys.values()) {
            if (resolvedPortals.contains(name)) { continue; }
            try {
                String id = legacyId(name);
                File legacyFsh = new File(coreDir.toFile(), name + ".fsh");
                Path generatedFsh = outputDir.resolve(id + ".fsh");
                float[][] colors = readPreviousColors(legacyFsh, generatedFsh);
                String vertex = PORTAL_VERTEX_SHADER;
                String fragment = createPortalFragmentShader(colors);
                Identifier shaderId = Identifier.tryParse(CustomNpcs.MODID + ":core/cnpcs/" + id);
                Identifier location = Identifier.tryParse(CustomNpcs.MODID + ":portal/" + id);
                if (shaderId == null || location == null) { throw new IllegalArgumentException("无效传送门标识 " + name); }
                writeGenerated(outputDir, id, new Generated(vertex, fragment));
                RenderPipeline pipeline = buildPortalPipeline(shaderId, location);
                PORTAL_PIPELINES.put(name, pipeline);
            } catch (Exception e) {
                LogWriter.error("Error building fallback portal shader \"" + name + "\"", e);
            }
        }
    }

    private static RenderPipeline buildPortalPipeline(Identifier shaderId, Identifier location) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET,
                        RenderPipelines.FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(location)
                .withVertexShader(shaderId)
                .withFragmentShader(shaderId)
                .withShaderDefine("PORTAL_LAYERS", 15)
                .withSampler("Sampler0")
                .withSampler("Sampler1")
                .withColorTargetState(new ColorTargetState(PORTAL_BLEND))
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .build();
    }

    private static RenderPipeline buildLegacyPipeline(Descriptor descriptor,
                                                       Identifier shaderId, Identifier location) {
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET,
                        RenderPipelines.GLOBALS_SNIPPET)
                .withLocation(location)
                .withVertexShader(shaderId)
                .withFragmentShader(shaderId);
        for (String sampler : descriptor.samplers) {
            builder.withSampler(sampler);
        }
        if (descriptor.blend != null) {
            builder.withColorTargetState(new ColorTargetState(descriptor.blend));
        }
        return builder.withVertexFormat(descriptor.format, VertexFormat.Mode.QUADS)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withCull(false)
                .build();
    }

    private static Map<String, Descriptor> readDescriptors(Path packRoot, Path coreDir) {
        Map<String, Descriptor> result = new LinkedHashMap<>();
        if (!Files.isDirectory(coreDir)) { return result; }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(coreDir)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .filter(path -> {
                        Path relative = coreDir.relativize(path);
                        return relative.getNameCount() == 0 || !"cnpcs".equals(relative.getName(0).toString());
                    })
                    .sorted()
                    .toList();
        } catch (IOException e) {
            LogWriter.error("Failed to scan custom shader directory " + coreDir, e);
            return result;
        }
        for (Path file : files) {
            try {
                String fileName = file.getFileName().toString().toLowerCase(Locale.ROOT).replace(".json", "");
                String id = legacyId(fileName);
                if (!safeIdentifier(id)) { throw new IOException("着色器文件名无法生成标识: " + file); }
                if (result.containsKey(id)) { throw new IOException("着色器标识重复: " + id); }
                result.put(id, readDescriptor(packRoot, coreDir, file, id));
            } catch (Exception e) {
                LogWriter.error("Skipping invalid legacy shader config " + file, e);
            }
        }
        return result;
    }

    private static Descriptor readDescriptor(Path packRoot, Path coreDir, Path jsonFile, String id) throws IOException {
        JsonObject json;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(jsonFile, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) { throw new IOException("着色器配置不是 JSON 对象"); }
            json = parsed.getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("着色器配置 JSON 无法解析", e);
        }
        String vertexId = stringOr(json, "vertex", CustomNpcs.MODID + ":" + id);
        String fragmentId = stringOr(json, "fragment", vertexId);
        String vertexSource = readStage(packRoot, coreDir, vertexId, ".vsh", jsonFile.getParent().resolve(id + ".vsh"));
        String fragmentSource = readStage(packRoot, coreDir, fragmentId, ".fsh", jsonFile.getParent().resolve(id + ".fsh"));
        VertexFormat format = vertexFormat(stringOr(json, "vertexFormat", ""));
        BlendFunction blend = parseBlend(json.get("blend"));
        List<String> samplers = parseSamplers(json.get("samplers"));
        Map<String, String> constants = parseUniformDefaults(json.get("uniforms"));
        return new Descriptor(id, vertexSource, fragmentSource, format, blend, samplers, constants);
    }

    private static String readStage(Path packRoot, Path coreDir, String resourceId, String extension, Path fallback) throws IOException {
        String[] parts = resourceId.split(":", 2);
        String namespace = parts.length == 2 ? parts[0] : CustomNpcs.MODID;
        String path = parts.length == 2 ? parts[1] : parts[0];
        if (namespace.matches("[a-z0-9_.-]+") && path.matches("[a-z0-9_./-]+")) {
            Path assetsRoot = packRoot.resolve("assets").normalize();
            Path candidate = assetsRoot.resolve(namespace).resolve("shaders").resolve("core")
                    .resolve(path + extension).normalize();
            if (candidate.startsWith(assetsRoot) && Files.isRegularFile(candidate)) {
                return Files.readString(candidate, StandardCharsets.UTF_8);
            }
        }
        if (Files.isRegularFile(fallback)) { return Files.readString(fallback, StandardCharsets.UTF_8); }
        throw new IOException("找不到旧着色器源码 " + resourceId + extension + " (" + coreDir + ")");
    }

    private static String stringOr(JsonObject json, String key, String fallback) {
        JsonElement value = json.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) { return fallback; }
        String text = value.getAsString().trim();
        return text.isEmpty() ? fallback : text;
    }

    private static List<String> parseSamplers(JsonElement element) {
        Set<String> names = new LinkedHashSet<>();
        if (element == null || element.isJsonNull()) { return List.of(); }
        if (!element.isJsonArray()) { throw new IllegalArgumentException("samplers 必须是数组"); }
        for (JsonElement item : element.getAsJsonArray()) {
            String name;
            if (item.isJsonObject()) {
                JsonElement value = item.getAsJsonObject().get("name");
                if (value == null || !value.isJsonPrimitive()) { throw new IllegalArgumentException("sampler 缺少 name"); }
                name = value.getAsString();
            } else {
                name = item.getAsString();
            }
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) { throw new IllegalArgumentException("无效 sampler 名 " + name); }
            names.add(name);
        }
        return List.copyOf(names);
    }

    private static BlendFunction parseBlend(JsonElement element) {
        if (element == null || element.isJsonNull()) { return null; }
        if (!element.isJsonObject()) { throw new IllegalArgumentException("blend 必须是对象"); }
        JsonObject blend = element.getAsJsonObject();
        String function = stringOr(blend, "func", "add").toLowerCase(Locale.ROOT);
        if (!"add".equals(function)) { throw new IllegalArgumentException("26.1 管线不支持旧混合方程 " + function); }
        SourceFactor sourceColor = sourceFactor(stringOr(blend, "srcrgb", "one"));
        DestFactor destColor = destFactor(stringOr(blend, "dstrgb", "zero"));
        boolean separate = blend.has("srcalpha") || blend.has("dstalpha");
        SourceFactor sourceAlpha = separate ? sourceFactor(stringOr(blend, "srcalpha", "one")) : sourceColor;
        DestFactor destAlpha = separate ? destFactor(stringOr(blend, "dstalpha", "zero")) : destColor;
        boolean opaque = sourceColor == SourceFactor.ONE && destColor == DestFactor.ZERO
                && sourceAlpha == SourceFactor.ONE && destAlpha == DestFactor.ZERO;
        if (opaque) { return null; }
        return new BlendFunction(sourceColor, destColor, sourceAlpha, destAlpha);
    }

    private static String blendKey(String value) {
        return value.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }

    private static SourceFactor sourceFactor(String value) {
        String key = blendKey(value);
        return switch (key) {
            case "zero" -> SourceFactor.ZERO;
            case "one" -> SourceFactor.ONE;
            case "srccolor" -> SourceFactor.SRC_COLOR;
            case "1srccolor", "onesrccolor" -> SourceFactor.ONE_MINUS_SRC_COLOR;
            case "dstcolor" -> SourceFactor.DST_COLOR;
            case "1dstcolor", "onedstcolor" -> SourceFactor.ONE_MINUS_DST_COLOR;
            case "srcalpha" -> SourceFactor.SRC_ALPHA;
            case "1srcalpha", "onesrcalpha" -> SourceFactor.ONE_MINUS_SRC_ALPHA;
            case "dstalpha" -> SourceFactor.DST_ALPHA;
            case "1dstalpha", "onedstalpha" -> SourceFactor.ONE_MINUS_DST_ALPHA;
            case "constantcolor" -> SourceFactor.CONSTANT_COLOR;
            case "1constantcolor", "oneconstantcolor" -> SourceFactor.ONE_MINUS_CONSTANT_COLOR;
            case "constantalpha" -> SourceFactor.CONSTANT_ALPHA;
            case "1constantalpha", "oneconstantalpha" -> SourceFactor.ONE_MINUS_CONSTANT_ALPHA;
            case "srcalphasaturate" -> SourceFactor.SRC_ALPHA_SATURATE;
            default -> throw new IllegalArgumentException("未知源混合因子 " + value);
        };
    }

    private static DestFactor destFactor(String value) {
        String key = blendKey(value);
        return switch (key) {
            case "zero" -> DestFactor.ZERO;
            case "one" -> DestFactor.ONE;
            case "srccolor" -> DestFactor.SRC_COLOR;
            case "1srccolor", "onesrccolor" -> DestFactor.ONE_MINUS_SRC_COLOR;
            case "dstcolor" -> DestFactor.DST_COLOR;
            case "1dstcolor", "onedstcolor" -> DestFactor.ONE_MINUS_DST_COLOR;
            case "srcalpha" -> DestFactor.SRC_ALPHA;
            case "1srcalpha", "onesrcalpha" -> DestFactor.ONE_MINUS_SRC_ALPHA;
            case "dstalpha" -> DestFactor.DST_ALPHA;
            case "1dstalpha", "onedstalpha" -> DestFactor.ONE_MINUS_DST_ALPHA;
            case "constantcolor" -> DestFactor.CONSTANT_COLOR;
            case "1constantcolor", "oneconstantcolor" -> DestFactor.ONE_MINUS_CONSTANT_COLOR;
            case "constantalpha" -> DestFactor.CONSTANT_ALPHA;
            case "1constantalpha", "oneconstantalpha" -> DestFactor.ONE_MINUS_CONSTANT_ALPHA;
            default -> throw new IllegalArgumentException("未知目标混合因子 " + value);
        };
    }

    private static VertexFormat vertexFormat(String name) {
        return switch (name) {
            case "POSITION_COLOR" -> DefaultVertexFormat.POSITION_COLOR;
            case "POSITION_COLOR_LIGHTMAP" -> DefaultVertexFormat.POSITION_COLOR_LIGHTMAP;
            case "POSITION_COLOR_NORMAL" -> DefaultVertexFormat.POSITION_COLOR_NORMAL;
            case "POSITION_COLOR_TEX", "POSITION_COLOR_TEX_LIGHTMAP" -> DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
            case "POSITION_TEX" -> DefaultVertexFormat.POSITION_TEX;
            case "POSITION_TEX_COLOR" -> DefaultVertexFormat.POSITION_TEX_COLOR;
            case "POSITION_TEX_COLOR_NORMAL" -> DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL;
            case "POSITION_TEX_LIGHTMAP_COLOR" -> DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR;
            case "BLOCK" -> DefaultVertexFormat.BLOCK;
            case "NEW_ENTITY" -> DefaultVertexFormat.ENTITY;
            case "PARTICLE" -> DefaultVertexFormat.PARTICLE;
            case "BLIT_SCREEN" -> DefaultVertexFormat.POSITION_TEX;
            default -> DefaultVertexFormat.POSITION;
        };
    }

    private static Map<String, String> parseUniformDefaults(JsonElement element) {
        Map<String, String> constants = new HashMap<>();
        if (element == null || element.isJsonNull()) { return constants; }
        if (!element.isJsonArray()) { throw new IllegalArgumentException("uniforms 必须是数组"); }
        for (JsonElement item : element.getAsJsonArray()) {
            if (!item.isJsonObject()) { throw new IllegalArgumentException("uniform 项必须是对象"); }
            JsonObject uniform = item.getAsJsonObject();
            if (!uniform.has("name") || !uniform.has("type")) { throw new IllegalArgumentException("uniform 缺少 name 或 type"); }
            String name = uniform.get("name").getAsString();
            String type = uniform.get("type").getAsString().toLowerCase(Locale.ROOT);
            if (DYNAMIC_UNIFORMS.contains(name) || type.contains("sampler")) { continue; }
            if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) { throw new IllegalArgumentException("无效 uniform 名 " + name); }
            JsonElement values = uniform.get("values");
            constants.put(name, formatConstant(type, values != null && values.isJsonArray() ? values.getAsJsonArray() : null));
        }
        return constants;
    }

    private static String formatConstant(String type, JsonArray values) {
        String glslType;
        int arity;
        boolean integer = false;
        boolean bool = false;
        switch (type) {
            case "float" -> { glslType = "float"; arity = 1; }
            case "int" -> { glslType = "int"; arity = 1; integer = true; }
            case "bool", "boolean" -> { glslType = "bool"; arity = 1; bool = true; }
            case "vec2" -> { glslType = "vec2"; arity = 2; }
            case "vec3" -> { glslType = "vec3"; arity = 3; }
            case "vec4" -> { glslType = "vec4"; arity = 4; }
            case "ivec2" -> { glslType = "ivec2"; arity = 2; integer = true; }
            case "ivec3" -> { glslType = "ivec3"; arity = 3; integer = true; }
            case "ivec4" -> { glslType = "ivec4"; arity = 4; integer = true; }
            case "matrix2x2", "mat2" -> { glslType = "mat2"; arity = 4; }
            case "matrix3x3", "mat3" -> { glslType = "mat3"; arity = 9; }
            case "matrix4x4", "mat4" -> { glslType = "mat4"; arity = 16; }
            default -> throw new IllegalArgumentException("旧配置 uniform 类型无法转成常量 " + type);
        }
        if (values != null && values.size() != 0 && values.size() != arity) {
            throw new IllegalArgumentException("uniform 默认值数量 " + values.size() + " 与类型 " + type + " 不符");
        }
        List<String> literals = new ArrayList<>(arity);
        for (int i = 0; i < arity; i++) {
            JsonElement value = values != null && values.size() != 0 ? values.get(i) : null;
            literals.add(literal(value, integer, bool));
        }
        return glslType + "(" + String.join(", ", literals) + ")";
    }

    private static String literal(JsonElement value, boolean integer, boolean bool) {
        if (bool) {
            if (value == null) { return "false"; }
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) { return Boolean.toString(value.getAsBoolean()); }
            double number = finite(value.getAsDouble());
            return number != 0.0 ? "true" : "false";
        }
        if (value == null) { return integer ? "0" : "0.0"; }
        double number = finite(value.getAsDouble());
        if (integer) { return Long.toString(Math.round(number)); }
        return Double.toString(number).replace('E', 'e');
    }

    private static double finite(double value) {
        if (!Double.isFinite(value)) { throw new IllegalArgumentException("uniform 默认值不是有限数"); }
        return value;
    }

    private static String rewriteStage(String source, boolean fragment, Map<String, String> jsonConstants) {
        if (source == null) { throw new IllegalArgumentException("着色器源码为空"); }
        if (source.startsWith("\uFEFF")) { source = source.substring(1); }
        if (source.indexOf('\0') >= 0) { throw new IllegalArgumentException("着色器源码含 NUL"); }
        Matcher version = VERSION_LINE.matcher(source);
        if (version.find()) {
            source = version.replaceFirst("#version 330");
        } else {
            source = "#version 330\n" + source;
        }
        source = IMPORT_WITHOUT_NAMESPACE.matcher(source).replaceAll("#moj_import <minecraft:$1>");
        if (source.contains("gl_FragColor") || source.matches("(?s).*\\battribute\\s+.*") || source.matches("(?s).*\\bvarying\\s+.*")) {
            throw new IllegalArgumentException("仅支持声明 in/out 与 fragColor 的旧 150 着色器");
        }
        source = source.replaceAll("\\btexture2D\\s*\\(", "texture(")
                .replaceAll("\\btextureCube\\s*\\(", "texture(");

        Map<String, String> declared = new HashMap<>();
        Matcher uniform = SIMPLE_UNIFORM.matcher(source);
        StringBuffer rewritten = new StringBuffer();
        while (uniform.find()) {
            String type = uniform.group(1);
            String name = uniform.group(2);
            if (type.contains("sampler")) {
                uniform.appendReplacement(rewritten, Matcher.quoteReplacement(uniform.group()));
                continue;
            }
            if (uniform.group(3) != null && !uniform.group(3).isEmpty()) {
                throw new IllegalArgumentException("不支持旧 uniform 数组 " + name);
            }
            if (!DYNAMIC_UNIFORMS.contains(name)) {
                String value = jsonConstants.get(name);
                declared.put(name, value != null ? value : formatConstant(type, null));
            }
            uniform.appendReplacement(rewritten, "");
        }
        uniform.appendTail(rewritten);
        source = rewritten.toString();
        if (UNHANDLED_UNIFORM.matcher(source).find()) {
            throw new IllegalArgumentException("存在无法转换的旧 uniform 声明");
        }

        StringBuilder header = new StringBuilder(PREAMBLE);
        for (Map.Entry<String, String> constant : declared.entrySet()) {
            header.append("const ").append(constant.getValue(), 0, constant.getValue().indexOf('('))
                    .append(' ').append(constant.getKey()).append(" = ").append(constant.getValue()).append(";\n");
        }
        Matcher stamped = VERSION_LINE.matcher(source);
        int bodyStart = stamped.find() ? stamped.end() : 0;
        source = source.substring(0, bodyStart) + "\n" + header + source.substring(bodyStart);

        if (COLOR_PLACEHOLDER.matcher(source).find()) {
            throw new IllegalArgumentException("旧色表占位符未替换");
        }
        if (!balanced(source)) { throw new IllegalArgumentException("括号或花括号不配对"); }
        return source;
    }

    private static Generated translate(Descriptor descriptor) {
        String vertex = rewriteStage(descriptor.vertexSource, false, descriptor.constants);
        String fragment = rewriteStage(descriptor.fragmentSource, true, descriptor.constants);
        return new Generated(vertex, fragment);
    }

    private static boolean balanced(String source) {
        int brace = 0;
        int paren = 0;
        int bracket = 0;
        boolean lineComment = false;
        boolean blockComment = false;
        for (int i = 0; i < source.length(); i++) {
            char ch = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : '\0';
            if (lineComment) {
                if (ch == '\n' || ch == '\r') { lineComment = false; }
                continue;
            }
            if (blockComment) {
                if (ch == '*' && next == '/') { blockComment = false; i++; }
                continue;
            }
            if (ch == '/' && next == '/') { lineComment = true; i++; continue; }
            if (ch == '/' && next == '*') { blockComment = true; i++; continue; }
            if (ch == '"' || ch == '\'') {
                char quote = ch;
                while (++i < source.length()) {
                    ch = source.charAt(i);
                    if (ch == '\\') { i++; continue; }
                    if (ch == quote || ch == '\n') { break; }
                }
                continue;
            }
            switch (ch) {
                case '{' -> brace++;
                case '}' -> brace--;
                case '(' -> paren++;
                case ')' -> paren--;
                case '[' -> bracket++;
                case ']' -> bracket--;
                default -> { }
            }
            if (brace < 0 || paren < 0 || bracket < 0) { return false; }
        }
        return !blockComment && brace == 0 && paren == 0 && bracket == 0;
    }

    private static void writeGenerated(Path outputDir, String id, Generated generated) throws IOException {
        writeIfChanged(outputDir.resolve(id + ".vsh"), generated.vertex);
        writeIfChanged(outputDir.resolve(id + ".fsh"), generated.fragment);
    }

    private static float[][] readPreviousColors(File legacyFsh, Path generatedFsh) {
        float[][] colors = parseLegacyColors(legacyFsh);
        if (colors != null) { return colors; }
        if (Files.isRegularFile(generatedFsh)) {
            try {
                colors = parseMarkedColors(Files.readString(generatedFsh, StandardCharsets.UTF_8));
                if (colors != null) { return colors; }
            } catch (IOException ignored) { }
        }
        return DEFAULT_COLORS;
    }

    private static float[][] parseLegacyColors(File legacyFsh) {
        if (legacyFsh == null || !legacyFsh.isFile()) { return null; }
        try {
            Matcher matcher = OLD_COLOR.matcher(Files.readString(legacyFsh.toPath(), StandardCharsets.UTF_8));
            float[][] colors = new float[16][];
            int count = 0;
            while (matcher.find()) {
                if (count >= colors.length) { return null; }
                colors[count++] = new float[]{
                        Float.parseFloat(matcher.group(1)),
                        Float.parseFloat(matcher.group(2)),
                        Float.parseFloat(matcher.group(3))
                };
            }
            return validColors(colors, count) ? colors : null;
        } catch (IOException | NumberFormatException e) {
            return null;
        }
    }

    private static float[][] parseMarkedColors(String shader) {
        for (String line : shader.split("\\R")) {
            if (!line.startsWith(COLOR_MARKER)) { continue; }
            String[] entries = line.substring(COLOR_MARKER.length()).trim().split(";");
            if (entries.length != 16) { return null; }
            float[][] colors = new float[16][];
            try {
                for (int i = 0; i < entries.length; i++) {
                    String[] parts = entries[i].split(",");
                    if (parts.length != 3) { return null; }
                    colors[i] = new float[]{Float.parseFloat(parts[0]), Float.parseFloat(parts[1]), Float.parseFloat(parts[2])};
                }
            } catch (NumberFormatException e) {
                return null;
            }
            return validColors(colors, colors.length) ? colors : null;
        }
        return null;
    }

    private static boolean validColors(float[][] colors, int count) {
        if (count != 16 || colors.length != 16) { return false; }
        for (int i = 0; i < count; i++) {
            if (colors[i] == null || colors[i].length != 3) { return false; }
            for (float value : colors[i]) {
                if (!Float.isFinite(value)) { return false; }
            }
        }
        return true;
    }

    private static String createPortalFragmentShader(float[][] colors) {
        if (!validColors(colors, colors.length)) { throw new IllegalArgumentException("传送门色表必须含 16 个有限的三分量颜色"); }
        StringBuilder entries = new StringBuilder();
        StringBuilder marker = new StringBuilder(COLOR_MARKER);
        for (int i = 0; i < colors.length; i++) {
            // GLSL 和标记都写定点小数 避免指数形式和不可解析的无穷值
            String entry = String.format(Locale.ROOT, "%.6f, %.6f, %.6f", colors[i][0], colors[i][1], colors[i][2]);
            entries.append(i == 0 ? "    " : ",\n    ").append("vec3(").append(entry).append(')');
            if (i > 0) { marker.append(';'); }
            marker.append(String.format(Locale.ROOT, "%.6f,%.6f,%.6f", colors[i][0], colors[i][1], colors[i][2]));
        }
        return PORTAL_FRAGMENT_SHADER.replace("__MARKER__", marker).replace("__COLORS__", entries);
    }

    private static void writeIfChanged(Path file, String content) throws IOException {
        if (Files.isRegularFile(file) && content.equals(Files.readString(file, StandardCharsets.UTF_8))) { return; }
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static boolean validPortalName(String name) {
        if (!safeIdentifier(name) || name.contains("/") || name.contains("\\") || name.contains("..")) { return false; }
        return Identifier.tryParse(CustomNpcs.MODID + ":core/cnpcs/" + name) != null
                && Identifier.tryParse(CustomNpcs.MODID + ":portal/" + name) != null;
    }

    private static boolean safeIdentifier(String id) {
        return id != null && !id.isEmpty() && !".".equals(id) && !"..".equals(id)
                && id.matches("[a-z0-9_.-]+");
    }

    private static String legacyId(String name) {
        String path = name.toLowerCase(Locale.ROOT);
        StringBuilder valid = new StringBuilder(path.length());
        for (int i = 0; i < path.length(); i++) {
            char ch = path.charAt(i);
            valid.append(ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9' || "._-/".indexOf(ch) >= 0 ? ch : '_');
        }
        while (valid.length() < 2) { valid.append('_'); }
        return valid.toString();
    }

    private record Descriptor(String id, String vertexSource, String fragmentSource, VertexFormat format,
                              BlendFunction blend, List<String> samplers, Map<String, String> constants) {}

    private record Generated(String vertex, String fragment) {}
}
