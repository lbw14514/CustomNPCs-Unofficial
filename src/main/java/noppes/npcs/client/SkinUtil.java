package noppes.npcs.client;

import com.google.common.collect.Lists;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import javax.annotation.Nonnull;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.player.PlayerSkin;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.PlayerSkinController;
import noppes.npcs.controllers.data.SkinData;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.client.util.CTextureUtil;
import noppes.npcs.shared.client.util.ImageDownloadAlt;
import noppes.npcs.shared.client.util.ResourceDownloader;
import noppes.npcs.shared.common.util.LogWriter;
import org.apache.commons.compress.utils.IOUtils;

public class SkinUtil {

   private static final HashSet<Identifier> createdSkins = new HashSet<>();

   public static void resetSkin(UUID uuid) {
      if (uuid == null) { return; }
      LogWriter.debug("Check uuid: " + uuid);
      Map<MinecraftProfileTexture.Type, SkinData> data = PlayerSkinController.getInstance().get(uuid);
      if (data == null) { return; }
      Minecraft minecraft = Minecraft.getInstance();
      ClientPacketListener connection = minecraft.getConnection();
      if (connection == null) { return; }
      PlayerInfo playerInfo = connection.getPlayerInfo(uuid);
      if (playerInfo == null) { return; }
      // 2026-12-19 26.1 PlayerInfo 以 Supplier<PlayerSkin> 缓存皮肤 替换该 supplier 并保留原模型与 secure
      PlayerSkin oldSkin = playerInfo.getSkin();
      ClientAsset.Texture body = oldSkin.body();
      ClientAsset.Texture cape = oldSkin.cape();
      ClientAsset.Texture elytra = oldSkin.elytra();
      for (SkinData skinData : data.values()) {
         if (!skinData.isValid()) {
            LogWriter.debug("Check not valid skinData: " + skinData);
            continue;
         }
         createPlayerSkin(skinData);
         Identifier location = skinData.getLocation();
         ClientAsset.ResourceTexture custom = new ClientAsset.ResourceTexture(location, location);
         MinecraftProfileTexture.Type type = skinData.type();
         if (type == MinecraftProfileTexture.Type.SKIN) { body = custom; }
         else if (type == MinecraftProfileTexture.Type.CAPE) { cape = custom; }
         else if (type == MinecraftProfileTexture.Type.ELYTRA) { elytra = custom; }
         LogWriter.debug("Set: " + type + " = \"" + location + "\"");
      }
      PlayerSkin customSkin = new PlayerSkin(body, cape, elytra, oldSkin.model(), oldSkin.secure());
      try {
         java.lang.reflect.Field field = PlayerInfo.class.getDeclaredField("skinLookup");
         field.setAccessible(true);
         field.set(playerInfo, (java.util.function.Supplier<PlayerSkin>) () -> customSkin);
      } catch (Exception e) {
         LogWriter.error("Cannot apply custom player skin", e);
      }
   }

   public static void createPlayerSkin(SkinData skinData) {
      TextureManager texturemanager = Minecraft.getInstance().getTextureManager();
      ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
      Identifier location = skinData.getLocation();
      if (skinData.isUrl()) {
         if (createdSkins.contains(location)) { return; }
         String locSkin = String.format("assets/%s/%s", location.getNamespace(), location.getPath());
         File file = new File(CustomNpcs.Dir, locSkin);
         if (!file.exists()) {
            ResourceDownloader.load(new ImageDownloadAlt(file, skinData.getUrl(), location, DefaultPlayerSkin.getDefaultTexture(), true, () -> {}));
         } else {
            // 缓存命中也要注册，26.1 的 TextureManager 不再按需加载已登记的 SimpleTexture
            texturemanager.registerAndLoad(location, new ImageDownloadAlt(file, skinData.getUrl(), location, DefaultPlayerSkin.getDefaultTexture(), true, () -> {}));
         }
         createdSkins.add(location);
         return;
      }
      if (skinData.isLocation()) {
         if (createdSkins.contains(location)) { return; }
         LogWriter.debug("Set location: "+location+"; "+skinData);
         texturemanager.registerAndLoad(location, new SimpleTexture(location));
         createdSkins.add(location);
         return;
      }
      if (skinData.getDefault() != null && location.equals(skinData.getDefault())) { return; }
      skinData.calculateResLoc();
      LogWriter.debug("Create Composite: "+skinData.getLocation()+"; "+skinData);
      if (createdSkins.contains(location)) { return; }
      String locSkin = String.format("assets/%s/%s", skinData.getLocation().getNamespace(), skinData.getLocation().getPath());
      File file = new File(CustomNpcs.Dir, locSkin);
      if (!file.getParentFile().exists() && file.getParentFile().mkdirs()) { return; }
      if (file.exists() && file.isFile()) { return; }

      List<BufferedImage> listBuffers = Lists.newArrayList();
      BufferedImage bodyImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "torsos", skinData.getBodyType()));
      bodyImage = colorTexture(bodyImage, new Color(skinData.getBodyColor()));
      BufferedImage hairImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "hairs", skinData.getHairType()));
      hairImage = colorTexture(hairImage, new Color(skinData.getHairColor()));
      BufferedImage faceImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "faces", skinData.getFaceType()));
      faceImage = colorTexture(faceImage, new Color(skinData.getEyesColor()));
      BufferedImage legsImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "legs", skinData.getPantsType()));
      BufferedImage jacketsImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "jackets", skinData.getJacketType()));
      BufferedImage shoesImage = readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "shoes", skinData.getShoesType()));
      for (int pec : skinData.getPeculiarities()) { listBuffers.add(readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "peculiarities", pec))); }
      BufferedImage skinImage = combineTextures(bodyImage, readBufferedImage(resourceManager, skinData.getPartResLocByNumber(resourceManager, "torsos", -1)));
      skinImage = combineTextures(skinImage, faceImage);
      skinImage = combineTextures(skinImage, legsImage);
      skinImage = combineTextures(skinImage, shoesImage);
      skinImage = combineTextures(skinImage, jacketsImage);
      skinImage = combineTextures(skinImage, faceImage);
      skinImage = combineTextures(skinImage, hairImage);
      BufferedImage buffer;
      if (!listBuffers.isEmpty()) {
         for(Iterator<BufferedImage> var17 = listBuffers.iterator(); var17.hasNext(); skinImage = combineTextures(skinImage, buffer)) { buffer = var17.next(); }
      }
      try {
         ImageIO.write(skinImage, "PNG", file);
         LogWriter.debug("Create new skin: " + file.getAbsolutePath());
      }
      catch (Exception ignored) { }
      // 26.1 走 DynamicTexture 创建 GpuTexture，旧的整数纹理 ID 与立即 GL 上传已不存在
      DynamicTexture texture = new DynamicTexture(location::toString, CTextureUtil.toNativeImage(skinImage));
      texturemanager.register(location, texture);
      createdSkins.add(location);
   }

   private static BufferedImage readBufferedImage(ResourceManager resourceManager, Identifier location) {
      if (resourceManager == null || location == null) { return null; }
      InputStream imageStream = null;
      try {
         Optional<Resource> p = resourceManager.getResource(location);
         if (p.isPresent()) {
            imageStream = p.get().open();
            return ImageIO.read(imageStream);
         }
      }
      catch (IOException ignored) { }
      finally { IOUtils.closeQuietly(imageStream); }
      return null;
   }

   private static BufferedImage colorTexture(BufferedImage buffer, Color color) {
      if (buffer != null && color != null) {
         for(int v = 0; v < buffer.getHeight(); ++v) {
            for(int u = 0; u < buffer.getWidth(); ++u) {
               int c = buffer.getRGB(u, v);
               int al = c >> 24 & 255;
               if (al != 0) {
                  int r0 = c >> 16 & 255;
                  int g0 = c >> 8 & 255;
                  int b0 = c & 255;
                  String a = Integer.toHexString(Math.min(al + color.getAlpha(), 255));
                  if (a.length() == 1) { a = "0" + a; }
                  String r = Integer.toHexString((r0 + color.getRed()) / 2);
                  if (r.length() == 1) { r = "0" + r; }
                  String g = Integer.toHexString((g0 + color.getGreen()) / 2);
                  if (g.length() == 1) { g = "0" + g; }
                  String b = Integer.toHexString((b0 + color.getBlue()) / 2);
                  if (b.length() == 1) { b = "0" + b; }
                  buffer.setRGB(u, v, (int)Long.parseLong(a + r + g + b, 16));
               }
            }
         }
      }
      return buffer;
   }

   private static BufferedImage combineTextures(BufferedImage buffer_0, BufferedImage buffer_1) {
      if (buffer_0 == null) { return buffer_1; }
      if (buffer_1 == null) { return buffer_0; }
      int w0 = buffer_0.getWidth();
      int w1 = buffer_1.getWidth();
      int h0 = buffer_0.getHeight();
      int h1 = buffer_1.getHeight();
      int w = Math.max(w0, w1);
      int h = Math.max(h0, h1);
      float sw0 = (float)w0 / (float)w;
      float sh0 = (float)h0 / (float)h;
      float sw1 = (float)w1 / (float)w;
      float sh1 = (float)h1 / (float)h;
      BufferedImage total = new BufferedImage(w, h, 6);
      for(int v = 0; v < h; ++v) {
         for(int u = 0; u < w; ++u) {
            int c0 = buffer_0.getRGB((int)((float)u * sw0), (int)((float)v * sh0));
            int a0 = c0 >> 24 & 255;
            if (a0 != 0) { total.setRGB(u, v, c0); }
            int c1 = buffer_1.getRGB((int)((float)u * sw1), (int)((float)v * sh1));
            int a1 = c1 >> 24 & 255;
            if (a1 != 0) {
               if (a1 == 255) { total.setRGB(u, v, c1); }
               else {
                  int r0 = c0 >> 16 & 255;
                  int g0 = c0 >> 8 & 255;
                  int b0 = c0 & 255;
                  int r1 = c1 >> 16 & 255;
                  int g1 = c1 >> 8 & 255;
                  int b1 = c1 & 255;
                  String a = Integer.toHexString(Math.min(a0 + a1, 255));
                  if (a.length() == 1) { a = "0" + a; }
                  String r = Integer.toHexString((r0 + r1) / 2);
                  if (r.length() == 1) {r = "0" + r; }
                  String g = Integer.toHexString((g0 + g1) / 2);
                  if (g.length() == 1) { g = "0" + g; }
                  String b = Integer.toHexString((b0 + b1) / 2);
                  if (b.length() == 1) { b = "0" + b; }
                  total.setRGB(u, v, (int)Long.parseLong(a + r + g + b, 16));
               }
            }
         }
      }
      return total;
   }

   // New from Unofficial (BetaZavr)
   public static void checkTexture(@Nonnull EntityNPCInterface npc) {
      if (npc.display.skinType == 0) {
         Identifier skin = Identifier.parse(npc.display.getSkinTexture());
         if (skin.getNamespace().equals(CustomNpcs.MODID) &&
                 (skin.getPath().toLowerCase().contains("textures/entity/custom/female_") ||
                         skin.getPath().toLowerCase().contains("textures/entity/custom/male_"))) {
            createPlayerSkin(SkinData.create(MinecraftProfileTexture.Type.SKIN, skin));
         }
      }
   }

}
