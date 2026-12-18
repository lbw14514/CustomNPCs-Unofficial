package noppes.npcs.client.particles;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.EventHooks;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.IWorld;
import noppes.npcs.api.NpcAPI;
import noppes.npcs.api.event.CustomParticleEvent;
import noppes.npcs.api.handler.data.ICustomParticle;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.client.renderer.obj.ParameterizedModel;
import noppes.npcs.controllers.ScriptController;
import noppes.npcs.util.ValueUtil;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

//net.minecraft.client.particle.CritParticle
public class CustomParticle extends SingleQuadParticle implements ICustomElement, ICustomParticle {

    protected boolean collide = false;

    public final @Nonnull CompoundTag nbtData;
    public @Nonnull Identifier texture;
    public @Nullable Identifier obj;
    public ParameterizedModel objModel;

    protected float rollX;
    protected float rollZ;
    protected float oRollX;
    protected float oRollZ;

    public CustomParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, @Nonnull CompoundTag nbtParticle) {
        super(level, x, y, z, (TextureAtlasSprite) null);
        nbtData = nbtParticle;

        String name = NoppesUtilServer.validPath(nbtParticle.contains("Texture") ?
                nbtParticle.getStringOr("Texture", "") :
                nbtParticle.getStringOr("RegistryName", ""));
        texture = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/particle/" + name + ".png");

        friction = 0.7F;
        gravity = 0.25F;
        xd *= 0.1F;
        yd *= 0.1F;
        zd *= 0.1F;
        xd += dx * 0.4D;
        yd += dy * 0.4D;
        zd += dz * 0.4D;
        float f = (float)(Math.random() * (double)0.3F + (double)0.6F);
        rCol = f;
        gCol = f;
        bCol = f;
        quadSize *= 0.75F;
        lifetime = 50;
        hasPhysics = false;
        tick();
        CustomParticleEvent event = new CustomParticleEvent.CreateEvent(this);
        EventHooks.onEvent(ScriptController.Instance.clientScripts, event.name, event);
    }

    @Override
    public void extract(@Nonnull QuadParticleRenderState particleTypeRenderState, @Nonnull Camera camera, float partialTicks) {
        super.extract(particleTypeRenderState, camera, partialTicks);
    }

    @Override
    public float getU0() { return 0.0F; }

    @Override
    public float getU1() { return 1.0F; }

    @Override
    public float getV0() { return 0.0F; }

    @Override
    public float getV1() { return 1.0F; }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return new SingleQuadParticle.Layer(true, texture, RenderPipelines.TRANSLUCENT_PARTICLE);
    }
    @Override
    public float getQuadSize(float partialTicks) {
        return 0.75f * Mth.clamp(((float) age + partialTicks) / (float) lifetime * 32.0f, 0.0f, 1.0f);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRollX = rollX;
        oRollZ = rollZ;
        oRoll = roll;
        if (age++ >= lifetime) { remove(); }
        else {
            CustomParticleEvent.UpdateEvent event = new CustomParticleEvent.UpdateEvent(this);
            EventHooks.onEvent(ScriptController.Instance.clientScripts, event.name, event);
            if (!event.isCanceled()) {
                yd -= 0.04D * (double)gravity;
                move(xd, yd, zd);
                if (speedUpWhenYMotionIsBlocked && y == yo) {
                    xd *= 1.1D;
                    zd *= 1.1D;
                }
                xd *= friction;
                yd *= friction;
                zd *= friction;
                if (onGround) {
                    xd *= 0.7F;
                    zd *= 0.7F;
                }
                gCol *= 0.96F;
                bCol *= 0.9F;
            }
        }
    }

    @Override
    public float getQuadSize(float partialTicks) {
        return 0.75f * Mth.clamp(((float) age + partialTicks) / (float) lifetime * 32.0f, 0.0f, 1.0f);
    }

    @Override
    public boolean canCollide() { return collide; }

    @Override
    public int getAge() { return age; }

    @Override
    public int getColorMask() { return (int) (((int) (rCol * 255.0f) << 16) + ((int) (gCol * 255.0f) << 8) + bCol * 255.0f); }

    @Override
    public float getHeight() { return bbHeight; }

    @Override
    public String getObj() { return obj == null ? "" : obj.toString(); }

    @Override
    public double[] getPrevPoses() { return new double[] { xo, yo, zo }; }

    @Override
    public float getAlphaF() { return alpha; }

    @Override
    public float getRotationX() { return rollX; }

    @Override
    public float getRotationY() { return roll; }

    @Override
    public float getRotationZ() { return rollZ; }

    @Override
    public float getScale() { return quadSize; }

    @Override
    public String getTexture() { return texture.toString(); }

    @Override
    public int getTotalAge() { return lifetime; }

    @Override
    public float getWidth() { return bbWidth; }

    @Override
    public IWorld getWorld() { return Objects.requireNonNull(NpcAPI.Instance()).getIWorld(level); }

    @Override
    public boolean isAlive() { return !removed; }

    @Override
    public boolean onGround() { return onGround; }

    @Override
    public double posX() { return x; }

    @Override
    public double posY() { return y; }

    @Override
    public double posZ() { return z; }

    @Override
    public void setAge(int ticks) { age = ValueUtil.correctInt(ticks, 0, Integer.MAX_VALUE); }

    @Override
    public void setColorMask(int color) {
        rCol = (float) (color >> 16 & 255) / 255.0F;
        gCol = (float) (color >> 8 & 255) / 255.0F;
        bCol = (float) (color & 255) / 255.0F;
    }
    @Override
    public void setCustomSize(float width, float height) { bbWidth = width; bbHeight = height; }

    @Override
    public void setObj(String objPath) {
        if (objPath == null) { obj = null; }
        else { obj = Identifier.parse(objPath); }
        objModel = null;
    }

    @Override
    public void setRotation(float x, float y, float z) {
        rollX = x % 360.0f;
        roll = y % 360.0f;
        rollZ = z % 360.0f;
    }

    @Override
    public void setScale(float scale) { quadSize = ValueUtil.correctFloat(scale, 0.001f, 50.0f); }

    @Override
    public void setTexture(String textureIn) {
        if (textureIn == null) { texture = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/particle/" + nbtData.getStringOr("Texture", "") + ".png"); }
        else { texture = Identifier.parse(textureIn); }
    }

    @Override
    public void setTotalAge(int ticks) { lifetime = ValueUtil.correctInt(ticks, 0, Integer.MAX_VALUE); }


    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", "").toLowerCase(); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() { return nbtData.contains("OBJModel") && !nbtData.getStringOr("OBJModel", "").isEmpty() ? 1 : 0; }

    @Override
    public boolean showInCreative() { return false; }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<CustomParticleType> {

        public Provider(SpriteSet ignored) {}

        public CustomParticle createParticle(@Nonnull CustomParticleType particleType, @Nonnull ClientLevel level,
                                       double x, double y, double z, double dx, double dy, double dz, net.minecraft.util.RandomSource random) {
            return new CustomParticle(level, x, y, z, dx, dy, dz, particleType.nbtData);
        }
    }

}
