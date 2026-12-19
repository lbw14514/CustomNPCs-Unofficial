package noppes.npcs.client;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomEntities;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.model.*;
import noppes.npcs.client.renderer.RenderCustomNpc;
import noppes.npcs.client.renderer.RenderNPCInterface;
import noppes.npcs.client.renderer.RenderNPCPony;
import noppes.npcs.client.renderer.RenderNpcCrystal;
import noppes.npcs.client.renderer.RenderNpcDragon;
import noppes.npcs.client.renderer.RenderNpcSlime;
import noppes.npcs.client.renderer.RenderProjectile;
import noppes.npcs.client.renderer.blocks.*;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = CustomNpcs.MODID,
   value = {Dist.CLIENT}
)
public class CustomRenderers {

   @OnlyIn(Dist.CLIENT)
   @SubscribeEvent
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static void registerEntityRenderer(RegisterRenderers event) {
      CustomNpcs.debugData.start("Mod");
      // mod entities
      // 2026-12-19 有坑 26.1 的实体渲染器是 EntityRenderer<T, S> 仓库里的 RenderNPC* 还是旧泛型和旧渲染入口
      // 这里按 26.1 的事件签名注册 返回前经 Object 强转成裸 EntityRenderer 占位 等渲染器本身迁移完再删掉强转
      event.registerEntityRenderer(CustomEntities.entityNpcPony, manager -> (EntityRenderer) (Object) new RenderNPCPony(manager, new ModelPony<>()));
      event.registerEntityRenderer(CustomEntities.entityNpcCrystal, manager -> (EntityRenderer) (Object) new RenderNpcCrystal(manager, new ModelNpcCrystal<>()));
      event.registerEntityRenderer(CustomEntities.entityNpcDragon, manager -> (EntityRenderer) (Object) new RenderNpcDragon(manager, new ModelNpcDragon<>(), 0.5F));
      event.registerEntityRenderer(CustomEntities.entityNpcSlime, manager -> (EntityRenderer) (Object) new RenderNpcSlime(manager, new ModelNpcSlime<>(16), new ModelNpcSlime<>(0), 0.25F));
      event.registerEntityRenderer(CustomEntities.entityProjectile, manager -> (EntityRenderer) (Object) new RenderProjectile(manager));
      event.registerEntityRenderer(CustomEntities.entityCustomNpc, manager -> (EntityRenderer) (Object) new RenderCustomNpc(manager, new ModelNpcAlt(manager.getModelSet().bakeLayer(ModelLayers.PLAYER), false)));
      event.registerEntityRenderer(CustomEntities.entityNPC64x32, manager -> (EntityRenderer) (Object) new RenderCustomNpc(manager, new ModelPlayer64x32(manager.getModelSet().bakeLayer(ModelLayers.PLAYER))));
      event.registerEntityRenderer(CustomEntities.entityNPCGolem, manager -> (EntityRenderer) (Object) new RenderNPCInterface(manager, new ModelNPCGolem(), 0.0F));
      event.registerEntityRenderer(CustomEntities.entityNpcAlex, manager -> (EntityRenderer) (Object) new RenderCustomNpc(manager, new ModelNpcAlt(manager.getModelSet().bakeLayer(ModelLayers.PLAYER_SLIM), true)));
      event.registerEntityRenderer(CustomEntities.entityNpcClassicPlayer, manager -> (EntityRenderer) (Object) new RenderCustomNpc(manager, new ModelClassicPlayer<>(manager.getModelSet().bakeLayer(ModelLayers.PLAYER), 0.0F)));
      // mod blocks
      // 2026-12-19 有坑 26.1 的方块实体渲染器是 BlockEntityRenderer<T, S> 且改成 createRenderState/extractRenderState/submit 状态提交制
      // 各 Block*Renderer 仍是旧的单泛型 render 写法 这里同样经 Object 强转成裸 BlockEntityRenderer 占位 等它们迁完再删
      event.registerBlockEntityRenderer(CustomBlocks.tile_anvil, manager -> (BlockEntityRenderer) (Object) new BlockCarpentryBenchRenderer(manager));
      event.registerBlockEntityRenderer(CustomBlocks.tile_mailbox, manager -> (BlockEntityRenderer) (Object) new BlockMailboxRenderer(manager));
      event.registerBlockEntityRenderer(CustomBlocks.tile_scripted, manager -> (BlockEntityRenderer) (Object) new BlockScriptedRenderer(manager));
      event.registerBlockEntityRenderer(CustomBlocks.tile_scripteddoor, manager -> (BlockEntityRenderer) (Object) new BlockDoorRenderer(manager));
      event.registerBlockEntityRenderer(CustomBlocks.tile_copy, manager -> (BlockEntityRenderer) (Object) new BlockCopyRenderer(manager));
      event.registerBlockEntityRenderer(CustomBlocks.tile_builder, manager -> (BlockEntityRenderer) (Object) new BlockBuilderRenderer(manager));
      // custom blocks
      if (CustomBlocks.tile_custom_portal != null) { event.registerBlockEntityRenderer(CustomBlocks.tile_custom_portal, manager -> (BlockEntityRenderer) (Object) new BlockPortalRenderer(manager)); }
      if (CustomBlocks.tile_custom_chest != null) { event.registerBlockEntityRenderer(CustomBlocks.tile_custom_chest, manager -> (BlockEntityRenderer) (Object) new BlockChestRenderer(manager)); }
      CustomNpcs.debugData.end("Mod");
   }

}
