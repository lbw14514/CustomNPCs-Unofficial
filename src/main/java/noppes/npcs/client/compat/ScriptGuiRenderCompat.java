package noppes.npcs.client.compat;

import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.client.renderer.obj.ParameterizedModel;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class ScriptGuiRenderCompat {

    // 26.1 的 GUI 管线在提交时就固定混合状态 关闭混合只能换成同着色器的无混合管线
    private static final RenderPipeline FILL_NO_BLEND = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "pipeline/script_gui_opaque"))
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();
    // 文字在 GuiRenderer.prepareText 里拆成 glyph 后才定管线 默认的 GUI_TEXT 带混合 脚本关闭混合时改用这两个
    private static final RenderPipeline TEXT_NO_BLEND = textNoBlend("pipeline/script_gui_text_opaque", "core/rendertype_text");
    private static final RenderPipeline TEXT_INTENSITY_NO_BLEND = textNoBlend("pipeline/script_gui_text_intensity_opaque", "core/rendertype_text_intensity");

    private static RenderPipeline textNoBlend(String path, String shader) {
        return RenderPipeline.builder(RenderPipelines.TEXT_SNIPPET, RenderPipelines.FOG_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, path))
                .withVertexShader(shader)
                .withFragmentShader(shader)
                .withSampler("Sampler0")
                .withSampler("Sampler2")
                .withColorTargetState(ColorTargetState.DEFAULT)
                // 原版 GUI_TEXT 没有深度状态 这里也要清掉 TEXT_SNIPPET 带的默认深度测试
                .withDepthStencilState(Optional.empty())
                .build();
    }

    // 自定义管线要登记进 ShaderManager 的预编译列表 否则首次绘制时没有已编译管线
    @SubscribeEvent
    public static void onRegisterRenderPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(FILL_NO_BLEND);
        event.registerPipeline(TEXT_NO_BLEND);
        event.registerPipeline(TEXT_INTENSITY_NO_BLEND);
    }

    public static RenderPipeline noBlendFill() { return FILL_NO_BLEND; }

    private final Minecraft minecraft;
    private ObjCapture captureGraphics;
    // 同一个 GuiGraphicsExtractor 就是一帧 收集期间用纹理管线分桶 每桶只留一个可追加的渲染状态
    private GuiGraphicsExtractor objFrame;
    private final Map<BucketKey, ObjBucketState> objBuckets = new LinkedHashMap<>();

    public ScriptGuiRenderCompat(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public void drawText(GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int color, boolean dropShadow) {
        if (text == null || text.isEmpty() || ARGB.alpha(color) == 0) { return; }
        ScreenRectangle scissor = graphics.peekScissorStack();
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        // 复用原版 GuiTextRenderState 的排版与阴影颜色计算 只把最终的 glyph 换到无混合管线提交
        GuiTextRenderState textState = new GuiTextRenderState(font, Language.getInstance().getVisualOrder(FormattedText.of(text)),
                new Matrix3x2f(pose), x, y, color, 0, dropShadow, false, scissor);
        Font.PreparedText prepared = textState.ensurePrepared();
        ScreenRectangle bounds = textState.bounds();
        if (bounds == null) { return; }
        Map<GlyphKey, List<TextRenderable>> groups = new LinkedHashMap<>();
        prepared.visit(new Font.GlyphVisitor() {
            @Override
            public void acceptGlyph(TextRenderable.Styled glyph) { add(glyph); }

            @Override
            public void acceptEffect(TextRenderable effect) { add(effect); }

            private void add(TextRenderable glyph) {
                RenderPipeline opaque = opaquePipelineFor(glyph.guiPipeline());
                groups.computeIfAbsent(new GlyphKey(opaque, glyph.textureView()), ignored -> new ArrayList<>()).add(glyph);
            }
        });
        for (Map.Entry<GlyphKey, List<TextRenderable>> entry : groups.entrySet()) {
            GlyphKey key = entry.getKey();
            TextureSetup textureSetup = TextureSetup.singleTextureWithLightmap(key.textureView(),
                    com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            graphics.submitGuiElementRenderState(new GlyphGroupRenderState(key.pipeline(), textureSetup, pose, entry.getValue(), scissor, bounds));
        }
    }

    // 脚本在两次 OBJ 之间画了别的图元时 先把当前桶封口 下一次 OBJ 另起状态 保持脚本调用先后
    public void sealObj(GuiGraphicsExtractor graphics) {
        if (objFrame == graphics && !objBuckets.isEmpty()) {
            objBuckets.clear();
        }
    }

    public void submitObj(GuiGraphicsExtractor graphics, @Nullable ParameterizedModel model, Matrix4f transform,
                          int lightMap, int overlay, int argbColor, boolean blend) {
        // 新的一帧是新的图形对象 上一帧的桶已经被 GuiRenderer 消费 不能再复用
        if (objFrame != graphics) {
            objFrame = graphics;
            objBuckets.clear();
        }
        if (captureGraphics == null) { captureGraphics = new ObjCapture(minecraft); }
        ObjCapture capture = captureGraphics;
        capture.begin(graphics);
        try {
            // 仍走 ModelBuffer 的异常处理与缓存裁剪 只是提交目标换成捕获器
            ModelBuffer.submitGui(capture, model, transform, lightMap, overlay, argbColor, blend);
        } finally {
            capture.end();
        }
        for (GuiElementRenderState state : capture.drain()) {
            ScreenRectangle bounds = state.bounds();
            if (bounds == null) { continue; }
            RenderPipeline pipeline = state.pipeline();
            TextureSetup textureSetup = state.textureSetup();
            ScreenRectangle scissor = state.scissorArea();
            BucketKey key = new BucketKey(pipeline, textureSetup, scissor);
            ObjBucketState bucket = objBuckets.get(key);
            if (bucket == null) {
                bucket = new ObjBucketState(pipeline, textureSetup, scissor, bounds);
                objBuckets.put(key, bucket);
                // 首个提交决定节点顺序 后续同桶模型只往里追加 最后进同一批顶点
                graphics.submitGuiElementRenderState(bucket);
            } else {
                bucket.include(bounds);
            }
            state.buildVertices(bucket.recorder);
        }
    }

    private static RenderPipeline opaquePipelineFor(@Nullable RenderPipeline pipeline) {
        if (pipeline == RenderPipelines.GUI_TEXT) { return TEXT_NO_BLEND; }
        if (pipeline == RenderPipelines.GUI_TEXT_INTENSITY) { return TEXT_INTENSITY_NO_BLEND; }
        // 未知的自定义字形管线保留它自己的混合语义 不能猜一个只认原版着色器的无混合管线
        return pipeline;
    }

    // ParameterizedModel.submitGui 只用到裁剪栈和提交入口 用私有子类把提交的状态截下来自己排序
    // 它不认识我们的类 但继承后依旧是 GuiGraphicsExtractor 不需要反射也不需要改对方接口
    private static final class ObjCapture extends GuiGraphicsExtractor {
        private GuiGraphicsExtractor target;
        private final List<GuiElementRenderState> captured = new ArrayList<>();

        private ObjCapture(Minecraft minecraft) {
            super(minecraft, new GuiRenderState(), 0, 0);
        }

        private void begin(GuiGraphicsExtractor target) {
            this.target = target;
            captured.clear();
        }

        private void end() {
            target = null;
        }

        private List<GuiElementRenderState> drain() {
            List<GuiElementRenderState> states = new ArrayList<>(captured);
            captured.clear();
            return states;
        }

        @Override
        public @Nullable ScreenRectangle peekScissorStack() {
            return target == null ? null : target.peekScissorStack();
        }

        @Override
        public void submitGuiElementRenderState(GuiElementRenderState renderState) {
            if (target != null) { captured.add(renderState); }
        }
    }

    private record GlyphKey(RenderPipeline pipeline, GpuTextureView textureView) {}

    private static final class GlyphGroupRenderState implements GuiElementRenderState {
        private final RenderPipeline pipeline;
        private final TextureSetup textureSetup;
        private final Matrix3x2fc pose;
        private final List<TextRenderable> glyphs;
        private final @Nullable ScreenRectangle scissor;
        private final ScreenRectangle bounds;

        private GlyphGroupRenderState(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2fc pose,
                                      List<TextRenderable> glyphs, @Nullable ScreenRectangle scissor, ScreenRectangle bounds) {
            this.pipeline = pipeline;
            this.textureSetup = textureSetup;
            this.pose = pose;
            this.glyphs = glyphs;
            this.scissor = scissor;
            this.bounds = bounds;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            // 与 GlyphRenderState 相同 只是管线换成调用方已选好的无混合变体
            Matrix4f matrix = new Matrix4f().mul(pose);
            for (TextRenderable glyph : glyphs) {
                glyph.render(matrix, consumer, 15728880, true);
            }
        }

        @Override public RenderPipeline pipeline() { return pipeline; }
        @Override public TextureSetup textureSetup() { return textureSetup; }
        @Override public @Nullable ScreenRectangle scissorArea() { return scissor; }
        @Override public @Nullable ScreenRectangle bounds() { return bounds; }
    }

    private record BucketKey(RenderPipeline pipeline, TextureSetup textureSetup, @Nullable ScreenRectangle scissor) {}

    // GuiRenderer 在 prepare 时按 管线/纹理 重排所有元素 不同纹理的独立状态无法按深度交错绘制
    // 所以同纹理同管线的全部 OBJ 必须合并成一个状态 由这里统一按视深排序顶点后再交出
    private static final class ObjBucketState implements GuiElementRenderState {
        private final RenderPipeline pipeline;
        private final TextureSetup textureSetup;
        private final @Nullable ScreenRectangle scissor;
        private ScreenRectangle bounds;
        private final QuadRecorder recorder = new QuadRecorder();
        private boolean sorted;

        private ObjBucketState(RenderPipeline pipeline, TextureSetup textureSetup, @Nullable ScreenRectangle scissor, ScreenRectangle bounds) {
            this.pipeline = pipeline;
            this.textureSetup = textureSetup;
            this.scissor = scissor;
            this.bounds = bounds;
        }

        private void include(ScreenRectangle extra) {
            int left = Math.min(bounds.left(), extra.left());
            int top = Math.min(bounds.top(), extra.top());
            int right = Math.max(bounds.right(), extra.right());
            int bottom = Math.max(bounds.bottom(), extra.bottom());
            bounds = new ScreenRectangle(left, top, right - left, bottom - top);
            sorted = false;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            recorder.finishPending();
            if (!sorted) {
                // 变换后 z 越大离观察者越近 远的先画近的最后叠色 List.sort 稳定 等深保持绘制先后
                recorder.quads.sort(Comparator.comparingDouble(RecordedQuad::depth));
                sorted = true;
            }
            recorder.emit(consumer);
        }

        @Override public RenderPipeline pipeline() { return pipeline; }
        @Override public TextureSetup textureSetup() { return textureSetup; }
        @Override public @Nullable ScreenRectangle scissorArea() { return scissor; }
        @Override public ScreenRectangle bounds() { return bounds; }
    }

    private record RecordedQuad(Vertex[] vertices, double depth) {
    }

    private static final class Vertex {
        private float x;
        private float y;
        private float z;
        private int color;
        private float u;
        private float v;
        private int overlay;
        private int light;
        private float nx;
        private float ny;
        private float nz;
    }

    // 把 GuiObjRenderState 已经变换好的顶点原样抄下来 后续只改顺序不改任何属性
    private static final class QuadRecorder implements VertexConsumer {
        private final List<RecordedQuad> quads = new ArrayList<>();
        private final Vertex[] quad = new Vertex[4];
        private Vertex current;
        private int index;
        private boolean started;

        private void finishPending() {
            if (!started) { return; }
            quad[index++] = current;
            started = false;
            if (index == 4) {
                float depth = (quad[0].z + quad[1].z + quad[2].z + quad[3].z) * 0.25F;
                quads.add(new RecordedQuad(new Vertex[]{quad[0], quad[1], quad[2], quad[3]}, depth));
                index = 0;
            }
        }

        private void emit(VertexConsumer consumer) {
            for (RecordedQuad recorded : quads) {
                for (Vertex vertex : recorded.vertices()) {
                    consumer.addVertex(vertex.x, vertex.y, vertex.z)
                            .setColor(vertex.color)
                            .setUv(vertex.u, vertex.v)
                            .setOverlay(vertex.overlay)
                            .setLight(vertex.light)
                            .setNormal(vertex.nx, vertex.ny, vertex.nz);
                }
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            finishPending();
            current = new Vertex();
            current.x = x;
            current.y = y;
            current.z = z;
            started = true;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            current.color = (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            current.color = color;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            current.u = u;
            current.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            current.overlay = (v & 0xFFFF) << 16 | (u & 0xFFFF);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            current.light = (v & 0xFFFF) << 16 | (u & 0xFFFF);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            current.nx = x;
            current.ny = y;
            current.nz = z;
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
