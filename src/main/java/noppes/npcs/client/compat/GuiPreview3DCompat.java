package noppes.npcs.client.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.client.layer.LayerParts;
import noppes.npcs.client.model.ModelNpcAlt;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.client.parts.ModelEyeData;
import noppes.npcs.client.parts.MpmPart;
import noppes.npcs.client.parts.MpmPartAbstractClient;
import noppes.npcs.client.parts.MpmPartData;
import noppes.npcs.client.parts.MpmPartEyes;
import noppes.npcs.client.parts.PartRenderType;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.constants.BodyPart;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.shared.common.util.NopVector3f;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 26.1 的 GUI 只接收延迟顶点状态 旧界面的立即 3D 预览在这里换算成 GUI 元素状态或实体离屏预览。
 */
public final class GuiPreview3DCompat {

    // GuiRenderer 在正交投影外再沿 z 平移 -11000 2D 图元落在远面 3D 预览要放到这段深度内
    private static final float DEPTH_BASE = 9000.0F;
    private static final float DEPTH_LIMIT = 1000.0F;
    private static final BlockDisplayContext BLOCK_CONTEXT = BlockDisplayContext.create();
    private static final Field RENDER_SETUP_FIELD = findRenderSetupField();

    private GuiPreview3DCompat() {
    }

    private static Field findRenderSetupField() {
        for (Field field : RenderType.class.getDeclaredFields()) {
            if (field.getType() == RenderSetup.class) {
                field.setAccessible(true);
                return field;
            }
        }
        return null;
    }

    private static float guiDepth(float z) {
        // 旧矩阵会随缩放把 z 推到几千 压缩后再夹进 GUI 可用深度带 保持相对遮挡顺序
        return DEPTH_BASE + Mth.clamp(z * 0.25F, -DEPTH_LIMIT, DEPTH_LIMIT - 1.0F);
    }

    /**
     * 把默认方块模型提交成 GUI 内的三维预览 返回 false 时调用方可退回物品图标。
     */
    public static boolean renderBlockPreview(GuiGraphicsExtractor graphics, BlockState state, BlockPos pos, Matrix4f transform,
                                             int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || state == null || state.isAir()) { return false; }
        try {
            PreviewModelState modelState = new PreviewModelState();
            minecraft.getBlockModelResolver().update(modelState, state, BLOCK_CONTEXT);
            List<BlockStateModelPart> parts = modelState.parts;
            if (parts == null || parts.isEmpty()) { return false; }
            Matrix4f full = new Matrix4f(transform);
            if (modelState.transformation != null) { full.mul(modelState.transformation); }
            int[] tints = modelState.tintLayers().toIntArray();
            List<GuiQuad> quads = new ArrayList<>();
            for (BlockStateModelPart part : parts) {
                for (Direction direction : Direction.values()) {
                    collectQuads(part.getQuads(direction), tints, quads);
                }
                collectQuads(part.getQuads(null), tints, quads);
            }
            if (quads.isEmpty()) { return false; }
            GuiBlockRenderState renderState = new GuiBlockRenderState(full, quads, light, overlay, graphics.peekScissorStack());
            if (renderState.bounds != null) {
                graphics.submitGuiElementRenderState(renderState);
            }
            return true;
        } catch (Exception e) {
            LogWriter.error("Error preview block " + state, e);
            return false;
        }
    }

    private static void collectQuads(List<BakedQuad> source, int[] tints, List<GuiQuad> target) {
        for (BakedQuad quad : source) {
            int tintIndex = quad.materialInfo().tintIndex();
            int tint = tintIndex >= 0 && tintIndex < tints.length ? tints[tintIndex] : -1;
            target.add(new GuiQuad(quad, (tint & 0x00FFFFFF) | 0xFF000000));
        }
    }

    /**
     * 离屏实体预览 以实体身体中心为旋转中心 位置为 GUI 坐标 缩放的单位为 GUI 像素每方块。
     */
    public static void renderEntityPreview(GuiGraphicsExtractor graphics, Entity entity, float centerX, float centerY,
                                           float pixelsPerUnit, float yawDegrees, float tiltDegrees, float rollDegrees) {
        if (entity == null) { return; }
        Minecraft minecraft = Minecraft.getInstance();
        EntityNPCInterface npc = entity instanceof EntityNPCInterface npcEntity ? npcEntity : null;
        LivingEntity living = entity instanceof LivingEntity livingEntity ? livingEntity : null;
        float oldYaw = entity.getYRot();
        float oldPitch = entity.getXRot();
        float oldBody = 0.0F, oldHead = 0.0F, oldHeadOld = 0.0F;
        if (living != null) {
            oldBody = living.yBodyRot;
            oldHead = living.yHeadRot;
            oldHeadOld = living.yHeadRotO;
        }
        int oldOrientation = 0;
        int oldShowName = 0;
        try {
            entity.setYRot(0.0F);
            entity.setXRot(0.0F);
            if (living != null) {
                living.yBodyRot = 0.0F;
                living.yHeadRot = 0.0F;
                living.yHeadRotO = 0.0F;
            }
            if (npc != null) {
                oldOrientation = npc.ais.orientation;
                npc.ais.orientation = 0;
                oldShowName = npc.display.getShowName();
                npc.display.setShowName(1);
            }
            EntityRenderState renderState = minecraft.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
            renderState.shadowPieces.clear();
            renderState.outlineColor = 0;
            if (renderState instanceof LivingEntityRenderState livingState) {
                livingState.bodyRot = 0.0F;
                livingState.yRot = 0.0F;
                livingState.xRot = 0.0F;
            }
            // 旧界面用矩阵旋转模型 26.1 只能让离屏相机旋转 基姿态沿用 GUI 实体预览已验证的翻转
            org.joml.Quaternionf orientation = new org.joml.Quaternionf().rotateY((float) Math.PI);
            orientation.mul(new org.joml.Quaternionf().rotateZ((float) Math.PI));
            orientation.mul(new org.joml.Quaternionf().rotateY((float) Math.toRadians(-yawDegrees)));
            orientation.mul(new org.joml.Quaternionf().rotateX((float) Math.toRadians(-tiltDegrees)));
            orientation.mul(new org.joml.Quaternionf().rotateZ((float) Math.toRadians(-rollDegrees)));
            float height = Math.max(0.5F, entity.getBbHeight());
            // 平移取旋转后的身体中心偏移 让旋转围绕实体中心而不是脚底
            Vector3f translation = new Vector3f(0.0F, -height * 0.5F, 0.0F).rotate(orientation);
            // 离屏纹理随矩形放大 限制单次预览尺寸避免高缩放配置把显存吃满
            float pixels = Mth.clamp(pixelsPerUnit, 8.0F, 200.0F);
            float half = Math.min(256.0F, (float) Math.ceil(pixels * Math.max(entity.getBbWidth() * 0.75F, height * 0.68F)) + 8.0F);
            int x0 = Math.round(centerX - half);
            int y0 = Math.round(centerY - half);
            int x1 = Math.round(centerX + half);
            int y1 = Math.round(centerY + half);
            if (x1 - x0 < 8 || y1 - y0 < 8) { return; }
            graphics.entity(renderState, pixels, translation, orientation, null, x0, y0, x1, y1);
        } catch (Exception e) {
            LogWriter.error("Error preview entity " + entity.getType(), e);
        } finally {
            entity.setYRot(oldYaw);
            entity.setXRot(oldPitch);
            if (living != null) {
                living.yBodyRot = oldBody;
                living.yHeadRot = oldHead;
                living.yHeadRotO = oldHeadOld;
            }
            if (npc != null) {
                npc.ais.orientation = oldOrientation;
                npc.display.setShowName(oldShowName);
            }
        }
    }

    // 旧编辑器在摆好姿态的矩阵里调实体渲染 现在先把显示实体和动画状态同步好
    public static void prepareAnimationEntity(EntityNPCInterface displayNpc, EntityNPCInterface sourceNpc) {
        if (displayNpc == null || sourceNpc == null) { return; }
        ModelNpcAlt.editAnimDataSelect.displayNpc = displayNpc;
        displayNpc.currentAnimation = sourceNpc.currentAnimation;
    }

    /**
     * 眼睛设置界面的头部和眼睛部件预览 旧实现直接写缓冲 26.1 捕获顶点后按 RenderType 管线和纹理回放。
     */
    public static void renderEyesHeadPreview(GuiGraphicsExtractor graphics, EntityCustomNpc npc, ModelEyeData eyeData, MpmPartEyes eyePart,
                                             PlayerModel biped, MpmPart hiddenPart, ModelData renderData, float guiLeft, float guiTop) {
        if (npc == null || eyeData == null || eyePart == null || biped == null || hiddenPart == null) { return; }
        try {
            Matrix4f matrix = ModelBuffer.guiMatrix(graphics);
            matrix.translate(guiLeft + 10.0F, guiTop + 11.0F, 1.0F);
            matrix.scale(1.0F, 1.0F, -1.0F);
            matrix.translate(19.0F, 43.0F, 25.0F);
            matrix.scale(100.0F, 100.0F, 100.0F);
            PoseStack poseStack = new PoseStack();
            poseStack.mulPose(matrix);
            PreviewRecorder recorder = new PreviewRecorder();
            try {
                biped.body.visible = !hiddenPart.hiddenParts.contains(BodyPart.BODY);
                biped.jacket.visible = biped.jacket.visible && biped.body.visible;
                biped.head.visible = !hiddenPart.hiddenParts.contains(BodyPart.HEAD);
                biped.hat.visible = biped.hat.visible && biped.head.visible;
                VertexConsumer headBuffer = recorder.getBuffer(RenderTypes.entityCutout(npc.textureLocation));
                biped.head.render(poseStack, headBuffer, 15728880, OverlayTexture.NO_OVERLAY);
                eyePart.pos = NopVector3f.ZERO;
                eyePart.rot = NopVector3f.ZERO;
                LayerParts.renderPart(eyeData, eyePart, poseStack, recorder, LightCoordsUtil.FULL_BRIGHT, npc, biped, renderData);
            } finally {
                recorder.submit(graphics);
            }
        } catch (Exception e) {
            LogWriter.error("Error preview eyes head", e);
        }
    }

    /**
     * 部件列表的小预览与眼睛设置共用同一套顶点捕获 只重放原版玩家模型和自定义部件层的几何。
     */
    public static void renderModelPartPreview(GuiGraphicsExtractor graphics, EntityCustomNpc npc, PlayerModel biped, ModelData modelData,
                                              ModelData renderData, MpmPart part, MpmPartData data, float baseX, float baseY, float zPos) {
        if (npc == null || biped == null || modelData == null || renderData == null || part == null) { return; }
        int light = LightCoordsUtil.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;
        renderData.mpmParts = modelData.mpmParts;
        try {
            Matrix4f matrix = ModelBuffer.guiMatrix(graphics);
            matrix.translate(baseX + 1.0F, baseY + 1.0F, 100.0F + zPos);
            if (part.menu.equals("part.arms")) { matrix.translate(10.0F, 5.0F, 0.0F); }
            else if (part.menu.equals("part.body")) { matrix.translate(6.0F, 0.0F, 0.0F); }
            matrix.scale(1.0F, 1.0F, -1.0F);
            PoseStack poseStack = new PoseStack();
            poseStack.mulPose(matrix);
            PreviewRecorder recorder = new PreviewRecorder();
            try {
                biped.leftLeg.visible = !part.hiddenParts.contains(BodyPart.LEFT_LEG) && !part.hiddenParts.contains(BodyPart.LEGS);
                biped.leftPants.visible = biped.leftPants.visible && biped.leftLeg.visible;
                biped.rightLeg.visible = !part.hiddenParts.contains(BodyPart.RIGHT_LEG) && !part.hiddenParts.contains(BodyPart.LEGS);
                biped.rightPants.visible = biped.rightPants.visible && biped.rightLeg.visible;
                biped.leftArm.visible = !part.hiddenParts.contains(BodyPart.LEFT_ARM) && !part.hiddenParts.contains(BodyPart.ARMS);
                biped.leftSleeve.visible = biped.leftSleeve.visible && biped.leftArm.visible;
                biped.rightArm.visible = !part.hiddenParts.contains(BodyPart.RIGHT_ARM) && !part.hiddenParts.contains(BodyPart.ARMS);
                biped.rightSleeve.visible = biped.rightSleeve.visible && biped.rightArm.visible;
                biped.body.visible = !part.hiddenParts.contains(BodyPart.BODY);
                biped.jacket.visible = biped.jacket.visible && biped.body.visible;
                biped.head.visible = !part.hiddenParts.contains(BodyPart.HEAD);
                biped.hat.visible = biped.hat.visible && biped.head.visible;
                VertexConsumer buffer = recorder.getBuffer(RenderTypes.entityCutout(npc.textureLocation));
                if (part.bodyPart == BodyPart.HEAD) {
                    poseStack.translate(32.0F, 46.0F, 25.0F);
                    poseStack.scale(36.0F, 36.0F, 36.0F);
                    poseStack.mulPose(Axis.XP.rotation(0.3926991F));
                    poseStack.mulPose(Axis.YP.rotation((float) part.previewRotation * 0.017453292F));
                    biped.head.render(poseStack, buffer, light, overlay);
                    biped.hat.render(poseStack, buffer, light, overlay);
                }
                if (part.bodyPart == BodyPart.LEGS) {
                    poseStack.translate(18.0F, 12.0F, 25.0F);
                    poseStack.scale(36.0F, 36.0F, 36.0F);
                    poseStack.mulPose(Axis.XP.rotation(0.3926991F));
                    poseStack.mulPose(Axis.YP.rotation((float) part.previewRotation * 0.017453292F));
                    biped.body.render(poseStack, buffer, light, overlay);
                    biped.jacket.render(poseStack, buffer, light, overlay);
                    if (part.animationType == noppes.npcs.client.parts.PartBehaviorType.LEGS) {
                        copyRot(part.getPart("right_leg"), biped.rightLeg);
                        copyRot(part.getPart("left_leg"), biped.leftLeg);
                    }
                    biped.rightLeg.render(poseStack, buffer, light, overlay);
                    biped.rightPants.render(poseStack, buffer, light, overlay);
                    biped.leftLeg.render(poseStack, buffer, light, overlay);
                    biped.leftPants.render(poseStack, buffer, light, overlay);
                }
                if (part.bodyPart == BodyPart.ARMS) {
                    poseStack.translate(18.0F, 12.0F, 25.0F);
                    poseStack.scale(36.0F, 36.0F, 36.0F);
                    poseStack.mulPose(Axis.XP.rotation(0.3926991F));
                    poseStack.mulPose(Axis.YP.rotation((float) part.previewRotation * 0.017453292F));
                    biped.body.render(poseStack, buffer, light, overlay);
                    biped.jacket.render(poseStack, buffer, light, overlay);
                    if (part.animationType == noppes.npcs.client.parts.PartBehaviorType.ARMS) {
                        copyRot(part.getPart("right_arm"), biped.rightArm);
                        copyRot(part.getPart("left_arm"), biped.leftArm);
                    }
                    biped.rightArm.render(poseStack, buffer, light, overlay);
                    biped.rightSleeve.render(poseStack, buffer, light, overlay);
                    biped.leftArm.render(poseStack, buffer, light, overlay);
                    biped.leftSleeve.render(poseStack, buffer, light, overlay);
                }
                if (part.bodyPart == BodyPart.BODY) {
                    poseStack.translate(18.0F, 18.0F, 25.0F);
                    poseStack.scale(36.0F, 36.0F, 36.0F);
                    poseStack.mulPose(Axis.XP.rotation(0.3926991F));
                    poseStack.mulPose(Axis.YP.rotation((float) part.previewRotation * 0.017453292F));
                    biped.body.render(poseStack, buffer, light, overlay);
                    biped.jacket.render(poseStack, buffer, light, overlay);
                }
                if (part.renderType != PartRenderType.NONE && part instanceof MpmPartAbstractClient partClient) {
                    partClient.pos = NopVector3f.ZERO;
                    partClient.rot = NopVector3f.ZERO;
                    LayerParts.renderPart(data, partClient, poseStack, recorder, light, npc, biped, renderData);
                }
            } finally {
                recorder.submit(graphics);
            }
        } catch (Exception e) {
            LogWriter.error("Error preview model part " + part.id, e);
        }
    }

    private static void copyRot(noppes.npcs.client.parts.ModelPartWrapper wrapper, net.minecraft.client.model.geom.ModelPart modelPart) {
        if (wrapper == null) { return; }
        wrapper.setRot(new NopVector3f(modelPart.xRot, modelPart.yRot, modelPart.zRot));
        wrapper.setPos(new NopVector3f(modelPart.x, modelPart.y, modelPart.z));
    }

    private static final class PreviewModelState extends BlockModelRenderState {
        private List<BlockStateModelPart> parts;
        private org.joml.Matrix4fc transformation;

        @Override
        public List<BlockStateModelPart> setupModel(org.joml.Matrix4fc transformation, boolean hasTranslucency) {
            this.transformation = transformation;
            this.parts = super.setupModel(transformation, hasTranslucency);
            return this.parts;
        }
    }

    private record GuiQuad(BakedQuad quad, int color) {
    }

    private static final class GuiBlockRenderState implements GuiElementRenderState {
        private final RenderPipeline pipeline;
        private final TextureSetup textureSetup;
        private final Matrix4f transform;
        private final Matrix3f normalMatrix;
        private final List<GuiQuad> quads;
        private final int light;
        private final int overlay;
        private final ScreenRectangle scissor;
        private final ScreenRectangle bounds;

        private GuiBlockRenderState(Matrix4f transform, List<GuiQuad> quads, int light, int overlay, ScreenRectangle scissor) {
            this.pipeline = RenderPipelines.ENTITY_TRANSLUCENT;
            Minecraft minecraft = Minecraft.getInstance();
            AbstractTexture atlas = minecraft.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
            this.textureSetup = new TextureSetup(atlas.getTextureView(), minecraft.gameRenderer.overlayTexture().getTextureView(),
                    minecraft.gameRenderer.lightmap(), atlas.getSampler(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            this.transform = transform;
            this.normalMatrix = new Matrix3f(transform).invert().transpose();
            this.quads = quads;
            this.light = light;
            this.overlay = overlay;
            this.scissor = scissor;
            this.bounds = calculateBounds(quads, transform, scissor);
        }

        private static ScreenRectangle calculateBounds(List<GuiQuad> quads, Matrix4f transform, ScreenRectangle scissor) {
            float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            Vector3f position = new Vector3f();
            for (GuiQuad guiQuad : quads) {
                BakedQuad quad = guiQuad.quad();
                for (int vertex = 0; vertex < 4; vertex++) {
                    transform.transformPosition(quad.position(vertex), position);
                    minX = Math.min(minX, position.x());
                    minY = Math.min(minY, position.y());
                    maxX = Math.max(maxX, position.x());
                    maxY = Math.max(maxY, position.y());
                }
            }
            if (!(minX < maxX) || !(minY < maxY)) { return null; }
            int left = Mth.floor(minX);
            int top = Mth.floor(minY);
            ScreenRectangle rect = new ScreenRectangle(left, top, Mth.ceil(maxX) - left, Mth.ceil(maxY) - top);
            return scissor != null ? scissor.intersection(rect) : rect;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            QuadInstance instance = new QuadInstance();
            instance.setLightCoords(light);
            instance.setOverlayCoords(overlay);
            Vector3f position = new Vector3f();
            Vector3f faceNormal = new Vector3f();
            Vector3f normal = new Vector3f();
            for (GuiQuad guiQuad : quads) {
                BakedQuad quad = guiQuad.quad();
                instance.setColor(guiQuad.color());
                int lightEmission = quad.materialInfo().lightEmission();
                Vector3fc baseNormal = quad.direction().getUnitVec3f();
                normalMatrix.transform(baseNormal, faceNormal);
                if (!(faceNormal.lengthSquared() > 1.0E-8F)) { faceNormal.set(baseNormal); } else { faceNormal.normalize(); }
                for (int vertex = 0; vertex < 4; vertex++) {
                    int packedNormal = quad.bakedNormals().normal(vertex);
                    if (net.neoforged.neoforge.client.model.quad.BakedNormals.isUnspecified(packedNormal)) {
                        normal.set(faceNormal);
                    } else {
                        net.neoforged.neoforge.client.model.quad.BakedNormals.unpack(packedNormal, normal);
                        normalMatrix.transform(normal, normal);
                        if (!(normal.lengthSquared() > 1.0E-8F)) { normal.set(baseNormal); } else { normal.normalize(); }
                    }
                    transform.transformPosition(quad.position(vertex), position);
                    long packedUv = quad.packedUV(vertex);
                    consumer.addVertex(position.x(), position.y(), guiDepth(position.z()));
                    consumer.setColor(ARGB.multiply(instance.getColor(vertex), quad.bakedColors().color(vertex)));
                    consumer.setUv(UVPair.unpackU(packedUv), UVPair.unpackV(packedUv));
                    consumer.setOverlay(instance.overlayCoords());
                    consumer.setLight(instance.getLightCoordsWithEmission(vertex, lightEmission));
                    consumer.setNormal(normal.x(), normal.y(), normal.z());
                }
            }
        }

        @Override public RenderPipeline pipeline() { return pipeline; }
        @Override public TextureSetup textureSetup() { return textureSetup; }
        @Override public ScreenRectangle scissorArea() { return scissor; }
        @Override public ScreenRectangle bounds() { return bounds; }
    }

    private static TextureSetup textureSetupOf(RenderType type) {
        try {
            if (RENDER_SETUP_FIELD != null) {
                RenderSetup setup = (RenderSetup) RENDER_SETUP_FIELD.get(type);
                if (setup != null) {
                    Map<String, RenderSetup.TextureAndSampler> textures = setup.getTextures();
                    RenderSetup.TextureAndSampler s0 = textures.get("Sampler0");
                    RenderSetup.TextureAndSampler s1 = textures.get("Sampler1");
                    RenderSetup.TextureAndSampler s2 = textures.get("Sampler2");
                    return new TextureSetup(
                            s0 == null ? null : s0.textureView(), s1 == null ? null : s1.textureView(), s2 == null ? null : s2.textureView(),
                            s0 == null ? null : s0.sampler(), s1 == null ? null : s1.sampler(), s2 == null ? null : s2.sampler());
                }
            }
        } catch (Exception e) {
            LogWriter.error("Error resolve render type textures " + type, e);
        }
        return TextureSetup.noTexture();
    }

    private static final class PreviewRecorder implements MultiBufferSource {
        private final Map<RenderType, List<RecordedVertex>> buffers = new LinkedHashMap<>();

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            return new RecorderVertexConsumer(buffers.computeIfAbsent(renderType, key -> new ArrayList<>()));
        }

        private void submit(GuiGraphicsExtractor graphics) {
            if (buffers.isEmpty()) { return; }
            ScreenRectangle scissor = graphics.peekScissorStack();
            for (Map.Entry<RenderType, List<RecordedVertex>> entry : buffers.entrySet()) {
                List<RecordedVertex> vertices = entry.getValue();
                if (vertices.isEmpty()) { continue; }
                ScreenRectangle bounds = boundsOf(vertices, scissor);
                if (bounds == null) { continue; }
                RenderType renderType = entry.getKey();
                graphics.submitGuiElementRenderState(new GuiRecordedRenderState(renderType.pipeline(), textureSetupOf(renderType),
                        vertices, bounds, scissor));
            }
            buffers.clear();
        }

        private static ScreenRectangle boundsOf(List<RecordedVertex> vertices, ScreenRectangle scissor) {
            float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
            float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            for (RecordedVertex vertex : vertices) {
                minX = Math.min(minX, vertex.x);
                minY = Math.min(minY, vertex.y);
                maxX = Math.max(maxX, vertex.x);
                maxY = Math.max(maxY, vertex.y);
            }
            if (!(minX < maxX) || !(minY < maxY)) { return null; }
            int left = Mth.floor(minX);
            int top = Mth.floor(minY);
            ScreenRectangle rect = new ScreenRectangle(left, top, Mth.ceil(maxX) - left, Mth.ceil(maxY) - top);
            return scissor != null ? scissor.intersection(rect) : rect;
        }
    }

    private static final class GuiRecordedRenderState implements GuiElementRenderState {
        private final RenderPipeline pipeline;
        private final TextureSetup textureSetup;
        private final List<RecordedVertex> vertices;
        private final ScreenRectangle bounds;
        private final ScreenRectangle scissor;

        private GuiRecordedRenderState(RenderPipeline pipeline, TextureSetup textureSetup, List<RecordedVertex> vertices,
                                       ScreenRectangle bounds, ScreenRectangle scissor) {
            this.pipeline = pipeline;
            this.textureSetup = textureSetup;
            this.vertices = vertices;
            this.bounds = bounds;
            this.scissor = scissor;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (RecordedVertex vertex : vertices) {
                consumer.addVertex(vertex.x, vertex.y, guiDepth(vertex.z));
                consumer.setColor(vertex.color);
                consumer.setUv(vertex.u, vertex.v);
                consumer.setUv1(vertex.uv1u, vertex.uv1v);
                consumer.setUv2(vertex.uv2u, vertex.uv2v);
                consumer.setNormal(vertex.nx, vertex.ny, vertex.nz);
                consumer.setLineWidth(vertex.lineWidth);
            }
        }

        @Override public RenderPipeline pipeline() { return pipeline; }
        @Override public TextureSetup textureSetup() { return textureSetup; }
        @Override public ScreenRectangle scissorArea() { return scissor; }
        @Override public ScreenRectangle bounds() { return bounds; }
    }

    private static final class RecordedVertex {
        float x, y, z;
        int color = -1;
        float u, v;
        int uv1u, uv1v, uv2u, uv2v;
        float nx, ny = 1.0F, nz;
        float lineWidth = 1.0F;
    }

    private static final class RecorderVertexConsumer implements VertexConsumer {
        private final List<RecordedVertex> vertices;
        private RecordedVertex current;

        private RecorderVertexConsumer(List<RecordedVertex> vertices) {
            this.vertices = vertices;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            current = new RecordedVertex();
            current.x = x;
            current.y = y;
            current.z = z;
            vertices.add(current);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (current != null) {
                current.color = (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            if (current != null) { current.color = color; }
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (current != null) { current.u = u; current.v = v; }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (current != null) { current.uv1u = u; current.uv1v = v; }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (current != null) { current.uv2u = u; current.uv2v = v; }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (current != null) { current.nx = x; current.ny = y; current.nz = z; }
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            if (current != null) { current.lineWidth = width; }
            return this;
        }
    }
}
