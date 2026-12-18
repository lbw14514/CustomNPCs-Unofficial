package noppes.npcs.command;

import net.minecraft.core.registries.BuiltInRegistries;

import com.mojang.brigadier.CommandDispatcher;

import java.util.List;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import noppes.npcs.CustomEntities;
import noppes.npcs.CustomNpcs;
import noppes.npcs.command.arguments.PlayerDataArgument;
import noppes.npcs.command.arguments.URLArgument;
import noppes.npcs.entity.EntityNPCInterface;

public class CmdNoppes {

   // New from Unofficial (BetaZavr) -> Arguments
   public static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENT_TYPES = DeferredRegister.create(BuiltInRegistries.COMMAND_ARGUMENT_TYPE, CustomNpcs.MODID);

   public static void registerArguments(IEventBus eventBus) {
      ARGUMENT_TYPES.register("skin_url", () -> ArgumentTypeInfos.registerByClass(URLArgument.class, SingletonArgumentInfo.contextFree(URLArgument::urlArg)));
      ARGUMENT_TYPES.register("custom_data", () -> ArgumentTypeInfos.registerByClass(PlayerDataArgument.class, SingletonArgumentInfo.contextFree(PlayerDataArgument::dataArg)));
      ARGUMENT_TYPES.register(eventBus);
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      // Commands
      dispatcher.register(Commands.literal("noppes")
              .requires((commandSourceStack) -> commandSourceStack.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
              .then(CmdClone.register())
              .then(CmdConfig.register())
              .then(CmdDialog.register())
              .then(CmdFaction.register())
              .then(CmdMark.register())
              .then(CmdNPC.register())
              .then(CmdQuest.register())
              .then(CmdScene.register())
              .then(CmdSchematics.register())
              .then(CmdScript.register())
              .then(CmdSlay.register())
              // New from Unofficial (BetaZavr)
              .then(CmdPlayer.register())
              .then(CmdWorld.register())
              .then(CmdPermissions.register())
              .then(CmdHeapAnalyzer.register())
      );
      // New from Unofficial (BetaZavr)
      dispatcher.register(CmdMoney.register());
   }

   @SuppressWarnings("unchecked")
   public static List<EntityNPCInterface> getNpcsByName(ServerLevel level, String name) {
      return (List<EntityNPCInterface>) level.getEntities(CustomEntities.entityCustomNpc, (npc) -> npc.display.getName().equalsIgnoreCase(name));
   }

   @SuppressWarnings("unchecked")
   public static <T extends Entity> List<T> getEntities(EntityType<T> type, ServerLevel level) {
      return (List<T>) level.getEntities(type, (entity) -> true);
   }

}
