package noppes.npcs.client.util;

import java.lang.reflect.Field;
import java.util.function.BiFunction;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Style;

// 2026-12-19 IEditBoxMixin 停用 EditBox 的内部状态未公开 反射访问替代原先 Accessor
public final class EditBoxCompat {
   private static final Field BORDERED = field("bordered");
   private static final Field EDITABLE = field("isEditable");
   private static final Field CURSOR = field("cursorPos");
   private static final Field TEXT_COLOR = field("textColor");
   private static final Field TEXT_COLOR_UNEDITABLE = field("textColorUneditable");
   private static final Field DISPLAY_POS = field("displayPos");
   private static final Field HIGHLIGHT_POS = field("highlightPos");
   private static final Field FONT = field("font");
   private static final Field HINT = field("hint");
   private static final Field SUGGESTION = field("suggestion");
   private static final Field MAX_LENGTH = field("maxLength");

   private EditBoxCompat() {}

   private static Field field(String name) {
      try {
         Field f = EditBox.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("EditBox field missing: " + name, e);
      }
   }

   public static boolean getBordered(Object box) { try { return BORDERED.getBoolean(box); } catch (Exception e) { return true; } }
   public static boolean getIsEditable(Object box) { try { return EDITABLE.getBoolean(box); } catch (Exception e) { return true; } }
   public static int getCursorPos(Object box) { try { return CURSOR.getInt(box); } catch (Exception e) { return 0; } }
   public static int getTextColor(Object box) { try { return TEXT_COLOR.getInt(box); } catch (Exception e) { return EditBox.DEFAULT_TEXT_COLOR; } }
   public static int getTextColorUneditable(Object box) { try { return TEXT_COLOR_UNEDITABLE.getInt(box); } catch (Exception e) { return -9408400; } }
   public static int getDisplayPos(Object box) { try { return DISPLAY_POS.getInt(box); } catch (Exception e) { return 0; } }
   public static int getHighlightPos(Object box) { try { return HIGHLIGHT_POS.getInt(box); } catch (Exception e) { return 0; } }
   public static void setDisplayPos(Object box, int value) { try { DISPLAY_POS.setInt(box, value); } catch (Exception ignored) { } }
   public static void setHighLPos(Object box, int value) { try { HIGHLIGHT_POS.setInt(box, value); } catch (Exception ignored) { } }
   public static int getFrame(Object box) { return (int) (System.currentTimeMillis() / 50L); }
   public static Font getFont(Object box) { try { return (Font) FONT.get(box); } catch (Exception e) { return null; } }
   public static BiFunction<String, Integer, FormattedCharSequence> getFormatter(Object box) {
      return (text, offset) -> FormattedCharSequence.forward(text, Style.EMPTY);
   }
   public static Component getHint(Object box) { try { return (Component) HINT.get(box); } catch (Exception e) { return null; } }
   public static String getSuggestion(Object box) { try { return (String) SUGGESTION.get(box); } catch (Exception e) { return null; } }
   public static int invokeGetMaxLength(Object box) { try { return MAX_LENGTH.getInt(box); } catch (Exception e) { return 32; } }
}
