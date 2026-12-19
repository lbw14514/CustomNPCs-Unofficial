package noppes.npcs.client.resources.model;

import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.custom.CustomCauldronBlock;

import java.util.List;

// 26.1 方块模型拆成 BlockStateModel 与 BlockModel 旧 BakedModel 已移除 炼药锅液面染色改走方块着色源
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class CustomCauldronBakedModel {

    @SubscribeEvent
    public static void onRegisterBlockTintSources(RegisterColorHandlersEvent.BlockTintSources event) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof CustomCauldronBlock cauldron) {
                // 原包装模型只给 tintindex 0 的液面染自定义流体颜色 原样传 ARGB 给新着色管线
                event.register(List.of(BlockTintSources.constant(cauldron.getFluid().getFluidType().getTintColor())), block);
            }
        }
    }
}
