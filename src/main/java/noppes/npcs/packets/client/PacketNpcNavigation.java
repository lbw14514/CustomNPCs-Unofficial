package noppes.npcs.packets.client;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.Target;
import noppes.npcs.CustomNpcs;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.util.PathCompat;
import noppes.npcs.shared.common.PacketBasic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class PacketNpcNavigation extends PacketBasic {

    protected static int channelId;
    private final int entityId;
    private final Path path;

    public PacketNpcNavigation(int entityIdIn, Path pathIn) {
        entityId = entityIdIn;
        path = pathIn;
    }

    public static void encode(PacketNpcNavigation msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeBoolean(msg.path != null);
        if (msg.path != null) {
            Path pt = msg.path;
            buf.writeBoolean(PathCompat.getReached(pt));
            buf.writeInt(PathCompat.getNextNodeIndex(pt));
            Set<Target> targetNodes = PathCompat.getTargetNodes(pt);
            buf.writeInt(targetNodes == null ? 0 : PathCompat.getTargetNodes(pt).size());
            if (targetNodes != null) { targetNodes.forEach((target) -> target.writeToStream(buf)); }
            buf.writeInt(PathCompat.getTarget(pt).getX());
            buf.writeInt(PathCompat.getTarget(pt).getY());
            buf.writeInt(PathCompat.getTarget(pt).getZ());
            // Nodes
            buf.writeInt(PathCompat.getNodes(pt).size());
            for(Node node : PathCompat.getNodes(pt)) { node.writeToStream(buf); }
            // OpenSet
            buf.writeInt(PathCompat.getOpenSet(pt).length);
            for(Node node : PathCompat.getOpenSet(pt)) { node.writeToStream(buf); }
            // ClosedSet
            buf.writeInt(PathCompat.getClosedSet(pt).length);
            for(Node node : PathCompat.getClosedSet(pt)) { node.writeToStream(buf); }
        }
    }

    public static PacketNpcNavigation decode(FriendlyByteBuf buf) {
        int id = buf.readInt();
        Path path = null;
        if (buf.readBoolean()) {
            path = new Path(new ArrayList<>(), BlockPos.ZERO, buf.readBoolean());
            Path pt = path;
            PathCompat.setNextNodeIndex(pt, buf.readInt());
            int size = buf.readInt();
            if (size > 0) {
                Set<Target> targetNodes = new HashSet<>();
                for(int i = 0; i < size; ++i) { targetNodes.add(Target.createFromStream(buf)); }
                PathCompat.setTargetNodes(pt, targetNodes);
            }
            PathCompat.setTarget(pt, new BlockPos(buf.readInt(), buf.readInt(), buf.readInt()));
            // Nodes
            PathCompat.getNodes(pt).clear();
            size = buf.readInt();
            for(int i = 0; i < size; ++i) { PathCompat.getNodes(pt).add(Node.createFromStream(buf)); }
            // OpenSet
            Node[] openSets = new Node[buf.readInt()];
            for(int i = 0; i < openSets.length; ++i) { openSets[i] = Node.createFromStream(buf); }
            PathCompat.setOpenSet(pt, openSets);
            // ClosedSet
            Node[] closedSet = new Node[buf.readInt()];
            for(int i = 0; i < closedSet.length; ++i) { closedSet[i] = Node.createFromStream(buf); }
            PathCompat.setOpenSet(pt, closedSet);
        }
        return new PacketNpcNavigation(id, path);
    }

    @Override
    public int getChannelId() { return channelId; }

    @Override
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        Entity entity = player.level().getEntity(entityId);
        if (entity instanceof EntityNPCInterface npc) {
            npc.navigating = path;
            if (path == null) { npc.getNavigation().stop(); }
        }
        CustomNpcs.debugData.end("Packets");
    }

}