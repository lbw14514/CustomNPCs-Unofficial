package noppes.npcs.items;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.api.item.ISpecBuilder;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketGuiOpen;
import noppes.npcs.packets.server.SPacketGetBuildData;
import noppes.npcs.util.BuilderData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

public class ItemSaver extends Item implements INPCToolItem, ISpecBuilder {

    public ItemSaver() { super((new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcsaver")))).stacksTo(1)); }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(@Nonnull ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, @Nonnull net.minecraft.world.item.component.TooltipDisplay display, @Nonnull java.util.function.Consumer<Component> list, @Nonnull TooltipFlag flagIn) {
        BuilderData builder = ItemBuilder.getBuilder(stack, null);
        list.accept(Component.translatable("info.item.builder.main.0"));
        list.accept(Component.translatable("info.item.builder.main.1"));
        if (builder != null) {
            list.accept(Component.translatable("info.item.saver"));
            for (int i = 7; i <= 8; i++) {
                list.accept(Component.translatable("info.item.builder.main." + i));
            }
            list.accept(Component.translatable("info.item.builder.range.1", "" + builder.region[0], "" + builder.region[1], "" + builder.region[2]));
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
            Packets.send(player, new PacketGuiOpen(getGUIType(), new BlockPos(-1, getType(), 0)));
            return;
        }
        if (data.overlay.isPressedCtrl()) {
            builder.undo();
            return;
        }
        builder.schMap.clear();
    }

    @Override
    public void rightClick(ItemStack stack, ServerPlayer player, BlockPos pos) {
        if (pos == null) { return; }
        PlayerData data = PlayerData.get(player);
        BuilderData builder = ItemBuilder.getBuilder(stack, player);
        if (data == null || !StackNbt.hasTag(stack) || builder == null || builder.getID() == -1) {
            Packets.send(player, new PacketGuiOpen(getGUIType(), new BlockPos(-1, getType(), 0)));
            return;
        }
        if (data.overlay.isPressedCtrl()) {
            builder.redo();
            return;
        }
        builder.work(pos, player);
    }

    @Override
    public int getType() { return 4; }

    @Override
    public EnumGuiType getGUIType() { return EnumGuiType.SaverTool; }

}
