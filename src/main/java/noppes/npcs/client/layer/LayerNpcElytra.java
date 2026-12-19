package noppes.npcs.client.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import noppes.npcs.client.model.ModelNpcElytra;
import noppes.npcs.client.model.ModelNpcPlayer;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;

public class LayerNpcElytra<T extends EntityNPCInterface, M extends HumanoidModel<? super RenderNPCInterface.NpcRenderState>> extends LayerInterface<T, M> {

    private static final Identifier WINGS_LOCATION = Identifier.parse("textures/entity/elytra.png");
    private final ModelNpcElytra<T> elytraModel;

    public LayerNpcElytra(Context manager, RenderLayerParent<RenderNPCInterface.NpcRenderState, M> render) {
        super(render);
        elytraModel = new ModelNpcElytra<>(manager.bakeLayer(ModelLayers.ELYTRA));
    }

    @Override
    public void submitLayer(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, RenderNPCInterface.NpcRenderState state, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        EntityCustomNpc entity = (EntityCustomNpc)this.npc;
        ItemStack itemstack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!shouldRender(itemstack, entity)) { return; }
        Identifier texture;
        if (entity.display.getCapeTexture() != null && !entity.display.getCapeTexture().isEmpty() && base instanceof ModelNpcPlayer) {
            texture = Identifier.parse(entity.display.getCapeTexture());
        } else {
            texture = getElytraTexture(itemstack, entity);
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.125F);
        // 26.1 鞘翅旋转由 HumanoidRenderState.elytraRot* 提供 模型与渲染状态一并提交
        submitNodeCollector.submitModel(this.elytraModel, state, poseStack, RenderTypes.armorCutoutNoCull(texture),
                lightCoords, OverlayTexture.NO_OVERLAY, state.modelTint, null, state.outlineColor, null);
        if (itemstack.hasFoil()) {
            submitNodeCollector.order(1).submitModel(this.elytraModel, state, poseStack, RenderTypes.armorEntityGlint(),
                    lightCoords, OverlayTexture.NO_OVERLAY, state.modelTint, null, state.outlineColor, null);
        }
        poseStack.popPose();
    }

    public boolean shouldRender(ItemStack stack, EntityCustomNpc entity) {
        return stack.getItem() == Items.ELYTRA;
    }

    public Identifier getElytraTexture(ItemStack stack, EntityCustomNpc entity) {
        return WINGS_LOCATION;
    }

    @Override
    public void rotate(PoseStack matrixStack, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) { }

}
