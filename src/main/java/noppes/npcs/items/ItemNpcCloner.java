package noppes.npcs.items;

import noppes.npcs.util.NbtCompat;

import noppes.npcs.util.StackNbt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.client.NoppesUtil;
import noppes.npcs.client.gui.GuiNpcMobSpawnerAdd;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.ServerCloneController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketCloneSet;
import noppes.npcs.packets.server.SPacketGuiOpen;
import noppes.npcs.packets.server.SPacketToolMobSpawner;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemNpcCloner extends Item implements INPCToolItem {

   public ItemNpcCloner() {
      super((new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcmobcloner")))).stacksTo(1));
   }

   @Override
   public @Nonnull InteractionResult useOn(UseOnContext context) {
      if (context.getLevel().isClientSide() && context.getPlayer() != null) {
         Player player = context.getPlayer();
         PlayerData data = PlayerData.get(player);
         boolean summon = false;
         ItemStack stackCloner = player.getMainHandItem();
         if (data.overlay.isPressedShift()) {
            CompoundTag nbt = StackNbt.getTag(stackCloner);
            if (nbt != null && nbt.contains("Settings")) {
               CompoundTag nbtData = nbt.getCompoundOrEmpty("Settings");
               if (nbtData.getBooleanOr("isServerClone", false)) {
                  Packets.sendServer(new SPacketToolMobSpawner(true, false, context.getClickedPos().above(),
                          nbtData.getStringOr("Name", ""), nbtData.getIntOr("Tab", 0), new CompoundTag()));
               } else {
                  Packets.sendServer(new SPacketToolMobSpawner(false, false,
                       context.getClickedPos().above(), "", -1, nbtData.getCompoundOrEmpty("EntityNBT")));
               }
               summon = true;
            }
         }
         if (!summon) {
            Entity rayTraceEntity = Util.instance.getLookEntity(player, 4.0d, false);
            if (rayTraceEntity instanceof EntityNPCInterface) {
               CompoundTag compound = new CompoundTag();
               if (!NbtCompat.save(rayTraceEntity, compound)) { return InteractionResult.FAIL; }
               ServerCloneController.Instance.cleanTags(compound);
               try {
                  Packets.sendServer(new SPacketCloneSet(compound));
                  NoppesUtil.openGUI(player, new GuiNpcMobSpawnerAdd(compound));
               } catch (Exception e) { LogWriter.error("Error send data:", e); }
               return InteractionResult.FAIL;
            }
            Packets.sendServer(new SPacketGuiOpen(EnumGuiType.MobSpawner, context.getClickedPos().above()));
         }
      }
      return InteractionResult.SUCCESS;
   }

   // New from Unofficial (BetaZavr)
   @OnlyIn(Dist.CLIENT)
   @Override
   public void appendHoverText(@Nonnull ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> list, @Nonnull TooltipFlag flagIn) {
      list.accept(Component.translatable("info.item.cloner"));
      CompoundTag nbt = StackNbt.getTag(stack);
      if (nbt == null || !nbt.contains("Settings")) {
         list.accept(Component.translatable("info.item.cloner.empty.0"));
         list.accept(Component.translatable("info.item.cloner.empty.1"));
      } else {
         list.accept(Component.translatable("info.item.cloner.set.0", nbt.getCompoundOrEmpty("Settings").getStringOr("Name", "")));
         list.accept(Component.translatable("info.item.cloner.set.1"));
      }
   }

   @OnlyIn(Dist.CLIENT)
   @Override
   public boolean isFoil(@Nonnull ItemStack stack) {
      CompoundTag nbt = StackNbt.getTag(stack);
      return super.isFoil(stack) || (nbt != null && nbt.contains("Settings") &&
              !nbt.getCompoundOrEmpty("Settings").getStringOr("Name", "").isEmpty());
   }

}
