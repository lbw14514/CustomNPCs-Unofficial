package noppes.npcs.client.util;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;

import java.util.Map;
import java.util.UUID;

// 26.1 authlib 的 MinecraftTexturesPayload 已是 final record，不能再继承，改为独立 Gson 映射对象
public class CustomTexturesPayload {

    public long timestamp;
    public UUID profileId;
    public String profileName;
    public boolean isPublic;
    public Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> textures;

    public long getTimestamp() { return timestamp; }

    public UUID getProfileId() { return profileId; }

    public String getProfileName() { return profileName; }

    public boolean isPublic() { return isPublic; }

    public Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> getTextures() { return textures; }

}
