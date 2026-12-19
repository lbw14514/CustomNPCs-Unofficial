package noppes.npcs.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.util.context.ContextMap;
import net.neoforged.neoforge.client.model.NeoForgeModelProperties;
import net.neoforged.neoforge.client.model.obj.ObjGeometry;
import net.neoforged.neoforge.client.model.obj.ObjLoader;
import noppes.npcs.api.constants.MarkType;
import noppes.npcs.shared.client.model.util.CustomRenderStates;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Vector3fc;

/**
 * 三维标记专用提交适配 作者 宇佐煎香鱼
 */
public final class MarkModelCompat {
	private static final Map<MarkType, List<BakedQuad>> MODELS = new EnumMap<>(MarkType.class);

	private MarkModelCompat() {
	}

	public static boolean submit(SubmitNodeCollector collector, PoseStack poseStack, MarkType type, Identifier modelLocation,
								 Identifier texture, int color, float alpha, int lightCoords) {
		if (modelLocation == null) { return false; }
		List<BakedQuad> quads = MODELS.computeIfAbsent(type, ignored -> load(modelLocation, texture));
		if (quads.isEmpty()) { return false; }
		int alphaByte = Mth.clamp((int)(alpha * 255.0F + 0.5F), 0, 255);
		int argb = (alphaByte << 24) | (color & 0x00FFFFFF);
		RenderType renderType = CustomRenderStates.getObjRenderType(texture, CustomRenderStates.BLEND.NORMAL.getValue(), false);
		collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> emit(buffer, pose, quads, argb, lightCoords));
		return true;
	}

	private static void emit(VertexConsumer buffer, PoseStack.Pose pose, List<BakedQuad> quads, int argb, int lightCoords) {
		QuadInstance instance = new QuadInstance();
		instance.setColor(argb);
		instance.setLightCoords(lightCoords);
		instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
		for (BakedQuad quad : quads) {
			buffer.putBakedQuad(pose, quad, instance);
		}
	}

	private static List<BakedQuad> load(Identifier modelLocation, Identifier texture) {
		try {
			Material.Baked material = loadMaterial(texture);
			if (material == null) { return List.of(); }
			ObjGeometry geometry = ObjLoader.INSTANCE.loadGeometry(
					new ObjGeometry.Settings(modelLocation, true, true, true, false, null));
			Map<String, Boolean> visibility = new HashMap<>();
			for (String root : geometry.getRootComponentNames()) {
				visibility.put(root, true);
			}
			ContextMap properties = new ContextMap.Builder()
					.withParameter(NeoForgeModelProperties.PART_VISIBILITY, Map.copyOf(visibility))
					.create(ContextKeySet.EMPTY);
			QuadCollection collection = geometry.bake(TextureSlots.EMPTY, new MarkerBaker(material), new ModelState() {},
					() -> modelLocation.toString(), properties);
			List<BakedQuad> quads = List.copyOf(collection.getAll());
			if (quads.isEmpty()) {
				LogWriter.error("3D mark model has no geometry: " + modelLocation);
			}
			return quads;
		} catch (Exception e) {
			// marks.mtl 没有 map_Kd 标记贴图由这里补上 加载失败就交给二维图标回退
			LogWriter.error("Error loading 3D mark model \"" + modelLocation + "\"", e);
			return List.of();
		}
	}

	private static Material.Baked loadMaterial(Identifier texture) throws IOException {
		Resource resource = Minecraft.getInstance().getResourceManager().getResource(texture).orElse(null);
		if (resource == null) { return null; }
		NativeImage image;
		try (InputStream input = resource.open()) {
			image = NativeImage.read(input);
		}
		int width = image.getWidth();
		int height = image.getHeight();
		SpriteContents contents = new SpriteContents(texture, new FrameSize(width, height), image);
		// 提交几何只绑定贴图路径 先让纹理管理器载入原图 RenderSetup 才能采样
		Minecraft.getInstance().getTextureManager().getTexture(texture);
		return new Material.Baked(new MarkerSprite(texture, contents, width, height), true);
	}

	private static final class MarkerSprite extends TextureAtlasSprite {
		private MarkerSprite(Identifier texture, SpriteContents contents, int width, int height) {
			super(texture, contents, width, height, 0, 0, 0);
		}
	}

	private static final class MarkerBaker implements ModelBaker {
		private final Material.Baked material;
		private final MaterialBaker materials = new MaterialBaker() {
			@Override
			public Material.Baked get(Material ignored, ModelDebugName name) {
				return MarkerBaker.this.material;
			}

			@Override
			public Material.Baked reportMissingReference(String reference, ModelDebugName name) {
				return MarkerBaker.this.material;
			}

			@Override
			public Material.Baked resolveSlot(TextureSlots slots, String id, ModelDebugName name) {
				return MarkerBaker.this.material;
			}
		};
		private final SimpleInterner interner = new SimpleInterner();

		private MarkerBaker(Material.Baked material) {
			this.material = material;
		}

		@Override
		public ResolvedModel getModel(Identifier location) {
			throw new IllegalStateException("标记 OBJ 不解析父模型: " + location);
		}

		@Override
		public BlockStateModelPart missingBlockModelPart() {
			throw new IllegalStateException("标记 OBJ 不请求缺失方块模型");
		}

		@Override
		public MaterialBaker materials() {
			return materials;
		}

		@Override
		public ModelBaker.Interner interner() {
			return interner;
		}

		@Override
		public <T> T compute(ModelBaker.SharedOperationKey<T> key) {
			return key.compute(this);
		}
	}

	private static final class SimpleInterner implements ModelBaker.Interner {
		@Override
		public Vector3fc vector(Vector3fc vector) {
			return vector;
		}

		@Override
		public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo material) {
			return material;
		}
	}
}
