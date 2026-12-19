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
		MarkDisplay mark = new MarkDisplay(state.markType, state.markColor, state.markAlpha, state.markScale,
				state.markYaw, state.markRotation, state.markRotate, state.mark3D, state.isInvisible, state.appearsGlowing());
		submit(collector, poseStack, mark, state.boundingBoxHeight, state.lightCoords);
	}

	public static void submit(SubmitNodeCollector collector, PoseStack poseStack, MarkDisplay mark, float boundingBoxHeight, int lightCoords) {
		if (mark.type() == MarkType.NONE) { return; }
		Identifier texture = textureCash.get(mark.type());
		if (texture == null) { return; }
		poseStack.pushPose();
		try {
			poseStack.translate(0.0F, boundingBoxHeight + 0.6F, 0.0F);
			poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
			poseStack.mulPose(Axis.YP.rotationDegrees(mark.yaw()));
			poseStack.scale(mark.scale(), mark.scale(), mark.scale());
			if (mark.rotate()) { poseStack.mulPose(Axis.YP.rotationDegrees(mark.rotation())); }
			if (mark.is3d()) {
				poseStack.pushPose();
				// 旧三维分支在基础翻转后再翻 X 一次 模型才正立且朝向和自转方向与原版一致
				poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
				boolean rendered;
				try {
					rendered = MarkModelCompat.submit(collector, poseStack, mark.type(), modelCash.get(mark.type()),
							texture, mark.color(), mark.alpha(), lightCoords);
				} finally {
					poseStack.popPose();
				}
				if (rendered) { return; }
			}
			// 模型缺失或烘焙失败仍画二维图标 不让整枚标记消失
			poseStack.translate(-0.5F, 0.0F, 0.0F);
			RenderType renderType;
			if (!mark.invisible()) {
				renderType = RenderTypes.entityCutout(texture);
			} else {
				renderType = mark.glowing() ? RenderTypes.outline(texture) : RenderTypes.entityTranslucent(texture);
			}
			float red = (mark.color() >> 16 & 255) / 255.0F;
			float green = (mark.color() >> 8 & 255) / 255.0F;
			float blue = (mark.color() & 255) / 255.0F;
			RecordedGeometry geometry = new RecordedGeometry();
			renderer.render(texture, poseStack, geometry.getBuffer(renderType), lightCoords, OverlayTexture.NO_OVERLAY,
					red, green, blue, mark.alpha());
			geometry.submit(collector);
		} finally {
			poseStack.popPose();
		}
	}

	public record MarkDisplay(MarkType type, int color, float alpha, float scale, float yaw, float rotation,
							  boolean rotate, boolean is3d, boolean invisible, boolean glowing) {
	}

}
