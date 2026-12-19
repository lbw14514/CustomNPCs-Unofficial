package noppes.npcs.shared.client.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.IdentifierException;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import noppes.npcs.shared.common.util.LogWriter;

public class AssetsFinder {

   public static List<Identifier> find(String root, String type) {
      List<Identifier> resources = new ArrayList<>();
      Minecraft.getInstance().getResourceManager().listPacks().forEach((p) -> {
         for (String s : p.getNamespaces(PackType.CLIENT_RESOURCES)) {
            try {
               p.listResources(PackType.CLIENT_RESOURCES, s, root, (r, streamIoSupplier) -> {
                  if (r.toString().endsWith(type)) {
                     resources.add(r);
                  }
               });
            } catch (IdentifierException var7) {
               LogWriter.except(var7);
            }
         }
      });
      return resources;
   }

}
