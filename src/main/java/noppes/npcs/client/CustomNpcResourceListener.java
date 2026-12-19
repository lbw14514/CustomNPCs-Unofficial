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
      // 旧 ShaderInstance 注册已移除 自定义着色器由 CustomShaderCompat 在首次资源加载前生成 26.1 管线并在使用时编译
   }

}
