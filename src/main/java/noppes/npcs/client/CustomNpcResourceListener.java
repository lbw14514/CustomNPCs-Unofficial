package noppes.npcs.client;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.select.ResourceSelection;
import noppes.npcs.client.parts.MpmPartReader;
import org.jetbrains.annotations.NotNull;

public class CustomNpcResourceListener implements ResourceManagerReloadListener {

   public static int DefaultTextColor = CustomNpcs.LableColor.getRGB();

   public void onResourceManagerReload(@NotNull ResourceManager manager) {

      try { DefaultTextColor = Integer.parseInt(Component.translatable(CustomNpcs.MODID + ".defaultTextColor").toString(), 16); }
      catch (NumberFormatException var3) { DefaultTextColor = CustomNpcs.LableColor.getRGB(); }

      ResourceSelection.resourcesData.clear();
      MpmPartReader.reload();
      // 26.1 已无 ShaderInstance 可注册 自定义传送门着色器改由 PortalShaderCompat 登记 RenderPipeline 并在资源重载时预编译 这里不再装载旧核心着色器
   }

}
