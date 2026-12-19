package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.MarkType;
import noppes.npcs.shared.client.model.Model2DRenderer;

import java.util.HashMap;
import java.util.Map;

public class MarkRenderer {

	public static final Map<MarkType, Identifier> textureCash = new HashMap<>();
	public static final Map<MarkType, Identifier> modelCash = new HashMap<>();

	static {
		for (MarkType mt : MarkType.values()) {
			textureCash.put(mt, Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/marks/" + mt.name().toLowerCase() + ".png"));
			modelCash.put(mt, Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "models/util/" + mt.name().toLowerCase() + ".obj"));
		}
	}

	public static Model2DRenderer renderer = new Model2DRenderer(32, 32, 0, 0, 32, 32, modelCash.get(MarkType.EXCLAMATION));

	public static void submit(SubmitNodeCollector collector, PoseStack poseStack, RenderNPCInterface.NpcRenderState state) {
		if (state.markType == MarkType.NONE) { return; }
		// 旧版 3D 分支把标记贴图 png 当成 OBJ 路径传给 ModelBuffer 原本就加载不出模型 不冒充已恢复
		if (state.mark3D) { return; }
		Identifier texture = textureCash.get(state.markType);
		if (texture == null) { return; }
		poseStack.pushPose();
		poseStack.translate(0.0F, state.boundingBoxHeight + 0.6F, 0.0F);
		poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(state.markYaw));
		poseStack.scale(state.markScale, state.markScale, state.markScale);
		if (state.markRotate) { poseStack.mulPose(Axis.YP.rotationDegrees(state.markRotation)); }
		poseStack.translate(-0.5F, 0.0F, 0.0F);
		RenderType renderType;
		if (!state.isInvisible) {
			renderType = RenderTypes.entityCutout(texture);
		} else {
			renderType = state.appearsGlowing() ? RenderTypes.outline(texture) : RenderTypes.entityTranslucent(texture);
		}
		float red = (state.markColor >> 16 & 255) / 255.0F;
		float green = (state.markColor >> 8 & 255) / 255.0F;
		float blue = (state.markColor & 255) / 255.0F;
		RecordedGeometry geometry = new RecordedGeometry();
		renderer.render(texture, poseStack, geometry.getBuffer(renderType), state.lightCoords, OverlayTexture.NO_OVERLAY,
				red, green, blue, state.markAlpha);
		geometry.submit(collector);
		poseStack.popPose();
	}

}
