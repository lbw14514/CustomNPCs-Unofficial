package noppes.npcs.client.model;

import net.minecraft.client.model.geom.ModelPart;
import noppes.npcs.entity.EntityNPCInterface;

public class ModelPlayer64x32<T extends EntityNPCInterface> extends ModelNpcPlayer {

   public ModelPlayer64x32(ModelPart part) {
      super(part, false);
   }

}
