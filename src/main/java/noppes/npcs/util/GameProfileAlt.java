package noppes.npcs.util;

import com.mojang.authlib.GameProfile;
import java.util.UUID;

import noppes.npcs.CustomNpcs;
import noppes.npcs.entity.EntityNPCInterface;

// 26.1 GameProfile 是 final record 不能继承 这里组合默认档案并按 NPC 当前状态生成快照
public class GameProfileAlt {

   private static final UUID id = UUID.fromString("c9c843f8-4cb1-4c82-aa61-e264291b7bd6");
   private final GameProfile defaultProfile;
   public EntityNPCInterface npc;

   public GameProfileAlt() {
      defaultProfile = new GameProfile(id, "[" + CustomNpcs.MODID + "]");
   }

   public String getName() {
      return this.npc == null ? defaultProfile.name() : this.npc.getName().getString();
   }

   public UUID getId() {
      return this.npc == null ? defaultProfile.id() : this.npc.getUUID();
   }

   public GameProfile getProfile() {
      return new GameProfile(getId(), getName());
   }

   public static boolean isAlt(GameProfile profile) {
      return profile != null && id.equals(profile.id());
   }

   public boolean isComplete() {
      return false;
   }

}
