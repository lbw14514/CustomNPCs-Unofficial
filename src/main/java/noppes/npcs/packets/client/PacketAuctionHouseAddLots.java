package noppes.npcs.packets.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.player.GuiNpcAuction;
import noppes.npcs.controllers.AuctionController;
import noppes.npcs.controllers.data.AuctionHouse;
import noppes.npcs.controllers.data.AuctionLot;
import noppes.npcs.shared.common.PacketBasic;

public class PacketAuctionHouseAddLots extends PacketBasic {

    protected static int channelId;
    protected final int auctionId;
    protected final CompoundTag compound;

    public PacketAuctionHouseAddLots(int auctionIdIn, CompoundTag compoundIn) {
        auctionId = auctionIdIn;
        compound = compoundIn;
    }

    public static void encode(PacketAuctionHouseAddLots msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.auctionId);
        buf.writeNbt(msg.compound);
    }

    public static PacketAuctionHouseAddLots decode(FriendlyByteBuf buf) {
        return new PacketAuctionHouseAddLots(buf.readInt(), buf.readNbt());
    }

    @Override
    public int getChannelId() {
        return channelId;
    }

    @OnlyIn(Dist.CLIENT)
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        AuctionHouse auction = AuctionController.getInstance().getAuction(auctionId);
        if (auction != null) {
            GuiNpcAuction gui = null;
            if (Minecraft.getInstance().screen instanceof GuiNpcAuction) { gui = (GuiNpcAuction) Minecraft.getInstance().screen; }
            ListTag list = compound.getListOrEmpty("Lots");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag nbt = list.getCompoundOrEmpty(i);
                long lotId = nbt.getLongOr("CreationDate", 0L);
                AuctionLot existingLot = (AuctionLot) auction.getLot(lotId);
                if (existingLot == null) {
                    // New lot - create and add
                    AuctionLot lot = new AuctionLot(0);
                    lot.load(nbt);
                    auction.addLot(lot);
                } else {
                    // Existing lot - update in place
                    existingLot.load(nbt);
                }
                if (gui != null) { gui.updateLot(lotId); }
            }
        }
        CustomNpcs.debugData.end("Packets");
    }

}