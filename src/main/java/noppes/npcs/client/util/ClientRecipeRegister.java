package noppes.npcs.client.util;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import noppes.npcs.CustomNpcs;

import java.util.List;

@EventBusSubscriber(modid = CustomNpcs.MODID)
public class ClientRecipeRegister {

    // 26.1 的展示条目按注册表同步分类 裸对象没有注册名会在发包时失败
    public static final RecipeBookCategory CRAFTING_CUSTOM_GLOBAL_CATEGORY = new RecipeBookCategory();
    public static final RecipeBookCategory CRAFTING_CUSTOM_ANVIL_CATEGORY = new RecipeBookCategory();
    public static final List<RecipeBookCategory> CRAFTING_CUSTOM_ANVIL_CATEGORIES = ImmutableList.of(CRAFTING_CUSTOM_ANVIL_CATEGORY);

    @SubscribeEvent
    public static void registerCategories(RegisterEvent event) {
        event.register(Registries.RECIPE_BOOK_CATEGORY, helper -> {
            helper.register(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "crafting_custom_global"), CRAFTING_CUSTOM_GLOBAL_CATEGORY);
            helper.register(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "crafting_custom_anvil"), CRAFTING_CUSTOM_ANVIL_CATEGORY);
        });
    }
}
