package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.entity.EntityProjectile;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;


@OnlyIn(Dist.CLIENT)
public class RenderProjectile<T extends EntityProjectile> extends EntityRenderer<T, RenderProjectile.ProjectileRenderState> {
	

	public boolean renderWithColor = true;
	private static final Identifier ARROW_TEXTURES = Identifier.parse("textures/entity/projectiles/arrow.png");
	private static final Identifier field_110798_h = Identifier.parse("textures/misc/enchanted_item_glint.png");

	public RenderProjectile(EntityRendererProvider.Context manager) {
		super(manager);
	}

	// 26.1 投掷物渲染改为先提取状态再提交 模型和动画所需数值都在这里一次取完
	public static class ProjectileRenderState extends EntityRenderState {
		public final ItemStackRenderState itemState = new ItemStackRenderState();
		public boolean arrow;
		public boolean is3D;
		public float scale = 1.0F;
		public float yRotLerp;
		public float xRotLerp;
		public float arrowShake;
	}

	@Override
	public ProjectileRenderState createRenderState() {
		return new ProjectileRenderState();
	}

	@Override
	public void extractRenderState(T projectile, ProjectileRenderState state, float partialTicks) {
		super.extractRenderState(projectile, state, partialTicks);
		state.arrow = projectile.isArrow();
		state.is3D = projectile.is3D();
		state.scale = (float)projectile.getSize() / 10.0F;
		state.yRotLerp = Mth.lerp(partialTicks, projectile.yRotO, projectile.getYRot());
		state.xRotLerp = Mth.lerp(partialTicks, projectile.xRotO, projectile.getXRot());
		state.arrowShake = (float)projectile.arrowShake - partialTicks;
		resolveItem(projectile, state, projectile.getItemDisplay());
	}

	private void resolveItem(T projectile, ProjectileRenderState state, ItemStack item) {
		state.itemState.clear();
		if (state.arrow) { return; }
		ItemModelResolver resolver = Minecraft.getInstance().getItemModelResolver();
		if (!state.is3D) {
			try {
				resolver.updateForNonLiving(state.itemState, item, ItemDisplayContext.GROUND, projectile);
			} catch (Throwable ignored) {
				resolver.updateForNonLiving(state.itemState, new ItemStack(Blocks.DIRT), ItemDisplayContext.GROUND, projectile);
			}
			return;
		}
		// 旧代码在渲染时依次尝试第三人称与 NONE 这里改在提取阶段解析 失败同样退回泥土
		for (ItemDisplayContext context : new ItemDisplayContext[]{ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.NONE}) {
			try {
				resolver.updateForNonLiving(state.itemState, item, context, projectile);
				return;
			} catch (Throwable ignored) {
			}
		}
		resolver.updateForNonLiving(state.itemState, new ItemStack(Blocks.DIRT), ItemDisplayContext.GROUND, projectile);
	}

	@Override
	public void submit(ProjectileRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.scale(state.scale, state.scale, state.scale);
		if (state.arrow) {
			poseStack.mulPose(Axis.YP.rotationDegrees(state.yRotLerp - 90.0F));
			poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRotLerp));
			if (state.arrowShake > 0.0F) {
				float f10 = -Mth.sin(state.arrowShake * 3.0F) * state.arrowShake;
				poseStack.mulPose(Axis.ZP.rotationDegrees(f10));
			}
			poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
			poseStack.scale(0.05625F, 0.05625F, 0.05625F);
			poseStack.translate(-4.0D, 0.0D, 0.0D);
			this.submitArrow(poseStack, submitNodeCollector, state.lightCoords);
		} else if (state.is3D) {
			poseStack.mulPose(Axis.YP.rotationDegrees(state.yRotLerp - 180.0F));
			poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRotLerp));
			poseStack.translate(0, -0.125f, 0.25f);
			// 26.1 RenderShape.ENTITYBLOCK_ANIMATED 被移除 改用物品模型状态里的 isAnimated 判断动态模型 有坑
			if (state.itemState.isAnimated()) {
				poseStack.translate(0.0F, 0.1875F, -0.3125F);
				poseStack.mulPose(Axis.XP.rotationDegrees(20.0F));
				poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
				float f8 = 0.375F;
				poseStack.scale(-f8, -f8, f8);
			}
			state.itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		} else {
			poseStack.scale(0.5F, 0.5F, 0.5F);
			poseStack.mulPose(camera.orientation);
			poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
			state.itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
		poseStack.popPose();
	}

	private void submitArrow(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLightIn) {
		submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(this.getTextureLocation()), (pose, vertexConsumer) -> {
			PoseStack local = new PoseStack();
			local.last().set(pose);
			Matrix4f matrix4f = local.last().pose();
			Matrix3f matrix3f = local.last().normal();
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, -2, -2, 0.0F, 0.15625F, -1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, -2, 2, 0.15625F, 0.15625F, -1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, 2, 2, 0.15625F, 0.3125F, -1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, 2, -2, 0.0F, 0.3125F, -1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, 2, -2, 0.0F, 0.15625F, 1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, 2, 2, 0.15625F, 0.15625F, 1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, -2, 2, 0.15625F, 0.3125F, 1, 0, 0, packedLightIn);
			this.drawVertex(matrix4f, matrix3f, vertexConsumer, -7, -2, -2, 0.0F, 0.3125F, 1, 0, 0, packedLightIn);
			for (int j = 0; j < 4; ++j) {
				local.mulPose(Axis.XP.rotationDegrees(90.0F));
				this.drawVertex(matrix4f, matrix3f, vertexConsumer, -8, -2, 0, 0.0F, 0.0F, 0, 1, 0, packedLightIn);
				this.drawVertex(matrix4f, matrix3f, vertexConsumer, 8, -2, 0, 0.5F, 0.0F, 0, 1, 0, packedLightIn);
				this.drawVertex(matrix4f, matrix3f, vertexConsumer, 8, 2, 0, 0.5F, 0.15625F, 0, 1, 0, packedLightIn);
				this.drawVertex(matrix4f, matrix3f, vertexConsumer, -8, 2, 0, 0.0F, 0.15625F, 0, 1, 0, packedLightIn);
			}
		});
	}

	protected Identifier func_110779_a(EntityProjectile projectile) {
		return projectile.isArrow() ? ARROW_TEXTURES : TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public Identifier getTextureLocation(ProjectileRenderState state) {
		return state.arrow ? ARROW_TEXTURES : TextureAtlas.LOCATION_BLOCKS;
	}

	public Identifier getTextureLocation(T par1Entity) {
		return par1Entity.isArrow() ? ARROW_TEXTURES : TextureAtlas.LOCATION_BLOCKS;
	}

	private Identifier getTextureLocation() {
		return ARROW_TEXTURES;
	}

	public void drawVertex(Matrix4f matrix, Matrix3f normals, VertexConsumer vertexBuilder, int offsetX, int offsetY, int offsetZ, float textureX, float textureY, int p_229039_9_, int p_229039_10_, int p_229039_11_, int packedLightIn) {
		Vector3f normal = new Vector3f((float)p_229039_9_, (float)p_229039_11_, (float)p_229039_10_).mul(normals);
		if (normal.lengthSquared() > 0.0F) { normal.normalize(); }
		vertexBuilder.addVertex(matrix, (float)offsetX, (float)offsetY, (float)offsetZ).setColor(255, 255, 255, 255).setUv(textureX, textureY).setOverlay(OverlayTexture.NO_OVERLAY).setLight(packedLightIn).setNormal(normal.x, normal.y, normal.z);
	}
}
