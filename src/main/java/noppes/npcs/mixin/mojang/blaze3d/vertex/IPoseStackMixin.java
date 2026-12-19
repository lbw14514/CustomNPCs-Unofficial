package noppes.npcs.mixin.mojang.blaze3d.vertex;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

@Mixin(value = PoseStack.class, priority = 502)
public interface IPoseStackMixin {

    @Accessor("poses") List<PoseStack.Pose> cnpcs$getPoses();

    // 26.1 内部栈改为 List 旧调用方只读 size 这里给副本保持返回类型
    default Deque<PoseStack.Pose> getPoseStack() {
        return new ArrayDeque<>(cnpcs$getPoses());
    }

}
