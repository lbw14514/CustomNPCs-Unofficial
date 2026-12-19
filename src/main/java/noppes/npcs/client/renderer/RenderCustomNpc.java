package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.client.layer.LayerGlow;
import noppes.npcs.client.layer.LayerHeadwear;
import noppes.npcs.client.layer.LayerNpcCloak;
import noppes.npcs.client.layer.LayerNpcElytra;
import noppes.npcs.client.layer.LayerParts;
import noppes.npcs.client.compat.OverheadDisplayCompat;
import noppes.npcs.constants.BodyPart;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.client.util.PoseStackCompat;
import noppes.npcs.shared.common.util.LogWriter;

import javax.annotation.Nullable;

/**
 * 26.1 仍保留两个类型参数以兼容外部 RenderCustomNpc<?, ?> 引用，
 * 状态固定为 NpcRenderState，模型参数必须消费该状态。
 */
@SuppressWarnings("rawtypes")
public class RenderCustomNpc<T extends EntityCustomNpc, M extends HumanoidModel<RenderNPCInterface.NpcRenderState>>
		extends RenderNPCInterface<T, M> {

	private @Nullable T npc;
	public M npcModel;
	public Model otherModel;
	public HumanoidArmorLayer<NpcRenderState, M, HumanoidModel<NpcRenderState>> armorLayer;
	public List npcLayers = new ArrayList<>();

	public RenderCustomNpc(Context manager, M model) {
		super(manager, model, 0.5F);
		npcModel = model;
		addLayer(new CustomHeadLayer<NpcRenderState, M>(this, manager.getModelSet(), manager.getPlayerSkinRenderCache()));
		addLayer(new ItemInHandLayer<NpcRenderState, M>(this));
		ArmorModelSet<HumanoidModel<NpcRenderState>> armorModels = ArmorModelSet.bake(
				ModelLayers.PLAYER_ARMOR, manager.getModelSet(), HumanoidModel<NpcRenderState>::new);
		armorLayer = new HumanoidArmorLayer<NpcRenderState, M, HumanoidModel<NpcRenderState>>(
				this, armorModels, manager.getEquipmentRenderer());
		addLayer(armorLayer);
		// 26.1 自定义层已迁移为提交节点 这里重新挂回渲染器
		addLayer(new LayerHeadwear<>(this));
		addLayer(new LayerNpcCloak<>(this));
		addLayer(new LayerNpcElytra<>(manager, this));
		addLayer(new LayerParts<>(this));
		addLayer(new LayerGlow<>(this));
	}

	@Override
	public void extractRenderState(T npcIn, NpcRenderState state, float partialTicks) {
		super.extractRenderState(npcIn, state, partialTicks);
		npc = npcIn;
		state.rightArmPose = getPose(npcIn, npcIn.getMainHandItem());
		state.leftArmPose = getPose(npcIn, npcIn.getOffhandItem());
		Player player = Minecraft.getInstance().player;
		if (CustomNpcs.EnableInvisibleNpcs && CustomNpcs.InvisibilityAlgorithm > 0 && player != null
				&& !npcIn.display.isVisibleTo(player) && !player.isSpectator()
				&& player.getMainHandItem().getItem() != CustomItems.wand) {
			state.hiddenForPlayer = true;
		}

		state.morphRenderer = null;
		state.morphState = null;
		state.morphSimpleRender = false;
		otherModel = null;
		LivingEntity entity = npcIn.modelData.getEntity(npcIn);
		if (entity != null) {
			EntityRenderer renderer = entityRenderDispatcher.getRenderer(entity);
			// 防止伪装目标仍指向本渲染器时无限提取
			if (renderer != this) {
				EntityRenderState otherState = renderer.createRenderState(entity, partialTicks);
				// 变形目标只借模型和姿态 头顶内容由 NPC 本体统一提交
				OverheadDisplayCompat.clearMorphState(otherState);
				otherState.nameTag = null;
				otherState.scoreText = null;
				otherState.leashStates = null;
				state.morphRenderer = renderer;
				state.morphState = otherState;
				state.morphSimpleRender = npcIn.modelData.simpleRender;
				if (renderer instanceof LivingEntityRenderer livingRenderer) {
					otherModel = livingRenderer.getModel();
				}
			}
		}
		if (state.morphState == null) {
			hideParts();
		}
	}

	void hideParts() {
		if (npc == null) {
			return;
		}
		ModelData data = ModelData.get(npc);
		npcModel.leftLeg.visible = !data.hiddenParts.contains(BodyPart.LEFT_LEG);
		npcModel.rightLeg.visible = !data.hiddenParts.contains(BodyPart.RIGHT_LEG);
		npcModel.leftArm.visible = !data.hiddenParts.contains(BodyPart.LEFT_ARM);
		npcModel.rightArm.visible = !data.hiddenParts.contains(BodyPart.RIGHT_ARM);
		npcModel.body.visible = !data.hiddenParts.contains(BodyPart.BODY);
		npcModel.head.visible = !data.hiddenParts.contains(BodyPart.HEAD);
		npcModel.hat.visible = !data.hiddenParts.contains(BodyPart.HEAD);
		if ((Object) npcModel instanceof PlayerModel playerModel) {
			playerModel.jacket.visible = !data.hiddenParts.contains(BodyPart.BODY);
			playerModel.leftSleeve.visible = !data.hiddenParts.contains(BodyPart.LEFT_ARM);
			playerModel.rightSleeve.visible = !data.hiddenParts.contains(BodyPart.RIGHT_ARM);
			playerModel.leftPants.visible = !data.hiddenParts.contains(BodyPart.LEFT_LEG);
			playerModel.rightPants.visible = !data.hiddenParts.contains(BodyPart.RIGHT_LEG);
		}
	}

	@Override
	public void submit(NpcRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
		if (state.morphRenderer == null || state.morphState == null) {
			super.submit(state, poseStack, submitNodeCollector, camera);
			return;
		}
		EntityNPCInterface npcIn = state.npc;
		if (npcIn == null || state.hideDeadBody || state.hiddenForPlayer) {
			return;
		}
		int stackSize = PoseStackCompat.depth(poseStack);
		try {
			currentNpc = npcIn;
			poseStack.pushPose();
			if (!state.morphSimpleRender) {
				// 26.1 有坑 原逻辑会替换模型并套用 NPC 外层姿态；这里直接提交目标实体完整状态，只补 NPC 缩放
				float size = npcIn.display.getSize() / 5.0F;
				poseStack.scale(size, size, size);
			}
			Vec3 offset = state.morphRenderer.getRenderOffset(state.morphState);
			poseStack.translate(offset.x, offset.y, offset.z);
			state.morphRenderer.submit(state.morphState, poseStack, submitNodeCollector, camera);
			poseStack.popPose();
			submitNameDisplay(state, poseStack, submitNodeCollector, camera);
			MarkRenderer.submit(submitNodeCollector, poseStack, state);
		} catch (Throwable throwable) {
			while (PoseStackCompat.depth(poseStack) > stackSize) {
				poseStack.popPose();
			}
			LogWriter.except(throwable);
		} finally {
			currentNpc = null;
		}
	}

	public ArmPose getPose(T npc, ItemStack item) {
		if (NoppesUtilServer.isItemStackNull(item)) {
			return ArmPose.EMPTY;
		} else {
			if (npc.getUseItemRemainingTicks() > 0) {
				ItemUseAnimation enumAction = item.getUseAnimation();
				if (enumAction == ItemUseAnimation.BLOCK) {
					return ArmPose.BLOCK;
				}
				if (enumAction == ItemUseAnimation.BOW) {
					return ArmPose.BOW_AND_ARROW;
				}
			}
			return ArmPose.ITEM;
		}
	}

}
