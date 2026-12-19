package noppes.npcs.mixin.world.level.pathfinder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.Target;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

@Mixin(value = Path.class, priority = 502)
public interface IPathMixin {

    @Accessor List<Node> getNodes();

    @Accessor boolean getReached();

    @Accessor int getNextNodeIndex();

    @Mutable @Accessor void setNextNodeIndex(int newNextNodeIndex);

    @Accessor BlockPos getTarget();

    @Mutable @Accessor void setTarget(BlockPos newTarget);

    @Nullable @Accessor("debugData") Path.DebugData cnpcs$getDebugData();

    @Accessor("debugData") void cnpcs$setDebugData(@Nullable Path.DebugData data);

    // 26.1 搜索节点和占用集合移到可选 debugData 保留兼容读写 丢失调试快照不影响实际寻路
    default @Nullable Set<Target> getTargetNodes() {
        Path.DebugData data = cnpcs$getDebugData();
        return data == null ? null : data.targetNodes();
    }

    default void setTargetNodes(@Nullable Set<Target> newTargetNodes) {
        Path.DebugData data = cnpcs$getDebugData();
        Set<Target> targets = newTargetNodes == null ? Set.of() : newTargetNodes;
        if (data == null) {
            cnpcs$setDebugData(new Path.DebugData(new Node[0], new Node[0], targets));
        } else {
            cnpcs$setDebugData(new Path.DebugData(data.openSet(), data.closedSet(), targets));
        }
    }

    default Node[] getOpenSet() {
        Path.DebugData data = cnpcs$getDebugData();
        return data == null ? new Node[0] : data.openSet();
    }

    default void setOpenSet(Node[] newOpenSet) {
        Path.DebugData data = cnpcs$getDebugData();
        if (data == null) {
            cnpcs$setDebugData(new Path.DebugData(newOpenSet, new Node[0], Set.of()));
        } else {
            cnpcs$setDebugData(new Path.DebugData(newOpenSet, data.closedSet(), data.targetNodes()));
        }
    }

    default Node[] getClosedSet() {
        Path.DebugData data = cnpcs$getDebugData();
        return data == null ? new Node[0] : data.closedSet();
    }

    default void setClosedSet(Node[] newClosedSet) {
        Path.DebugData data = cnpcs$getDebugData();
        if (data == null) {
            cnpcs$setDebugData(new Path.DebugData(new Node[0], newClosedSet, Set.of()));
        } else {
            cnpcs$setDebugData(new Path.DebugData(data.openSet(), newClosedSet, data.targetNodes()));
        }
    }

}
