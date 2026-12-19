package noppes.npcs.client.compat;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.fluids.CustomFluid;
import noppes.npcs.fluids.CustomFluidType;
import org.joml.Vector3f;
import org.joml.Vector4f;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class FluidClientCompat {

    private FluidClientCompat() {}

    // 26.1 FluidType.initializeClient 已移除 客户端扩展改由该事件按流体类型实例注册
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        for (ICustomElement element : CustomBlocks.customfluid.values()) {
            if (!(element instanceof CustomFluid fluid)) { continue; }
            CustomFluidType type = fluid.getFluidType();
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
                    Vector3f color = type.getFogColor();
                    // 透明度沿用调用方给的值 旧版也只覆盖 RGB
                    fluidFogColor.set(color.x, color.y, color.z, fluidFogColor.w);
                }

                @Override
                public void modifyFogRender(Camera camera, FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
                    // 沿用旧版 RenderSystem 设置的 1~6 格浓雾距离
                    fogData.environmentalStart = 1.0F;
                    fogData.environmentalEnd = 6.0F;
                }
            }, type);
        }
    }
}
