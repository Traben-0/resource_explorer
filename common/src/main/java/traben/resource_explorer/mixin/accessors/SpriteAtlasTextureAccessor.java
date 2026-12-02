package traben.resource_explorer.mixin.accessors;

import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TextureAtlas.class)
public interface SpriteAtlasTextureAccessor {
    @Invoker
    int callGetWidth();

    @Invoker
    int callGetHeight();
}
