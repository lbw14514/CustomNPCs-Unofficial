package noppes.npcs.shared.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class CTextureUtil {

   public static NativeImage toNativeImage(BufferedImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      int[] pixels = new int[width * height];
      image.getRGB(0, 0, width, height, pixels, 0, width);
      NativeImage nativeImage = new NativeImage(NativeImage.Format.RGBA, width, height, false);
      for (int y = 0; y < height; ++y) {
         for (int x = 0; x < width; ++x) {
            nativeImage.setPixel(x, y, pixels[x + y * width]);
         }
      }
      return nativeImage;
   }

   // 26.1 纹理由 TextureManager 按 Identifier 管理 GpuTexture，旧整数纹理 ID 的立即上传接口没有对应物，保留占位避免外部调用编译失败
   @Deprecated
   public static void deleteTexture(int textureId) {
   }

   @Deprecated
   public static int uploadTextureImage(int textureId, BufferedImage texture) {
      return textureId;
   }

   @Deprecated
   public static void allocateTexture(int textureId, int width, int height) {
   }

   @Deprecated
   public static void allocateTextureImpl(int glTextureId, int mipmapLevels, int width, int height) {
   }

   @Deprecated
   public static int uploadTextureImageSub(int textureId, BufferedImage bufferedimage, int width, int height) {
      return textureId;
   }

   public static int[] updateAnaglyph(int[] colors) {
      int[] aint = new int[colors.length];
      for(int i = 0; i < colors.length; ++i) { aint[i] = anaglyphColor(colors[i]); }
      return aint;
   }

   public static int anaglyphColor(int color) {
      int i = color >> 24 & 255;
      int j = color >> 16 & 255;
      int k = color >> 8 & 255;
      int l = color & 255;
      int i1 = (j * 30 + k * 59 + l * 11) / 100;
      int j1 = (j * 30 + k * 70) / 100;
      int k1 = (j * 30 + l * 70) / 100;
      return i << 24 | i1 << 16 | j1 << 8 | k1;
   }

}
