package noppes.npcs.util;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.network.chat.Component;

public final class CommandError {

   private CommandError() {
   }

   public static CommandSyntaxException of(Component message) {
      return new SimpleCommandExceptionType(message).create();
   }
}
