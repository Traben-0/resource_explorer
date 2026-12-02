package traben.resource_explorer.mixin;


import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import traben.resource_explorer.REConfig;


@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {


    @Unique
    private Throwable re$exception = null;

    @ModifyArg(
            method = "clearResourcePacksOnError",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/ResourceLoadStateTracker;startRecovery(Ljava/lang/Throwable;)V"),
            index = 0
    )
    private Throwable re$captureThrowable(Throwable throwable) {
        this.re$exception = REConfig.getInstance().addCauseToReloadFailureToast ? throwable : null;
        return throwable;
    }

    @ModifyArg(
            method = "addResourcePackLoadFailToast",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/SystemToast;addOrUpdate(Lnet/minecraft/client/gui/components/toasts/ToastManager;Lnet/minecraft/client/gui/components/toasts/SystemToast$SystemToastId;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;)V"),
            index = 3
    )
    private Component re$mixin(Component title) {
        if (re$exception != null && title == null && re$exception.getMessage() != null) {
            return Component.nullToEmpty(re$exception.getMessage());
        }
        return title;
    }
}