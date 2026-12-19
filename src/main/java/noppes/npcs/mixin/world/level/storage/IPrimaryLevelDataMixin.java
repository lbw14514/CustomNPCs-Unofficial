package noppes.npcs.mixin.world.level.storage;

import com.mojang.serialization.Lifecycle;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = PrimaryLevelData.class, priority = 502)
public interface IPrimaryLevelDataMixin {

    @Accessor("settings") LevelSettings getSettings();

    @Mutable @Accessor("settings") void setSettings(LevelSettings settings);

    @SuppressWarnings("deprecation")
    @Accessor("specialWorldProperty") PrimaryLevelData.SpecialWorldProperty getSpecialWorldProperty();

    @SuppressWarnings("deprecation")
    @Mutable @Accessor("specialWorldProperty") void setSpecialWorldProperty(PrimaryLevelData.SpecialWorldProperty value);

    @Accessor("worldGenSettingsLifecycle") Lifecycle getWorldGenSettingsLifecycle();

    @Mutable @Accessor("worldGenSettingsLifecycle") void setWorldGenSettingsLifecycle(Lifecycle lifecycle);

    @Accessor("wasModded") void setWasModded(boolean newWasModded);

}
