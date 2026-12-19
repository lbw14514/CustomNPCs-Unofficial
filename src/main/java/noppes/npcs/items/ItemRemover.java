package noppes.npcs.items;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.api.item.ISpecBuilder;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketSyncUpdate;
import noppes.npcs.packets.server.SPacketGetBuildData;
import noppes.npcs.util.BuilderData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemRemover extends Item implements INPCToolItem, ISpecBuilder {

    public ItemRemover() { super((new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcremover")))).stacksTo(1)); }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(@Nonnull ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> list, @Nonnull TooltipFlag flagIn) {
        BuilderData builder = ItemBuilder.getBuilder(stack, null);
        list.accept(Component.translatable("info.item.builder.main.0")); // item for ...
        list.accept(Component.translatable("info.item.builder.main.1")); // E
        if (builder != null) {
            list.accept(Component.translatable("info.item.remover"));
            for (int i = 3; i <= 5; i++) {
                list.accept(Component.translatable("info.item.builder.main." + i));
            }
            list.accept(Component.translatable("info.item.builder.range.0", "" + builder.region[0], "" + builder.region[1], "" + builder.region[2]));
        } else {
            list.accept(Component.translatable("info.item.builder.main.2"));
            CompoundTag tags = StackNbt.getTag(stack);
            if (tags != null && tags.contains("ID") && tags.contains("BuilderType")) {
                Packets.sendServerDelayed(new SPacketGetBuildData(StackNbt.getTag(stack).getIntOr("ID", 0), StackNbt.getTag(stack).getIntOr("BuilderType", 0)), stack, 2000);
            }
        }
    }

    @Override
    public void leftClick(ItemStack stack, ServerPlayer player, BlockPos pos) {
        if (pos == null) { return; }
        PlayerData data = PlayerData.get(player);
        BuilderData builder = ItemBuilder.getBuilder(stack, player);
        if (data == null || !StackNbt.hasTag(stack) || builder == null || builder.getID() == -1) {
            NoppesUtilServer.openContainerGui(player, getGUIType(), (buffer) -> {
                buffer.writeInt(-1);
                buffer.writeBlockPos(new BlockPos(-1, getType(), 0));
            });
            return;
        }
        if (data.overlay.isPressedCtrl()) {
            builder.undo();
            return;
        }
        BlockState state = player.level().getBlockState(pos);
        ItemStack st = new ItemStack(state.getBlock(), 1);
        if (builder.inv.getCountEmpty() != 0 || st.isEmpty()) { return; }
        BlockEntity tile = player.level().getBlockEntity(pos);
        if (tile != null) {
            noppes.npcs.util.StackNbt.setTag(st, noppes.npcs.util.NbtCompat.saveBlockEntity(tile, player.level().registryAccess()));
        }
        String name = "";
        Identifier regName = BuiltInRegistries.ITEM.getKey(st.getItem());
        if (regName != null) { name = regName.toString(); }
        name += st.getDamageValue() != 0 ? " [" + st.getDamageValue() + "]" : "";
        int emp = 0;
        for (int i = 1; i < 10; i++) {
            if (emp == 0 && builder.inv.getItem(i).isEmpty()) {
                emp = i;
            }
            if (!builder.inv.getItem(i).isEmpty() && ItemStack.isSameItem(builder.inv.getItem(i), st)) {
                player.sendSystemMessage(Component.translatable("builder.err.add.block.0"));
                return;
            }
        }
        if (emp == 0) {
            player.sendSystemMessage(Component.translatable("builder.err.add.block.1"));
            return;
        }
        builder.inv.setItem(emp, st);
        builder.chances.put(emp, 100);
        player.sendSystemMessage(Component.translatable("builder.add.block", name));
        CompoundTag nbtStack = builder.getNbt();
        StackNbt.setTag(stack, nbtStack);
        player.containerMenu.broadcastChanges();
        Packets.send(player, new PacketSyncUpdate(builder.getID(), 7, nbtStack));
    }

    @Override
    public void rightClick(ItemStack stack, ServerPlayer player, BlockPos pos) {
        if (pos == null) { return; }
        PlayerData data = PlayerData.get(player);
        BuilderData builder = ItemBuilder.getBuilder(stack, player);
        if (data == null || !StackNbt.hasTag(stack) || builder == null || builder.getID() == -1) {
            NoppesUtilServer.openContainerGui(player, getGUIType(), (buffer) -> {
                buffer.writeInt(-1);
                buffer.writeBlockPos(new BlockPos(-1, getType(), 0));
            });
            return;
        }
        if (data.overlay.isPressedCtrl()) {
            builder.redo();
            return;
        }
        builder.work(pos, player);
    }

    @Override
    public int getType() { return 0; }

    @Override
    public EnumGuiType getGUIType() { return EnumGuiType.RemoverTool; }

}
