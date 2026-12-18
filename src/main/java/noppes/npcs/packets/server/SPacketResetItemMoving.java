package noppes.npcs.packets.server;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import noppes.npcs.CustomNpcs;
import noppes.npcs.constants.EnumMenuType;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.items.ItemNpcMovingPath;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketMenuSave;
import noppes.npcs.shared.common.PacketServerBasic;
import noppes.npcs.util.CustomNPCsScheduler;
import noppes.npcs.util.Util;

import java.util.List;

public class SPacketResetItemMoving extends PacketServerBasic {

    protected static int channelId;

    public SPacketResetItemMoving() { }

    @Override
    public boolean requiresNpc() { return false; }

    @Override
    public List<PermissionNode<Boolean>> getPermission() { return null; }

    @Override
    public boolean toolAllowed(ItemStack item) { return true; }

    public static void encode(SPacketResetItemMoving ignoredMsg, FriendlyByteBuf ignoredBuf) { }

    public static SPacketResetItemMoving decode(FriendlyByteBuf ignoredBuf) { return new SPacketResetItemMoving(); }

    @Override
    public int getChannelId() { return channelId; }

    @Override
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        CustomNPCsScheduler.runTack(() -> {
            boolean isChanged = false;
            for (int i =0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.getItem() instanceof ItemNpcMovingPath && getIsNotFoundNpc(stack)) { isChanged = true; }
            }
            if (isChanged) { player.containerMenu.broadcastChanges(); }
        });
        CustomNpcs.debugData.end("Packets");
    }

    protected boolean getIsNotFoundNpc(ItemStack stack) {
        CompoundTag compound = StackNbt.getTag(stack);
        if (compound != null && compound.contains("NPCID")) {
            EntityNPCInterface npcIn = null;
            ServerLevel level;
            MinecraftServer server = player.level().getServer() != null ? player.level().getServer() : CustomNpcs.Server;
            if (compound.contains("NPCDIM") && server != null) {
                level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(compound.getStringOr("NPCDIM", ""))));
            }
            else { level = (ServerLevel) player.level(); }
            if (level != null) {
                if (level.getEntity(compound.getIntOr("NPCID", 0)) instanceof EntityNPCInterface cnpc) { npcIn = cnpc; }
                else if (Util.instance.getEntityByUUID(noppes.npcs.util.NbtCompat.getUUID(compound, "NPCUUID"), level, true) instanceof EntityNPCInterface cnpc) { npcIn = cnpc; }
            }
            else if (player.level().getEntity(compound.getIntOr("NPCID", 0)) instanceof EntityNPCInterface cnpc) { npcIn = cnpc; }
            if (npcIn == null) {
                compound.remove("NPCID");
                compound.remove("NPCUUID");
                compound.remove("NPCDIM");
                if (compound.isEmpty()) { StackNbt.setTag(stack, null); }
                return true;
            }
            if (npcIn.getId() != compound.getIntOr("NPCID", 0) ||
                    level == null ||
                    !npcIn.level().dimension().equals(level.dimension()) ||
                    !npcIn.getUUID().equals(noppes.npcs.util.NbtCompat.getUUID(compound, "NPCUUID"))) {
                compound.putInt("NPCID", npcIn.getId());
                noppes.npcs.util.NbtCompat.putUUID(compound, "NPCUUID", npcIn.getUUID());
                compound.putString("NPCDIM", npcIn.level().dimension().identifier().toString());
                if (level != null && player.level().dimension().equals(level.dimension())) {
                    Packets.send(player, new PacketMenuSave(npcIn, EnumMenuType.MOVING_PATH));
                }
                return true;
            }
        }
        return false;
    }

}