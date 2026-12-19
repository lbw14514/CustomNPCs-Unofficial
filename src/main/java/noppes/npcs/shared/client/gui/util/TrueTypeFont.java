package noppes.npcs.shared.client.gui.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import noppes.npcs.shared.common.util.LRUHashMap;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2f;

public class TrueTypeFont {

    private static final int TEXTURE_SIZE = 512;
    private static final List<Font> allFonts = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts());
    private static final RandomSource random = RandomSource.create();

    private final List<Font> usedFonts = new ArrayList<>();
    private final LinkedHashMap<String, TrueTypeFont.GlyphCache> textCache = new LRUHashMap<>(2500); // text lines
    private final Map<Character, TrueTypeFont.Glyph> glyphCache = new HashMap<>();
    private final List<TrueTypeFont.TextureCache> textures = new ArrayList<>();
    private final Graphics2D globalG = (Graphics2D) (new BufferedImage(1, 1, 2)).getGraphics();
    private char specialChar = (char) 167;
    public float scale = 1.0F;

    private Font font;
    private int lineHeight = 1;
    private final float tabWidth;

    public TrueTypeFont(Font fontIn, float scaleIn) {
        font = fontIn;
        scale = scaleIn;
        globalG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        lineHeight = globalG.getFontMetrics(font).getHeight();
        tabWidth = getOrCreateGlyph('a').width * 3.0f;
    }

    public TrueTypeFont(Identifier resource, float fontSize, float scaleIn) {
        Resource resourceTTF = Minecraft.getInstance().getResourceManager().getResource(resource).orElse(null);
        if (resourceTTF != null) {
            try {
                InputStream stream = resourceTTF.open();
                GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
                Font fontIn = Font.createFont(0, stream);
                ge.registerFont(fontIn);
                font = fontIn.deriveFont(Font.PLAIN, fontSize);
                scale = scaleIn;
                globalG.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                lineHeight = globalG.getFontMetrics(font).getHeight();
                LogWriter.info("Loaded font \""+font.getFontName()+"\"");
            }
            catch (Exception e) { LogWriter.error("Error load font \"" + resource + "\"", e); }
        }
        tabWidth = getOrCreateGlyph('a').width * 3.0f;
    }

    public void setSpecial(char c) { specialChar = c; }

    public int draw(GuiGraphicsExtractor graphics, String text, float x, float y, int color) {
        GlyphCache cache = getOrCreateCache(text);
        int a = color >> 24 & 255;
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        if (a == 0) { a = 255; }

        // 旧版用全局着色颜色乘字形顶点色 26.1 每个延迟图元各自带最终颜色
        org.joml.Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);

        int rr = r;
        int gg = g;
        int bb = b;
        boolean bold = false;
        boolean italic = false;
        boolean underline = false;
        boolean strikethrough = false;
        boolean obfuscated = false;
        float currentX = 0.0F;

        for (Glyph gl : cache.glyphs) {
            switch (gl.type) {
                case RESET -> {
                    rr = r;
                    gg = g;
                    bb = b;
                    bold = italic = underline = strikethrough = obfuscated = false;
                }
                case COLOR -> {
                    rr = gl.color >> 16 & 255;
                    gg = gl.color >> 8 & 255;
                    bb = gl.color & 255;
                }
                case BOLD -> bold = true;
                case ITALIC -> italic = true;
                case UNDERLINE -> underline = true;
                case STRIKETHROUGH -> strikethrough = true;
                case RANDOM -> obfuscated = true;
                case NORMAL -> {
                    float glWidth = (float) gl.width * textureScale();
                    float glHeight = (float) gl.height * textureScale();
                    Glyph renderGlyph = obfuscated ? getObfuscatedGlyph(gl.originalChar, gl) : gl;
                    float italicOffset = italic ? glHeight * -0.3f : 0.0F;
                    int tint = tint(a, rr, gg, bb, r, g, b);
                    if (gl.originalChar != (char) 9) {
                        syncTexture(renderGlyph.cache);
                        pose.pushMatrix();
                        pose.translate(currentX + (italic ? -italicOffset : 0.0F), 0.0F);
                        pose.scale(glWidth, glHeight);
                        if (italic) { pose.m10 = pose.m11 * -0.3F; }
                        submitGlyph(graphics, pose, renderGlyph, gl.width, gl.height, tint);
                        pose.popMatrix();
                    }
                    if (bold) {
                        // 制表符没有字形图集条目 旧版拿纹理 0 画了个空图 这里只保留宽度补偿
                        if (gl.originalChar != (char) 9) {
                            syncTexture(renderGlyph.cache);
                            pose.pushMatrix();
                            pose.translate(currentX + 0.5F + (italic ? -italicOffset : 0.0F), 0.0F);
                            pose.scale(glWidth, glHeight);
                            // 旧版粗斜体改错矩阵分量 字越靠右越往下飘 这里按普通斜体的右倾方向剪同样一份
                            if (italic) { pose.m10 = pose.m11 * -0.3F; }
                            submitGlyph(graphics, pose, renderGlyph, gl.width, gl.height, tint);
                            pose.popMatrix();
                        }
                        currentX += 0.5F;
                    }
                    if (strikethrough) { submitLine(graphics, pose, currentX, glHeight * 0.5F, glWidth, tint); }
                    if (underline) { submitLine(graphics, pose, currentX, glHeight - 1.0F, glWidth, tint); }
                    currentX += glWidth;
                }
            }
        }
        pose.popMatrix();
        return (int) (x + currentX * scale) + 1;
    }

    private static int tint(int alpha, int rr, int gg, int bb, int r, int g, int b) {
        int cr = Math.round(rr * r / 255.0F);
        int cg = Math.round(gg * g / 255.0F);
        int cb = Math.round(bb * b / 255.0F);
        return alpha << 24 | cr << 16 | cg << 8 | cb;
    }

    private void submitGlyph(GuiGraphicsExtractor graphics, org.joml.Matrix3x2fStack pose, Glyph glyph, int srcWidth, int srcHeight, int color) {
        float unit = 1.0F / TEXTURE_SIZE;
        float u0 = glyph.x * unit;
        float u1 = (glyph.x + srcWidth) * unit;
        float v0 = glyph.y * unit;
        float v1 = (glyph.y + srcHeight) * unit;
        DynamicTexture texture = glyph.cache.texture;
        graphics.submitGuiElementRenderState(new BlitRenderState(RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler()),
                new Matrix3x2f(pose), 0, 0, 1, 1, u0, u1, v0, v1, color, graphics.peekScissorStack()));
    }

    private void submitLine(GuiGraphicsExtractor graphics, org.joml.Matrix3x2fStack pose, float x, float y, float width, int color) {
        if (width <= 0.0F) { return; }
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(width, 0.5F);
        graphics.submitGuiElementRenderState(new ColoredRectangleRenderState(RenderPipelines.GUI, TextureSetup.noTexture(),
                new Matrix3x2f(pose), 0, 0, 1, 1, color, color, graphics.peekScissorStack()));
        pose.popMatrix();
    }

    // 字形位图仍用 AWT 画 26.1 需把整张图集作为 GPU 动态纹理上传后才能写进延迟渲染状态
    private void syncTexture(TextureCache cache) {
        if (!cache.dirty && cache.texture != null) { return; }
        NativeImage image = new NativeImage(TEXTURE_SIZE, TEXTURE_SIZE, true);
        int[] pixels = new int[TEXTURE_SIZE * TEXTURE_SIZE];
        cache.bufferedImage.getRGB(0, 0, TEXTURE_SIZE, TEXTURE_SIZE, pixels, 0, TEXTURE_SIZE);
        for (int y = 0; y < TEXTURE_SIZE; ++y) {
            int row = y * TEXTURE_SIZE;
            for (int x = 0; x < TEXTURE_SIZE; ++x) {
                int pixel = pixels[row + x];
                if (pixel != 0) { image.setPixel(x, y, pixel); }
            }
        }
        if (cache.texture == null) { cache.texture = new FontAtlasTexture(image); }
        else {
            cache.texture.setPixels(image);
            cache.texture.upload();
        }
        cache.dirty = false;
    }

    private static final class FontAtlasTexture extends DynamicTexture {
        FontAtlasTexture(NativeImage image) {
            super(() -> "CustomNPCs TrueType font atlas", image);
        }

        @Override
        public GpuSampler getSampler() {
            // 旧代码给图集设 LINEAR 过滤与 CLAMP_TO_EDGE 边缘 默认采样器是 NEAREST 会糊字
            return RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        }
    }
    private Glyph getObfuscatedGlyph(char originalChar, Glyph original) {
        char[] randomChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".toCharArray();
        char randomChar = randomChars[random.nextInt(randomChars.length)];
        while (randomChar == originalChar) { randomChar = randomChars[random.nextInt(randomChars.length)]; }
        GlyphCache cache = getOrCreateCache(String.valueOf(randomChar));
        if (!cache.glyphs.isEmpty()) { return cache.glyphs.get(0); }
        return original;
    }

    private TrueTypeFont.GlyphCache getOrCreateCache(String text) {
        TrueTypeFont.GlyphCache cache = textCache.get(text);
        if (cache == null) {
            cache = new GlyphCache();
            float currentLineWidth = 0;
            for (int i = 0; i < text.length(); ++i) {
                char c = text.charAt(i);
                if (c == specialChar && i + 1 < text.length()) {
                    char next = text.toLowerCase(Locale.ENGLISH).charAt(i + 1);
                    int index = "0123456789abcdefklmnor".indexOf(next);
                    if (index >= 0) {
                        Glyph g = new Glyph(specialChar);
                        if (index < 16) {
                            g.type = GlyphType.COLOR;
                            ChatFormatting cf = ChatFormatting.getByCode(next);
                            if (cf != null && cf.getColor() != null) { g.color = cf.getColor(); }
                        }
                        else if (index == 16) {
                            g.type = GlyphType.RANDOM;
                        } else if (index == 17) {
                            g.type = GlyphType.BOLD;
                        } else if (index == 18) {
                            g.type = GlyphType.STRIKETHROUGH;
                        } else if (index == 19) {
                            g.type = GlyphType.UNDERLINE;
                        } else if (index == 20) {
                            g.type = GlyphType.ITALIC;
                        } else {
                            g.type = GlyphType.RESET;
                        }
                        cache.glyphs.add(g);
                        ++i;
                        continue;
                    } // has color code
                }
                if (c == '\t') {
                    float tabPosition = (float) Math.floor((currentLineWidth + 1) / tabWidth) * tabWidth + tabWidth;
                    float tabSize = tabPosition - currentLineWidth;

                    Glyph g = new Glyph('\t');
                    g.width = (int) Math.max(tabSize, tabWidth / 4);
                    g.height = lineHeight;

                    cache.glyphs.add(g);
                    currentLineWidth += g.width;
                    cache.width = (int) Math.max(cache.width, currentLineWidth);
                    continue;
                } // tab

                Glyph g = getOrCreateGlyph(c);
                cache.glyphs.add(g);
                currentLineWidth += g.width;
                cache.width = (int) Math.max(cache.width, currentLineWidth);
                cache.height = Math.max(cache.height, g.height);
            }
            textCache.put(text, cache);
        }
        return cache;
    }

    private TrueTypeFont.Glyph getOrCreateGlyph(char c) {
        TrueTypeFont.Glyph g = glyphCache.get(c);
        if (g == null) {
            TextureCache cache = getCurrentTexture();
            Font font = getFontForChar(c);
            FontMetrics metrics = globalG.getFontMetrics(font);
            g = new Glyph(c);
            g.width = Math.max(metrics.charWidth(c), 1);
            g.height = Math.max(metrics.getHeight(), 1);
            if (cache.x + g.width >= TEXTURE_SIZE) {
                cache.x = 0;
                cache.y += lineHeight + 1;
                if (cache.y >= TEXTURE_SIZE) {
                    cache.full = true;
                    cache = getCurrentTexture();
                }
            }
            g.x = cache.x;
            g.y = cache.y;
            cache.x += g.width + 3;
            lineHeight = Math.max(lineHeight, g.height);
            cache.g.setFont(font);
            cache.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            cache.g.drawString("" + c, g.x, g.y + metrics.getAscent());
            g.cache = cache;
            // 真正上传推迟到绘制线程 宽度测量可能在别处调用
            cache.dirty = true;
            glyphCache.put(c, g);
        }
        return g;
    }

    private TrueTypeFont.TextureCache getCurrentTexture() {
        TrueTypeFont.TextureCache cache = null;
        for (TextureCache t : textures) {
            if (!t.full) {
                cache = t;
                break;
            }
        }
        if (cache == null) { textures.add(cache = new TextureCache()); }
        return cache;
    }

    private Font getFontForChar(char c) {
        if (!font.canDisplay(c)) {
            for (Font fontU : new ArrayList<>(usedFonts)) {
                if (fontU.canDisplay(c)) { return fontU; }
            }
            Font fontAUMS = new Font("Arial Unicode MS", Font.PLAIN, font.getSize());
            if (fontAUMS.canDisplay(c)) { return fontAUMS; }
            for (Font fontInAll : new ArrayList<>(TrueTypeFont.allFonts)) {
                if (fontInAll.canDisplay(c)) {
                    usedFonts.add(fontInAll = fontInAll.deriveFont(Font.PLAIN, font.getSize()));
                    return fontInAll;
                }
            }
        }
        return font;
    }

    public int width(String text) {
        TrueTypeFont.GlyphCache cache = getOrCreateCache(text);
        return (int) ((float) cache.width * scale * textureScale());
    }

    public int height(String text) {
        if (text != null && !text.trim().isEmpty()) {
            TrueTypeFont.GlyphCache cache = getOrCreateCache(text);
            return Math.max(1, (int) ((float) cache.height * scale * textureScale()));
        }
        return (int) ((float) lineHeight * scale * textureScale());
    }

    private float textureScale() { return 0.5F; }

    public void dispose() {
        for (TextureCache cache : textures) {
            if (cache.texture != null) { cache.texture.close(); cache.texture = null; }
            cache.dirty = true;
        }
        textures.clear();
        glyphCache.clear();
        textCache.clear();
    }

    public String getFontName() { return font.getFontName(); }

    public boolean hasFont() { return font != null; }

    public String plainSubstrByWidth(String str, int maxWidth) {
        if (str == null || str.isEmpty()) { return ""; }
        float scaledMaxWidth = maxWidth / (scale * textureScale());
        int currentWidth = 0;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == specialChar && i + 1 < str.length()) {
                char next = str.charAt(i + 1);
                if ("0123456789abcdefklmnor".indexOf(Character.toLowerCase(next)) >= 0) {
                    result.append(c).append(next);
                    i++;
                    continue;
                }
            }
            Glyph glyph = getOrCreateGlyph(c);
            int charWidth = glyph.width;
            if (currentWidth + charWidth > scaledMaxWidth) { break; }
            currentWidth += charWidth;
            result.append(c);
        }
        return result.toString();
    }

    public String plainSubstrByWidth(String str, int maxWidth, boolean withEllipsis) {
        String result = plainSubstrByWidth(str, maxWidth);
        if (withEllipsis && result.length() < str.length()) {
            int ellipsisWidth = width("...");
            String withoutEllipsis = plainSubstrByWidth(str, maxWidth - ellipsisWidth);
            return withoutEllipsis + "...";
        }
        return result;
    }

    static class GlyphCache {
        public int width;
        public int height;
        List<TrueTypeFont.Glyph> glyphs = new ArrayList<>();
    }

    static class Glyph {
        TrueTypeFont.GlyphType type;
        int color;
        int x;
        int y;
        int height;
        int width;
        TextureCache cache;
        char originalChar;

        Glyph(char originalCharIn) {
            type = TrueTypeFont.GlyphType.NORMAL;
            originalChar = originalCharIn;
            color = -1;
        }

    }

    enum GlyphType {
        NORMAL, COLOR, RANDOM, BOLD, STRIKETHROUGH, UNDERLINE, ITALIC, RESET, OTHER
    }

    static class TextureCache {
        int x;
        int y;
        boolean dirty = true;
        DynamicTexture texture;
        BufferedImage bufferedImage = new BufferedImage(TEXTURE_SIZE, TEXTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g;
        boolean full;

        TextureCache() {
            g = (Graphics2D) bufferedImage.getGraphics();
            // Clearing the entire texture to transparent black
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, TEXTURE_SIZE, TEXTURE_SIZE);
            g.setComposite(AlphaComposite.SrcOver);
        }

    }

}
