package traben.resource_explorer.mixin.accessors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

@Mixin(TextureManager.class)
public interface TextureManagerAccessor {
    // values are the private TextureManager.Entry class, only the keys are used
    @Accessor("byPath")
    Map<Identifier, ?> getTextures();
}
