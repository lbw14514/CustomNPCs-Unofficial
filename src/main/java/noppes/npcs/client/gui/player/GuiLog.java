package noppes.npcs.client.gui.player;

import noppes.npcs.util.LegacyRenderCompat;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import java.awt.*;
import java.util.*;
import java.util.List;

import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Blocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.EventHooks;
import noppes.npcs.api.handler.data.IQuestObjective;
import noppes.npcs.client.ClientEventHandler;
import noppes.npcs.client.ClientProxy;
import noppes.npcs.api.event.QuestEvent.QuestExtraButtonEvent;
import noppes.npcs.client.NoppesUtil;
import noppes.npcs.client.controllers.MusicController;
import noppes.npcs.client.gui.util.GuiNPCInterface;
import noppes.npcs.client.gui.util.QuestInfo;
import noppes.npcs.client.renderer.obj.ModelBuffer;
import noppes.npcs.constants.EnumQuestCompletion;
import noppes.npcs.constants.EnumScriptType;
import noppes.npcs.controllers.QuestController;
import noppes.npcs.controllers.ScriptController;
import noppes.npcs.controllers.data.*;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.*;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.*;
import noppes.npcs.shared.client.gui.listeners.*;
import noppes.npcs.util.Util;
import noppes.npcs.util.ValueUtil;
import org.joml.Matrix4f;

import javax.annotation.Nonnull;

// Changed from Unofficial (BetaZavr)
public class GuiLog
        extends GuiNPCInterface
        implements ISliderListener, ITextfieldListener, IGuiData {

   protected static final Map<Integer, Identifier> ql = new TreeMap<>();
   protected static final Identifier killIcon = Identifier.parse("textures/entity/skeleton/skeleton.png");
   public static final Identifier BOOK_TEXTURE = Identifier.parse("textures/gui/book.png");

   static {
      ql.clear();
      for (int i = 0; i < 6; i++) {
         ql.put(i, Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/quest/log/q_log_" + i + ".png"));
      }
   }

   public static QuestInfo activeQuest;
   public static float scaleW, scaleH;
   public static int fontHeight = ClientProxy.LogFont.getHeight();

   public static float[] preDrawEntity(String modelName, Entity entity) {
      initScale();
      float[] offsets = new float[] { 0.0f, 0.0f, 1.0f };
      boolean canUpdate = true;
      switch (modelName) {
         case "customnpcs:npcslime":
         case "minecraft:shulker":
            offsets[0] = -2.0f * scaleW;
            offsets[1] = -15.0f * scaleH;
            break;
         case "minecraft:magma_cube":
         case "minecraft:silverfish":
         case "minecraft:slime":
            offsets[0] = -2.0f * scaleW;
            offsets[1] = -21.0f * scaleH;
            break;
         case "minecraft:zombie":
            offsets[0] = 3.0f * scaleW;
            offsets[1] = 9.0f * scaleH;
            break;
         case "minecraft:vex":
            offsets[0] = -3.0f * scaleW;
            offsets[1] = -15.0f * scaleH;
            break;
         case "minecraft:endermite":
            offsets[0] = -1.0f * scaleW;
            offsets[1] = -25.0f * scaleH;
            break;
         case "minecraft:enderman":
            offsets[1] = 30.0f * scaleH;
            break;
         case "minecraft:cave_spider":
            offsets[0] = -2.0f * scaleW;
            offsets[1] = -18.0f * scaleH;
            break;
         case "minecraft:chicken":
         case "minecraft:cow":
         case "minecraft:wolf":
         case "minecraft:ocelot":
         case "minecraft:spider":
            offsets[1] = -15.0f * scaleH;
            break;
         case "minecraft:squid":
            offsets[1] = -5.0f * scaleH;
            break;
         case "minecraft:guardian":
            offsets[0] = 4.0f * scaleW;
            offsets[1] = -18.5f * scaleH;
            canUpdate = false;
            break;
         case "minecraft:parrot":
         case "minecraft:rabbit":
         case "minecraft:bat":
            offsets[1] = -19.0f * scaleH;
            break;
         case "minecraft:horse":
         case "minecraft:illusion_illager":
         case "minecraft:villager":
         case "minecraft:snowman":
         case "minecraft:vindication_illager":
         case "minecraft:zombie_horse":
         case "minecraft:zombie_villager":
         case "minecraft:stray":
         case "minecraft:skeleton":
         case "minecraft:witch":
         case "minecraft:skeleton_horse":
         case "minecraft:mule":
         case "minecraft:evocation_illager":
         case "minecraft:zombie_pigman":
            offsets[1] = 5.0f * scaleH;
            break;
         case "minecraft:ender_dragon":
            offsets[0] = 35.0f * scaleW;
            offsets[1] = -32.0f * scaleH;
            offsets[2] = 0.5f;
            break;
         case "minecraft:elder_guardian":
            offsets[0] = 1.5f * scaleW;
            offsets[1] = -15.0f * scaleH;
            offsets[2] = 0.5f;
            canUpdate = false;
            break;
         case "minecraft:giant":
            offsets[1] = 15.0f * scaleH;
            offsets[2] = 0.1875f;
            canUpdate = false;
            break;
         case "customnpcs:npcdragon":
            offsets[0] = 22.0f * scaleW;
            offsets[1] = -16.0f * scaleH;
            canUpdate = false;
            break;
         case "customnpcs:npcpony":
            offsets[0] = -5.0f * scaleW;
            offsets[1] = 2.0f * scaleH;
            break;
         case "customnpcs:npccrystal":
            offsets[1] = 3.0f * scaleH;
            break;
         case "minecraft:wither_skeleton":
         case "minecraft:villager_golem":
         case "minecraft:customnpcs.npcgolem":
            offsets[1] = 18.0f * scaleH;
            break;
         case "minecraft:polar_bear":
            offsets[0] = -1.0f * scaleW;
            offsets[1] = -12.0f * scaleH;
            offsets[2] = 0.75f;
            break;
         case "minecraft:husk":
         case "minecraft:llama":
            offsets[1] = 12.0f * scaleH;
            break;
         case "minecraft:pig":
            offsets[1] = -12.0f * scaleH;
            break;
         case "minecraft:wither":
            offsets[0] = -3.0f * scaleW;
            offsets[1] = 3.0f * scaleH;
            offsets[2] = 0.5f;
            break;
         case "minecraft:ghast":
            offsets[0] = -2.0f * scaleW;
            offsets[1] = -21.0f * scaleH;
            offsets[2] = 0.2f;
            break;
         case "minecraft:customnpcs.customnpcalex":
            offsets[0] = -1.0f * scaleW;
            break;
         default:
            offsets[1] = -8.0f * scaleH;
            break;
      }
      if (canUpdate) { entity.tick(); }
      return offsets;
   }

   /*
    * 0-tab inv; 1-tab factions; 2-tab quests; 3-tab compass 4-page right; 5-page
    * left 6-quest; 7/14-tab categories 16-pre cat list; 17-next cat list 20/28-cat
    * list 30 - extended button 31 - compass look 32 - cancel quest
    */
   protected int hoverButton;
   protected int hoverQuestId;
   protected int catRow;
   protected int catSelect;
   protected int page;
   protected int step;
   protected int tick;
   protected int milliTick;
   protected int temp;
   protected int guiLLeft;
   protected int guiLRight;
   protected int guiLTop;
   protected int guiTopLog;
   protected int guiCenter;
   public int type; // -1-inv; 0-quests; 1-faction; 2-compass

   protected boolean toPrePage = true;
   protected final Random rnd = new Random();
   protected final Map<String, Map<Integer, QuestData>> quests = new TreeMap<>();																						// quest]}
   protected final Map<String, Color> categories = new TreeMap<>(); // [name, color]
   protected final List<Faction> playerFactions = new ArrayList<>();
   protected final int questLogColor;
   protected final int notEnableColor;
   protected final PlayerData data;

   protected PlayerCompassData compassData;
   protected PlayerFactionData factionData;

   public GuiLog(int t) {
      super();
      drawDefaultBackground = false;
      hoverIsGame = true;

      data = PlayerData.get(player);
      factionData = data.factionData;
      compassData = data.compass;

      type = t;
      temp = 0;
      setNextTick(15, false);
      step = 0;

      imageWidth = 0;
      imageHeight = 0;
      width = 0;
      height = 0;
      hoverButton = -1;
      hoverQuestId = 0;
      catRow = 0;
      catSelect = 0;
      page = 0;
      activeQuest = null;

      questLogColor = CustomNpcs.QuestLogColor.getRGB() | Mth.ceil(255.0F) << 24;
      notEnableColor = CustomNpcs.NotEnableColor.getRGB() | Mth.ceil(255.0F) << 24;
      if (ClientEventHandler.COMPASS_BODY == null) { ClientEventHandler.COMPASS_BODY = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("body"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_DIAL == null) { ClientEventHandler.COMPASS_DIAL = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("dial"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_ARROW_0 == null) { ClientEventHandler.COMPASS_ARROW_0 = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("arrow_0"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_ARROW_1 == null) { ClientEventHandler.COMPASS_ARROW_1 = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("arrow_1"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_ARROW_20 == null) { ClientEventHandler.COMPASS_ARROW_20 = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("arrow_20"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_ARROW_21 == null) { ClientEventHandler.COMPASS_ARROW_21 = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("arrow_21"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (ClientEventHandler.COMPASS_ARROW_22 == null) { ClientEventHandler.COMPASS_ARROW_22 = ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
              Collections.singletonList("arrow_22"), GuiBasic.TEXTURES_COMPASS,  false, 0); }
      if (!ClientEventHandler.COMPASS_FASE.containsKey(type)) {
         Map<String, Identifier> m = new HashMap<>();
         m.put("#material", Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "util/compass"));
         m.put("#task", Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "util/task_" + type));
         ClientEventHandler.COMPASS_FASE.put(type, ModelBuffer.getParameterizedModel(RESOURCE_COMPASS,
                 Collections.singletonList("fase"), m,  false, 0));
      }
      if (t == 1) { Packets.sendServer(new SPacketPlayerFactionsGet()); }
   }

   @Override
   public void buttonEvent(GuiButtonNop button) {
      if (type != 2) { return; }
      switch (button.id) {
         case 0: compassData.showQuestName = ((GuiCheckBoxNop) button).selected(); break;
         case 1: compassData.showTaskProgress = ((GuiCheckBoxNop) button).selected(); break;
         case 2: {
            CustomNpcs.TypeShowQuestCompass = ValueUtil.correctInt(button.getValue(), 0, 4);
            button.setHoverTexts("quest.screen.hover.compass.global", "quest.screen.hover.compass.type." + CustomNpcs.TypeShowQuestCompass);
            CompoundTag compound = new CompoundTag();
            compound.putInt("value", CustomNpcs.TypeShowQuestCompass);
            Packets.sendServer(new SPacketSyncUpdate(0, compound));
            break;
         }
         case 3: compassData.showDial = ((GuiCheckBoxNop) button).selected(); break;
         case 4: compassData.showOfPlayer = ((GuiCheckBoxNop) button).selected(); break;
         case 5: {
            compassData.isFlat = ((GuiCheckBoxNop) button).selected();
            compassData.screenPos[0] = compassData.isFlat ? 0.5f : 0.145f;
            compassData.screenPos[1] = compassData.isFlat ? 0.025f : 0.765f;
            init();
            break;
         }
         case 6: compassData.questLogIsFast = ((GuiCheckBoxNop) button).selected(); break;
      }
   }

   public boolean buttonPress(int id) {
      if (type == 0 && id > 6 && id < 15) {
         int catList = catRow * 8 + id - 7;
         if (catSelect == catList && page != 0) {
            step = 11;
            setNextTick(10, false);
            page = 0;
         }
         if (catSelect != catList || activeQuest != null) {
            step = catSelect > catList || activeQuest != null ? 11 : 10;
            setNextTick(11, true);
            catSelect = catList;
            page = 0;
            activeQuest = null;
         }
         return true;
      } // quest category rows
      switch (id) {
         case 0: {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            setNextTick(15, false);
            step = type + 7;
            type = -1;
            return true;
         } // inventory
         case 1: {
            if (type != 1) {
               minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
               setNextTick(15, false);
               toPrePage = false;
               step = type + 7;

               page = 0;
               type = 1;
               Packets.sendServer(new SPacketPlayerFactionsGet());
               init();
            }
            return true;
         } // factions
         case 2: {
            if (type != 0) {
               minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
               setNextTick(15, false);
               toPrePage = type == 1;
               step = type + 7;

               catRow = 0;
               catSelect = 0;
               page = 0;
               activeQuest = null;
               type = 0;
               init();
            }
            return true;
         } // quests
         case 3: {
            if (type != 2 && CustomNpcs.TypeShowQuestCompass != 4) {
               minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
               setNextTick(15, false);
               toPrePage = true;
               step = type + 7;

               page = 0;
               type = 2;
               init();
            }
            return true;
         } // compass
         case 4: {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            page++;
            step = 10;
            setNextTick(10, false);
            return true;
         } // page right
         case 5: {
            page--;
            step = 11;
            setNextTick(10, false);
            return true;
         } // page left
         case 6: {
            if (hoverQuestId >= 0) {
               String catName = "";
               int i = 0;
               for (String key : categories.keySet()) {
                  if (i == catSelect) {
                     catName = key;
                     break;
                  }
                  i++;
               }
               if (catName.isEmpty() || !quests.containsKey(catName) || !quests.get(catName).containsKey(hoverQuestId)) { return true; }
               activeQuest = new QuestInfo(quests.get(catName).get(hoverQuestId), minecraft.level);
               step = 10;
               setNextTick(10, false);
            }
            return true;
         } // quest select
         case 16: {
            if (type != 0) { return true; }
            MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.sheet", player.getX(), player.getY(), player.getZ(), 1.0f, 0.8f + 0.4f * rnd.nextFloat());
            catRow--;
            return true;
         } // pre cat list
         case 17: {
            if (type != 0) { return true; }
            MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.sheet", player.getX(), player.getY(), player.getZ(), 1.0f, 0.8f + 0.4f * rnd.nextFloat());
            catRow++;
            return true;
         } // next cat list
         case 30: {
            if (hoverQuestId <= 0) { return true; }
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            EventHooks.onEvent(ScriptController.Instance.clientScripts, EnumScriptType.QUEST_LOG_BUTTON, new QuestExtraButtonEvent(ClientProxy.mcWrapper.getPlayer(), QuestController.instance.get(hoverQuestId)));
            Packets.sendServer(new SPacketScriptRun(EnumScriptType.QUEST_LOG_BUTTON, hoverQuestId));
            return true;
         } // extended button
         case 31: {
            if (hoverQuestId <= 0) { return true; }
            if (data.compass.questID == hoverQuestId) { data.compass.questID = -1; }
            else { data.compass.questID = hoverQuestId; }
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            return true;
         } // compass look
         case 32: {
            if (hoverQuestId <= 0) { return true; }
            for (Map<Integer, QuestData> map : quests.values()) {
               for (QuestData qd : map.values()) {
                  if (qd.quest.id == hoverQuestId) {
                     ConfirmScreen guiYesNo = new ConfirmScreen((bo) -> {
                        if (bo) {
                           Packets.sendServer(new SPacketQuestRemoveActive(hoverQuestId));
                           data.questData.activeQuests.remove(hoverQuestId);
                           init();
                        }
                        NoppesUtil.openGUI(player, this);
                     },
                             Component.translatable("drop.quest", qd.quest.getTitle().getString()),
                             Component.translatable("quest.cancel.info"));
                     setScreen(guiYesNo);
                     return true;
                  }
               }
            }
            return true;
         } // cancel quest
      }
      return false;
   }

   protected void drawBox(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      hoverButton = -1;
      hoverQuestId = 0;
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();
      // tabs
      matrixStack.pushMatrix();
      matrixStack.translate((float) (guiLeft + 10), (float) (guiTop));
      boolean offset = false;
      for (int i = 0; i < (CustomNpcs.TypeShowQuestCompass != 4 ? 4 : 3); i++) {
         boolean hover;
         switch (i) {
            case 1: {
               if (offset) {
                  matrixStack.translate((float) (0.0f), (float) (0.0f));
               }
               offset = (type == 1);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               hover = isMouseHover(mouseX, mouseY, guiLeft + 43, guiTop - 30, 28, 30);
               break;
            }
            case 2: {
               if (offset) {
                  matrixStack.translate((float) (0.0f), (float) (0.0f));
               }
               offset = (type == 0);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               hover = isMouseHover(mouseX, mouseY, guiLeft + 76, guiTop, 28, 30);
               break;
            }
            case 3: {
               if (offset) {
                  matrixStack.translate((float) (0.0f), (float) (0.0f));
               }
               offset = (type == 2);
               matrixStack.translate((float) (-114.0f + 256.0f * scaleW), (float) (0.0f));
               hover = this.isMouseHover(mouseX, mouseY, (int) (guiLeft - 38.0f + 256.0f * scaleW), guiTop, 28, 30);
               break;
            }
            default: {
               hover = isMouseHover(mouseX, mouseY, guiLeft + 10, guiTop, 28, 30);
               break;
            }
         }
         if (hover) { hoverButton = i; }
         // tabs
         graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(hover || offset ? 30 : 60), 28, 30, 256, 256);

         ItemStack stack = switch (i) {
            case 1 -> new ItemStack(Items.RED_BANNER);
            case 2 -> new ItemStack(Items.BOOK);
            case 3 -> new ItemStack(Items.COMPASS);
            default -> new ItemStack(Blocks.CRAFTING_TABLE);
         };
         renderStackInGUI(graphics, stack, 6.0f, 8.0f, 0.0f, 1.0f, null);
      }
      matrixStack.popMatrix();

      // place
      LegacyRenderCompat.noop();
      LegacyRenderCompat.noop();
      matrixStack.pushMatrix();
      matrixStack.translate((float) (guiLeft), (float) (guiTopLog));
      matrixStack.scale((float) (scaleW), (float) (scaleH));
      // book cover
      graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
      // sheets
      graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(1), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
      matrixStack.popMatrix();

      if (step == -1 && (type == 0 || type == 1)) {
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLLeft + 2.0f * scaleH), (float) (guiLTop + 151.5f * scaleH));
         matrixStack.scale((float) (0.85f), (float) (0.85f));
         draw(graphics, "" + (page * 2 + 1), 0, 0, notEnableColor, 0);
         matrixStack.popMatrix();

         matrixStack.pushMatrix();
         String p = "" + (page * 2 + 2);
         matrixStack.translate((float) (guiLLeft - ClientProxy.LogFont.width(p) + 205.0f * scaleW), (float) (guiLTop + 151.5f * scaleH));
         matrixStack.scale((float) (0.85f), (float) (0.85f));
         draw(graphics, p, 0, 0, notEnableColor, 0);
         matrixStack.popMatrix();
      }
      if (step >= 0 && step < 10) { return; }
      if (type == 0) { drawQuestLog(graphics, mouseX, mouseY); }
      else if (type == 1) { drawFaction(graphics, mouseX, mouseY); }
      else if (type == 2) { drawCompass(graphics); }
   }

   protected void drawCompass(@Nonnull GuiGraphicsExtractor graphics) {
      if (step != -1 || !(CustomNpcs.TypeShowQuestCompass != 4 || player.isCreative())) { return; }
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();

      matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLRight + (int) (52.0f * scaleW)), (float) (guiLTop + (int) (57.0f * scaleH)));
         if (compassData.isFlat) {
            matrixStack.translate((float) (-32.0f * scaleW), (float) (-26.0f * scaleH));
            matrixStack.pushMatrix();
            matrixStack.translate((float) ((-36.0f * compassData.scale + 36.0f) * scaleH), (float) ((-8.0f * compassData.scale + 8.0f) * scaleH));
            matrixStack.scale((float) (0.3f * scaleW * compassData.scale), (float) (0.3f * scaleH * compassData.scale));
            graphics.blit(RenderPipelines.GUI_TEXTURED, GuiBasic.INFO, 0, 0, (float)(0), (float)(74), 104, 28, 256, 256);
            matrixStack.translate((float) (104.0f), (float) (0.0f));
            graphics.blit(RenderPipelines.GUI_TEXTURED, GuiBasic.INFO, 0, 0, (float)(100), (float)(102), 104, 28, 256, 256);
            matrixStack.popMatrix();
         }
         else {
            float scale = 15.0f * compassData.scale;
            float incline = 45.0f + compassData.incline;

            matrixStack.translate((float) (0.0f), (float) ((-15.5f * compassData.scale - 18.75f) * scaleH));
            Matrix4f modelTransform = ModelBuffer.guiMatrix(graphics)
                    .scale(scale * scaleW, -scale * scaleH, scale)
                    .rotate(Axis.XP.rotationDegrees(incline))
                    .rotate(Axis.YP.rotationDegrees(180.0f + compassData.rot));
            // Body
            ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_BODY, modelTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_FASE.get(0), modelTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            long l0 = System.currentTimeMillis() % 7500L;
            // up|down left arrow
            if (l0 <= 2750) { ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_ARROW_21, modelTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); }
            else if (l0 >= 4750) { ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_ARROW_22, modelTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); }
            else { ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_ARROW_20, modelTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY); }
            float f0;
            if (l0 > 3750) { f0 = (float) l0 * 0.000133f - 0.75f; }
            else { f0 = (float) l0 * -0.000133f + 0.25f; }
            Matrix4f arrowOneTransform = new Matrix4f(modelTransform).translate(0.0f, f0, 0.0f);
            ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_ARROW_1, arrowOneTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);

            f0 = (float) l0 * 0.048f;
            Matrix4f arrowZeroTransform = new Matrix4f(modelTransform).rotate(Axis.YP.rotationDegrees(f0));
            // up|down right arrow
            ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_ARROW_0, arrowZeroTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            // dial
            if (compassData.isShowDial()) {
               arrowZeroTransform.rotate(Axis.YP.rotationDegrees(-2.0f * f0));
               ModelBuffer.submitGui(graphics, ClientEventHandler.COMPASS_DIAL, arrowZeroTransform, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
         }
      matrixStack.popMatrix();
      if (compassData.isFlat && compassData.isShowDial()) {
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLRight + 50.0f * scaleW), (float) (guiLTop + (30.0f + (-3.5f * compassData.scale + 3.25f)) * scaleH));
         draw(graphics, "N", 0, 0, questLogColor, (int) (105.0f * scaleW));
         matrixStack.popMatrix();
      }
      draw(graphics, Component.translatable("quest.screen.pos").getString(), (int) (guiLLeft - 3.0f * scaleW), guiLTop - 1, questLogColor, (int) (105.0f * scaleW));

      // window
      matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLLeft - 3.0f * scaleW), (float) (guiLTop + 11.0f));
         matrixStack.scale((float) (0.5f * scaleW), (float) (0.5f * scaleH));
         graphics.fill(-1, -1, 207, 139, 0xFF808080);
         graphics.fill(0, 0, 206, 138, 0xFFF0F0F0);
         graphics.fill(58, 113, 149, 139, 0xFF808080);
         graphics.fill(59, 114, 148, 138, 0xFFA0A0A0);
         graphics.enableScissor((int) (guiLLeft - 3.0f * scaleW), (int) (guiLTop + 11.0f), (int) (guiLLeft + 100.5f * scaleW), (int) (guiLTop + 107.0f));
            matrixStack.pushMatrix();
            matrixStack.translate((float) (compassData.screenPos[0] * 206.0d), (float) (compassData.screenPos[1] * 138.0d));
            graphics.fill(compassData.isFlat ? -14 : -3, -1, compassData.isFlat ? 14 : 4, 3, 0xFF0000FF);
            if (!compassData.isFlat) { graphics.fill(-3, 3, 4, 5, 0xFFFF00FF); }
            matrixStack.popMatrix();
         graphics.disableScissor();
      matrixStack.popMatrix();

      matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLRight + (int) (3.0f * scaleW)), (float) (guiLTop + (int) (40.0f * scaleH)));
         int i = 0;
         if (compassData.showQuestName) {
            Component text = Component.translatable("quest.setts.q.name");
            int w = (int) (49.0f * scaleW) - ClientProxy.LogFont.width(text) / 2;
            draw(graphics, text.getString(), w, 0, questLogColor, (int) (55.0f * scaleW));
            i = fontHeight;
         }
         if (compassData.showTaskProgress) {
            Component text = Component.translatable("quest.setts.q.tasks");
            int w = (int) (49.0f * scaleW) - ClientProxy.LogFont.width(text) / 2;
            draw(graphics, text.getString(), w, i, questLogColor, (int) (55.0f * scaleW));
         }
      matrixStack.popMatrix();
   }

   protected void drawFaction(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      if (step != -1) { return; }
      if (playerFactions.isEmpty()) {
         draw(graphics, Util.instance.getOldFormattedText(Component.translatable("faction.nostanding")),
                 guiLLeft, guiLTop, questLogColor, (int) (-98.0f * scaleW));
         return;
      }
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();
      if (playerFactions.size() > 16) {
         if (page > 0) { // left
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLLeft - 5.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLLeft - 5.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) {
               hoverButton = 5;
            } // pre cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 5 ? 26 : 3), (float)(207), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
         if (Math.floor(playerFactions.size() / 16.d) > page) { // right
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLeft + 230.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLeft + 230.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) {
               hoverButton = 4;
            } // next cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 4 ? 26 : 3), (float)(194), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
      }
      int i = 0, p = 0;
      matrixStack.pushMatrix();
      matrixStack.translate((float) (guiLLeft), (float) (guiLTop));
      for (Faction f : playerFactions) {
         if (f.hideFaction && !player.isCreative()) { continue; }
         if (p < page * 16) { p++; continue; }
         if (i == 8) {
            matrixStack.translate((float) (105.0f * scaleW), (float) (-7.0f * 19.0f * scaleH));
         } else if (i % 8 != 0) {
            matrixStack.translate((float) (0.0f), (float) (19.0f));
         }
         if (f.hideFaction) {
            matrixStack.pushMatrix();
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            graphics.fillGradient(1, 1, 90, 12, 0x20FF0000, 0x80FF0000);
            matrixStack.popMatrix();
         }
         Color c = new Color(f.color);
         LegacyRenderCompat.noop(c.getRed() / 255.0f, c.getGreen() / 255.0f, c.getBlue() / 255.0f, 1.0f);

         matrixStack.pushMatrix();
         matrixStack.scale((float) (scaleW), (float) (scaleH));
         graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(158), (float)(74), 98, 16, 256, 256);
         matrixStack.popMatrix();

         float w;
         Color h;
         int points = factionData.getFactionPoints(player, f.id), nextPoint = 0, t = 0;
         if (f.isNeutralToPlayer(player)) {
            t = 1;
            h = new Color(0xF2DD00);
            w = (float) (f.friendlyPoints - points) / (float) (f.friendlyPoints - f.neutralPoints);
            nextPoint = f.friendlyPoints;
         } else if (f.isFriendlyToPlayer(player)) {
            t = 2;
            h = new Color(0x00DD00);
            w = (float) (f.friendlyPoints * 2 - points) / (float) f.friendlyPoints;
         } else {
            h = new Color(0xDD0000);
            w = (float) (f.neutralPoints - points) / (float) f.neutralPoints;
            nextPoint = f.neutralPoints;
         }

         if (w < 0.0f) {
            w = 0.0f;
         } else if (w > 1.0f) {
            w = 1.0f;
         }
         int em = (int) (89.0f * w), ew = 89 - em;
         if (em > 0) {
            LegacyRenderCompat.noop(1.0f, 1.0f, 1.0f, 0.65f);
            matrixStack.pushMatrix();
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 90 - em, 12, (float)(256 - em), (float)(71), em, 3, 256, 256);
            matrixStack.popMatrix();
         }
         if (ew > 0) {
            LegacyRenderCompat.noop(h.getRed() / 255.0f, h.getGreen() / 255.0f, h.getBlue() / 255.0f, 0.65f);
            matrixStack.pushMatrix();
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 1, 12, (float)(167), (float)(71), ew, 3, 256, 256);
            matrixStack.popMatrix();
         }
         draw(graphics, f.getName(), (int) (3.0f * scaleW), (int) (2.0f * scaleH), questLogColor, (int) (87.0f * scaleW));

         if (isMouseHover(mouseX, mouseY, (int) (guiLLeft + (i > 4 ? 105.0f : 0) * scaleW), (int) (guiLTop + (i % 8) * 19.0f * scaleH), (int) (98.0f * scaleW), (int) (16.0f * scaleH))) {
            List<Component> hover = new ArrayList<>();
            // GM
            if (f.hideFaction) { hover.add(Component.translatable("faction.hover.hidden")); }
            // name
            MutableComponent hName = Component.empty();
            if (player.isCreative()) { hName.append(Component.literal("ID:" + f.id + "; ").withStyle(ChatFormatting.GRAY)); }
            hover.add(hName.append(Component.translatable("gui.name").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable(f.getName()).withStyle(ChatFormatting.RESET)));
            // attitude
            MutableComponent attitude = Component.empty()
                    .append(Component.translatable("gui.attitude").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(": ").withStyle(ChatFormatting.GRAY));
            if (t == 0) { attitude.append(Component.translatable("faction.unfriendly").withStyle(ChatFormatting.DARK_RED)); }
            else if (t == 2) { attitude.append(Component.translatable("faction.friendly").withStyle(ChatFormatting.DARK_GREEN)); }
            else { attitude.append(Component.translatable("faction.neutral").withStyle(ChatFormatting.GOLD)); }
            hover.add(attitude);
            // points
            hover.add(Component.empty()
                    .append(Component.translatable("faction.points").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable(points + (nextPoint != 0 ? "/" + nextPoint : "")).withStyle(ChatFormatting.RESET)));
            if (!f.description.getString().isEmpty()) {
               hover.add(Component.translatable("gui.description").withStyle(ChatFormatting.GRAY));
               hover.add(f.description);
            }
            setHoverText(hover);
         }
         matrixStack.pushMatrix();
         matrixStack.translate((float) (90.0f * scaleW), (float) (scaleH));
         matrixStack.scale((float) (0.175f), (float) (0.11f));
         matrixStack.scale((float) (scaleW), (float) (scaleH));
         LegacyRenderCompat.noop(1.0f, 1.0f, 1.0f, 1.0f);
         graphics.blit(RenderPipelines.GUI_TEXTURED, f.flag, 0, 0, (float)(4), (float)(4), 40, 128, 256, 256);
         matrixStack.popMatrix();
         i++;
         p++;
         if (i == 16) {
            break;
         }
      }
      matrixStack.popMatrix();
   }

   protected void drawQuestLog(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      if (categories.isEmpty()) {
         draw(graphics, Component.translatable("quest.noquests").getString(), guiLLeft, guiLTop, questLogColor, (int) (-98.0f * scaleW));
         return;
      }
      List<Component> hover = new ArrayList<>();
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();

      matrixStack.pushMatrix();
      if (catRow > 0) {
         if (isMouseHover(mouseX, mouseY, guiLeft - (int) (17.0f * scaleW), (int) (guiTopLog + 7.5f * scaleH), (int) (18.0f * scaleW), (int) (16.0f * scaleH))) {
            hoverButton = 16;
         } // pre cat list;
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 23.5f * scaleH));
         matrixStack.scale((float) (scaleW), (float) (scaleH));
         graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), -17, -16, (float)(111), (float)(hoverButton == 16 ? 30 : 46), 18, 16, 256, 256);
         matrixStack.popMatrix();
      } // pre Cats
      if (categories.size() - (catRow + 1) * 8 > 0) {
         if (isMouseHover(mouseX, mouseY, guiLeft - (int) (17.0f * scaleW), (int) (guiTopLog + 151.5f * scaleH), (int) (18.0f * scaleW), (int) (16.0f * scaleH))) {
            hoverButton = 17;
         } // next cat list;
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 23.5f * scaleH));
         matrixStack.scale((float) (scaleW), (float) (scaleH));
         graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), -17, 128, (float)(129), (float)(hoverButton == 17 ? 30 : 46), 18, 16, 256, 256);
         matrixStack.popMatrix();
      } // next Cats
      int i = 0, p = 0, st = catRow * 8;
      String selectCat = "";
      // categories
      for (String catName : categories.keySet()) {
         if (p < st) {
            if (catSelect == p && step < 0) { selectCat = catName; }
            p++;
            continue;
         }
         int catW = ClientProxy.LogFont.width(catName) + 10 + i;
         if (catW > 80) { catW = 80; }
         if (isMouseHover(mouseX, mouseY, guiLeft + (int) ((5 - catW) * scaleW), (int) (guiTopLog + (23.5f + i * 16.0f) * scaleH), (int) (catW * scaleH), (int) (16.0f * scaleH))) {
            hoverButton = 7 + i;
         } // 7/15-tab categories;
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 23.5f * scaleH));
         matrixStack.scale((float) (scaleW), (float) (scaleH));
         graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 4 - (int) (catW / scaleW) + i, i * 16, (float)(0), (float)(90 + (catSelect == p || hoverButton == 7 + i ? 0 : 16)), (int) (catW / scaleW), 16, 256, 256);
         matrixStack.popMatrix();
         if (catSelect == p && step < 0 && activeQuest == null) {
            selectCat = catName;
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 23.5f * scaleH));
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 3 + i, i * 16, (float)(234 + i), (float)(90), 22 - i, 16, 256, 256);
            matrixStack.popMatrix();
         }
         draw(graphics, catName, guiLeft + 4 - catW + 7 + i, (int) (guiTopLog + 23.5f * scaleH + (16.0f * scaleH - 10.0f) / 2.0f + (i * 16.0f) * scaleH), questLogColor, 90 + i);
         i++;
         p++;
         if (i >= 8) {
            break;
         }
      }
      matrixStack.popMatrix();

      if (step != -1) { return; }
      if (activeQuest != null) {
         int first = 0;
         // NPC
         if (activeQuest.qData.quest.completion == EnumQuestCompletion.Npc && activeQuest.npc != null) {
            if (page == 0) {
               matrixStack.pushMatrix();
               matrixStack.translate((float) (0.0f), (float) (0.0f));

               int d0 = guiLLeft + (int) (22.0f * scaleW);
               int d1 = guiLTop + (int) (6.0f * scaleH);
               int d2 = d0 + (int) (54.0f * scaleW);
               int d3 = d1 + (int) (38.0f * scaleH);

               graphics.enableScissor(d0, d1, d2, d3);

               String modelName;
               if (activeQuest.npc.display.getModel() != null) { modelName = activeQuest.npc.display.getModel(); }
               else { modelName = EntityType.getKey(activeQuest.npc.getType()).toString(); }
               float[] offsets = preDrawEntity(modelName, activeQuest.npc);
               drawNpc(graphics, activeQuest.npc, (int) (74.0f * scaleW + offsets[0]),
                       70 + (int) (41.0f * scaleH + offsets[1]),
                       offsets[2], 30, 0, 1);
               graphics.disableScissor();
               matrixStack.popMatrix();

               LegacyRenderCompat.noop();
               LegacyRenderCompat.noop();
               LegacyRenderCompat.noop();
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLLeft + 16.5f * scaleW), (float) (guiLTop - 4.0f * scaleH));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(193), (float)(0), 63, 52, 256, 256);
               LegacyRenderCompat.noop();
               matrixStack.popMatrix();
            }
            first = (int) (44.0f * scaleH);
         }
         // Text
         ItemStack[] stacks = activeQuest.stacks.toArray(new ItemStack[0]);
         int j = 0;
         int k = 0;
         for (int l = 0; l < 2; l++) {
            Map<Integer, List<String>> mapText = activeQuest.getText(first, player);
            if (page * 2 > mapText.size()) { page = (int) Math.floor(mapText.size() / 2.0f); }
            List<String> list = mapText.get(page * 2 + l);
            if (list != null) {
               LegacyRenderCompat.noop();
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLLeft), (float) (guiLTop));
               int h = 0;
               int xPos, yPos;
               float scale = (float) fontHeight / 16.0f;
               int size = (int) (fontHeight * scaleH);
               for (String line : list) {
                  xPos = (int) ((l == 1 ? 105.0f : 0.0f) * scaleW);
                  yPos = (page == 0 && l == 0 ? first : 0) + h * fontHeight;
                  // item stack
                  if (line.contains(" " + ((char) 0xffff) + " ") || line.contains(((char) 0xffff) + " ")) {
                     String preText;
                     String postText;
                     String stackText = " ";
                     while (ClientProxy.LogFont.width(stackText) < fontHeight + 1) { stackText += " "; }
                     if (line.contains(" " + ((char) 0xffff) + " ")) {
                        preText = line.substring(0, line.indexOf(" " + ((char) 0xffff) + " "));
                        postText = line.substring(line.indexOf(" " + ((char) 0xffff) + " ") + 3);
                     }
                     else {
                        preText = line.substring(0, line.indexOf(((char) 0xffff) + " "));
                        postText = line.substring(line.indexOf(((char) 0xffff) + " ") + 2);
                     }
                     if (j < stacks.length) {
                        int pos = ClientProxy.LogFont.width(preText) + 1;
                        ItemStack stack = stacks[j];
                        if (isMouseHover(mouseX, mouseY, guiLLeft + pos + xPos, guiLTop + yPos, size, size)) {
                           hover = stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(player.level()), player, minecraft.options.advancedItemTooltips ? TooltipFlag.ADVANCED : TooltipFlag.NORMAL);
                           setHoverText(hover);
                        }
                        renderStackInGUI(graphics, stack, pos + xPos, yPos, 0.0f, scale, "");
                        j++;
                     }
                     line = preText + stackText + postText;
                  }
                  // entity
                  if (line.contains((char) 0xfffe + " ")) {
                     String preText = line.substring(0, line.indexOf((char) 0xfffe + " "));
                     String postText = line.substring(line.indexOf((char) 0xfffe + " ") + 1);
                     String entityText = " ";
                     while (ClientProxy.LogFont.width(entityText) < size + 1) { entityText += " "; }
                     if (activeQuest.entitys.containsKey(k)) {
                        int pos = ClientProxy.LogFont.width(preText) + 1;
                        if (isMouseHover(mouseX, mouseY, guiLLeft + pos + xPos, guiLTop + yPos + scaleH, size, size)) {
                           if (!hoverMob(graphics, mouseX, mouseY, activeQuest.entitys.get(k))) { setHoverText("quest.hover.err.log.entity"); }
                        }
                        matrixStack.pushMatrix();
                        matrixStack.translate((float) (pos + xPos), (float) (yPos + scaleH));
                        matrixStack.scale((float) (scale * 0.45f), (float) (scale * 0.225f));
                        graphics.blit(RenderPipelines.GUI_TEXTURED, killIcon, 0, 0, (float)(32), (float)(64), 32, 64, 256, 256);
                        matrixStack.popMatrix();
                     }
                     line = preText + entityText + postText;
                     k++;
                  }
                  draw(graphics, line, xPos, yPos, questLogColor, (int) (98.0f * scaleW));
                  h++;
               }
               matrixStack.popMatrix();
               LegacyRenderCompat.noop();
            }
         }
         // buttons
         if (page > 0) {
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLLeft - 5.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLLeft - 5.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) { hoverButton = 5; } // pre cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 5 ? 26 : 3), (float)(207), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
         if (page + 2 != activeQuest.size() && page * 2 < activeQuest.size()) {
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLeft + 230.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLeft + 230.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) { hoverButton = 4; } // next cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 4 ? 26 : 3), (float)(194), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
      }
      else if (quests.containsKey(selectCat)) {
         if (page > 0) {
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLLeft - 5.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLLeft - 5.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) { hoverButton = 5; } // pre cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 5 ? 26 : 3), (float)(207), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
         if (Math.floor(quests.size() / 10.d) > page) {
            matrixStack.pushMatrix();
            matrixStack.translate((float) (guiLeft + 230.0f * scaleW), (float) (guiLTop + 160.0f * scaleH));
            if (isMouseHover(mouseX, mouseY, (int) (guiLeft + 230.0f * scaleW), (int) (guiLTop + 160.0f * scaleH), 18, 10)) { hoverButton = 4; } // next cat list;
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, 0, 0, (float)(hoverButton == 4 ? 26 : 3), (float)(194), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
         i = 0;
         p = 0;
         Color color = categories.get(selectCat);
         matrixStack.pushMatrix();
         matrixStack.translate((float) (guiLLeft), (float) (guiLTop - 1.5f * scaleH));
         for (int id : quests.get(selectCat).keySet()) {
            if (p < page * 10) {
               p++;
               continue;
            }
            if (i == 5) {
               matrixStack.translate((float) (105.0f * scaleW), (float) (-124.0f * scaleH));
            } else if (i % 5 != 0) {
               matrixStack.translate((float) (0.0f), (float) (31.0f * scaleH));
            }

            LegacyRenderCompat.noop(color.getRed() / 255.0f, color.getGreen() / 255.0f, color.getBlue() / 255.0f, 1.0f);
            matrixStack.pushMatrix();
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(0), 98, 30, 256, 256);
            matrixStack.popMatrix();
            QuestData qd = quests.get(selectCat).get(id);
            Quest quest = qd.quest;

            matrixStack.pushMatrix();
            matrixStack.translate((float) (3.0f * scaleW), (float) (3.0f * scaleH));
            matrixStack.scale((float) (0.09375f), (float) (0.09375f));
            matrixStack.scale((float) (scaleW), (float) (scaleH));
            LegacyRenderCompat.noop(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.blit(RenderPipelines.GUI_TEXTURED, quest.icon, 0, 0, (float)(0), (float)(0), 256, 256, 256, 256);
            matrixStack.popMatrix();

            int qxPos = (int) (guiLLeft + (i > 4 ? 105 : 0) * scaleW);
            int qyPos = (int) (guiLTop + (-1.5f + (i % 5) * 31.0f) * scaleH);

            boolean hasExtraButton = quest.extraButton != 0 || player.isCreative();
            if (hasExtraButton) {
               matrixStack.pushMatrix();
               matrixStack.translate((float) (87.0f * scaleW), (float) (19.0f * scaleH));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               int xo = quest.extraButton == 0 ? 9 : quest.extraButton * 9;
               if (quest.extraButton == 0 && player.isCreative()) {
                  graphics.fillGradient(1, 1, 8, 8, 0x20FF0000, 0x80FF0000);
                  xo = (int) ((System.currentTimeMillis() % 5000) / 1000) * 9 + 9;
               }
               if (isMouseHover(mouseX, mouseY, qxPos + (int) (87.0f * scaleW), qyPos + (int) (19.0f * scaleH),
                       (int) (9.0f * scaleW), (int) (9.0f * scaleH))) {
                  hoverButton = 30;
                  hoverQuestId = id;
               }
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(116 + xo), (float)(hoverButton == 30 && hoverQuestId == id ? 9 : 0), 9, 9, 256, 256);
               matrixStack.popMatrix();
            }

            boolean hasCompassButton = quest.hasCompassSettings() && (CustomNpcs.TypeShowQuestCompass != 4 || player.isCreative());
            if (hasCompassButton) {
               matrixStack.pushMatrix();
               matrixStack.translate((float) ((87.0f - (hasExtraButton ? 9.0f : 0.0f)) * scaleW), (float) (19.0f * scaleH));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               if (CustomNpcs.TypeShowQuestCompass == 4 && player.isCreative()) {
                  graphics.fillGradient(1, 1, 8, 8, 0x20FF0000, 0x80FF0000);
               }
               if (isMouseHover(mouseX, mouseY, qxPos + (int) ((87.0f - (hasExtraButton ? 9.0f : 0.0f)) * scaleW),
                       qyPos + (int) (19.0f * scaleH), (int) (9.0f * scaleW), (int) (9.0f * scaleH))) {
                  hoverButton = 31;
                  hoverQuestId = id;
               }
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(107 + (compassData.questID == quest.id ? 0 : 9)), (float)(hoverButton == 31 && hoverQuestId == id ? 9 : 0), 9, 9, 256, 256);
               matrixStack.popMatrix();
            }

            boolean hasCancelableButton = quest.cancelable || player.isCreative();
            if (hasCancelableButton) {
               matrixStack.pushMatrix();
               final float v = 87.0f - (hasExtraButton ? 9.0f : 0.0f) - (hasCompassButton ? 9.0f : 0.0f);
               matrixStack.translate((float) (v * scaleW), (float) (19.0f * scaleH));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               if (!quest.cancelable && player.isCreative()) {
                  graphics.fillGradient(1, 1, 8, 8, 0x20FF0000, 0x80FF0000);
               }
               if (isMouseHover(mouseX, mouseY,
                       qxPos + (int) (v
                               * scaleW),
                       qyPos + (int) (19.0f * scaleH), (int) (9.0f * scaleW), (int) (9.0f * scaleH))) {
                  hoverButton = 32;
                  hoverQuestId = id;
               }
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(98), (float)(hoverButton == 32 && hoverQuestId == id ? 9 : 0), 9, 9, 256, 256);
               matrixStack.popMatrix();
            }

            matrixStack.pushMatrix();
            matrixStack.translate((float) (29.0f * scaleW), (float) (3.0f * scaleH));
            StringBuilder name = new StringBuilder();
            MutableComponent qName = quest.getTitle();
            if (ClientProxy.LogFont.width(qName.getString()) < 67.0f * scaleW) {
               name = new StringBuilder(qName.getString());
            } else {
               for (int j = 0; j < qName.getString().length(); j++) {
                  if (ClientProxy.LogFont.width(name.toString() + qName.getString().charAt(j) + "...") >= 67.0f * scaleW) { break; }
                  name.append(qName.getString().charAt(j));
               }
               name.append("...");
            }
            ClientProxy.LogFont.draw(graphics, name.toString(), 0, 0, questLogColor);
            IQuestObjective[] objs = quest.getObjectives(player);
            int j = 0;
            for (IQuestObjective iqo : objs) {
               if (iqo.isCompleted()) {
                  j++;
               }
            }
            String progress = j + " / " + objs.length;
            ClientProxy.LogFont.draw(graphics, progress, 0, 10, questLogColor);

            if (hoverButton > 29 && hoverQuestId == id) {
               if (hoverButton == 30) {
                  hover.add(Component.translatable(quest.extraButtonText.isEmpty() ? "quest.hover.extra.button" : quest.extraButtonText));
                  if (quest.extraButton == 0 && player.isCreative()) {
                     hover.add(Component.translatable("quest.hover.gm.info"));
                  }
               } else if (hoverButton == 31) {
                  hover.add(Component.translatable(
                          "quest.hover.compass." + (compassData.questID == quest.id)));
                  if (CustomNpcs.TypeShowQuestCompass == 4 && player.isCreative()) {
                     hover.add(Component.translatable("quest.hover.gm.info"));
                  }
               } else if (hoverButton == 32) {
                  hover.add(Component.translatable("drop.quest", quest.getName()));
                  if (!quest.cancelable && player.isCreative()) {
                     hover.add(Component.translatable("quest.hover.gm.info"));
                  }
               }
            } else if (isMouseHover(mouseX, mouseY, qxPos, qyPos, (int) (98.0f * scaleW), (int) (30.0f * scaleH))) {
               hoverButton = 6;
               hoverQuestId = id;
               hover.add(Component.empty()
                       .append(Component.translatable("drop.category").withStyle(ChatFormatting.GRAY))
                       .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                       .append(Component.literal(selectCat).withStyle(ChatFormatting.RESET)));
               hover.add(Component.empty()
                       .append(Component.translatable("gui.name").withStyle(ChatFormatting.GRAY))
                       .append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                       .append(qName.withStyle(ChatFormatting.RESET)));
               hover.add(Component.empty()
                       .append(Component.translatable("gui.progress", ": ").withStyle(ChatFormatting.GRAY))
                       .append(Component.literal(progress).withStyle(j >= objs.length ? ChatFormatting.GREEN : ChatFormatting.RED)));
               if (quest.completion == EnumQuestCompletion.Npc && !quest.completer.isEmpty()) {
                  hover.add(Component.translatable("quest.completewith", quest.completer.getName()));
               }
            }
            matrixStack.popMatrix();
            i++;
            p++;
            if (i == 10) {
               break;
            }
         }
         matrixStack.popMatrix();
         if (!hover.isEmpty()) { setHoverText(hover); }
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      LegacyRenderCompat.noop();
      wrapper.graphics = graphics;
      wrapper.mouseX = mouseX;
      wrapper.mouseY = mouseY;
      factionData = data.factionData;
      compassData = data.compass;
      //if (true) { return; }
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();
      // Back
      matrixStack.pushMatrix();
      matrixStack.translate((float) (0.0f), (float) (0.0f));
      graphics.fillGradient(0, 0, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight(), 0xAA000000, 0xAA000000);
      matrixStack.popMatrix();

      // Animations
      matrixStack.pushMatrix();
      LegacyRenderCompat.noop();
      LegacyRenderCompat.noop();
      if (tick >= 0) {
         if (tick == 0) { partialTicks = 0.0f; }
         float part = (float) tick + partialTicks;
         float cos = (float) Math.cos(90.0d * part / (double) milliTick * Math.PI / 180.0d);
         if (cos < 0.0f) { cos = 0.0f; }
         else if (cos > 1.0f) { cos = 1.0f; }
         switch (step) {
            case 0: {
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiCenter + (1.0f - cos) * (guiCenter + 50.0f)), (float) (guiTopLog + (1.0f - cos) * 250.0f));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(2), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               matrixStack.popMatrix();
               if (tick == 0) {
                  step = 1;
                  setNextTick(21, true);
                  MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.down", player.getX(), player.getY(), player.getZ(), 1.0f, 0.75f + 0.25f * rnd.nextFloat());
               }
               break;
            } // start open
            case 1: {
               // right
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiCenter), (float) (guiTopLog));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(128), (float)(0), 128, 175, 256, 256);
               matrixStack.popMatrix();
               // left
               boolean up = tick >= milliTick / 2;
               matrixStack.pushMatrix();
               if (up) {
                  part = (float) (tick - (milliTick / 2)) + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter), (float) (guiTopLog));
                  matrixStack.scale((float) (1.0f - cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(2), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               } else {
                  part = (float) tick + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter - cos * width / 2.0f), (float) (guiTopLog));
                  matrixStack.scale((float) (cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               }
               matrixStack.popMatrix();
               if (tick == 0) {
                  step = 2;
                  setNextTick(11, true);
               }
               break;
            } // open
            case 2: {
               // place
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLeft), (float) (guiTopLog));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
               if (temp > 0) { graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(1), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256); }
               matrixStack.popMatrix();

               // left
               boolean up = tick >= milliTick / 2;
               matrixStack.pushMatrix();
               if (up) {
                  part = (float) (tick - (milliTick / 2)) + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter), (float) (guiTopLog));
                  matrixStack.scale((float) (1.0f - cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(128), (float)(0), 128, 175, 256, 256);
               } else {
                  part = (float) tick + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter - cos * width / 2.0f), (float) (guiTopLog));
                  matrixStack.scale((float) (cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               }
               matrixStack.popMatrix();

               if (tick == milliTick) {
                  MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.sheet", player.getX(), player.getY(), player.getZ(), 1.0f, 0.8f + 0.4f * rnd.nextFloat());
               }
               int time = 11;
               if (tick == 0) {
                  if (temp < 3) {
                     temp++;
                     step = 2;
                  }
                  else {
                     temp = 0;
                     step = 3;
                     time = 21;
                  }
                  setNextTick(time, true);
                  milliTick = tick - 1;
               }
               break;
            } // open lists
            case 3: {
               // Tabs
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLeft + 10), (float) (guiTop + (1.0f - cos) * 28.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               if (CustomNpcs.TypeShowQuestCompass != 4 || player.isCreative()) {
                  matrixStack.translate((float) (-114.0f + 256.0f * scaleW), (float) (0.0f));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               }
               matrixStack.popMatrix();
               // place
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLeft), (float) (guiTopLog));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(1), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
               matrixStack.popMatrix();

               if (tick == 0) {
                  step = type + 4;
                  setNextTick(21, true);
               }
               break;
            } // tab open
            case 4: {
               drawBox(graphics, mouseX, mouseY);
               if (!categories.isEmpty()) {
                  matrixStack.pushMatrix();
                  matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 23.5f * scaleH));
                  int i = 0, p = 0;
                  for (String catName : categories.keySet()) {
                     int catW = (int) ((ClientProxy.LogFont.width(catName) + 10 + i) * cos);
                     if (isMouseHover(mouseX, mouseY, guiLeft + (int) ((5 - catW) * scaleW),
                             (int) (guiTopLog + (23.5f + i * 16.0f) * scaleH), (int) (catW * scaleH),
                             (int) (16.0f * scaleH))) {
                        hoverButton = 7 + i;
                     } // 7/15-tab categories;
                     matrixStack.pushMatrix();
                     matrixStack.scale((float) (scaleW), (float) (scaleH));
                     graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 4 - (int) (catW / scaleW) + i, i * 16, (float)(0), (float)(90 + (catSelect == p || hoverButton == 7 + i ? 0 : 16)), (int) (catW / scaleW), 16, 256, 256);
                     matrixStack.popMatrix();
                     StringBuilder name = new StringBuilder();
                     for (int j = 0; j < catName.length(); j++) {
                        if (ClientProxy.LogFont.width(name.toString() + catName.charAt(j)) > catW - 5) { break; }
                        name.append(catName.charAt(j));
                     }
                     ClientProxy.LogFont.draw(graphics, name.toString(), 4 - catW + 10 + i, (16.0f * scaleH - 10.0f) / 2.0f + (i * 16) * scaleH, questLogColor);
                     i++;
                     p++;
                     if (i >= 8) { break; }
                  }
                  matrixStack.popMatrix();
               } else {
                  tick = 0;
               }
               if (tick == 0) {
                  step = toPrePage ? 10 : 11;
                  setNextTick(11, true);
               }
               break;
            } // quest tab open
            case 5: {
               drawBox(graphics, mouseX, mouseY);
               if (tick == 0) {
                  step = toPrePage ? 10 : 11;
                  setNextTick(11, true);
               }
               break;
            } // faction open
            case 6: {
               drawBox(graphics, mouseX, mouseY);
               if (tick == 0) {
                  step = toPrePage ? 10 : 11;
                  setNextTick(11, true);
               }
               break;
            } // compass open
            case 7: {
               drawBox(graphics, mouseX, mouseY);
               if (!categories.isEmpty()) {
                  temp = 1;
                  matrixStack.pushMatrix();
                  matrixStack.translate((float) (guiLeft), (float) (guiTopLog + 7.5f));
                  matrixStack.translate((float) (0.0f), (float) (16.0f));
                  int i = 0, p = 0, st = catRow * 8;
                  for (String catName : categories.keySet()) {
                     if (p < st) {
                        p++;
                        continue;
                     }
                     int catW = (int) ((ClientProxy.LogFont.width(catName) + 10) * (1.0f - cos));
                     graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 5 - catW, i * 16, (float)(0), (float)(90 + (catSelect == p ? 0 : 16)), catW, 16, 256, 256);
                     StringBuilder name = new StringBuilder();
                     for (int j = 0; j < catName.length(); j++) {
                        if (ClientProxy.LogFont.width(name.toString() + catName.charAt(j)) > catW - 5) {
                           break;
                        }
                        name.append(catName.charAt(j));
                     }
                     ClientProxy.LogFont.draw(graphics, name.toString(), 10 - catW, 3 + i * 16, questLogColor);
                     i++;
                     if (i >= 8) {
                        break;
                     }
                  }
                  matrixStack.popMatrix();
               } else {
                  tick = 0;
                  temp = 0;
               }

               if (tick == 0) {
                  if (type < 0) { step = 12; }
                  else { step = type + 4; }
                  setNextTick(21, true);
               }
               break;
            } // quest tab close
            case 8: {
               drawBox(graphics, mouseX, mouseY);

               if (tick == 0) {
                  if (type < 0) {
                     step = 12;
                  } else {
                     step = type + 4;
                  }
                  setNextTick(21, true);
               }
               break;
            } // faction close
            case 9: {
               drawBox(graphics, mouseX, mouseY);
               if (tick == 0) {
                  if (type < 0) {
                     step = 12;
                  } else {
                     step = type + 4;
                  }
                  setNextTick(21, true);
               }
               break;
            } // compass close
            case 10: {
               drawBox(graphics, mouseX, mouseY);
               boolean up = tick >= milliTick / 2;
               matrixStack.pushMatrix();
               if (up) {
                  part = (float) (tick - (milliTick / 2)) + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) { cos = 0.0f; }
                  else if (cos > 1.0f) { cos = 1.0f; }
                  matrixStack.translate((float) (guiCenter), (float) (guiTopLog));
                  matrixStack.scale((float) (1.0f - cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(128), (float)(0), 128, 175, 256, 256);
               } else {
                  part = (float) tick + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) { cos = 0.0f; }
                  else if (cos > 1.0f) { cos = 1.0f; }
                  matrixStack.translate((float) (guiCenter - cos * width / 2.0f), (float) (guiTopLog));
                  matrixStack.scale((float) (cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               }
               matrixStack.popMatrix();

               if (tick == milliTick) {
                  MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.sheet", player.getX(), player.getY(), player.getZ(), 1.0f, 0.8f + 0.4f * rnd.nextFloat());
               }
               if (tick == 0) {
                  step = -1;
                  setNextTick(11, true);
               }
               break;
            } // next page
            case 11: {
               drawBox(graphics, mouseX, mouseY);
               boolean up = tick >= milliTick / 2;
               matrixStack.pushMatrix();
               if (up) {
                  part = (float) (tick - (milliTick / 2)) + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter - (1.0f - cos) * width / 2.0f), (float) (guiTopLog));
                  matrixStack.scale((float) ((1.0f - cos)), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               } else {
                  part = (float) tick + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (guiCenter), (float) (guiTopLog));
                  matrixStack.scale((float) (cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(3), 0, 0, (float)(128), (float)(0), 128, 175, 256, 256);
               }
               matrixStack.popMatrix();

               if (tick == milliTick) {
                  MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.sheet", player.getX(), player.getY(), player.getZ(), 1.0f, 0.8f + 0.4f * rnd.nextFloat());
               }
               if (tick == 0) {
                  step = -1;
                  setNextTick(11, true);
               }
               break;
            } // pre page
            case 12: {
               // Tabs
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLeft + 10), (float) (guiTop + cos * 28.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               matrixStack.translate((float) (33.0f), (float) (0.0f));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               if (CustomNpcs.TypeShowQuestCompass != 4 || player.isCreative()) {
                  matrixStack.translate((float) (-114.0f + 256.0f * scaleW), (float) (0.0f));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(4), 0, 0, (float)(0), (float)(30), 28, 30, 256, 256);
               }
               matrixStack.popMatrix();

               // place
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiLeft), (float) (guiTopLog));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(1), 0, 0, (float)(0), (float)(0), 256, 175, 256, 256);
               matrixStack.popMatrix();
               if (tick == 0) {
                  step = 13;
                  setNextTick(21, true);
               }
               break;
            } // close tabs
            case 13: {
               // left
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiCenter - 64.0f * cos), (float) (guiTopLog));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(128), (float)(0), 128, 175, 256, 256);
               matrixStack.popMatrix();

               // right
               boolean up = tick >= milliTick / 2;
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiCenter - 64.0f * cos), (float) (guiTopLog));
               if (up) {
                  part = (float) (tick - (milliTick / 2)) + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.translate((float) (-128.0f * (1.0d - cos)), (float) (0.0f));
                  matrixStack.scale((float) (1.0f - cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(0), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
                  if (temp > 0) {
                     graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(1), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
                  }
               }
               else {
                  part = (float) tick + partialTicks;
                  cos = (float) Math.cos(90.0d * part / ((double) milliTick / 2.0d) * Math.PI / 180.0d);
                  if (cos < 0.0f) {
                     cos = 0.0f;
                  } else if (cos > 1.0f) {
                     cos = 1.0f;
                  }
                  matrixStack.scale((float) (cos), (float) (1.0f));
                  matrixStack.scale((float) (scaleW), (float) (scaleH));
                  graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(2), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               }
               matrixStack.popMatrix();

               if (tick == 0) {
                  MusicController.Instance.playSound(SoundSource.PLAYERS, CustomNpcs.MODID + ":book.down", player.getX(), player.getY(), player.getZ(), 1.0f, 0.75f + 0.25f * rnd.nextFloat());
                  step = 14;
                  setNextTick(21, true);
               }
               break;
            } // close book
            case 14: {
               matrixStack.pushMatrix();
               matrixStack.translate((float) (guiCenter - 64.0f + cos * (guiCenter + 50.0f)), (float) (guiTopLog + cos * 250.0f));
               matrixStack.scale((float) (scaleW), (float) (scaleH));
               graphics.blit(RenderPipelines.GUI_TEXTURED, ql.get(2), 0, 0, (float)(0), (float)(0), 128, 175, 256, 256);
               matrixStack.popMatrix();
               if (tick == 0) {
                  save();
                  if (type == -1) { setScreen(new InventoryScreen(player)); }
                  else { setScreen(null); }
                  return;
               }
               break;
            } // close
         }
         tick--;
         if (step != -1) {
            matrixStack.popMatrix();
            return;
         }
      }
      drawBox(graphics, mouseX, mouseY);
      matrixStack.popMatrix();

      if (tick < 0 && step == -1) {
         matrixStack.pushMatrix();
         super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
         matrixStack.popMatrix();
      }
      else { drawHoverText(null); }
   }

   protected boolean hoverMob(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, Entity entity) {
      if (entity == null) { return false; }
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();
      matrixStack.pushMatrix();
      matrixStack.translate((float) ((guiLeft + 22) * -1), (float) (guiTopLog * -1));
      matrixStack.translate((float) (mouseX), (float) (mouseY));

      int offsetX = mouseY > minecraft.getWindow().getGuiScaledHeight() / 2.0d ? 20 : 0;
      int offsetY = mouseY > minecraft.getWindow().getGuiScaledHeight() / 2.0d ? 20 : 45;

      String modelName;
      if (entity instanceof EntityNPCInterface && ((EntityNPCInterface) entity).display.getModel() != null) { modelName = ((EntityNPCInterface) entity).display.getModel(); }
      else { modelName = EntityType.getKey(entity.getType()).toString(); }
      int rot = 0;
      if (minecraft.level != null) {
         rot = (int) ((minecraft.level.getGameTime() % 360) * 5.0f);
      }
      matrixStack.scale((float) (25.0f), (float) (25.0f));
      entity.tickCount = 1;
      preDrawEntity(modelName, entity);
      drawNpc(graphics, entity, mouseX - (guiLeft + 22) + offsetX, mouseY - guiTopLog + offsetY, 1.0f, rot, 0, 1);
      matrixStack.popMatrix();
      return true;
   }

   @Override
   public void init() {
      super.init();
      fontHeight = ClientProxy.LogFont.height("A") + 1;
      initScale();
      guiCenter = (int) Math.ceil((double) minecraft.getWindow().getGuiScaledWidth() / 2.0d + 15.0d * scaleW);
      width = (int) (256.0f * scaleW);
      height = (int) (203.0f * scaleH);
      guiLeft = guiCenter - (int) (128.0f * scaleW);
      guiTop = 25;
      guiTopLog = guiTop + 28;
      guiLLeft = guiLeft + (int) (26.0f * scaleW);
      guiLRight = guiCenter + (int) (2.0f * scaleW);
      guiLTop = guiTopLog + (int) (8.0f * scaleH);
      int lId = 0;
      if (type == 0) {
         quests.clear();
         categories.clear();
         Collection<QuestData> list = data.questData.activeQuests.values();
         // Quest List
         if (!list.isEmpty()) {
            for (QuestData qd : list) {
               Quest quest = qd.quest;
               String catName = quest.category.getName();
               if (!categories.containsKey(catName)) {
                  int r = 128, g = 32, b = 224;
                  for (int i = 0; i < catName.length(); i++) {
                     switch (i % 3) {
                        case 0:
                           r += catName.charAt(i);
                           break;
                        case 1:
                           g += catName.charAt(i);
                           break;
                        case 2:
                           b += catName.charAt(i);
                           break;
                     }
                  }
                  categories.put(catName, new Color((r * catName.length()) % 256, (g * catName.length()) % 256, (b * catName.length()) % 256));
               }
               if (!quests.containsKey(catName)) {
                  quests.put(catName, new TreeMap<>());
               }
               quests.get(catName).put(quest.id, qd);
            }
         }
         if (activeQuest != null) {
            activeQuest.reset();
         }
         while (catSelect >= categories.size()) {
            catSelect--;
         }
      } // Quests
      else if (type == 2) {
         int x0 = guiLLeft + 7;
         int x1 = guiLRight + (int) (scaleW);
         int y = (int) (guiLTop + 86.0f * scaleH);
         // Screen Pos
         addLabel(lId++, x0 - (int) (10.0f * scaleW), y - (int) (2.0f * scaleH), "U:")
                 .setCustomFont(ClientProxy.LogFont)
                 .setColor(questLogColor);
         addTextField(0, x0, y, (int) (40.0f * scaleW),
                 (int) (11.0f * scaleH), "" + compassData.screenPos[0])
                 .setMinMaxDefault(0.0f, 1.0f, compassData.screenPos[0])
                 .setHoverTexts("quest.hover.compass.edit.ups");
         addLabel(lId++, x0 + (int) (45.0f * scaleW), y - (int) (2.0f * scaleH), "V:")
                 .setCustomFont(ClientProxy.LogFont)
                 .setColor(questLogColor);
         addTextField(1, x0 + (int) (54.0f * scaleW), y,
                 (int) (40.0f * scaleW), (int) (11.0f * scaleH), "" + compassData.screenPos[1])
                 .setMinMaxDefault(0.0d, 1.0d, compassData.screenPos[1])
                 .setHoverTexts("quest.hover.compass.edit.vpos");
         // Scale
         x0 -= 1;
         addLabel(lId++, x0 - (int) (10.0f * scaleW), (y += (int) (18.0f * scaleH)) - (int) (3.0f * scaleH), "S:")
                 .setCustomFont(ClientProxy.LogFont)
                 .setColor(questLogColor);
         addSlider(0, x0, y, compassData.scale - 0.5f)
                 .withSize((int) (94.0f * scaleW), (int) (fontHeight * scaleH))
                 .setString(("" + compassData.scale).replace(".", ","))
                 .setShowShadow(false)
                 .setHoverTexts("quest.hover.compass.edit.scale");
         if (!compassData.isFlat) {
            // Incline
            addLabel(lId++, x0 - (int) (10.0f * scaleW), (y += (int) (17.0f * scaleH)) - (int) (3.0f * scaleH), "T:")
                    .setCustomFont(ClientProxy.LogFont)
                    .setColor(questLogColor);
            addSlider(1, x0, y, compassData.incline * -0.022222f + 0.5f)
                    .withSize((int) (94.0f * scaleW), (int) (fontHeight * scaleH))
                    .setString(("" + (45.0f + compassData.incline * -1.0f)).replace(".", ","))
                    .setHoverTexts("quest.hover.compass.edit.incline");
            // Rotation
            addLabel(lId, x0 - (int) (10.0f * scaleW), (y += (int) (17.0f * scaleH)) - (int) (3.0f * scaleH), "R:")
                    .setCustomFont(ClientProxy.LogFont)
                    .setColor(questLogColor);
            addSlider(2, x0, y, compassData.rot * 0.016667f + 0.5f)
                    .withSize((int) (94.0f * scaleW), (int) (fontHeight * scaleH))
                    .setString(("" + compassData.rot).replace(".", ","))
                    .setHoverTexts("quest.hover.compass.edit.rotation");
         }
         y = (int) (guiLTop + 64.0f * scaleH);
         addCheckBox(0, x1, y, "quest.screen.show.quest", null, compassData.showQuestName)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);
         addCheckBox(1, x1, y += (int) (14.0f * scaleH), "quest.screen.show.task", null, compassData.showTaskProgress)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);
         addCheckBox(3, x1, y += (int) (17.0f * scaleH), "quest.screen.show.dial", null, compassData.showDial)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);
         addCheckBox(4, x1, y += (int) (14.0f * scaleH), "quest.screen.compass.type.0", "quest.screen.compass.type.4", compassData.showOfPlayer)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);

         addCheckBox(5, x1, y += (int) (17.0f * scaleH), "quest.screen.is.flat", "quest.screen.is.3d", compassData.isFlat)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);
         addCheckBox(6, x1, y += (int) (14.0f * scaleH), "quest.screen.log.is.fast", "quest.screen.log.is.slow", compassData.questLogIsFast)
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont);
         addButton(2, x1, y + (int) (14.0f * scaleH), "")
                 .withSize((int) (104.0f * scaleW), (int) (fontHeight * scaleH))
                 .setTexture(ANIMATION_BUTTONS)
                 .setUV(0, 96, 200, 20)
                 .setIsVisible(player.isCreative())
                 .setColor(questLogColor)
                 .setCustomFont(ClientProxy.LogFont)
                 .setHoverTexts("quest.screen.hover.compass.global", "quest.screen.hover.compass.type." + CustomNpcs.TypeShowQuestCompass)
                 .setVariants("quest.screen.compass.type.0", "quest.screen.compass.type.1", "quest.screen.compass.type.2", "quest.screen.compass.type.3", "quest.screen.compass.type.4")
                 .setDisplay(CustomNpcs.TypeShowQuestCompass)
         ;
      } // Compass
   }

   public static void initScale() {
      scaleW = ((float) Minecraft.getInstance().getWindow().getGuiScaledWidth() - 160.0f) / 256.0f;
      scaleH = ((float) Minecraft.getInstance().getWindow().getGuiScaledHeight() - 78.0f) / 175.0f;
   }

   @Override
   public boolean keyPressed(int key, int key_1, int key_2) {
      if (step >= 0) { return true; }
      if (isEscKey(key) || isInventoryKey(key)) {
         setNextTick(15, false);
         step = type + 7;
         type = isEscKey(key) ? -2 : -1;
         return true;
      }
      return super.keyPressed(key, key_1, key_2);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
      if (step >= 0) { return true; }
      if (type == 2) {
         if (mouseX >= (int) (guiLLeft - 3.0f * scaleW) && mouseX <= (int) (guiLLeft + 100.0f * scaleW) && mouseY >= guiLTop + 10 && mouseY <= (int) (guiLTop + 10 + (69.0f * scaleH))) {
            double x = (mouseX - (int) (guiLLeft - 3.0f * scaleW)) / scaleW;
            double y = (mouseY - (guiLTop + 10)) / scaleH;
            compassData.screenPos[0] = (float) (Math.round(x / 103.0d * 1000.0d) / 1000.0d);
            compassData.screenPos[1] = (float) (Math.round(y / 69.0d * 1000.0d) / 1000.0d);
            init();
         }
      }
      if (mouseButton == 0 && buttonPress(hoverButton)) { return true; }
      return super.mouseClicked(mouseX, mouseY, mouseButton);
   }

   @Override
   public void mouseDragged(GuiSliderNop slider) {
      if (type != 2) { return; }
      switch (slider.id) {
         case 0: {
            compassData.scale = Math.round((slider.getValue() + 0.5f) * 100.0f) / 100.0f;
            slider.setString(("" + compassData.scale).replace(".", ","));
            break;
         }
         case 1: {
            compassData.incline = Math.round((-45.0f * slider.getValue() + 22.5f) * 100.0f) / 100.0f;
            slider.setString(("" + (45.0f + compassData.incline * -1.0f)).replace(".", ","));
            break;
         }
         case 2: {
            compassData.rot = Math.round((60.0f * slider.getValue() - 30.0f) * 100.0f) / 100.0f;
            slider.setString(("" + compassData.rot).replace(".", ","));
            break;
         }
      }
   }

   @Override
   public void mousePressed(GuiSliderNop slider) { }

   @Override
   public void mouseReleased(GuiSliderNop slider) { }

   @Override
   public void save() {
      CompoundTag compound = compassData.save(new CompoundTag());
      data.compass.load(compound);
      Packets.sendServer(new SPacketSyncUpdate(10, compound));
   }

   @Override
   public void unFocused(GuiTextFieldNop textField) {
      if (type != 2) { return; }
      switch (textField.id) {
         case 0: compassData.screenPos[0] = Math.round(textField.getFloat() * 100.0f) / 100.0f; break;
         case 1: compassData.screenPos[1] = Math.round(textField.getFloat() * 100.0f) / 100.0f; break;
      }
   }

   @Override
   public void setGuiData(CompoundTag compound) {
      if (compound.contains("FactionList")) {
         playerFactions.clear();
         ListTag list = compound.getListOrEmpty("FactionList");
         for (int i = 0; i < list.size(); ++i) {
            Faction faction = new Faction();
            faction.load(list.getCompoundOrEmpty(i));
            playerFactions.add(faction);
         }
         PlayerFactionData data = new PlayerFactionData();
         data.load(compound);
         for (int id : data.factionData.keySet()) {
            int points = data.factionData.get(id);
            for (Faction faction2 : playerFactions) {
               if (faction2.id == id) { faction2.defaultPoints = points; }
            }
         }
      }
      init();
   }

   private void draw(GuiGraphicsExtractor graphics, String line, int x, int y, int color, int type) {
      if (type < 0) {
         type *= -1;
         List<String> lines = createLines(line);
         int i = 0;
         for (String l : lines) {
            draw(graphics, l, x, y + i * ClientProxy.LogFont.getHeight(), color, type);
            i++;
         }
      }
      else if (type > 0) {
         int bottom = y + ClientProxy.LogFont.getHeight() + 1;
         int right = x + type;
         int textWidth = ClientProxy.LogFont.width(line);
         int height = (y + bottom - ClientProxy.LogFont.getHeight()) / 2 + 1;
         int width = right - x - 1;
         if (textWidth > width) {
            int centerX = textWidth - width;
            double d0 = (double) net.minecraft.util.Util.getMillis() / 1000.0;
            double d1 = Math.max((double) centerX * 0.5, 3.0);
            double d2 = Math.sin(Math.PI / 2.0d * Math.cos(Math.PI * 2.0d * d0 / d1)) / 2.0 + 0.5;
            double d3 = d2 * centerX;
            graphics.enableScissor(x, y, right, bottom);
            ClientProxy.LogFont.draw(graphics, line, x - (int) d3, height, color);
            graphics.disableScissor();
         }
         else { ClientProxy.LogFont.draw(graphics, line, x, y, color); }
      }
      else {
         ClientProxy.LogFont.draw(graphics, line, x, y, color);
      }
   }

   public static List<String> createLines(String text) {
      List<String> lines = new ArrayList<>();
      if (text != null) {
         if (text.isEmpty()) { lines.add(""); }
         else {
            String[] words = text.split(" ");
            String line = "";
            String color = ((char) 167) + "r";
            float width = 98.0f * scaleW;
            for (String word : words) {
               Label_0236: {
                  if (!word.isEmpty()) {
                     if (word.length() == 1) {
                        char c = word.charAt(0);
                        if (c == '\r' || c == '\n') {
                           lines.add(color + line);
                           color = Util.instance.getLastColor(color, line);
                           line = "";
                           break Label_0236;
                        }
                     }
                     String newLine;
                     if (line.isEmpty()) { newLine = word; }
                     else { newLine = line + " " + word; }
                     if (ClientProxy.LogFont.width(newLine) > width) {
                        lines.add(color + line);
                        color = Util.instance.getLastColor(color, line);
                        line = word.trim();
                     }
                     else { line = newLine; }
                  }
               }
            }
            if (!line.isEmpty()) { lines.add(color + line); }
         }
      }
      return lines;
   }

   private void setNextTick(int time, boolean isNext) {
      if (compassData == null) { compassData = PlayerData.get(player).compass; }
      tick = (int) (time / (compassData.questLogIsFast ? 3.0f : 1.0f));
      milliTick = tick - (isNext ? 1 : 0);
   }

}
