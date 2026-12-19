package noppes.npcs.mixin.client.gui.components;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.function.BiFunction;

@Mixin(value = EditBox.class, priority = 502)
public interface IEditBoxMixin {

    @Accessor boolean getBordered();

    @Accessor boolean getIsEditable();

    @Accessor int getCursorPos();

    @Accessor int getTextColor();

    @Accessor int getTextColorUneditable();

    @Accessor int getDisplayPos();

    @Accessor void setDisplayPos(int newDisplayPos);

    @Accessor int getHighlightPos();

    @Accessor("highlightPos") void setHighLPos(int newHighlightPos);

    // 26.1 光标闪烁改由 TextCursorUtils 处理 EditBox 不再保存 frame 用时间模拟旧闪烁周期
    default int getFrame() { return (int) (System.currentTimeMillis() / 50L); }

    @Accessor Font getFont();

    // 26.1 EditBox 改成 formatters 列表 旧单格式化器字段已移除 兼容回退为原样文本
    default BiFunction<String, Integer, FormattedCharSequence> getFormatter() {
        return (text, offset) -> FormattedCharSequence.forward(text, Style.EMPTY);
    }

    @Accessor Component getHint();

    @Accessor String getSuggestion();

    @Invoker int invokeGetMaxLength();

}
