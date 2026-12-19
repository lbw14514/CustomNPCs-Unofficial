package noppes.npcs;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil.FoundRectangle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.PortalForcer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class CustomTeleporter extends PortalForcer {

   private final float yRot;
   private final float xRot;
   private final Vec3 pos;

   public CustomTeleporter(ServerLevel level, Vec3 posIn, float yRotIn, float xRotIn) {
      super(level);
      pos = posIn;
      yRot = yRotIn;
      xRot = xRotIn;
   }

   // 旧签名仅供旧调用方编译，26.1 的查找入口改为 findClosestPortalPosition
   @Deprecated
   public @NotNull Optional<FoundRectangle> findPortalAround(@NotNull BlockPos pos, boolean isNether, @NotNull WorldBorder border) {
      return Optional.empty();
   }

   @Override
   public Optional<BlockPos> findClosestPortalPosition(BlockPos approximateExitPos, boolean toNether, WorldBorder worldBorder) {
      return Optional.empty();
   }

   // 26.1 移除了 PortalInfo，改用 TeleportTransition；这里不再搜索或新建传送门，直接落到构造时指定的目标坐标
   public TeleportTransition getPortalInfo(Entity entity, ServerLevel destLevel, Function<ServerLevel, TeleportTransition> defaultPortalInfo) {
      return new TeleportTransition(destLevel, pos, Vec3.ZERO, yRot, xRot, TeleportTransition.DO_NOTHING);
   }

   // 有坑：原版 PortalForcer 的找门/造门流程在 26.1 已被重写，这里只做目标坐标普通传送，切维度后的加载与音效需调用方自行确认
   public Entity teleport(Entity entity, ServerLevel destLevel) {
      return entity.teleport(getPortalInfo(entity, destLevel, null));
   }
}
