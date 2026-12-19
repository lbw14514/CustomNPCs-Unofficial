package noppes.npcs.mixin.world.entity.ai.goal;

import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.EnumSet;
import java.util.Map;

@Mixin(value = GoalSelector.class, priority = 502)
public interface IGoalSelectorMixin {

    // 26.1 每 tick 都会选目标 旧节奏改成 1 兼容扫描间隔
    default int getNewGoalRate() { return 1; }

    @Accessor Map<Goal.Flag, WrappedGoal> getLockedFlags();

    @Accessor EnumSet<Goal.Flag> getDisabledFlags();

}
