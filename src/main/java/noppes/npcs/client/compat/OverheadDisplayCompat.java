package noppes.npcs.client.compat;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.MarkType;
import noppes.npcs.client.ChatMessages;
import noppes.npcs.client.ClientEventHandler;
import noppes.npcs.client.renderer.MarkRenderer;
import noppes.npcs.client.renderer.RecordedGeometry;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.client.util.PoseStackCompat;
import noppes.npcs.controllers.data.MarkData;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.util.LogWriter;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public class OverheadDisplayCompat {
	private static final ContextKey<OverheadData> OVERHEAD = new ContextKey<>(
			Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "overhead_display"));

	@SubscribeEvent
	public static void onRegisterRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(
				new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
				OverheadDisplayCompat::extract);
	}

	private static void extract(LivingEntity entity, LivingEntityRenderState state) {
		if (entity instanceof EntityNPCInterface) { return; }
		OverheadData data = new OverheadData();
		extractMark(entity, state, data);
		extractChat(entity, data);
		if (data.mark != null || data.messages != null) {
			state.setRenderData(OVERHEAD, data);
		}
	}

	private static void extractMark(LivingEntity entity, LivingEntityRenderState state, OverheadData data) {
		if (!entity.isAlive() || !MarkData.hasMarksInGame()) { return; }
		Player viewer = Minecraft.getInstance().player;
		for (MarkData.Mark mark : MarkData.get(entity).marks) {
			if (mark.type == MarkType.NONE || !mark.availability.isAvailable(viewer)) { continue; }
			float rotation = (float) (entity.level().getGameTime() % 360L) / 0.25F;
			data.mark = new MarkRenderer.MarkDisplay(mark.type, mark.color, 1.0F, 1.0F,
					entity.yHeadRot, rotation, mark.rotate, mark.is3d, state.isInvisible, state.appearsGlowing());
			break;
		}
	}

	private static void extractChat(LivingEntity entity, OverheadData data) {
		if (!(entity instanceof Player player)) { return; }
		ChatMessages messages = ClientEventHandler.chatMessages.get(player);
		if (messages == null || !messages.hasMessage()) { return; }
		Player viewer = Minecraft.getInstance().player;
		data.messages = messages;
		data.nearby = viewer != null && isInRange(viewer, player);
	}

	@SubscribeEvent
	public static <T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> void onRenderLivingPost(RenderLivingEvent.Post<T, S, M> event) {
		S state = event.getRenderState();
		if (state instanceof RenderNPCInterface.NpcRenderState) { return; }
		OverheadData data = state.getRenderData(OVERHEAD);
		if (data == null) { return; }
		PoseStack poseStack = event.getPoseStack();
		SubmitNodeCollector collector = event.getSubmitNodeCollector();
		int depth = PoseStackCompat.depth(poseStack);
		try {
			if (data.mark != null) {
				MarkRenderer.submit(collector, poseStack, data.mark, state.boundingBoxHeight, state.lightCoords);
			}
			if (data.messages != null && data.messages.hasMessage()) {
				poseStack.pushPose();
				float offset = state.boundingBoxHeight * 1.2F;
				float textScale = 0.666667F * (state.boundingBoxHeight + 0.9F);
				poseStack.translate(0.0F, offset, 0.0F);
				RecordedGeometry geometry = new RecordedGeometry();
				data.messages.renderMessages(poseStack, geometry, textScale, data.nearby, state.lightCoords, true);
				poseStack.popPose();
				geometry.submit(collector);
			}
		} catch (Throwable throwable) {
			while (PoseStackCompat.depth(poseStack) > depth) { poseStack.popPose(); }
			LogWriter.except(throwable);
		}
	}

	private static boolean isInRange(Player main, Player target) {
		double y = Math.abs(main.getY() - target.getY());
		if (target.getY() >= 0.0 && y > 8.0) { return false; }
		return Math.abs(main.getX() - target.getX()) <= 8.0 && Math.abs(main.getZ() - target.getZ()) <= 8.0;
	}

	public static void clearMorphState(EntityRenderState state) {
		state.setRenderData(OVERHEAD, null);
	}

	private static final class OverheadData {
		MarkRenderer.MarkDisplay mark;
		ChatMessages messages;
		boolean nearby;
	}
}
