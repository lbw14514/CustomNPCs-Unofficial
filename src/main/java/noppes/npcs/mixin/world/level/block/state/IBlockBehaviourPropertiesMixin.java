package noppes.npcs.mixin.world.level.block.state;

import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Optional;

@Mixin(value = BlockBehaviour.Properties.class, priority = 502)
public interface IBlockBehaviourPropertiesMixin {

    // 26.1 掉落表改 Optional<ResourceKey<LootTable>> 转接公共 overrideLootTable
    default void setDrops(Identifier newResourceLocation) {
        ((BlockBehaviour.Properties) (Object) this).overrideLootTable(
                Optional.of(ResourceKey.create(Registries.LOOT_TABLE, newResourceLocation)));
    }

}
