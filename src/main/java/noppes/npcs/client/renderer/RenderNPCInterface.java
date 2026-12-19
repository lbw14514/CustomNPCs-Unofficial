package noppes.npcs.client.renderer;

import noppes.npcs.util.LegacyRenderCompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.AuctionController;
import noppes.npcs.controllers.data.AuctionHouse;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.mixin.mojang.blaze3d.vertex.IPoseStackMixin;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketNpcRarityTitleGet;
import noppes.npcs.roles.RoleAuctioneer;
import noppes.npcs.shared.client.util.ImageDownloadAlt;
import noppes.npcs.shared.client.util.ResourceDownloader;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;

/**
 * 26.1 渲染状态基类。为兼容现有外部通配符引用仍保留两个类型参数，
 * 渲染状态固定为 NpcRenderState，模型参数必须能消费该状态。
 */
public class RenderNPCInterface<T extends EntityNPCInterface, M extends EntityModel<? super RenderNPCInterface.NpcRenderState>>
        extends LivingEntityRenderer<T, RenderNPCInterface.NpcRenderState, M> {

    public static EntityNPCInterface currentNpc;

    private static final Set<Identifier> REQUESTED_SKINS = new HashSet<>();

    public static class NpcRenderState extends HumanoidRenderState {
        public EntityNPCInterface npc;
        public Vec3 npcRenderOffset = Vec3.ZERO;
        public boolean displayAllowed;
        public boolean showLabel;
        public boolean labelNearby;
        public boolean showRarityTitle;
        public boolean hideDeadBody;
        public boolean hiddenForPlayer;
        public int npcId;
        public int labelColor = -1;
        public int labelBackgroundAlpha;
        public float labelScale = 1.0F;
        public Component labelName = Component.empty();
        public String labelTitle = "";
        public String rarityTitle = "";
        // 仅 RenderCustomNpc 变形渲染使用；由目标渲染器提取，提交时不再访问活实体状态
        @SuppressWarnings("rawtypes")
        public EntityRenderer morphRenderer;
        public EntityRenderState morphState;
        public boolean morphSimpleRender;
    }

    public RenderNPCInterface(Context manager, M model, float shadowRadius) {
        super(manager, model, shadowRadius);
    }

    @Override
    public NpcRenderState createRenderState() {
        return new NpcRenderState();
    }

    @Override
    public void extractRenderState(T entity, NpcRenderState state, float partialTicks) {
        // 站立朝向在提取前同步，保证 bodyRot 基于最新朝向计算
        if (entity.ais.getStandingType() == 3 && !entity.isWalking() && !entity.isInteracting()) {
            entity.yBodyRotO = entity.yBodyRot = (float) entity.ais.orientation;
        }
        state.npc = entity;
        super.extractRenderState(entity, state, partialTicks);
        HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
        // 原版名字标签不再提交，下面改用自定义标题/名称布局
        state.displayAllowed = state.nameTag != null;
        state.nameTag = null;
        state.scoreText = null;

        state.npcRenderOffset = computeRenderOffset(entity, partialTicks);
        state.labelName = entity.getName();
        state.labelTitle = resolveTitle(entity);
        state.rarityTitle = entity.stats.getRarityTitle();
        state.showLabel = entity.display.showName();
        state.showRarityTitle = CustomNpcs.ShowLR;
        state.labelScale = entity.baseSize.height() / 5.0F * entity.display.getSize();

        Entity cameraEntity = entityRenderDispatcher.camera == null ? null : entityRenderDispatcher.camera.entity();
        state.labelNearby = cameraEntity != null && entity.isInRange(cameraEntity, 8.0D);

        int color = entity.getFaction().color;
        float background = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        if (entity.isInvisible()) {
            color = (42 << 24) | (color & 0x00FFFFFF);
            background /= 2.25F;
        }
        state.labelColor = color;
        state.labelBackgroundAlpha = (int) (background * 255.0F) << 24;
        state.npcId = entity.getId();
        state.hideDeadBody = entity.isKilled() && entity.stats.hideKilledBody && entity.deathTime > 20;
    }

    private String resolveTitle(EntityNPCInterface npc) {
        String title = npc.display.getTitle();
        if (title.isEmpty() && npc.role instanceof RoleAuctioneer) {
            AuctionHouse auction = AuctionController.getInstance().getAuction(((RoleAuctioneer) npc.role).getAuctionId());
            if (auction != null) {
                title = Util.instance.getOldFormattedText(Component.translatable(auction.getName()));
            }
        }
        return title;
    }

    @Override
    protected void submitNameDisplay(NpcRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.displayAllowed || state.npc == null || state.distanceToCameraSq > 512.0D) {
            return;
        }
        poseStack.pushPose();
        Vec3 offset = state.npcRenderOffset;
        poseStack.translate(-offset.x, -offset.y, -offset.z);
        // 26.1 不再有立即 MultiBufferSource 气泡绘制；ChatMessages 迁移为提交节点前这里先不绘制 有坑
        if (state.showLabel) {
            submitLivingLabel(state, poseStack, submitNodeCollector, state.lightCoords, camera);
        }
        poseStack.popPose();
    }

    protected void submitLivingLabel(NpcRenderState state, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, int light, CameraRenderState camera) {
        float scale = state.labelScale;
        float height = state.boundingBoxHeight - 0.06F * scale;
        matrixStack.pushPose();
        Font font = getFont();
        float textScale = 0.01666667F * scale;
        matrixStack.translate(0.0F, height, 0.0F);
        matrixStack.mulPose(camera.orientation);
        int color = state.labelColor;
        int backgroundAlpha = state.labelBackgroundAlpha;
        matrixStack.translate(0.0F, scale / 6.5F * 2.0F, 0.0F);
        matrixStack.scale(-textScale, -textScale, textScale);

        float y = 0.0F;
        boolean nearby = state.labelNearby;
        boolean showLR = state.showRarityTitle;
        if (showLR && state.npc != null) {
            Packets.sendServerDelayed(new SPacketNpcRarityTitleGet(state.npcId), state.npc, 5000);
        }
        String title = state.labelTitle;
        String rarityTitle = state.rarityTitle;
        if ((!title.isEmpty() || (showLR && !rarityTitle.isEmpty())) && nearby) {
            float titleScale = 0.6F;
            matrixStack.translate(0.0F, 4.0F, 0.0F);
            matrixStack.scale(titleScale, titleScale, titleScale);
            if (!title.isEmpty()) {
                Component component = Component.literal("<").append(Component.translatable(title)).append(">");
                submitNodeCollector.submitText(matrixStack, (float) (-font.width(component) / 2), 0.0F,
                        component.getVisualOrderText(), false, DisplayMode.NORMAL, light, color, backgroundAlpha, 0);
            }
            if (showLR && !rarityTitle.isEmpty()) {
                Component component = Component.translatable(rarityTitle);
                submitNodeCollector.submitText(matrixStack, (float) (-font.width(component) / 2), -27.0F,
                        component.getVisualOrderText(), false, DisplayMode.NORMAL, light, color, backgroundAlpha, 0);
            }
            matrixStack.scale(1.0F / titleScale, 1.0F / titleScale, 1.0F / titleScale);
            y = -9.65F;
        }

        Component name = state.labelName;
        submitNodeCollector.submitText(matrixStack, (float) (-font.width(name) / 2), y,
                name.getVisualOrderText(), false, DisplayMode.NORMAL, light, color, backgroundAlpha, 0);
        if (nearby) {
            submitNodeCollector.submitText(matrixStack, (float) (-font.width(name) / 2), y,
                    name.getVisualOrderText(), false, DisplayMode.NORMAL, light, color, 0, 0);
        }
        matrixStack.popPose();
    }

    @Deprecated
    public void renderNameTag(@Nonnull T npc, @Nonnull Component text, @Nonnull PoseStack matrixStack,
                              @Nonnull MultiBufferSource buffer, int light) {
        // 26.1 改为状态提取后由 submitNameDisplay 提交，旧立即入口保留空实现 有坑
    }

    @Deprecated
    protected void renderLivingLabel(T npc, PoseStack matrixStack, MultiBufferSource buffer, int light, String title) {
        // 26.1 文本通过 SubmitNodeCollector.submitText 提交，旧立即绘制入口保留空实现 有坑
    }

    protected void renderColor(EntityNPCInterface npc) {
        if (npc.hurtTime <= 0 && npc.deathTime <= 0) {
            float red = (float) (npc.display.getTint() >> 16 & 255) / 255.0F;
            float green = (float) (npc.display.getTint() >> 8 & 255) / 255.0F;
            float blue = (float) (npc.display.getTint() & 255) / 255.0F;
            LegacyRenderCompat.noop(red, green, blue, 1.0F);
        }
    }

    @Override
    protected void setupRotations(NpcRenderState state, @Nonnull PoseStack matrixScale, float bodyRot, float entityScale) {
        EntityNPCInterface npc = state.npc;
        if (npc != null && npc.isAlive()) {
            if (npc.isSleeping()) {
                matrixScale.mulPose(Axis.YP.rotationDegrees((float) npc.ais.orientation));
                matrixScale.mulPose(Axis.ZP.rotationDegrees(getFlipDegrees()));
                matrixScale.mulPose(Axis.YP.rotationDegrees(270.0F));
                return;
            } else if (npc.currentAnimation == 7) {
                matrixScale.mulPose(Axis.YP.rotationDegrees(270.0F - bodyRot));
                float scale = npc.display.getSize() / 5.0F;
                if (npc instanceof EntityCustomNpc customNpc) {
                    matrixScale.translate(-scale + customNpc.modelData.getLegsY() * scale, 0.14F, 0.0F);
                }
                matrixScale.mulPose(Axis.ZP.rotationDegrees(270.0F));
                matrixScale.mulPose(Axis.YP.rotationDegrees(270.0F));
                return;
            }
        }
        super.setupRotations(state, matrixScale, bodyRot, entityScale);
    }

    @Override
    protected void scale(NpcRenderState state, PoseStack matrixScale) {
        if (state.npc != null) {
            @SuppressWarnings("unchecked")
            T npc = (T) state.npc;
            scale(npc, matrixScale, state.partialTick);
        }
    }

    protected void scale(@Nonnull T npc, PoseStack matrixScale, float f) {
        renderColor(npc);
        float size = npc.display.getSize();
        matrixScale.scale(npc.scaleX / 5.0F * size, npc.scaleY / 5.0F * size, npc.scaleZ / 5.0F * size);
    }

    @Override
    protected int getModelTint(NpcRenderState state) {
        EntityNPCInterface npc = state.npc;
        if (npc == null || npc.hurtTime > 0 || npc.deathTime > 0) {
            return -1;
        }
        return 0xFF000000 | (npc.display.getTint() & 0x00FFFFFF);
    }

    @Override
    protected float getShadowRadius(NpcRenderState state) {
        if (state.hideDeadBody || state.hiddenForPlayer || state.npc == null) {
            return 0.0F;
        }
        float radius = state.npc.getBbWidth() * 0.8F * state.npc.display.getShadowSize();
        return radius * state.scale;
    }

    @Override
    public void submit(NpcRenderState state, PoseStack matrixStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        EntityNPCInterface npc = state.npc;
        if (npc == null || state.hideDeadBody || state.hiddenForPlayer) {
            return;
        }
        int stackSize = ((IPoseStackMixin) matrixStack).getPoseStack().size();
        try {
            currentNpc = npc;
            super.submit(state, matrixStack, submitNodeCollector, camera);
        } catch (Throwable throwable) {
            while (((IPoseStackMixin) matrixStack).getPoseStack().size() > stackSize) {
                matrixStack.popPose();
            }
            LogWriter.except(throwable);
        } finally {
            currentNpc = null;
        }
    }

    @Deprecated
    public void render(T npc, float entityYaw, float partialTicks, @Nonnull PoseStack matrixStack, @Nonnull MultiBufferSource buffer, int packedLight) {
        // 26.1 渲染改为 extractRenderState + submit，旧立即入口保留给旧子类编译但不绘制 有坑
    }

    @Override
    public @Nonnull Vec3 getRenderOffset(NpcRenderState state) {
        return super.getRenderOffset(state).add(state.npcRenderOffset);
    }

    private Vec3 computeRenderOffset(T npc, float partialTicks) {
        float xOffset = 0.0F;
        float yOffset = npc.currentAnimation == 0 ? npc.ais.bodyOffsetY / 10.0F - 0.5F : 0.0F;
        float zOffset = 0.0F;
        if (npc.isAlive()) {
            if (npc.isSleeping()) {
                float orientationRad = (float) Math.toRadians(npc.ais.orientation);
                xOffset = (float) (Math.cos(orientationRad) * 0.5F);
                zOffset = (float) (-Math.sin(orientationRad) * 0.5F);
                yOffset += 0.0575F;
            } else if (npc.currentAnimation != 1 && !npc.isPassenger()) {
                if (npc.isCrouching()) {
                    yOffset = (float) ((double) yOffset - 0.125D);
                }
            } else if (npc instanceof EntityCustomNpc cNpc) {
                yOffset -= 0.3F - cNpc.modelData.getLegsY() * 0.8F;
            }
        }
        return new Vec3(xOffset * (npc.display.getSize() / 5.0F),
                yOffset * (npc.display.getSize() / 5.0F),
                zOffset * (npc.display.getSize() / 5.0F));
    }

    public @Nonnull Vec3 getRenderOffset(T npc, float partialTicks) {
        return computeRenderOffset(npc, partialTicks);
    }

    protected float getBob(T npc, float partialTicks) {
        if (!npc.isKilled() && npc.display.getHasLivingAnimation()) {
            return npc.walkAnimation.position(partialTicks);
        }
        return 0.0F;
    }

    @Override
    public @Nonnull Identifier getTextureLocation(NpcRenderState state) {
        if (state.npc == null) {
            return DefaultPlayerSkin.getDefaultTexture();
        }
        @SuppressWarnings("unchecked")
        T npc = (T) state.npc;
        return getTextureLocation(npc);
    }

    public @Nonnull Identifier getTextureLocation(T npc) {
        if (npc.textureLocation == null) {
            if (npc.display.skinType == 0) {
                npc.textureLocation = Identifier.tryParse(npc.display.getSkinTexture());
            } else {
                if (npc.display.skinType == 1 && npc.display.playerProfile != null) {
                    Minecraft minecraft = Minecraft.getInstance();
                    PlayerSkin skin = minecraft.getSkinManager().createLookup(npc.display.playerProfile, false).get();
                    npc.textureLocation = skin.body().texturePath();
                } else if (npc.display.skinType == 2 && !npc.display.getSkinUrl().isEmpty()) {
                    try {
                        boolean fixSkin = npc instanceof EntityCustomNpc && ((EntityCustomNpc) npc).modelData.getEntity(npc) == null;
                        File file = ResourceDownloader.getUrlFile(npc.display.getSkinUrl(), fixSkin);
                        npc.textureLocation = ResourceDownloader.getUrlResourceLocation(npc.display.getSkinUrl(), fixSkin);
                        loadSkin(file, npc.textureLocation, npc.display.getSkinUrl(), fixSkin);
                    } catch (Exception e) {
                        LogWriter.error(e);
                    }
                }
            }
        }
        return npc.textureLocation == null ? DefaultPlayerSkin.getDefaultTexture() : npc.textureLocation;
    }

    private void loadSkin(File file, Identifier resource, String url, boolean fix64) {
        if (!REQUESTED_SKINS.add(resource)) {
            return;
        }
        // 26.1 TextureManager 不再提供带默认纹理的 getTexture；下载器迁移完前按资源 id 只请求一次，失败不重试 有坑
        ResourceDownloader.load(new ImageDownloadAlt(file, url, resource, DefaultPlayerSkin.getDefaultTexture(), fix64, () -> {}));
    }

}
