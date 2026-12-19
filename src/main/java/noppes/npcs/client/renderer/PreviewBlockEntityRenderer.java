package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * 26.1 方块实体渲染拆成提取状态再提交，建筑预览没有真实方块实体，只能把蓝图 NBT 还原成临时实例走同一条路径。
 */
public final class PreviewBlockEntityRenderer {

    private PreviewBlockEntityRenderer() {
    }

    public static boolean submit(Level level, @Nullable CompoundTag tag, BlockState state, BlockPos pos, PoseStack poseStack,
                                 SubmitNodeCollector collector, CameraRenderState camera, float partialTick, int light) {
        BlockEntity blockEntity = null;
        if (tag != null && tag.contains("id")) {
            Identifier id = Identifier.tryParse(tag.getStringOr("id", ""));
            BlockEntityType<?> type = id == null ? null : BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(id);
            // 先确认注册类型存在且和方块状态匹配 免得 loadStatic 对每个坏条目刷错误日志
            if (type != null && type.isValid(state)) {
                blockEntity = BlockEntity.loadStatic(pos, state, tag, level.registryAccess());
            }
        }
        if (blockEntity == null && state.getBlock() instanceof EntityBlock entityBlock) {
            // 蓝图没存方块实体数据时退回默认实例 至少保留告示牌木板 箱子等本体
            blockEntity = entityBlock.newBlockEntity(pos, state);
        }
        if (blockEntity == null) {
            return false;
        }
        return submit(level, blockEntity, poseStack, collector, camera, partialTick, light);
    }

    private static <E extends BlockEntity, S extends BlockEntityRenderState> boolean submit(Level level, E blockEntity, PoseStack poseStack,
                                                                                           SubmitNodeCollector collector, CameraRenderState camera, float partialTick, int light) {
        BlockEntityRenderDispatcher dispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
        BlockEntityRenderer<E, S> renderer = dispatcher.getRenderer(blockEntity);
        if (renderer == null) {
            return false;
        }
        // 箱子朝向 床组合 横幅摆动都按所在世界状态取值 预览只能用当前客户端世界
        blockEntity.setLevel(level);
        S state = renderer.createRenderState();
        renderer.extractRenderState(blockEntity, state, partialTick, camera.pos, null);
        // 基础方块预览固定全亮 附加模型也保持同一亮度
        state.lightCoords = light;
        renderer.submit(state, poseStack, collector, camera);
        return true;
    }
}
