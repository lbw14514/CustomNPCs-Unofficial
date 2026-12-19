package noppes.npcs.api.wrapper;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.dimension.DimensionType;
import noppes.npcs.api.IDimension;

public class DimensionWrapper implements IDimension {

   private final Identifier id;
   private final DimensionType type;

   public DimensionWrapper(Identifier idIn, DimensionType typeIn) {
      id = idIn;
      type = typeIn;
   }

   @Override
   public String getId() {
      return id.toString();
   }

   @Override
   public String getEffectsLocation() {
      // 26.1 维度类型去掉了 effects 标识符 只剩 skybox 枚举 这里退化为返回其序列化名
      return type.skybox().getSerializedName();
   }

}
