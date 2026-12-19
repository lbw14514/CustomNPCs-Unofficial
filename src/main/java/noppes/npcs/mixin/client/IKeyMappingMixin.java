package noppes.npcs.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyMappingLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.throwables.MixinException;

import java.util.Map;
import java.util.Set;
import java.util.HashSet;

@Mixin(value = KeyMapping.class, priority = 502)
public interface IKeyMappingMixin {

    final class Categories {
        private static final Set<String> VALUES = new HashSet<>();
    }

    @Accessor("ALL") static Map<String, KeyMapping> getAll() { throw new MixinException("Mixin did not initialize properly."); }

    @Accessor("MAP") static KeyMappingLookup getMap() { throw new MixinException("Mixin did not initialize properly."); }

    // 26.1 分类改成 KeyMapping.Category 注册对象 旧静态分类表已移除 这里只保留自定义分类名的兼容集合
    static Set<String> getCategories() { return Categories.VALUES; }

    @Accessor String getName();

    @Accessor InputConstants.Key getKey();

    @Accessor void setKey(InputConstants.Key newKey);

    // 26.1 分类是不可变 KeyMapping.Category 无法用字符串赋值 自定义分类写入暂时不生效
    default void setCategory(String newCategory) {
    }

    @Mutable @Accessor("name") void setName(String newName);

    @Mutable @Accessor("defaultKey") void setDefaultKey(InputConstants.Key newKey);

}
