package noppes.npcs.client.gui;

import java.awt.Color;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.util.LegacyRenderCompat;

@OnlyIn(Dist.CLIENT)
public class GuiAchievement implements Toast {

   private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/toasts.png");

   protected final String title;
   protected final String subtitle;
   protected final int type;

   public GuiAchievement(Component titleIn, Component subtitleComponent, int typeIn) {
      title = titleIn.getString();
      subtitle = subtitleComponent == null ? null : subtitleComponent.getString();
      type = typeIn;
   }

   @Override
   public Visibility getWantedVisibility() {
      return Visibility.SHOW;
   }

   @Override
   public void update(ToastManager manager, long fullyVisibleForMs) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
      LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
      LegacyRenderCompat.noop(0, TEXTURE);
      graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, (float) 0, (float) (32 * type), 160, 32, 256, 256);
      int color1 = new Color(0xFFFFFF00).getRGB();
      int color2 = new Color(0xFFFFFFFF).getRGB();
      if (type == 1 || type == 3) {
         color1 = new Color(0xFF500050).getRGB();
         color2 = new Color(0xFF000000).getRGB();
      }
      graphics.text(font, title, 18, 7, color1);
      graphics.text(font, subtitle, 18, 18, color2);
   }

   @Override
   public Object getToken() {
      return title + "|" + subtitle + "|" + type;
   }
}
