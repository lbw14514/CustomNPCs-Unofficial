package noppes.npcs.mixin.network.syncher;

import com.google.common.collect.Lists;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import noppes.npcs.client.ISynchedEntityData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = SynchedEntityData.class, priority = 498)
public class SynchedEntityDataMixin implements ISynchedEntityData {

   @Final @Shadow private DataItem<?>[] itemsById;

   @Nullable
   @SuppressWarnings({"unchecked", "rawtypes"})
   public <T> List<DataItem<T>> cnpcs$getAll() {
      List<DataItem<T>> list = null;
      for (DataItem<?> dataitem : itemsById) {
         if (dataitem == null) { continue; }
         if (list == null) {
            list = Lists.newArrayList();
         }
         // EntityUtil 仍按旧 DataItem.getValue() 返回 DataValue 的约定解包
         list.add(new DataItem(dataitem.getAccessor(), dataitem.value()));
      }
      return list;
   }

}
