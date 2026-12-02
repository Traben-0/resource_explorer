package traben.resource_explorer.mixin;


import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.explorer.ExplorerUtils;


@Mixin(FallbackResourceManager.class)
public abstract class NamespaceResourceManagerMixin {


    @Redirect(method = "listResources", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/PackResources;listResources(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/server/packs/PackResources$ResourceOutput;)V"))
    private void re$tryWrappingWhenSearching(final PackResources instance, final PackType resourceType, final String s, final String startingPath, final PackResources.ResourceOutput resultConsumer) {
        if (ExplorerUtils.isSearching()) {
            //if the search key is in the path, we want to search the resource pack and not crash
            try {
                instance.listResources(resourceType, s, startingPath, resultConsumer);
            } catch (Exception e) {
                String baseMessage = "Failed to find resources in resource-pack of class:\n " + instance.getClass() + "\n because: " + e.getMessage() + ".";
                ResourceExplorerClient.log(baseMessage + "\nThis is probably fine and just some mod adding resources differently to vanilla, but if you really wanted to explore this mods resources then contact @Traben.");
                ExplorerUtils.addSearchException(baseMessage);
            }
        } else {
            //vanilla behavior
            instance.listResources(resourceType, s, startingPath, resultConsumer);
        }
    }
}
