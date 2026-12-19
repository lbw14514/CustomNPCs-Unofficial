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
      // 26.1 的 ShaderManager 只为 RenderPipeline 预编译着色器源码 已无 ShaderInstance 可注册 且 CustomRenderStates.posTexNormalShader 已删除 这里不再装载旧 position_tex_normal 核心着色器 否则只会多出一份无人使用的源码
   }

}
