package noppes.npcs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import noppes.npcs.client.layer.LayerDragonModel;
import noppes.npcs.client.model.ModelNpcDragon;
import noppes.npcs.entity.EntityNPCInterface;
import org.jetbrains.annotations.NotNull;

public class RenderNpcDragon<T extends EntityNPCInterface, M extends ModelNpcDragon<?>> extends RenderNPCInterface<T, M>{

	public RenderNpcDragon(EntityRendererProvider.Context manager, M model, float f) {
		super(manager, model, f);
		// 26.1 龙的叠画由自定义几何层完成 模型本身只剩空根
		addLayer(new LayerDragonModel<>(this, this::getTextureLocation));
	}

	@Override
    protected void scale(@NotNull T npc, PoseStack matrixScale, float f){
		matrixScale.translate(0, 0, 0.6f / 5 * npc.display.getSize());
    	super.scale(npc, matrixScale, f);
    }
}
