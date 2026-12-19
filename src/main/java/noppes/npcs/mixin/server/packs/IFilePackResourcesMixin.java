package noppes.npcs.mixin.server.packs;

import net.minecraft.server.packs.FilePackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.io.File;
import java.lang.reflect.Field;
import java.util.zip.ZipFile;

@Mixin(value = FilePackResources.class, priority = 502)
public interface IFilePackResourcesMixin {

    @Accessor("zipFileAccess") FilePackResources.SharedZipFileAccess cnpcs$getZipFileAccess();

    // 26.1 文件和 ZipFile 挪到内部 SharedZipFileAccess 旧调用方仍按原接口取
    default File getFile() {
        try {
            Object access = cnpcs$getZipFileAccess();
            Field field = access.getClass().getDeclaredField("file");
            field.setAccessible(true);
            return (File) field.get(access);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    default ZipFile getZipFile() {
        try {
            Object access = cnpcs$getZipFileAccess();
            Field field = access.getClass().getDeclaredField("zipFile");
            field.setAccessible(true);
            return (ZipFile) field.get(access);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

}
