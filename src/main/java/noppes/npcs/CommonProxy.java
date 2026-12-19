package noppes.npcs;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.RecipeBook;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.client.model.animation.AnimationConfig;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.entity.EntityNPCInterface;

import javax.annotation.Nullable;
import java.util.*;

public class CommonProxy {

   public void load() { }

   public void postload() { }

   public void openGui(Player player, Object guiscreen) { }

   public void openGui(EntityNPCInterface npc, EnumGuiType gui, @Nullable FriendlyByteBuf buffer) { }

   public void spawnParticle(LivingEntity player, String string, Object... ob) { }

   public @Nullable Player getPlayer() { return null; }

   public void spawnParticle(ParticleOptions type, double x, double y, double z, double motionX, double motionY, double motionZ, float scale) { }

   // New from Unofficial (BetaZavr)
   public String getTranslateLanguage(Player player) {
      String lang = getLanguage(player);
      if (lang.contains("_")) { lang = lang.substring(0, lang.indexOf("_")); }
      return lang;
   }

   public String getLanguage(Player entity) {
      if (entity instanceof ServerPlayer player) { return player.getLanguage(); }
      return "en_en";
   }

   public void init() { }

   public void updateKeys() { }

   public void loadAnimationModel(AnimationConfig animationConfig) { }

   public void createAllFiles(ICustomElement customElement) {
      if (customElement instanceof Block) { NoppesUtilServer.createAllBlockFiles(customElement); }
      if (customElement instanceof Item) { NoppesUtilServer.createAllItemFiles(customElement); }
   }

   public void playSound(SoundSource category, String sound, double x, double y, double z, float volume, float pitch, boolean streaming, boolean looping) {  }

   public void stopSound(int category, String sound) { }

   public @Nullable Level overworld() {
      if (CustomNpcs.Server != null) { return CustomNpcs.Server.overworld(); }
      return null;
   }

   public RecipeManager getRecipeManager() {
      if (CustomNpcs.Server != null) { return CustomNpcs.Server.getRecipeManager(); }
      return null;
   }

   public void syncRecipeManager() {
      // 2026-12-19 26.1 RecipeManager 改为 RecipeMap/RecipeDisplay 旧配方表混入访问器已不存在，ClientProxy 也停用了自定义配方书注入，这里保持空实现；注意 mixins.customnpcs.json 里两个旧混入仍注册，需另行处理
   }

   protected void syncRecipe(RecipeBook book) {
      // 26.1 RecipeBook 不再保存配方列表，只保留页签开关，旧 known/highlight/add 全部移除，这里保持空实现
   }

   public @Nullable Level getOverWorld() {
      if (CustomNpcs.Server != null) { return CustomNpcs.Server.getLevel(Level.OVERWORLD); }
      return null;
   }

   public boolean hasConnection() { return CustomNpcs.Server != null; }

}
