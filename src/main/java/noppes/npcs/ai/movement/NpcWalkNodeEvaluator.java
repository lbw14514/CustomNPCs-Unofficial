package noppes.npcs.ai.movement;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.jetbrains.annotations.NotNull;

public class NpcWalkNodeEvaluator extends WalkNodeEvaluator {

   public @NotNull PathType getCachedBlockType(int x, int y, int z) {
      return super.getCachedPathType(x, y, z);
   }

   @Override
   public void done() {
      // 26.1 的 done 会清空上下文 但 NpcGroundPathNavigator 寻路结束后仍会查方块路径类型 这里保留上下文
      PathfindingContext context = this.currentContext;
      Mob mob = this.mob;
      super.done();
      this.currentContext = context;
      this.mob = mob;
   }

}
