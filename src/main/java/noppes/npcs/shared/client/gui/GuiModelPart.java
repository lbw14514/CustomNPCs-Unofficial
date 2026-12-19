package noppes.npcs.shared.client.gui;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.gui.subgui.IPartSetting;
import noppes.npcs.client.compat.GuiPreview3DCompat;
import noppes.npcs.client.gui.select.SubGuiColorSelector;
import noppes.npcs.client.gui.SubGuiPartSetting;
import noppes.npcs.client.gui.model.GuiCreationParts;
import noppes.npcs.client.layer.LayerParts;
import noppes.npcs.client.parts.*;
import noppes.npcs.constants.BodyPart;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketCustomGuiParts;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiCheckBoxNop;
import noppes.npcs.shared.common.util.NopVector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@OnlyIn(Dist.CLIENT)
public class GuiModelPart extends GuiBasic {

    public static PlayerModel biped;
    protected static final Identifier resource = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/gui/components.png");
    protected static final int SIZE = 53;

    protected final GuiCreationParts parent;
    public ModelData modelData;
    public ModelData renderData = new ModelData(null);
    protected final int id;
    public float xPos;
    public float y;
    public boolean isHovered;

    protected List<MpmPart> all = new ArrayList<>();
    protected MpmPart part;
    protected MpmPartData data;
    protected boolean selected = true;
    protected boolean disableButtons = false;

    public int zPos = 0;
    public boolean basic = false;

    public GuiModelPart(GuiCreationParts parentIn, int idIn, float xPosIn, MpmPart mpmPartIn) {
        super();
        parent = parentIn;
        id = idIn;
        biped = new PlayerModel(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), true);
        modelData = ((EntityCustomNpc) parent.npc).modelData;

        xPos = xPosIn + (idIn % 2) * 70.0f;
        part = mpmPartIn;

        all.add(part);
        for (Map.Entry<Identifier, MpmPart> entry : MpmPartReader.PARTS.entrySet()) {
            if (entry.getValue().parentId != null && entry.getValue().parentId.equals(part.id)) {
                all.add(entry.getValue());
            }
        }
        for (MpmPart p : all) {
            data = modelData.mpmParts.stream().filter((mpmPartData) -> mpmPartData.partId.equals(p.id)).findFirst().orElse(null);
            if (data != null) {
                part = p;
                break;
            }
        }

        all = all.stream().sorted(Comparator.comparing((t) -> t.id)).collect(Collectors.toList());
        if (data == null) {
            if (!part.id.equals(ModelEyeData.RESOURCE) && !part.id.equals(ModelEyeData.RESOURCE_RIGHT) && !part.id.equals(ModelEyeData.RESOURCE_LEFT)) { data = new MpmPartData(); }
            else { data = new ModelEyeData(); }
            data.partId = part.id;
            data.usePlayerSkin = part.defaultUsePlayerSkins;
            selected = false;
        }
    }

    public GuiModelPart(GuiCreationParts parentIn, int idIn, float xPosIn, MpmPart mpmPartIn, boolean disableButtonsIn) {
        this(parentIn, idIn, xPosIn, mpmPartIn);
        disableButtons = disableButtonsIn;
    }

    @Override
    public void buttonEvent(GuiButtonNop button) {
        switch (button.id) {
            case 0: {
                if (!part.isEnabled || basic) { return; }
                selected = !selected;
                if (selected) { modelData.mpmParts.add(data); }
                else { modelData.mpmParts.removeIf((t) -> t.partId.equals(data.partId)); }
                modelData.refreshParts();
                save();
                break;
            } // selected
            case 1: {
                parent.setSubGui(new SubGuiColorSelector(data.getColor(), new SubGuiColorSelector.ColorCallback() {
                    @Override
                    public void color(int colorIn) {
                        data.setColor(colorIn);
                        save();
                    }
                    @Override
                    public void preColor(int colorIn) { data.setColor(colorIn); }
                }));
                break;
            } // color
            case 2: {
                parent.setSubGui(new SubGuiPartSetting(parent, data, part, (subGuiPart) -> save()));
                break;
            } // settings
            case 3: {
                part = all.get(button.getValue());
                data.partId = part.id;
                break;
            } // variant
        }
        parent.buttonEvent(button);
    }

    public void render(float yOffset, int hoverID, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        y = -yOffset + (float) Math.floor((float) id / 2.0f) * 70.0f + 7.0f;
        if (y < -67 || y > height - 5) { return; }
        isHovered = hoverID == id;
        customRender(graphics, mouseX, mouseY, partialTicks);
    }

    public void customRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        matrixStack.translate(xPos, y);
        // background
        graphics.fill(0, 0, 68, 68, 0x80000000);
        graphics.fill(1, 1, 67, 67, 0xFFC0C0C0);
        matrixStack.pushMatrix();
        // 26.1 的裁剪坐标会再过一遍当前姿态，这里用格内相对坐标避免缩略图被剪到屏幕外
        graphics.enableScissor(1, 1, 67, 67);
        if (!parent.hasSubGui()) { renderModel(graphics); }
        else if (parent.getSubGui() instanceof IPartSetting && disableButtons) { renderModel(graphics); }
        int x = 54;
        if (getButton(0) instanceof GuiCheckBoxNop checkBox && checkBox.selected()) {
            graphics.verticalLine(x, 0, 40, 0x80000000);
            graphics.horizontalLine(x + 1, x + 12, 26, 0x80000000);
            graphics.horizontalLine(x + 1, x + 12, 39, 0x80000000);
        }
        else if (!disableButtons) { graphics.verticalLine(x, 0, 14, 0x80000000); }
        if (!disableButtons) { graphics.horizontalLine(x + 1, x + 12, 13, 0x80000000); }
        for (GuiButtonNop button : wrapper.getComponents(GuiButtonNop.class)) { button.offsetHover((int) xPos, (int) y); }
        if (isHovered && !parent.hasSubGui()) {
            List<Component> text = new ArrayList<>();
            text.add(Component.translatable("gui.name")
                    .append(Component.literal(": "))
                    .append(Component.translatable(part.name)));
            text.add(Component.translatable("message.madeby", part.author));
            if (!part.isEnabled) {
                text.add(Component.translatable("gui.disabled"));
            }
            setHoverText(text);
        }
        matrixStack.popMatrix();
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        graphics.disableScissor();
        matrixStack.popMatrix();
    }

    @Override
    public void init() {
        super.init();
        if (disableButtons) { return; }
        int x = 55;
        int y = 1;
        addCheckBox(0, x, y, Component.empty(), null, selected)
                .setSize(12, 12);
        addButton(1, x, y += 13, Component.empty())
                .withSize(12, 12)
                .setHoverTexts("hover.set.color")
                .setTexture(resource)
                .setUV(98, 0, 24, 24);
        addButton(2, x, y += 13, Component.empty())
                .withSize(12, 12)
                .setHoverTexts("gui.settings")
                .setTexture(resource)
                .setUV(144, 0, 21, 21);
        if (all.size() > 1) {
            Object[] variants = new Object[all.size()];
            for (int i = 0; i < all.size(); i++) { variants[i] = i + 1; }
            addButton(3, x - 24, y + 27, true, 0, variants)
                    .withSize(36, 12)
                    .setHoverTexts("part.hover.variant");
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
        if (isHovered) { return super.mouseClicked(mouseX - xPos, mouseY - y, mouseButton); }
        return false;
    }

    @Override
    public void setHoverText(@Nullable List<Component> hoverText) { parent.setHoverText(hoverText); }

    @Override
    public void save() {
        Packets.sendServer(new SPacketCustomGuiParts(modelData.save()));
    }

    private void renderModel(GuiGraphicsExtractor graphics) {
        if (biped == null || !(parent.npc instanceof EntityCustomNpc npc)) { return; }
        // 外层姿态已平移到格子左上角，helper 会补旧版的 +1 和模型偏移
        GuiPreview3DCompat.renderModelPartPreview(graphics, npc, biped, modelData, renderData, part, data, 0.0F, 0.0F, zPos);
    }

}
