package noppes.npcs.client.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.PortalParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import noppes.npcs.client.parts.ModelPartData;
import noppes.npcs.entity.EntityCustomNpc;

public class EntityEnderFX extends PortalParticle {

    private boolean move;
    private final double xStart;
    private final double yStart;
    private final double zStart;

    public EntityEnderFX(EntityCustomNpc npc, double par2, double par4, double par6, double par8, double par10, double par12, ModelPartData data) {
        super((ClientLevel) npc.level(), par2, par4, par6, par8, par10, par12, portalSprite(npc));
        move = true;
        quadSize = random.nextFloat() * 0.2f + 0.5f;
        rCol = (data.color >> 16 & 0xFF) / 255.0f;
        gCol = (data.color >> 8 & 0xFF) / 255.0f;
        bCol = (data.color & 0xFF) / 255.0f;
        if (npc.getRandom().nextInt(3) == 1) {
            move = false;
            xStart = npc.getX();
            yStart = npc.getY();
            zStart = npc.getZ();
        } else {
            xStart = 0.0f;
            yStart = 0.0f;
            zStart = 0.0f;
        }
    }

    // 26.1 PortalParticle 构造必须带图集精灵 原版 portal 粒子就是 generic_0 到 generic_7 这里随机取一张
    private static TextureAtlasSprite portalSprite(EntityCustomNpc npc) {
        // 2026-12-19 26.1 getAtlasOrThrow 需要 AtlasIds.PARTICLES 而非纹理路径 LOCATION_PARTICLES
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.PARTICLES)
                .getSprite(Identifier.withDefaultNamespace("generic_" + npc.getRandom().nextInt(8)));
    }

    public void move(double x, double y, double z) {
        if (move) {
            setBoundingBox(getBoundingBox().move(x, y, z));
            setLocationFromBoundingbox();
        }
    }


    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
        } else if (move) {
            float f = (float)age / (float)lifetime;
            float f1 = -f + f * f * 2.0F;
            float f2 = 1.0F - f1;
            x = xStart + xd * (double)f2;
            y = yStart + yd * (double)f2 + (double)(1.0F - f);
            z = zStart + zd * (double)f2;
            setPos(x, y, z);
        }
    }

}
