package noppes.npcs.client.renderer;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.MarkType;
import noppes.npcs.controllers.data.MarkData.Mark;
import noppes.npcs.shared.client.model.Model2DRenderer;

import java.util.HashMap;
import java.util.Map;

public class MarkRenderer {

	public static final Map<MarkType, Identifier> textureCash = new HashMap<>();
	public static final Map<MarkType, Identifier> modelCash = new HashMap<>();

	static {
		for (MarkType mt : MarkType.values()) {
			textureCash.put(mt, Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/marks/" + mt.name().toLowerCase() + ".png"));
			modelCash.put(mt, Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "models/util/" + mt.name().toLowerCase() + ".obj"));
		}
	}

	public static Model2DRenderer renderer = new Model2DRenderer(32, 32, 0, 0, 32, 32, modelCash.get(MarkType.EXCLAMATION));

	public static void render(RenderLivingEvent.Post<?, ?, ?> event, Mark mark) {
		// 26.1 Post 事件只给渲染状态与提交器 不再暴露实体和顶点缓冲 调用方已停用 标记绘制待迁移 有坑
	}

}
