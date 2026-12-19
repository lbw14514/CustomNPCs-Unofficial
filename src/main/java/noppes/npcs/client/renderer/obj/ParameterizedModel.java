package noppes.npcs.client.renderer.obj;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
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
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ParameterizedModel {

    private static final Identifier MISSING_TEXTURE = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/missingno.png");
    // 材质图不经过方块图集 缓存按完整贴图路径只保存已经烘焙好的静态精灵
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
        // RenderSetup 绘制时才读纹理管理器 先把原始贴图上传好
        minecraft.getTextureManager().getTexture(actual);
        try (InputStream stream = resource.open()) {
            NativeImage image = NativeImage.read(stream);
            int width = image.getWidth();
            int height = image.getHeight();
            SpriteContents contents;
            try {
                contents = new SpriteContents(actual, new FrameSize(width, height), image);
            } catch (RuntimeException | Error e) {
                image.close();
                throw e;
            }
            sprite = new StandaloneSprite(actual, contents, width, height);
            SPRITES.put(actual, sprite);
            SPRITES.put(requested, sprite);
            return sprite;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load OBJ texture " + requested, e);
        }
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
        public Material.Baked reportMissingReference(String reference, ModelDebugName responsibleModel) {
            return resolveMaterial(resolveTexture(reference));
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

}
