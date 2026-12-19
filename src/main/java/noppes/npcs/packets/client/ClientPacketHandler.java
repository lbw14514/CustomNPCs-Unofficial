package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.handler.data.IQuest;
import noppes.npcs.client.gui.GuiAchievement;
import noppes.npcs.client.gui.custom.GuiCustom;
import noppes.npcs.client.gui.player.GuiOpenCase;
import noppes.npcs.client.gui.select.SubGuiSoundSelection;
import noppes.npcs.controllers.PhysicsHelper;
import noppes.npcs.controllers.QuestController;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.shared.client.gui.components.custom.GuiCreationNewParts;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.StackNbt;

// 2026-12-19 26.1 专用服务端不能链接 net.minecraft.client.* 的包类 处理逻辑隔离在这里 只由客户端收到包时调用
public final class ClientPacketHandler {
   private ClientPacketHandler() {}

   public static void handleAchievement(PacketAchievement msg) {
CustomNpcs.debugData.start("Packets");
      Minecraft minecraft = Minecraft.getInstance();
      MutableComponent showTitle = Component.empty().append(msg.title);
      MutableComponent showMessage = Component.empty().append(msg.message);
      // has quest
      if (msg.compound.contains("questID") && msg.compound.getIntOr("questID", 0) >= 0) {
         IQuest quest = QuestController.instance.get(msg.compound.getIntOr("questID", 0));
         if (quest == null) {
            CustomNpcs.debugData.end("Packets");
            return;
         }
         showTitle = Component.translatable("quest.name")
                 .append(Component.literal(": "))
                 .append(quest.getTitle());
         int[] pr = msg.compound.getIntArray("Progress").orElse(new int[0]);
         if (msg.compound.getStringOr("Type", "").equalsIgnoreCase("craft")) {
            ItemStack item = StackNbt.load(msg.compound.getCompoundOrEmpty("Item"));
            showMessage = (MutableComponent) item.getDisplayName();
         } else {
            showMessage = Component.translatable(msg.compound.getStringOr("TargetName", ""));
         }
         if (pr[0] >= pr[1]) { // is complete
            showMessage.append(Component.literal(" -"));
            showMessage.append(Component.translatable("quest.task." + msg.compound.getStringOr("Type", "") + ".0"));
         } else {
            showMessage.append(Component.literal(" = " + pr[0] + "/" + pr[1]));
         }
      }
      minecraft.getToastManager().addToast(new GuiAchievement(showTitle, showMessage, msg.type));
      CustomNpcs.debugData.end("Packets");
   }

   public static void handleParticle(PacketParticle msg) {
CustomNpcs.debugData.start("Packets");
      Level level = Minecraft.getInstance().level;
      if (level != null) {
         RandomSource rand = level.getRandom();
         if (msg.name.equals("heal")) {
            for(int k = 0; k < 6; ++k) {
               level.addParticle(net.minecraft.core.particles.SpellParticleOption.create(ParticleTypes.INSTANT_EFFECT, -1, 1.0F), msg.posX + (rand.nextDouble() - 0.5D) * (double)msg.width, msg.posY + rand.nextDouble() * (double)msg.height, msg.posZ + (rand.nextDouble() - 0.5D) * (double)msg.width, 0.0D, 0.0D, 0.0D);
               level.addParticle(net.minecraft.core.particles.SpellParticleOption.create(ParticleTypes.EFFECT, -1, 1.0F), msg.posX + (rand.nextDouble() - 0.5D) * (double)msg.width, msg.posY + rand.nextDouble() * (double)msg.height, msg.posZ + (rand.nextDouble() - 0.5D) * (double)msg.width, 0.0D, 0.0D, 0.0D);
            }
         }
      }
      CustomNpcs.debugData.end("Packets");
   }

   public static void handleGuiParts(PacketGuiParts msg) {
CustomNpcs.debugData.start("Packets");
      Entity entity = msg.player.level().getEntity(msg.id);
      if (Minecraft.getInstance().screen instanceof GuiCustom gui && entity instanceof EntityCustomNpc npc) {
         GuiCreationNewParts parts = new GuiCreationNewParts(gui, npc);
         gui.initCallback = () -> {
            gui.add(parts);
            parts.init();
         };
         gui.setGuiData(msg.data);
      }
      CustomNpcs.debugData.end("Packets");
   }

   public static void handleSoundGuiOpen(PacketSoundGUIOpen msg) {
CustomNpcs.debugData.start("Packets");
      try { Minecraft.getInstance().setScreen(new SubGuiSoundSelection(Minecraft.getInstance().screen, 0, null, "")); }
      catch (Exception e) { LogWriter.error(e); }
      CustomNpcs.debugData.end("Packets");
   }

   public static void handleUpdatePhysics(PacketUpdatePhysics msg) {
CustomNpcs.debugData.start("Packets");
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel w = minecraft.level;
      if (w != null) {
         Minecraft mc = Minecraft.getInstance();
         if (w.getEntity(msg.id) == null && msg.pkt != null && mc.getConnection() != null) {
            mc.getConnection().handleAddEntity(msg.pkt);
         }
         if (PhysicsHelper.Enabled) { PhysicsHelper.resetEntityPhysics(w, msg.id); }
      }
      CustomNpcs.debugData.end("Packets");
   }

   public static void handleOpenCase(PacketOpenCase msg) {
CustomNpcs.debugData.start("Packets");
        if (!msg.map.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new GuiOpenCase(mc.screen, msg.dealID, msg.map));
        }
        CustomNpcs.debugData.end("Packets");
   }

}
