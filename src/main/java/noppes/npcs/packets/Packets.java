package noppes.npcs.packets;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import noppes.npcs.CustomNpcs;
import noppes.npcs.packets.client.*;
import noppes.npcs.packets.server.*;
import noppes.npcs.shared.common.PacketBasic;
import noppes.npcs.shared.common.PacketServerBasic;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.CustomNPCsScheduler;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class Packets {

   protected static final String PROTOCOL = "CNPCS";
   protected static int totalIndex;
   protected static final Map<Integer, PacketMeta> PACKETS = new HashMap<>();
   protected static final Map<Class<?>, Integer> CLASS_IDS = new HashMap<>();

   private record PacketMeta(Class<? extends PacketBasic> type, Method encode, Method decode, boolean serverBound) {}

   // New Unofficial (BetaZavr)
   private static final Map<Object, Long> delaySendMap = new HashMap<>();
   private static final List<Class<? extends PacketBasic>> ignoredDebug = new ArrayList<>();
   static {
      ignoredDebug.add(SPacketPlayerMousePressed.class);
      ignoredDebug.add(SPacketPlayerKeyPressed.class);
      ignoredDebug.add(SPacketPlayerSound.class);
      ignoredDebug.add(SPacketPlayerIsMoved.class);
      ignoredDebug.add(SPacketPlayerScreen.class);
      ignoredDebug.add(SPacketScriptConsole.class);
      ignoredDebug.add(SPacketScriptText.class);
      ignoredDebug.add(SPacketGetMovingPath.class);
      ignoredDebug.add(SPacketNpcRarityTitleGet.class);
      ignoredDebug.add(SPacketQuestCompletionCheckAll.class);

      ignoredDebug.add(PacketScriptConsole.class);
      ignoredDebug.add(PacketScriptText.class);
      ignoredDebug.add(PacketSyncUpdate.class);
      ignoredDebug.add(PacketEyeBlink.class);
      ignoredDebug.add(PacketMenuSave.class);
      ignoredDebug.add(PacketNpcNavigation.class);
      ignoredDebug.add(PacketNpcTarget.class);
      ignoredDebug.add(PacketNpcRarityTitleSet.class);
      ignoredDebug.add(PacketSync.class);
      ignoredDebug.add(PacketCustomAnimationBaseSet.class);
      ignoredDebug.add(PacketCustomAnimationRun.class);
      ignoredDebug.add(PacketCustomAnimationStop.class);
      ignoredDebug.add(PacketPlaySound.class);
      ignoredDebug.add(PacketUpdatePhysics.class);
      ignoredDebug.add(PacketNpcLookPos.class);
   }

   public static void registerPayloads(RegisterPayloadHandlersEvent event) {
      totalIndex = 0;
      PACKETS.clear();
      CLASS_IDS.clear();
      registerPackets();
      event.registrar("1").playBidirectional(NetworkEnvelopePayload.TYPE, NetworkEnvelopePayload.STREAM_CODEC, Packets::handlePayload, Packets::handlePayload);
   }

   private static void registerPackets() {
      // Server -> Client
      register(PacketAchievement.class);
      register(PacketChat.class);
      register(PacketChatBubble.class);
      register(PacketConfigFont.class);
      register(PacketDialog.class);
      register(PacketDialogDummy.class);
      register(PacketEyeBlink.class);
      register(PacketGuiCloneOpen.class);
      register(PacketGuiClose.class);
      register(PacketGuiData.class);
      register(PacketGuiComponentUpdate.class);
      register(PacketGuiError.class);
      register(PacketGuiOpen.class);
      register(PacketGuiScrollData.class);
      register(PacketGuiScrollList.class);
      register(PacketGuiScrollSelected.class);
      register(PacketGuiUpdate.class);
      register(PacketItemUpdate.class);
      register(PacketMarkData.class);
      register(PacketNpcDelete.class);
      register(PacketNpcEdit.class);
      register(PacketNpcRole.class);
      register(PacketNpcUpdate.class);
      register(PacketParticle.class);
      register(PacketPlayMusic.class);
      register(PacketPlaySound.class);
      register(PacketQuestCompletion.class);
      register(PacketSync.class);
      register(PacketSyncRemove.class);
      register(PacketSyncUpdate.class);
      register(PacketNpcVisibleFalse.class);
      register(PacketNpcVisibleTrue.class);
      register(PacketGuiParts.class);
      register(PacketSoundGUIOpen.class);
      register(PacketNpcRotationUpdate.class);

      // New Unofficial (Goodbird)
      register(PacketSyncRecipeUpdate.class);
      register(PacketSyncRecipeRemove.class);
      register(PacketUpdatePhysics.class);
      register(PacketOverlayShow.class);
      register(PacketOverlayHide.class);
      register(PacketHideAllOverlays.class);

      // New Unofficial (BetaZavr)
      register(PacketSpeak.class);
      register(PacketClientScripts.class);
      register(PacketSendFileList.class);
      register(PacketSendFilePart.class);
      register(PacketEventNames.class);
      register(PacketRemoteNpcsEntity.class);
      register(PacketSkin.class);
      register(PacketDetectHeldItem.class);
      register(PacketDataGuiOpen.class);
      register(PacketScriptText.class);
      register(PacketScriptConsole.class);
      register(PacketDebug.class);
      register(PacketCustomNBT.class);
      register(PacketStopSound.class);
      register(PacketClearMarcets.class);
      register(PacketUpdateMarcetGui.class);
      register(PacketDealData.class);
      register(PacketMarcetData.class);
      register(PacketMarcetRemove.class);
      register(PacketDealUpdate.class);
      register(PacketMarcetClose.class);
      register(PacketOpenCase.class);
      register(PacketPermissionMenu.class);
      register(PacketPermissionGlobal.class);
      register(PacketDropTemplateClear.class);
      register(PacketDropTemplateSave.class);
      register(PacketOverworldTime.class);
      register(PacketBankSetPlayer.class);
      register(PacketBankClearPos.class);
      register(PacketBankReOpen.class);
      register(PacketBankSave.class);
      register(PacketSaveSchematic.class);
      register(PacketScriptError.class);
      register(PacketNpcNavigation.class);
      register(PacketNpcTarget.class);
      register(PacketMenuSave.class);
      register(PacketCustomAnimationSet.class);
      register(PacketCustomAnimationStop.class);
      register(PacketCustomAnimationBaseSet.class);
      register(PacketCustomAnimationRun.class);
      register(PacketCustomEmotionStop.class);
      register(PacketCustomEmotionRun.class);
      register(PacketNpcInitData.class);
      register(PacketNpcLookPos.class);
      register(PacketNpcRarityTitleSet.class);
      register(PacketBorderData.class);
      register(PacketBorderClear.class);
      register(PacketHeapAnalyzer.class);
      register(PacketAuctionHouseSet.class);
      register(PacketAuctionHouseAddLots.class);
      register(PacketAuctionLotRemoved.class);
      register(PacketAuctionLotUpdate.class);

      // Client -> Server
      register(SPacketBankGet.class);
      register(SPacketBankRemove.class);
      register(SPacketBankSave.class);
      register(SPacketBanksGet.class);
      register(SPacketBankBuy.class);
      register(SPacketCloneList.class);
      register(SPacketCloneNameCheck.class);
      register(SPacketCloneRemove.class);
      register(SPacketCloneSave.class);
      register(SPacketCompanionOpenInv.class);
      register(SPacketCompanionTalentExp.class);
      register(SPacketDialogCategoryRemove.class);
      register(SPacketDialogRemove.class);
      register(SPacketDialogSelected.class);
      register(SPacketDimensionsGet.class);
      register(SPacketDimensionTeleport.class);
      register(SPacketFactionGet.class);
      register(SPacketFactionRemove.class);
      register(SPacketFactionSave.class);
      register(SPacketFactionsGet.class);
      register(SPacketFollowerExtend.class);
      register(SPacketFollowerHire.class);
      register(SPacketFollowerState.class);
      register(SPacketGuiOpen.class);
      register(SPacketLinkedAdd.class);
      register(SPacketLinkedGet.class);
      register(SPacketLinkedRemove.class);
      register(SPacketLinkedSet.class);
      register(SPacketMailSetup.class);
      register(SPacketMenuClose.class);
      register(SPacketMenuGet.class);
      register(SPacketMenuSave.class);
      register(SPacketNaturalSpawnGet.class);
      register(SPacketNaturalSpawnGetAll.class);
      register(SPacketNaturalSpawnRemove.class);
      register(SPacketNaturalSpawnSave.class);
      register(SPacketNbtBookBlockSave.class);
      register(SPacketNbtBookEntitySave.class);
      register(SPacketNpcDelete.class);
      register(SPacketNpcDialogRemove.class);
      register(SPacketNpcDialogSet.class);
      register(SPacketNpcDialogsGet.class);
      register(SPacketNpcFactionSet.class);
      register(SPacketNpcJobGet.class);
      register(SPacketNpcJobSave.class);
      register(SPacketNpcRoleCompanionUpdate.class);
      register(SPacketNpcRoleGet.class);
      register(SPacketNpcRoleSave.class);
      register(SPacketNpcTransform.class);
      register(SPacketNpcTransportGet.class);
      register(SPacketPlayerCloseContainer.class);
      register(SPacketPlayerDataGet.class);
      register(SPacketPlayerDataRemove.class);
      register(SPacketPlayerKeyPressed.class);
      register(SPacketPlayerLeftClicked.class);
      register(SPacketPlayerMailDelete.class);
      register(SPacketPlayerMailGet.class);
      register(SPacketPlayerMailOpen.class);
      register(SPacketPlayerMailRead.class);
      register(SPacketPlayerMailSend.class);
      register(SPacketPlayerTransport.class);
      register(SPacketQuestCategoryRemove.class);
      register(SPacketQuestCompletionCheck.class);
      register(SPacketQuestCompletionCheckAll.class);
      register(SPacketQuestDialogTitles.class);
      register(SPacketQuestOpen.class);
      register(SPacketQuestRemove.class);
      register(SPacketRecipeGroupSave.class);
      register(SPacketRecipeGroupRename.class);
      register(SPacketRecipeGroupRemove.class);
      register(SPacketRecipeSave.class);
      register(SPacketRecipeRename.class);
      register(SPacketRecipeRemove.class);
      register(SPacketRemoteFreeze.class);
      register(SPacketRemoteMenuOpen.class);
      register(SPacketRemoteNpcDelete.class);
      register(SPacketRemoteNpcReset.class);
      register(SPacketRemoteNpcsGet.class);
      register(SPacketRemoteNpcTp.class);
      register(SPacketSceneReset.class);
      register(SPacketSceneStart.class);
      register(SPacketSchematicsStore.class);
      register(SPacketSchematicsTileBuild.class);
      register(SPacketSchematicsTileGet.class);
      register(SPacketSchematicsTileSave.class);
      register(SPacketSchematicsTileSet.class);
      register(SPacketScriptGet.class);
      register(SPacketTileEntityGet.class);
      register(SPacketTileEntitySave.class);
      register(SPacketToolMounter.class);
      register(SPacketTransportCategoriesGet.class);
      register(SPacketTransportCategoryRemove.class);
      register(SPacketTransportCategorySave.class);
      register(SPacketTransportGet.class);
      register(SPacketTransportRemove.class);
      register(SPacketTransportSave.class);
      register(SPacketCustomGuiButton.class);
      register(SPacketCustomGuiButtonList.class);
      register(SPacketCustomGuiTextUpdate.class);
      register(SPacketCustomGuiSliderUpdate.class);
      register(SPacketCustomGuiFocusUpdate.class);
      register(SPacketCustomGuiScrollClick.class);
      register(SPacketCustomGuiSubGuiClosed.class);
      register(SPacketCustomGuiParts.class);
      register(SPacketNpRandomNameSet.class);
      register(SPacketPlayerSound.class);
      register(SPacketScriptSave.class);
      register(SPacketToolMobSpawner.class);
      register(SPacketQuestSave.class);
      register(SPacketQuestCategorySave.class);
      register(SPacketDialogSave.class);
      register(SPacketDialogCategorySave.class);
      register(SPacketOpenParts.class);

      // New Unofficial (Goodbird)
      register(SPacketScreenSize.class);

      // New from Unofficial (BetaZavr)
      register(SPacketPlayerScreen.class);
      register(SPacketGetFilePart.class);
      register(SPacketHudTimerEnd.class);
      register(SPacketRemoteNpcsEntity.class);
      register(SPacketGiveStack.class);
      register(SPacketNbtBookStackSave.class);
      register(SPacketSkin.class);
      register(SPacketQuestMinID.class);
      register(SPacketTeleportTo.class);
      register(SPacketSetSlotIndex.class);
      register(SPacketScriptText.class);
      register(SPacketScriptConsole.class);
      register(SPacketSyncUpdate.class);
      register(SPacketScriptRun.class);
      register(SPacketQuestRemoveActive.class);
      register(SPacketOpenEditClientScript.class);
      register(SPacketSaveClientScripts.class);
      register(SPacketDialogMinID.class);
      register(SPacketDialogCategoryGet.class);
      register(SPacketDialogOptionRemove.class);
      register(SPacketDialogOptionMove.class);
      register(SPacketDialogGuiSettings.class);
      register(SPacketCustomNBT.class);
      register(SPacketGetResistances.class);
      register(SPacketVillagerMenuOpen.class);
      register(SPacketMerchantSetSlot.class);
      register(SPacketMarcetsGet.class);
      register(SPacketMarcetDelete.class);
      register(SPacketDealDelete.class);
      register(SPacketMarcetSave.class);
      register(SPacketDealSave.class);
      register(SPacketTraderMarketBuy.class);
      register(SPacketTraderMarketSell.class);
      register(SPacketTraderMarketReset.class);
      register(SPacketMarketTime.class);
      register(SPacketTraderLivePlayer.class);
      register(SPacketPermissionsGet.class);
      register(SPacketPermissionsAdd.class);
      register(SPacketPermissionsDel.class);
      register(SPacketPermissionMenuGet.class);
      register(SPacketPermissionGlobalGet.class);
      register(SPacketPlayerFactionsGet.class);
      register(SPacketRegionRemove.class);
      register(SPacketRegionSave.class);
      register(SPacketRegionSetOnItem.class);
      register(SPacketPlayerMousePressed.class);
      register(SPacketNpcInvDropSetSave.class);
      register(SPacketDealDropSetSave.class);
      register(SPacketQuestDropSetSave.class);
      register(SPacketTemplateDropSetSave.class);
      register(SPacketDropTemplateClear.class);
      register(SPacketDropTemplateSave.class);
      register(SPacketDropTemplateRemove.class);
      register(SPacketDropTemplateRename.class);
      register(SPacketWindowSize.class);
      register(SPacketQuestChooseReward.class);
      register(SPacketPlayerDataSet.class);
      register(SPacketPlayerDataCleaning.class);
      register(SPacketBankOpen.class);
      register(SPacketBankClearCeil.class);
      register(SPacketBankLock.class);
      register(SPacketBankRegrade.class);
      register(SPacketBankResetCeil.class);
      register(SPacketBankOpenPlayer.class);
      register(SPacketGetBuildData.class);
      register(SPacketSetBuildData.class);
      register(SPacketKeyActive.class);
      register(SPacketContainerOpen.class);
      register(SPacketPlayerMailRansom.class);
      register(SPacketPlayerMailTakeMoney.class);
      register(SPacketPlayerMailReturn.class);
      register(SPacketPlayerIsMoved.class);
      register(SPacketResetItemMoving.class);
      register(SPacketGetMovingPath.class);
      register(SPacketNpcJobSpawnerAdd.class);
      register(SPacketNpcJobSpawnerRemove.class);
      register(SPacketNpcJobSpawnerMove.class);
      register(SPacketGetServerCloneEntity.class);
      register(SPacketScriptEncrypt.class);
      register(SPacketNpcInitData.class);
      register(SPacketNpcPuppetSave.class);
      register(SPacketCloneSet.class);
      register(SPacketAnimationGet.class);
      register(SPacketAnimationSave.class);
      register(SPacketAnimationChange.class);
      register(SPacketGetFirstID.class);
      register(SPacketMailsGet.class);
      register(SPacketMailsSave.class);
      register(SPacketDetectHeldItem.class);
      register(SPacketItemChange.class);
      register(SPacketDeadLootsGet.class);
      register(SPacketDeadLootsOpen.class);
      register(SPacketNpcRarityTitleGet.class);
      register(SPacketRemoveLoadFile.class);
      register(SPacketDimensionDelete.class);
      register(SPacketDimensionRestore.class);
      register(SPacketDimensionSettings.class);
      register(SPacketDimensionRecreate.class);
      register(SPacketCustomGuiKeyPressed.class);
      register(SPacketAuctionBid.class);
      register(SPacketAuctionBuyout.class);
      register(SPacketAuctionCreateLot.class);
      register(SPacketAuctionsGet.class);
      register(SPacketAuctionSave.class);
      register(SPacketAuctionClose.class);

   }

   private static <MSG> void register(Class<MSG> packetClass) {
      try {
         int id = totalIndex;
         LogWriter.debug(totalIndex + " - register packet[" + id + "] " + packetClass.getSimpleName() + "; Side: "
                 + (PacketServerBasic.class.isAssignableFrom(packetClass) ? "Server" : "Client"));

         Field channel = packetClass.getDeclaredField("channelId");
         channel.trySetAccessible();
         channel.set(null, id);

         Method encode = packetClass.getDeclaredMethod("encode", packetClass, FriendlyByteBuf.class);
         encode.trySetAccessible();
         Method decode = packetClass.getDeclaredMethod("decode", FriendlyByteBuf.class);
         decode.trySetAccessible();

         @SuppressWarnings("unchecked")
         Class<? extends PacketBasic> typed = (Class<? extends PacketBasic>) packetClass;
         PACKETS.put(id, new PacketMeta(typed, encode, decode, PacketServerBasic.class.isAssignableFrom(packetClass)));
         CLASS_IDS.put(packetClass, id);
         totalIndex++;
      }
      catch (LinkageError e) {
         // 26.1 专用服务端缺客户端类 引用 Toast 等的客户端专属包先跳过 保留 id 计数
         LogWriter.error("Skip packet missing client class[" + totalIndex + "]: " + packetClass.getSimpleName(), new RuntimeException(e));
         totalIndex++;
      }
      catch (Exception e) {
         LogWriter.error("Error register packet[" + totalIndex + "]: " + packetClass.getSimpleName(), e);
         throw new RuntimeException("Error register " + CustomNpcs.MODNAME + " packet " + packetClass.getSimpleName());
      }
   }

   private static void handlePayload(NetworkEnvelopePayload payload, IPayloadContext context) {
      PacketMeta meta = PACKETS.get(payload.packetId());
      if (meta == null) {
         LogWriter.error("Unknown packet id " + payload.packetId() + " from " + context.flow());
         return;
      }
      Player player = context.player();
      RegistryAccess access = player != null && player.level() != null ? player.level().registryAccess() : null;
      RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload.data()), access);
      PacketBasic packet;
      try {
         packet = (PacketBasic) meta.decode().invoke(null, buf);
      }
      catch (Exception e) {
         LogWriter.error("Error decode packet " + meta.type().getSimpleName(), e);
         return;
      }
      if (packet instanceof PacketServerBasic serverPacket) {
         PacketServerBasic.handle(serverPacket, context);
      }
      else {
         PacketBasic.handle(packet, context);
      }
   }

   private static NetworkEnvelopePayload envelope(PacketBasic msg, RegistryAccess access) {
      Integer id = CLASS_IDS.get(msg.getClass());
      if (id == null) { throw new IllegalArgumentException("Unregistered packet " + msg.getClass().getName()); }
      PacketMeta meta = PACKETS.get(id);
      try {
         RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
         meta.encode().invoke(null, msg, buf);
         byte[] data = new byte[buf.readableBytes()];
         buf.readBytes(data);
         return new NetworkEnvelopePayload(id, data);
      }
      catch (Exception e) {
         throw new RuntimeException("Error encode packet " + meta.type().getSimpleName(), e);
      }
   }
   public static <MSG extends PacketBasic> void send(ServerPlayer player, MSG msg) {
      logged(msg, player.getName().getString(), true);
      PacketDistributor.sendToPlayer(player, envelope(msg, player.level().registryAccess()));
   }

   public static <MSG extends PacketBasic> void sendDelayed(ServerPlayer player, MSG msg, int delay) {
      logged(msg, player.getName().getString(), true);
      CustomNPCsScheduler.runTack(() -> send(player, msg), delay);
   }

   public static <MSG extends PacketBasic> void sendNearby(Level level, BlockPos pos, int range, MSG msg) {
      logged(msg, "[To Nearby]", true);
      if (level instanceof ServerLevel serverLevel) {
         PacketDistributor.sendToPlayersNear(serverLevel, null, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, range, envelope(msg, serverLevel.registryAccess()));
      }
   }

   public static <MSG extends PacketBasic> void sendNearby(Entity entity, MSG msg) {
      if (entity == null || entity.isRemoved()) { return; }
      logged(msg, "[To Nearby]", true);
      if (entity.level() instanceof ServerLevel serverLevel) {
         PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, envelope(msg, serverLevel.registryAccess()));
      }
   }

   public static <MSG extends PacketBasic> void sendAll(MSG msg) {
      logged(msg, "[To All]", true);
      if (CustomNpcs.Server != null) {
         PacketDistributor.sendToAllPlayers(envelope(msg, CustomNpcs.Server.registryAccess()));
      }
   }

   public static <MSG extends PacketServerBasic> void sendServer(MSG msg) {
      if (CustomNpcs.proxy.hasConnection()) {
         Player player = CustomNpcs.proxy.getPlayer();
         logged(msg, player == null ? "null" : player.getName().getString(), false);
         ClientPacketDistributor.sendToServer(envelope(msg, player == null ? null : player.level().registryAccess()));
      }
   }

   public static <MSG extends PacketServerBasic> void sendServerDelayed(MSG msg, Object key, int delay) {
      Long existing = delaySendMap.get(key);
      long now = System.currentTimeMillis();
      if (delaySendMap.size() > 1000) { delaySendMap.entrySet().removeIf(entry -> entry.getValue() <= now); }
      if (existing != null && existing > now) { return; }
      Player player = CustomNpcs.proxy.getPlayer();
      logged(msg, player == null ? "null" : player.getName().getString(), false);
      ClientPacketDistributor.sendToServer(envelope(msg, player == null ? null : player.level().registryAccess()));
      delaySendMap.put(key, now + delay);
   }
   private static <MSG> void logged(MSG msg, @Nonnull String player, boolean onClients) {
      if (onClients == msg instanceof PacketServerBasic) {
         LogWriter.warn("Packet \"" + msg.getClass().getSimpleName() + "\" is sent from the wrong side! Can be client: "+onClients);
      }
      if (CustomNpcs.VerboseDebug && !ignoredDebug.contains(msg.getClass())) {
         StringBuilder message = new StringBuilder(("" + Util.instance.getSide()).replace("DEDICATED_", ""));
         message.append(" send packet: ")
                 .append(msg.getClass().getSimpleName())
                 .append("; player: \"").append(player).append("\"")
                 .append("; Channel ID:").append(((PacketBasic) msg).getChannelId());
         String line = Thread.currentThread().getStackTrace()[3].toString();
         if (line.contains("noppes.npcs")) { line = line.substring(line.indexOf("noppes.npcs")); }
         message.append("; At: ").append(line);
         LogWriter.debug(message.toString());
      }
   }

   public static void clearDelaySendMap() {
      long now = System.currentTimeMillis();
      delaySendMap.entrySet().removeIf(entry -> entry.getValue() <= now);
   }

}
