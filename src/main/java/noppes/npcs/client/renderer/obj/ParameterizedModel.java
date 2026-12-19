package noppes.npcs.client.renderer.obj;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.obj.ObjModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 2026-12-19 有坑 26.1 的 OBJ 渲染接口已换掉 这里降级成占位 只保留类型和调用方需要的入口
 * 旧的 IGeometryBakingContext CompositeRenderable ForgeTextureMetadata IObjModelMixin 配套实现都已不可用
 * load 不再加载模型 render 不再绘制 等渲染体系按 26.1 的 ObjGeometry/QuadCollection 管线重做后再恢复
 */
public class ParameterizedModel {

    public Identifier modelLocation;
    public final List<String> visibleMeshes = new ArrayList<>();
    public final Map<String, Identifier> materialTextures = new HashMap<>();
    public final int colorMask;
    public final boolean reverseNormals;
    public ObjModel objModel;

    public ParameterizedModel(Identifier modelLocationIn, List<String> visibleMeshesIn, Map<String, Identifier> materialTexturesIn, boolean reverseNormalsIn,  int colorMaskIn) {
        modelLocation = modelLocationIn;
        colorMask = colorMaskIn;
        reverseNormals = reverseNormalsIn;
        if (visibleMeshesIn != null) { visibleMeshes.addAll(visibleMeshesIn); }
        if (materialTexturesIn != null) { materialTextures.putAll(materialTexturesIn); }
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof ParameterizedModel objPM)) { return false; }
        if (this == objPM) { return true; }
        if (colorMask != objPM.colorMask || !modelLocation.equals(objPM.modelLocation)) { return false; }
        if (visibleMeshes.isEmpty() && materialTextures.isEmpty() && objPM.visibleMeshes.isEmpty() && objPM.materialTextures.isEmpty()) { return true; }
        if (visibleMeshes.size() != objPM.visibleMeshes.size()) { return false; }
        for (String name : visibleMeshes) {
            if (!objPM.visibleMeshes.contains(name)) { return false; }
        }
        if (materialTextures.size() != objPM.materialTextures.size()) { return false; }
        for (String name : materialTextures.keySet()) {
            if (!objPM.materialTextures.containsKey(name) || !objPM.materialTextures.get(name).equals(materialTextures.get(name))) { return false; }
        }
        return true;
    }

    /**
     * 2026-12-19 有坑 这里故意不加载 objModel 保持 null
     * ModelBuffer 看到 objModel 为 null 会按模型缺失缓存并返回 null 不会进入绘制 也不会在渲染线程抛异常
     */
    public void load() {
        // 26.1 的 OBJ 烘焙改走 ObjGeometry + QuadCollection 旧 mixin 取面片法线的路子走不通 先留空
    }

    /**
     * 2026-12-19 有坑 原第 6 个参数类型 CompositeRenderable.Transforms 在 26.1 已移除
     * 改用 Object 占位 只为让 ModelBuffer 的现有调用继续编译 传什么都忽略 这里不绘制
     */
    public void render(PoseStack matrixStack, MultiBufferSource bufferSource, int lightMap, int overlay, float partialTick, Object transforms) {
        // 26.1 本项目渲染体系整体降级 暂不实现 OBJ 绘制
    }

}
