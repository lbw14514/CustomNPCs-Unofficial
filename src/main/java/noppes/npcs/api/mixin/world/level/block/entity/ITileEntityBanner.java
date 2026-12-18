package noppes.npcs.api.mixin.world.level.block.entity;

import net.minecraft.resources.Identifier;

public interface ITileEntityBanner {

    int npcs$getFactionId();

    void npcs$setFactionId(int newFactionId);

    Identifier npcs$getResourceFlag();

    @SuppressWarnings("unused")
    void npcs$setResourceFlag(Identifier newFactionId);

}
