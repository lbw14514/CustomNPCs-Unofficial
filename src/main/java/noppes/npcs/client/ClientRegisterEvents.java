package noppes.npcs.client;

import com.google.common.collect.ImmutableList;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.CustomParticleTypes;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.client.particles.CustomParticle;
import noppes.npcs.client.particles.CustomParticleType;
import noppes.npcs.client.util.ClientRecipeRegister;
import noppes.npcs.client.util.ShaderData;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.fluids.CustomFluid;
import noppes.npcs.mixin.client.IRecipeBookCategoriesMixin;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.CustomNPCsScheduler;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class ClientRegisterEvents {

    private static final Map<Identifier, ShaderData> SHADERS = new HashMap<>();

    /** HUD Bar Interface */
    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT,
                Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "cnpc_mail"),
                (graphics, deltaTracker) -> ClientEventHandler.renderMailOverlay(null, graphics, 0.0F, 0, 0));
        event.registerBelow(VanillaGuiLayers.CHAT,
                Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "cnpc_compass"),
                (graphics, deltaTracker) -> ClientEventHandler.renderCompassOverlay(null, graphics, 0.0F, 0, 0));
        event.registerBelow(VanillaGuiLayers.CHAT,
                Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "cnpc_nbtbook"),
                (graphics, deltaTracker) -> ClientEventHandler.renderNbtBookOverlay(null, graphics, 0.0F, 0, 0));
    }
    @SubscribeEvent
    public static void cnpcsRegisterParticle(RegisterParticleProvidersEvent event) {
        CustomParticle.Provider provider = new CustomParticle.Provider(null);
        for (ParticleType<CustomParticleType> particleType : CustomParticleTypes.CUSTOMS.values()) {
            event.registerSpecial(particleType, provider);
        }
    }
    @OnlyIn(Dist.CLIENT)
    static class MutableSpriteSet implements SpriteSet {
        private List<TextureAtlasSprite> sprites;

        @Override
        public @Nonnull TextureAtlasSprite get(int u, int v) {
            return sprites.get(u * (sprites.size() - 1) / v);
        }

        @Override
        public @Nonnull TextureAtlasSprite get(RandomSource rnd) {
            return sprites.get(rnd.nextInt(sprites.size()));
        }

        @Override
        public @Nonnull TextureAtlasSprite first() { return sprites.get(0); }

        public void rebind(List<TextureAtlasSprite> atlas) { sprites = ImmutableList.copyOf(atlas); }

    }

    public static ShaderData getShader(Identifier id) { return SHADERS.get(id); }

}
