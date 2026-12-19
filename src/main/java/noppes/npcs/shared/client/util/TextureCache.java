package noppes.npcs.shared.client.util;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import noppes.npcs.shared.common.util.LogWriter;

public class TextureCache extends SimpleTexture {
   private final Identifier location;
   private final Identifier original;

   public TextureCache(Identifier location, Identifier original) {
      super(location);
      this.location = location;
      this.original = original;
   }

   @Override
   public TextureContents loadContents(ResourceManager manager) throws IOException {
      Resource r = manager.getResource(this.original).orElse(null);
      if (r != null) {
         try (InputStream in = r.open()) {
            BufferedImage bufferedimage = ImageIO.read(in);
            if (bufferedimage != null) {
               int i = bufferedimage.getWidth();
               int j = bufferedimage.getHeight();
               BufferedImage bufferedImage = new BufferedImage(i * 4, j * 2, BufferedImage.TYPE_INT_RGB);
               Graphics g = bufferedImage.getGraphics();
               g.drawImage(bufferedimage, 0, 0, null);
               g.drawImage(bufferedimage, i, 0, null);
               g.drawImage(bufferedimage, i * 2, 0, null);
               g.drawImage(bufferedimage, i * 3, 0, null);
               g.drawImage(bufferedimage, 0, j, null);
               g.drawImage(bufferedimage, i, j, null);
               g.drawImage(bufferedimage, i * 2, j, null);
               g.drawImage(bufferedimage, i * 3, j, null);
               g.dispose();
               return new TextureContents(CTextureUtil.toNativeImage(bufferedImage), null);
            }
         } catch (Exception e) {
            LogWriter.error("Failed caching texture: " + this.location, e);
         }
      }
      return TextureContents.createMissing();
   }
}
