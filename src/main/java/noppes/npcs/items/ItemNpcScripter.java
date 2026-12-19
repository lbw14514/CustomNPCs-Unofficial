package noppes.npcs.items;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.api.util.IRayTraceResults;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketGuiOpen;
import noppes.npcs.shared.common.CommonUtil;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemNpcScripter extends Item implements INPCToolItem {

   public ItemNpcScripter() {
      super((new Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcscripter")))).stacksTo(1));
   }

   @OnlyIn(Dist.CLIENT)
   @Override
   public void appendHoverText(@Nonnull ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> list, @Nonnull TooltipFlag flagIn) {
      list.accept(Component.translatable("info.item.scripter"));
      list.accept(Component.translatable("info.item.scripter.0"));
   }

   @Override
   public @Nonnull InteractionResult use(Level level, Player playerIn, @Nonnull InteractionHand hand) {
      ItemStack itemstack = playerIn.getItemInHand(hand);
      if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && playerIn instanceof ServerPlayer player) {
         if ((CustomNpcs.OpsOnly && !CommonUtil.isOp(player)) ||
                 !CustomNpcsPermissions.hasPermission(player, CustomNpcsPermissions.TOOL_SCRIPTER)) {
            player.sendSystemMessage(Component.translatable("availability.permission"));
            return InteractionResult.FAIL;
         }
         IRayTraceResults rayTrace = Util.instance.rayTraceBlocksAndEntitys(player, player.getYRot(), player.getXRot(), PlayerData.get(player).game.blockReachDistance);
         if (rayTrace.getEntitys().length == 0 || !(rayTrace.getEntitys()[0].getMCEntity() instanceof EntityNPCInterface)) {
            Packets.send(player, new PacketGuiOpen(EnumGuiType.ScriptPlayers, BlockPos.ZERO));
         }
      }
      return InteractionResult.SUCCESS.heldItemTransformedTo(itemstack);
   }

}
