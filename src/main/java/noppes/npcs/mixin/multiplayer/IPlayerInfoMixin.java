package noppes.npcs.mixin.multiplayer;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;

import java.util.HashMap;
import java.util.Map;

@Mixin(value = PlayerInfo.class, priority = 502)
public interface IPlayerInfoMixin {

    // 26.1 PlayerInfo 改存 PlayerSkin 不再有纹理位置表 返回临时表避免旧皮肤重置路径写入崩溃
    default Map<MinecraftProfileTexture.Type, Identifier> getTextureLocations() {
        return new HashMap<>();
    }

}
