package noppes.npcs.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;

public class ModelNpcElytra<T extends LivingEntity> extends EntityModel<HumanoidRenderState> {

    private final ModelPart rightWing;
    private final ModelPart leftWing;

    public ModelNpcElytra(ModelPart root) {
        super(root);
        leftWing = root.getChild("left_wing");
        rightWing = root.getChild("right_wing");
    }

    // 26.1 鞘翅姿态直接取 HumanoidRenderState.elytraRot* 不再保存实体引用做平滑
    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        this.leftWing.y = state.isCrouching ? 3.0F : 0.0F;
        this.leftWing.xRot = state.elytraRotX;
        this.leftWing.yRot = state.elytraRotY;
        this.leftWing.zRot = state.elytraRotZ;
        this.rightWing.yRot = -this.leftWing.yRot;
        this.rightWing.y = this.leftWing.y;
        this.rightWing.xRot = this.leftWing.xRot;
        this.rightWing.zRot = -this.leftWing.zRot;
    }
}
