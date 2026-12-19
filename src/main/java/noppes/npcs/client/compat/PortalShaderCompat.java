package noppes.npcs.client.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import noppes.npcs.CustomNpcs;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class PortalShaderCompat {

    public static RenderPipeline pipelineFor(String name) {
        return CustomShaderCompat.portalPipelineFor(name);
    }

    // 借这个首次资源加载前的模组事件生成源码 不加入预编译列表 否则单个用户着色器失败会拖垮整次资源重载
    @SubscribeEvent
    public static void onRegisterRenderPipelines(RegisterRenderPipelinesEvent event) {
        CustomShaderCompat.prepare();
    }

    private PortalShaderCompat() {}
}
