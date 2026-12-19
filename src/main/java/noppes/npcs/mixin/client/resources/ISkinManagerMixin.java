package noppes.npcs.mixin.client.resources;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.SkinManager;
import org.spongepowered.asm.mixin.Mixin;

import java.io.File;

@Mixin(value = SkinManager.class, priority = 502)
public interface ISkinManagerMixin {

    // 26.1 SkinManager 不再保留目录字段 按原版 assets/skins 默认布局返回缓存目录
    default File getSkinsDirectory() {
        return new File(Minecraft.getInstance().gameDirectory, "assets/skins");
    }

}
