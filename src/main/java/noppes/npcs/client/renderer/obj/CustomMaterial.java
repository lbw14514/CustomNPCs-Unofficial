package noppes.npcs.client.renderer.obj;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

// 26.1 的 Material 变为最终记录 自定义材质改用普通容器保存烘焙精灵
public class CustomMaterial {

    private final Identifier atlasLocation;
    private final Identifier texture;
    private final TextureAtlasSprite textureAtlasSprite;

    public CustomMaterial(Identifier atlasLocationIn, Identifier textureIn, TextureAtlasSprite textureAtlasSpriteIn) {
        atlasLocation = atlasLocationIn;
        texture = textureIn;
        textureAtlasSprite = textureAtlasSpriteIn;
    }

    public @NotNull TextureAtlasSprite sprite() { return textureAtlasSprite; }

    public @NotNull VertexConsumer buffer(MultiBufferSource buffer, @NotNull Function<Identifier, RenderType> renderTypeGetter) {
        return textureAtlasSprite.wrap(buffer.getBuffer(renderTypeGetter.apply(texture)));
    }

    public @NotNull VertexConsumer buffer(@NotNull MultiBufferSource buffer, @NotNull Function<Identifier, RenderType> renderTypeGetter, boolean isMultiConsumer) {
        // 26.1 附魔光效由 ItemStackRenderState 提交 旧多消费者参数仅保留签名
        return buffer(buffer, renderTypeGetter);
    }

}
