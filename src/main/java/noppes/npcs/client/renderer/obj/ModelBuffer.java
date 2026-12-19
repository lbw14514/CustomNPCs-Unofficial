package noppes.npcs.client.renderer.obj;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.shared.common.util.LogWriter;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;

import java.util.*;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class ModelBuffer {

    /** parameterized rendered models */
    protected static final Map<String, ParameterizedModel> MODELS = new HashMap<>(); // list of parameterized
    /** missing models so as not to freeze the client */
    private static final List<Identifier> NOT_FOUND = new ArrayList<>();

    /**
     * Attempting to display an OBJ model
     * With all model settings checked
     *
     * @param matrixStack - current matrix
     * @param bufferSource - buffer with rendering settings
     * @param modelLocation - resource for the location of the OBJ model
     * @param visibleMeshes - list of names of meshes/grids that need to be displayed from model
     * @param materialTextures - texture replacement map. Key is a resource for a texture from a material, Value is a new resource texture
     * @param lightMap - [0 <-> 15728880] lighting shade "LightTexture"
     * @param overlay - [0 <-> 655360] lighting from the world "OverlayTexture"
     * @param colorMask - color of the mask applied to the model
     */
    public static void render(PoseStack matrixStack,
                              MultiBufferSource bufferSource,
                              Identifier modelLocation,
                              List<String> visibleMeshes,
                              Map<String, Identifier> materialTextures,
                              int lightMap, int overlay, int colorMask) {
        render(getParameterizedModel(modelLocation, visibleMeshes, materialTextures, false, colorMask), matrixStack, bufferSource, lightMap, overlay);
    }

    /**
     * Trying to quickly display a finished OBJ model
     *
     * @param model - generated custom model
     * @param matrixStack - current matrix
     * @param bufferSource - buffer with rendering settings
     * @param lightMap - [0 <-> 15728880] lighting shade "LightTexture"
     * @param overlay - [0 <-> 655360] lighting from the world "OverlayTexture"
     */
    public static void render(ParameterizedModel model, PoseStack matrixStack, MultiBufferSource bufferSource, int lightMap, int overlay) {
        trimCache();
        if (model != null) {
            try { model.render(matrixStack, bufferSource, lightMap, overlay, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), null); }
            catch (Exception e) {
                LogWriter.error("Error render OBJ model \"" + model.modelLocation + "\"", e);
                NOT_FOUND.add(model.modelLocation);
            }
        }
    }

    public static void submit(ParameterizedModel model, PoseStack matrixStack, SubmitNodeCollector collector, int lightMap, int overlay) {
        trimCache();
        if (model != null) { model.submit(collector, matrixStack, lightMap, overlay); }
    }

    public static Matrix4f guiMatrix(GuiGraphicsExtractor graphics) {
        Matrix3x2f affine = new Matrix3x2f(graphics.pose());
        // JOML 2D 平移在第三列 m20/m21 4x4 平移在第四列 m30/m31 映射错会把平移写进 z 轴
        return new Matrix4f()
                .m00(affine.m00()).m01(affine.m01())
                .m10(affine.m10()).m11(affine.m11())
                .m30(affine.m20()).m31(affine.m21());
    }

    public static void submitGui(GuiGraphicsExtractor graphics, ParameterizedModel model, Matrix4f transform, int lightMap, int overlay) {
        submitGui(graphics, model, transform, lightMap, overlay, 0xFFFFFFFF, true);
    }

    public static void submitGui(GuiGraphicsExtractor graphics, ParameterizedModel model, Matrix4f transform, int lightMap, int overlay, int argbColor, boolean blend) {
        trimCache();
        if (model == null) { return; }
        try {
            model.submitGui(graphics, transform, lightMap, overlay, argbColor, blend);
        } catch (Exception e) {
            LogWriter.error("Error render OBJ model \"" + model.modelLocation + "\"", e);
            NOT_FOUND.add(model.modelLocation);
        }
    }

    /**
     * formation of the 3B model
     *
     * @param modelLocation - resource for the location of the OBJ model
     * @param visibleMeshes - list of names of meshes/grids that need to be displayed from model
     * @param materialTextures - texture replacement map. Key is a resource for a texture from a material, Value is a new resource texture
     * @param colorMask - color of the mask applied to the model
     * @return generated custom model
     */
    public static ParameterizedModel getParameterizedModel(Identifier modelLocation,
                                                           List<String> visibleMeshes,
                                                           Map<String, Identifier> materialTextures,
                                                           boolean reverseNormals, int colorMask) {
        if (modelLocation == null || NOT_FOUND.contains(modelLocation)) { return null; }

        String key = getKey(modelLocation, visibleMeshes, materialTextures, reverseNormals, colorMask);
        ParameterizedModel model = MODELS.get(key);
        if (model == null) { MODELS.put(key, model = new ParameterizedModel(modelLocation, visibleMeshes, materialTextures, reverseNormals, colorMask)); }
        if (!model.isLoaded()) { model.load(); }
        if (!model.isLoaded()) { NOT_FOUND.add(modelLocation); return null; }
        return model;
    }

    private static String getKey(Identifier modelLocation, List<String> visibleMeshes, Map<String, Identifier> materialTextures,
                                 boolean reverseNormals, int colorMask) {
        StringBuilder key = new StringBuilder(String.valueOf(modelLocation));
        if (visibleMeshes != null) {
            List<String> meshes = new ArrayList<>(visibleMeshes);
            Collections.sort(meshes);
            key.append(";[");
            for (String mesh : meshes) { key.append(mesh).append(","); }
            key.append("]");
        }
        if (materialTextures != null) {
            TreeMap<String, Identifier> map = materialTextures instanceof TreeMap ? (TreeMap<String, Identifier>) materialTextures : new TreeMap<>(materialTextures);
            key.append(";{");
            for (String material : map.keySet()) { key.append("_").append(material).append("=").append(map.get(material)).append(","); }
            key.append("}");
        }
        key.append(";").append(reverseNormals).append(";").append(colorMask);
        return key.toString();
    }

    private static void trimCache() {
        for (String key : new ArrayList<>(MODELS.keySet())) {
            if (MODELS.size() <= 500) { break; }
            MODELS.remove(key);
        }
   }

}
