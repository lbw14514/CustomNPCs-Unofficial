package noppes.npcs.mixin.client;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MouseHandler.class, priority = 502)
public interface IMouseHandlerMixin {

    @Accessor("activeButton") MouseButtonInfo cnpcs$getActiveButtonInfo();

    // 26.1 activeButton 改 MouseButtonInfo 旧调用方按整数键号判断 这里取 button 信息兼容
    default int getActiveButton() {
        MouseButtonInfo info = cnpcs$getActiveButtonInfo();
        return info == null ? -1 : info.button();
    }

    @Accessor("xpos") void setX(double newX);

    @Accessor("ypos") void setY(double newY);

    @Accessor("mouseGrabbed") void setGrabbed(boolean newGrabbed);

}
