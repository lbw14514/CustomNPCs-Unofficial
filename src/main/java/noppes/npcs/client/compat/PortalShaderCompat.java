package noppes.npcs.client.compat;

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
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class PortalShaderCompat {

    private static final String COLOR_MARKER = "// cnpcs-portal-colors:";
    private static final Pattern OLD_COLOR = Pattern.compile(
            "vec3\\(\\s*([-+0-9.eE]+)\\s*,\\s*([-+0-9.eE]+)\\s*,\\s*([-+0-9.eE]+)\\s*\\)");
    private static final Map<String, RenderPipeline> PIPELINES = new LinkedHashMap<>();
    // 旧着色器 json 写的是 srcalpha/1-srcalpha 颜色与透明度都用同一组因子
    private static final BlendFunction PORTAL_BLEND = new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);

    // 旧着色器生成失败时的颜色取原版末地传送门同款表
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

    private static final String VERTEX_SHADER = """
            #version 330

            #moj_import <minecraft:dynamictransforms.glsl>
            #moj_import <minecraft:projection.glsl>

            in vec3 Position;
            in vec4 Color;

            out vec4 texProj0;
            out vec4 vertexColor;

            void main() {
                gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
                texProj0 = projection_from_position(gl_Position);
                vertexColor = Color;
            }
            """;

    // 26.1 只从配置资源包读 330 着色器 旧版 150 着色器里烘焙的 16 层颜色在这里继续沿用
    private static final String FRAGMENT_SHADER = """
            #version 330
            __MARKER__
            #moj_import <minecraft:globals.glsl>
            #moj_import <minecraft:matrix.glsl>

            uniform sampler2D Sampler0;
            uniform sampler2D Sampler1;

            in vec4 texProj0;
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

            mat4 portal_layer(float layer) {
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
                for (int i = 0; i < 15; i++) {
                    color += textureProj(Sampler1, texProj0 * portal_layer(float(i + 1))).rgb * COLORS[i];
                }
                fragColor = vec4(color, vertexColor.a);
            }
            """;

    private PortalShaderCompat() {}

    public static RenderPipeline pipelineFor(String name) { return PIPELINES.get(name); }

    // 管线必须在首次资源重载前登记好 ShaderManager 会预编译全部已登记管线
    @SubscribeEvent
    public static void onRegisterRenderPipelines(RegisterRenderPipelinesEvent event) {
        for (ICustomElement element : CustomBlocks.customblocks.keySet()) {
            if (!(element instanceof CustomBlockPortal portal)) { continue; }
            String name = portal.getCustomName();
            // 名字来自配置文件名 带路径分隔符或上级目录时放弃自定义着色器走原版回退
            if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains("..")) { continue; }
            Identifier shaderId = Identifier.tryParse(CustomNpcs.MODID + ":core/cnpcs/" + name);
            Identifier location = Identifier.tryParse(CustomNpcs.MODID + ":portal/" + name);
            if (shaderId == null || location == null) { continue; }
            try {
                File shaderDir = new File(CustomNpcs.Dir, "assets/" + CustomNpcs.MODID + "/shaders/core");
                File outputDir = new File(shaderDir, "cnpcs");
                Path vertexFile = outputDir.toPath().resolve(name + ".vsh");
                Path fragmentFile = outputDir.toPath().resolve(name + ".fsh");
                float[][] colors = readPreviousColors(new File(shaderDir, name + ".fsh"), fragmentFile);
                writeIfChanged(vertexFile, VERTEX_SHADER);
                writeIfChanged(fragmentFile, createFragmentShader(colors));
                RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
                        .withLocation(location)
                        .withVertexShader(shaderId)
                        .withFragmentShader(shaderId)
                        .withSampler("Sampler0")
                        .withSampler("Sampler1")
                        .withColorTargetState(new ColorTargetState(PORTAL_BLEND))
                        .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
                        .withDepthStencilState(DepthStencilState.DEFAULT)
                        // 旧自定义渲染类型不剔除背面 传送门内外两面都要看得见
                        .withCull(false)
                        .build();
                event.registerPipeline(pipeline);
                PIPELINES.put(name, pipeline);
            } catch (Exception e) {
                // 单个传送门着色器失败只退回原版管线 不能让整套渲染管线预编译跟着崩
                LogWriter.error("Error load portal shader \"" + name + "\"", e);
            }
        }
    }

    private static float[][] readPreviousColors(File legacyFsh, Path generatedFsh) {
        // 老版本生成的 150 着色器保存了同一次纹理生成时算出的色表 优先沿用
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
        if (!legacyFsh.isFile()) { return null; }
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
            return count == colors.length ? colors : null;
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
            return colors;
        }
        return null;
    }

    private static String createFragmentShader(float[][] colors) {
        StringBuilder entries = new StringBuilder();
        StringBuilder marker = new StringBuilder(COLOR_MARKER);
        for (int i = 0; i < colors.length; i++) {
            float r = colors[i][0];
            float g = colors[i][1];
            float b = colors[i][2];
            // GLSL 和标记都写定点小数 避免浮点 toString 的指数形式
            String entry = String.format(Locale.ROOT, "%.6f, %.6f, %.6f", r, g, b);
            entries.append(i == 0 ? "    " : ",\n    ").append("vec3(").append(entry).append(')');
            if (i > 0) { marker.append(';'); }
            marker.append(String.format(Locale.ROOT, "%.6f,%.6f,%.6f", r, g, b));
        }
        return FRAGMENT_SHADER.replace("__MARKER__", marker).replace("__COLORS__", entries);
    }

    private static void writeIfChanged(Path file, String content) throws IOException {
        if (Files.isRegularFile(file) && content.equals(Files.readString(file, StandardCharsets.UTF_8))) { return; }
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }
}
