package noppes.npcs.items;

import noppes.npcs.util.NbtCompat;

import noppes.npcs.util.StackNbt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.constants.RoleType;
import noppes.npcs.controllers.ServerCloneController;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.roles.RoleCompanion;
import noppes.npcs.roles.RoleFollower;
import noppes.npcs.shared.common.CommonUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemSoulstoneEmpty extends Item {

   public ItemSoulstoneEmpty() { super((new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcsoulstoneempty")))).stacksTo(64)); }

   public void store(LivingEntity entity, ItemStack stack, ServerPlayer player) {
      if (hasPermission(entity, player) && !(entity instanceof Player)) {
         ItemStack stone = new ItemStack(CustomItems.soulstoneFull);
         CompoundTag compound = new CompoundTag();
         if (NbtCompat.saveAsPassenger(entity, compound)) {
            ServerCloneController.Instance.cleanTags(compound);
            String name = entity.getEncodeId();
            if (name == null) { name = "generic"; }
            // 26.1 ItemStack 无 addTagElement 改写到 CUSTOM_DATA 组件 读取方 ItemSoulstoneFilled 仍通过 StackNbt.getTag 取同一套键
            final String finalName = name;
            StackNbt.updateTag(stone, tag -> {
               tag.put("Entity", compound);
               tag.putString("Name", finalName);
               if (entity instanceof EntityNPCInterface npc) {
                  tag.putString("DisplayName", noppes.npcs.util.ComponentJson.toJson(entity.getName()));
                  if (npc.role.getEnumType() == RoleType.COMPANION) {
                     RoleCompanion role = (RoleCompanion) npc.role;
                     tag.putString("ExtraText", "companion.stage,: ," + role.stage.name);
                  }
               }
               else if (entity.hasCustomName() && entity.getCustomName() != null) {
                  tag.putString("DisplayName", noppes.npcs.util.ComponentJson.toJson(entity.getCustomName()));
               }
            });
            NoppesUtilServer.givePlayerItem(player, player, stone);
            if (!player.isCreative()) {
               stack.split(1);
               if (stack.getCount() <= 0) { player.getInventory().removeItem(stack); }
            }
            entity.discard();
         }
      }
   }

   public boolean hasPermission(LivingEntity entity, ServerPlayer player) {
      if (player == null ||
              (CustomNpcs.OpsOnly && !CommonUtil.isOp(player)) ||
              !CustomNpcsPermissions.hasPermission(player, CustomNpcsPermissions.SOULSTONE_ALL)) {
         if (player != null) {
            player.sendSystemMessage(Component.translatable("availability.permission"));
         }
         return false;
      }

      if (entity instanceof EntityNPCInterface npc) {
         if (npc.role instanceof RoleCompanion role && role.getOwner() == player) { return true; }
         else if (npc.role instanceof RoleFollower role && role.getOwner() == player) { return !role.refuseSoulStone; }
         return CustomNpcs.SoulStoneNPCs;
      }
      return entity instanceof Animal && CustomNpcs.SoulStoneAnimals;
   }

   // New from Unofficial (BetaZavr)
   @OnlyIn(Dist.CLIENT)
   @Override
   public void appendHoverText(@Nonnull ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> list, @Nonnull TooltipFlag flagIn) {
      list.accept(Component.translatable("info.item.soulstone.0"));
   }

}
