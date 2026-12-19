package noppes.npcs.client.renderer.obj;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TickableTexture;
import net.minecraft.client.resources.metadata.animation.AnimationFrame;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.util.context.ContextMap;
import net.neoforged.neoforge.client.model.NeoForgeModelProperties;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.obj.ObjGeometry;
import net.neoforged.neoforge.client.model.obj.ObjLoader;
import net.neoforged.neoforge.client.model.obj.ObjModel;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import noppes.npcs.CustomNpcs;
import noppes.npcs.shared.client.model.util.CustomRenderStates;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ParameterizedModel {

    private static final Identifier MISSING_TEXTURE = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/missingno.png");
    // 材质图不经过方块图集 按完整贴图路径缓存精灵 动画帧由纹理管理器另行推进
    private static final Map<Identifier, TextureAtlasSprite> SPRITES = new HashMap<>();

    public Identifier modelLocation;
    public final List<String> visibleMeshes = new ArrayList<>();
    public final Map<String, Identifier> materialTextures = new HashMap<>();
    public final int colorMask;
    public final boolean reverseNormals;
    public ObjModel objModel;
    private final Map<Identifier, List<BakedQuad>> bakedQuads = new HashMap<>();

    public ParameterizedModel(Identifier modelLocationIn, List<String> visibleMeshesIn, Map<String, Identifier> materialTexturesIn, boolean reverseNormalsIn,  int colorMaskIn) {
        modelLocation = modelLocationIn;
        colorMask = colorMaskIn;
        reverseNormals = reverseNormalsIn;
        if (visibleMeshesIn != null) { visibleMeshes.addAll(visibleMeshesIn); }
        if (materialTexturesIn != null) { materialTextures.putAll(materialTexturesIn); }
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof ParameterizedModel objPM)) { return false; }
        if (this == objPM) { return true; }
        if (colorMask != objPM.colorMask || !modelLocation.equals(objPM.modelLocation)) { return false; }
        if (visibleMeshes.isEmpty() && materialTextures.isEmpty() && objPM.visibleMeshes.isEmpty() && objPM.materialTextures.isEmpty()) { return true; }
        if (visibleMeshes.size() != objPM.visibleMeshes.size()) { return false; }
        for (String name : visibleMeshes) {
            if (!objPM.visibleMeshes.contains(name)) { return false; }
        }
        if (materialTextures.size() != objPM.materialTextures.size()) { return false; }
        for (String name : materialTextures.keySet()) {
            if (!objPM.materialTextures.containsKey(name) || !objPM.materialTextures.get(name).equals(materialTextures.get(name))) { return false; }
        }
        return true;
    }

    public boolean isLoaded() {
        return objModel != null && !bakedQuads.isEmpty();
    }

    public void load() {
        objModel = null;
        bakedQuads.clear();
        try {
            ObjGeometry geometry = ObjLoader.INSTANCE.loadGeometry(new ObjGeometry.Settings(
                    modelLocation, true, true, true, false, null));
            Map<String, Boolean> visibility = new HashMap<>();
            for (String root : geometry.getRootComponentNames()) {
                visibility.put(root, visibleMeshes.isEmpty() || visibleMeshes.contains(root));
            }
            ContextMap properties = new ContextMap.Builder()
                    .withParameter(NeoForgeModelProperties.PART_VISIBILITY, Map.copyOf(visibility))
                    .create(ContextKeySet.EMPTY);
            QuadCollection collection = geometry.bake(TextureSlots.EMPTY, new Baker(), new ModelState() {},
                    () -> modelLocation.toString(), properties);
            for (BakedQuad quad : collection.getAll()) {
                BakedQuad resolved = reverseNormals ? reverseQuadNormals(quad) : quad;
                Identifier texture = resolved.materialInfo().sprite().contents().name();
                bakedQuads.computeIfAbsent(texture, ignored -> new ArrayList<>()).add(resolved);
            }
            if (bakedQuads.isEmpty()) {
                throw new IllegalStateException("OBJ model has no visible geometry");
            }
            objModel = new ObjModel(new StandardModelParameters(null, TextureSlots.Data.EMPTY,
                    null, null, null, null, Map.of()), geometry);
        } catch (Exception e) {
            bakedQuads.clear();
            objModel = null;
            LogWriter.error("Error load OBJ model \"" + modelLocation + "\"", e);
        }
    }

    public void render(PoseStack matrixStack, MultiBufferSource bufferSource, int lightMap, int overlay, float partialTick, Object transforms) {
        for (Map.Entry<Identifier, List<BakedQuad>> entry : bakedQuads.entrySet()) {
            RenderType renderType = CustomRenderStates.getObjRenderType(entry.getKey(), CustomRenderStates.BLEND.NORMAL.getValue(), false);
            VertexConsumer consumer = bufferSource.getBuffer(renderType);
            emitQuads(matrixStack.last(), consumer, entry.getValue(), lightMap, overlay);
        }
    }

    public void submit(SubmitNodeCollector collector, PoseStack poseStack, int lightMap, int overlay) {
        for (Map.Entry<Identifier, List<BakedQuad>> entry : bakedQuads.entrySet()) {
            RenderType renderType = CustomRenderStates.getObjRenderType(entry.getKey(), CustomRenderStates.BLEND.NORMAL.getValue(), false);
            List<BakedQuad> quads = entry.getValue();
            collector.submitCustomGeometry(poseStack, renderType,
                    (pose, consumer) -> emitQuads(pose, consumer, quads, lightMap, overlay));
        }
    }

    public void submitGui(GuiGraphicsExtractor graphics, Matrix4f transform, int lightMap, int overlay) {
        submitGui(graphics, transform, lightMap, overlay, 0xFFFFFFFF, true);
    }

    public void submitGui(GuiGraphicsExtractor graphics, Matrix4f transform, int lightMap, int overlay, int argbColor, boolean blend) {
        ScreenRectangle scissor = graphics.peekScissorStack();
        for (Map.Entry<Identifier, List<BakedQuad>> entry : bakedQuads.entrySet()) {
            Identifier texture = entry.getKey();
            RenderType renderType = blend
                    ? CustomRenderStates.getObjRenderType(texture, CustomRenderStates.BLEND.NORMAL.getValue(), false)
                    : CustomRenderStates.getObjOpaqueRenderType(texture);
            Matrix4f viewTransform = new Matrix4f(transform);
            List<BakedQuad> quads = blend
                    ? sortByViewDepth(entry.getValue(), viewTransform)
                    : new ArrayList<>(entry.getValue());
            GuiObjRenderState state = new GuiObjRenderState(renderType.pipeline(), guiTextureSetup(texture),
                    quads, viewTransform, lightMap, overlay, effectiveColorMask(), argbColor, scissor);
            if (state.bounds() != null) {
                graphics.submitGuiElementRenderState(state);
            }
        }
    }

    private static List<BakedQuad> sortByViewDepth(List<BakedQuad> quads, Matrix4f transform) {
        if (quads.size() < 2) { return new ArrayList<>(quads); }
        List<DepthQuad> sorted = new ArrayList<>(quads.size());
        Vector3f position = new Vector3f();
        for (BakedQuad quad : quads) {
            float depth = 0.0F;
            for (int vertex = 0; vertex < 4; vertex++) {
                transform.transformPosition(quad.position(vertex), position);
                depth += position.z();
            }
            sorted.add(new DepthQuad(quad, depth * 0.25F));
        }
        // GUI 正交投影下变换后的 z 越大离观察者越近 半透明远面先画近面后叠色才不会被遮挡
        sorted.sort(Comparator.comparingDouble(DepthQuad::depth));
        List<BakedQuad> ordered = new ArrayList<>(sorted.size());
        for (DepthQuad quad : sorted) { ordered.add(quad.quad()); }
        return ordered;
    }

    private record DepthQuad(BakedQuad quad, float depth) {}

    private static TextureSetup guiTextureSetup(Identifier texture) {
        Minecraft minecraft = Minecraft.getInstance();
        AbstractTexture mainTexture = minecraft.getTextureManager().getTexture(texture);
        return new TextureSetup(
                mainTexture.getTextureView(),
                minecraft.gameRenderer.overlayTexture().getTextureView(),
                minecraft.gameRenderer.lightmap(),
                mainTexture.getSampler(),
                RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    private void emitQuads(PoseStack.Pose pose, VertexConsumer consumer, List<BakedQuad> quads, int lightMap, int overlay) {
        QuadInstance instance = new QuadInstance();
        instance.setColor(effectiveColorMask());
        instance.setLightCoords(lightMap);
        instance.setOverlayCoords(overlay);
        for (BakedQuad quad : quads) {
            consumer.putBakedQuad(pose, quad, instance);
        }
    }

    private int effectiveColorMask() {
        if (colorMask == 0) { return 0xFFFFFFFF; }
        int alpha = colorMask >>> 24;
        // 旧实现把仅给 RGB 的遮罩补成不透明 保持颜色参数的既有约定
        if (alpha == 0 && (colorMask & 0xFFFFFF) != 0) { alpha = 0xFF; }
        return alpha << 24 | colorMask & 0xFFFFFF;
    }

    private static BakedQuad reverseQuadNormals(BakedQuad quad) {
        int[] packed = new int[4];
        for (int vertex = 0; vertex < 4; vertex++) {
            int source = quad.bakedNormals().normal(vertex);
            Vector3f normal = BakedNormals.isUnspecified(source)
                    ? new Vector3f(quad.direction().getUnitVec3f())
                    : BakedNormals.unpack(source, new Vector3f());
            normal.negate();
            packed[vertex] = BakedNormals.pack(normal);
        }
        // 旧版烘焙前反转法线 新烘焙器已把法线写进面片 这里改写成显式反转后的顶点法线
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                quad.materialInfo(), BakedNormals.of(packed[0], packed[1], packed[2], packed[3]), quad.bakedColors());
    }

    private Identifier resolveTexture(String reference) {
        Identifier replacement = materialTextures.get(reference);
        if (replacement == null && reference.startsWith("#")) {
            replacement = materialTextures.get(reference.substring(1));
        }
        Identifier location;
        if (replacement != null) {
            location = replacement;
        } else {
            String path = reference.startsWith("#") ? reference.substring(1) : reference;
            location = path.contains(":") ? Identifier.parse(path) : Identifier.fromNamespaceAndPath(CustomNpcs.MODID, path);
        }
        String path = location.getPath();
        boolean changed = false;
        if (!path.startsWith("textures/")) { path = "textures/" + path; changed = true; }
        if (!path.endsWith(".png")) { path += ".png"; changed = true; }
        return changed ? Identifier.fromNamespaceAndPath(location.getNamespace(), path) : location;
    }

    private static Material.Baked resolveMaterial(Identifier texture) {
        return new Material.Baked(loadSprite(texture), false);
    }

    private static TextureAtlasSprite loadSprite(Identifier requested) {
        TextureAtlasSprite sprite = SPRITES.get(requested);
        if (sprite != null) { return sprite; }
        if (CustomRenderStates.WHITE_TEXTURE.equals(requested)) {
            CustomRenderStates.getWhiteTexture();
            NativeImage white = new NativeImage(1, 1, false);
            white.setPixel(0, 0, 0xFFFFFFFF);
            sprite = new StandaloneSprite(requested, new SpriteContents(requested, new FrameSize(1, 1), white), 1, 1);
            SPRITES.put(requested, sprite);
            return sprite;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Identifier actual = requested;
        Resource resource = minecraft.getResourceManager().getResource(actual).orElse(null);
        if (resource == null && !MISSING_TEXTURE.equals(actual)) {
            actual = MISSING_TEXTURE;
            sprite = SPRITES.get(actual);
            if (sprite != null) {
                SPRITES.put(requested, sprite);
                return sprite;
            }
            resource = minecraft.getResourceManager().getResource(actual).orElse(null);
        }
        if (resource == null) {
            throw new IllegalStateException("Missing OBJ texture " + requested);
        }
        try (InputStream stream = resource.open()) {
            NativeImage image = NativeImage.read(stream);
            int sheetWidth = image.getWidth();
            int sheetHeight = image.getHeight();
            Optional<AnimationMetadataSection> animation = Optional.empty();
            try {
                animation = resource.metadata().getSection(AnimationMetadataSection.TYPE);
            } catch (Exception e) {
                // mcmeta 损坏只该停掉动画 画面仍按原图静态显示
                LogWriter.error("Failed reading metadata of: " + actual, e);
            }
            FrameSize frameSize = new FrameSize(sheetWidth, sheetHeight);
            ObjAnimation frames = null;
            if (animation.isPresent()) {
                FrameSize candidate = animation.get().calculateFrameSize(sheetWidth, sheetHeight);
                // 帧尺寸不整除原图时按静态整图处理 避免切到半张帧或越界
                if (candidate.width() > 0 && candidate.height() > 0
                        && sheetWidth % candidate.width() == 0 && sheetHeight % candidate.height() == 0) {
                    frameSize = candidate;
                    frames = ObjAnimation.read(animation.get(), sheetWidth, sheetHeight, candidate);
                }
            }
            SpriteContents contents;
            try {
                if (frames != null) {
                    contents = new SpriteContents(actual, frameSize, image, animation, List.of(), Optional.empty());
                } else {
                    contents = new SpriteContents(actual, frameSize, image);
                }
            } catch (RuntimeException | Error e) {
                image.close();
                throw e;
            }
            if (frames != null) {
                sprite = new StandaloneSprite(actual, contents, frameSize.width(), frameSize.height());
                // 26.1 只给图集精灵推进画帧 独立 OBJ 贴图交给纹理管理器逐帧上传当前帧
                minecraft.getTextureManager().register(actual, new ObjAnimatedTexture(frames, contents.getOriginalImage()));
            } else {
                // RenderSetup 绘制时才读纹理管理器 先把原始贴图上传好
                minecraft.getTextureManager().getTexture(actual);
                sprite = new StandaloneSprite(actual, contents, sheetWidth, sheetHeight);
            }
            SPRITES.put(actual, sprite);
            SPRITES.put(requested, sprite);
            return sprite;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load OBJ texture " + requested, e);
        }
    }

    // 只保留 SpriteContents 也会接受的帧号与时长 元数据损坏时退回首帧
    private static final class ObjAnimation {
        private final int[] frameIndices;
        private final int[] frameTimes;
        private final int frameWidth;
        private final int frameHeight;
        private final int columns;
        private final boolean interpolate;

        private ObjAnimation(int[] frameIndices, int[] frameTimes, int frameWidth, int frameHeight, int columns, boolean interpolate) {
            this.frameIndices = frameIndices;
            this.frameTimes = frameTimes;
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            this.columns = columns;
            this.interpolate = interpolate;
        }

        private static ObjAnimation read(AnimationMetadataSection metadata, int sheetWidth, int sheetHeight, FrameSize size) {
            int columns = sheetWidth / size.width();
            int rows = sheetHeight / size.height();
            int total = columns * rows;
            int defaultTime = metadata.defaultFrameTime();
            List<Integer> indices = new ArrayList<>();
            List<Integer> times = new ArrayList<>();
            if (metadata.frames().isPresent()) {
                for (AnimationFrame frame : metadata.frames().get()) {
                    int time = frame.timeOr(defaultTime);
                    if (time > 0 && frame.index() >= 0 && frame.index() < total) {
                        indices.add(frame.index());
                        times.add(time);
                    }
                }
            } else {
                for (int index = 0; index < total; index++) {
                    indices.add(index);
                    times.add(defaultTime);
                }
            }
            if (indices.isEmpty()) {
                indices.add(0);
                times.add(Math.max(1, defaultTime));
            }
            int[] frameIndices = new int[indices.size()];
            int[] frameTimes = new int[times.size()];
            for (int i = 0; i < frameIndices.length; i++) {
                frameIndices[i] = indices.get(i);
                frameTimes[i] = times.get(i);
            }
            return new ObjAnimation(frameIndices, frameTimes, size.width(), size.height(), columns, metadata.interpolatedFrames());
        }
    }

    private static final class ObjAnimatedTexture extends DynamicTexture implements TickableTexture {
        private final ObjAnimation animation;
        private final NativeImage sheet;
        private int frame;
        private int subFrame;
        private int shownFrame;

        private ObjAnimatedTexture(ObjAnimation animation, NativeImage sheet) {
            super(() -> "customnpcs OBJ animation", createFrame(sheet, animation, animation.frameIndices[0]));
            this.animation = animation;
            this.sheet = sheet;
            this.shownFrame = animation.frameIndices[0];
        }

        @Override
        public void tick() {
            int time = animation.frameTimes[frame];
            subFrame++;
            if (subFrame >= time) {
                frame = (frame + 1) % animation.frameIndices.length;
                subFrame = 0;
                time = animation.frameTimes[frame];
            }
            int current = animation.frameIndices[frame];
            NativeImage pixels = getPixels();
            if (animation.interpolate && animation.frameIndices.length > 1) {
                int next = animation.frameIndices[(frame + 1) % animation.frameIndices.length];
                blendFrame(sheet, animation, current, next, (float)subFrame / time, pixels);
                shownFrame = -1;
                upload();
            } else if (current != shownFrame) {
                copyFrame(sheet, animation, current, pixels);
                shownFrame = current;
                upload();
            }
        }
    }

    private static NativeImage createFrame(NativeImage sheet, ObjAnimation animation, int frameIndex) {
        NativeImage target = new NativeImage(animation.frameWidth, animation.frameHeight, false);
        copyFrame(sheet, animation, frameIndex, target);
        return target;
    }

    private static void copyFrame(NativeImage sheet, ObjAnimation animation, int frameIndex, NativeImage target) {
        int column = frameIndex % animation.columns;
        int row = frameIndex / animation.columns;
        sheet.copyRect(target, column * animation.frameWidth, row * animation.frameHeight, 0, 0,
                animation.frameWidth, animation.frameHeight, false, false);
    }

    private static void blendFrame(NativeImage sheet, ObjAnimation animation, int fromIndex, int toIndex, float progress, NativeImage target) {
        int fromX = (fromIndex % animation.columns) * animation.frameWidth;
        int fromY = (fromIndex / animation.columns) * animation.frameHeight;
        int toX = (toIndex % animation.columns) * animation.frameWidth;
        int toY = (toIndex / animation.columns) * animation.frameHeight;
        for (int y = 0; y < animation.frameHeight; y++) {
            for (int x = 0; x < animation.frameWidth; x++) {
                int from = sheet.getPixel(fromX + x, fromY + y);
                int to = sheet.getPixel(toX + x, toY + y);
                if (from == to) {
                    target.setPixel(x, y, from);
                    continue;
                }
                target.setPixel(x, y, ARGB.color(
                        lerp(ARGB.alpha(from), ARGB.alpha(to), progress),
                        lerp(ARGB.red(from), ARGB.red(to), progress),
                        lerp(ARGB.green(from), ARGB.green(to), progress),
                        lerp(ARGB.blue(from), ARGB.blue(to), progress)));
            }
        }
    }

    private static int lerp(int from, int to, float progress) {
        return from + Math.round((to - from) * progress);
    }

    private static final class StandaloneSprite extends TextureAtlasSprite {
        StandaloneSprite(Identifier texture, SpriteContents contents, int width, int height) {
            super(texture, contents, width, height, 0, 0, 0);
        }
    }

    private final class MaterialResolver implements MaterialBaker {
        @Override
        public Material.Baked get(Material material, ModelDebugName name) {
            return resolveMaterial(material.sprite());
        }

        @Override
        public Material.Baked resolveSlot(TextureSlots slots, String id, ModelDebugName name) {
            // 没有 map_Kd 的材质引用是 null 默认实现会空指针拖垮整个模型烘焙 用纯白底保留 Kd 顶点色
            if (id == null || id.isBlank()) {
                return resolveMaterial(CustomRenderStates.getWhiteTexture());
            }
            Material material = slots.getMaterial(id);
            return material != null ? get(material, name) : reportMissingReference(id, name);
        }

        @Override
        public Material.Baked reportMissingReference(String reference, ModelDebugName responsibleModel) {
            try {
                return resolveMaterial(resolveTexture(reference));
            } catch (RuntimeException e) {
                // 单个材质引用非法或贴图读坏时退回纯白 不让整个模型一起消失
                LogWriter.error("Failed resolving OBJ material \"" + reference + "\" for \"" + modelLocation + "\"", e);
                return resolveMaterial(CustomRenderStates.getWhiteTexture());
            }
        }
    }

    private final class Baker implements ModelBaker {
        private final MaterialResolver materials = new MaterialResolver();
        private final SimpleInterner interner = new SimpleInterner();

        @Override
        public ResolvedModel getModel(Identifier location) {
            throw new IllegalStateException("OBJ 烘焙不解析父模型: " + location);
        }

        @Override
        public BlockStateModelPart missingBlockModelPart() {
            throw new IllegalStateException("OBJ 烘焙不请求缺失方块模型");
        }

        @Override
        public MaterialBaker materials() { return materials; }

        @Override
        public ModelBaker.Interner interner() { return interner; }

        @Override
        public <T> T compute(ModelBaker.SharedOperationKey<T> key) { return key.compute(this); }
    }

    // 避免与 ModelBaker.Interner 继承成员类型重名导致 javac 把字段解析成接口
    private static final class SimpleInterner implements ModelBaker.Interner {
        @Override
        public Vector3fc vector(Vector3fc vector) { return vector; }

        @Override
        public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo material) { return material; }
    }

    private static final class GuiObjRenderState implements GuiElementRenderState {
        // GuiRenderer 在正交投影外再沿 z 平移 -11000 2D 图元的 z=0 正好落在远面 模型要放到近处才能过深度比较
        private static final float DEPTH_BASE = 9000.0F;
        private static final float DEPTH_LIMIT = 1000.0F;

        private final RenderPipeline pipeline;
        private final TextureSetup textureSetup;
        private final List<BakedQuad> quads;
        private final Matrix4f transform;
        private final Matrix3f normalMatrix;
        private final int lightMap;
        private final int overlay;
        private final int baseColor;
        private final ScreenRectangle scissor;
        private final ScreenRectangle bounds;

        GuiObjRenderState(RenderPipeline pipeline, TextureSetup textureSetup, List<BakedQuad> quads,
                          Matrix4f transform, int lightMap, int overlay, int colorMask, int argbColor, ScreenRectangle scissor) {
            this.pipeline = pipeline;
            this.textureSetup = textureSetup;
            this.quads = quads;
            this.transform = transform;
            this.normalMatrix = new Matrix3f(transform).invert().transpose();
            this.lightMap = lightMap;
            this.overlay = overlay;
            // 脚本动态颜色只进本次提交 和模型自带遮罩相乘 不进模型缓存键
            this.baseColor = ARGB.multiply(colorMask, argbColor);
            this.scissor = scissor;
            this.bounds = calculateBounds(quads, transform, scissor);
        }

        private static ScreenRectangle calculateBounds(List<BakedQuad> quads, Matrix4f transform, ScreenRectangle scissor) {
            float minX = Float.POSITIVE_INFINITY;
            float minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY;
            float maxY = Float.NEGATIVE_INFINITY;
            Vector3f position = new Vector3f();
            for (BakedQuad quad : quads) {
                for (int vertex = 0; vertex < 4; vertex++) {
                    transform.transformPosition(quad.position(vertex), position);
                    minX = Math.min(minX, position.x());
                    minY = Math.min(minY, position.y());
                    maxX = Math.max(maxX, position.x());
                    maxY = Math.max(maxY, position.y());
                }
            }
            if (!(minX < maxX) || !(minY < maxY)) {
                return null;
            }
            int left = Mth.floor(minX);
            int top = Mth.floor(minY);
            ScreenRectangle bounds = new ScreenRectangle(left, top, Mth.ceil(maxX) - left, Mth.ceil(maxY) - top);
            return scissor != null ? scissor.intersection(bounds) : bounds;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            QuadInstance instance = new QuadInstance();
            instance.setColor(baseColor);
            instance.setLightCoords(lightMap);
            instance.setOverlayCoords(overlay);
            Vector3f position = new Vector3f();
            Vector3f faceNormal = new Vector3f();
            Vector3f normal = new Vector3f();
            for (BakedQuad quad : quads) {
                int lightEmission = quad.materialInfo().lightEmission();
                Vector3fc baseNormal = quad.direction().getUnitVec3f();
                normalMatrix.transform(baseNormal, faceNormal);
                normalizeNormal(faceNormal, baseNormal);
                for (int vertex = 0; vertex < 4; vertex++) {
                    int packedNormal = quad.bakedNormals().normal(vertex);
                    if (BakedNormals.isUnspecified(packedNormal)) {
                        normal.set(faceNormal);
                    } else {
                        BakedNormals.unpack(packedNormal, normal);
                        normalMatrix.transform(normal, normal);
                        normalizeNormal(normal, baseNormal);
                    }
                    transform.transformPosition(quad.position(vertex), position);
                    long packedUv = quad.packedUV(vertex);
                    consumer.addVertex(position.x(), position.y(), guiDepth(position.z()));
                    consumer.setColor(ARGB.multiply(instance.getColor(vertex), quad.bakedColors().color(vertex)));
                    consumer.setUv(UVPair.unpackU(packedUv), UVPair.unpackV(packedUv));
                    consumer.setOverlay(instance.overlayCoords());
                    consumer.setLight(instance.getLightCoordsWithEmission(vertex, lightEmission));
                    consumer.setNormal(normal.x(), normal.y(), normal.z());
                }
            }
        }

        private static void normalizeNormal(Vector3f normal, Vector3fc fallback) {
            // 脚本允许 z 轴零缩放 这时法线矩阵退化 用面朝向兜底避免着色出现 NaN
            if (!(normal.lengthSquared() > 1.0E-8F)) {
                normal.set(fallback);
            } else {
                normal.normalize();
            }
        }

        private static float guiDepth(float z) {
            return DEPTH_BASE + Mth.clamp(z, -DEPTH_LIMIT, DEPTH_LIMIT - 1.0F);
        }

        @Override
        public RenderPipeline pipeline() { return pipeline; }

        @Override
        public TextureSetup textureSetup() { return textureSetup; }

        @Override
        public ScreenRectangle scissorArea() { return scissor; }

        @Override
        public ScreenRectangle bounds() { return bounds; }
    }

}
