package noppes.npcs.packets.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.controllers.data.RecipeCarpentry;
import noppes.npcs.shared.common.PacketBasic;

public class PacketSyncRecipeUpdate extends PacketBasic {

    protected static int channelId;
    private final Identifier id;
    private final int type;
    private final CompoundTag data;

    public PacketSyncRecipeUpdate(Identifier idIn, int typeIn, CompoundTag dataIn) {
        id = idIn;
        type = typeIn;
        data = dataIn;
    }

    public static void encode(PacketSyncRecipeUpdate msg, FriendlyByteBuf buf) {
        noppes.npcs.util.PacketBufUtil.writeIdentifier(buf, msg.id);
        buf.writeInt(msg.type);
        buf.writeNbt(msg.data);
    }

    public static PacketSyncRecipeUpdate decode(FriendlyByteBuf buf) {
        return new PacketSyncRecipeUpdate(noppes.npcs.util.PacketBufUtil.readIdentifier(buf), buf.readInt(), buf.readNbt());
    }

    @Override
    public int getChannelId() { return channelId; }

    @OnlyIn(Dist.CLIENT)
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        RecipeController.getInstance().addAndSaveRecipe(RecipeCarpentry.create(data));
        CustomNpcs.debugData.end("Packets");
    }

}
