package noppes.npcs.util;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.Target;

// 2026-12-19 IPathMixin 停用 Path 的 nodes target debugData 仍私有 反射读写 保留原兼容语义
public final class PathCompat {
   private static final Field NODES = field("nodes");
   private static final Field TARGET = field("target");
   private static final Field REACHED = field("reached");
   private static final Field DEBUG_DATA = field("debugData");

   private PathCompat() {}

   private static Field field(String name) {
      try {
         Field f = Path.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("Path field missing: " + name, e);
      }
   }

   @SuppressWarnings("unchecked")
   public static List<Node> getNodes(Path path) {
      try { return (List<Node>) NODES.get(path); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static boolean getReached(Path path) {
      try { return REACHED.getBoolean(path); } catch (Exception e) { return false; }
   }

   public static int getNextNodeIndex(Path path) { return path.getNextNodeIndex(); }
   public static void setNextNodeIndex(Path path, int index) { path.setNextNodeIndex(index); }
   public static BlockPos getTarget(Path path) { return path.getTarget(); }

   public static void setTarget(Path path, BlockPos target) {
      try { TARGET.set(path, target); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   private static Path.DebugData data(Path path) { return path.debugData(); }

   private static void setData(Path path, Path.DebugData data) {
      try { DEBUG_DATA.set(path, data); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static Set<Target> getTargetNodes(Path path) {
      Path.DebugData d = data(path);
      return d == null ? null : d.targetNodes();
   }

   public static void setTargetNodes(Path path, Set<Target> nodes) {
      Path.DebugData d = data(path);
      Set<Target> targets = nodes == null ? Set.of() : nodes;
      if (d == null) { setData(path, new Path.DebugData(new Node[0], new Node[0], targets)); }
      else { setData(path, new Path.DebugData(d.openSet(), d.closedSet(), targets)); }
   }

   public static Node[] getOpenSet(Path path) {
      Path.DebugData d = data(path);
      return d == null ? new Node[0] : d.openSet();
   }

   public static void setOpenSet(Path path, Node[] nodes) {
      Path.DebugData d = data(path);
      if (d == null) { setData(path, new Path.DebugData(nodes, new Node[0], Set.of())); }
      else { setData(path, new Path.DebugData(nodes, d.closedSet(), d.targetNodes())); }
   }

   public static Node[] getClosedSet(Path path) {
      Path.DebugData d = data(path);
      return d == null ? new Node[0] : d.closedSet();
   }

   public static void setClosedSet(Path path, Node[] nodes) {
      Path.DebugData d = data(path);
      if (d == null) { setData(path, new Path.DebugData(new Node[0], nodes, Set.of())); }
      else { setData(path, new Path.DebugData(d.openSet(), nodes, d.targetNodes())); }
   }
}
