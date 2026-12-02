package traben.resource_explorer.mixin;


import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import traben.resource_explorer.REConfig;
import traben.resource_explorer.explorer.ExplorerUtils;
import traben.resource_explorer.explorer.display.ExplorerScreen;

import java.util.concurrent.atomic.AtomicIntegerArray;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import static traben.resource_explorer.ResourceExplorerClient.MOD_ID;


@Mixin(OptionsScreen.class)
public abstract class OptionsScreenMixin extends Screen {


    @Shadow
    @Final
    private HeaderAndFooterLayout layout;

    @SuppressWarnings("unused")
    protected OptionsScreenMixin(Component title) {
        super(title);
    }


    @Unique
    private int re$resourcePackX = 0;
    @Unique
    private int re$resourcePackY = 0;

    @Unique
    private ImageButton re$resourcePackButton = null;

    @Inject(method = "repositionElements", at = @At(value = "TAIL"))
    private void re$afterAdder(final CallbackInfo ci) {
        if (REConfig.getInstance().showResourcePackButton) {
            var test = Component.translatable("options.resourcepack");
            children().forEach((w)->{
                if (w instanceof Button button && test.equals(button.getMessage())){
                    this.re$resourcePackX = button.getX();
                    this.re$resourcePackY = button.getY();
                }
            });

            AtomicIntegerArray gridWidget = new AtomicIntegerArray(2);
            layout.visitChildren(element->{
                if(element instanceof GridLayout grid){
                    gridWidget.set(0, grid.getX());
                    gridWidget.set(1, grid.getY());
                }
            });

            int x;
            int y;

            if (gridWidget.get(0) != 0 || gridWidget.get(1) != 0) {
                x = re$resourcePackX == 0 ? gridWidget.get(0) - 16 : re$resourcePackX - 20;
                y = re$resourcePackY == 0 ? gridWidget.get(1) + 96 : re$resourcePackY;
            } else {
                x = 4;
                y = 4;
            }

            if (re$resourcePackButton != null) {
                re$resourcePackButton.setX(x);
                re$resourcePackButton.setY(y);
            } else {
                re$resourcePackButton = addRenderableWidget(new ImageButton(
                        x,
                        y,
                        16,
                        16,
                        new WidgetSprites(ExplorerUtils.ICON_FOLDER, ExplorerUtils.ICON_FOLDER_OPEN),
                        (button) -> {
                            assert this.minecraft != null;
                            this.minecraft.gui.setScreen(new ExplorerScreen(this));
                        },
                        Component.translatable(MOD_ID + ".open_tooltip")) {
                    {
                        setTooltip(Tooltip.create(Component.translatable(MOD_ID + ".open_tooltip")));
                    }

                    //override required because textured button widget just doesnt work
                    @Override
                    public void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
                        Identifier identifier = this.isHoveredOrFocused() ? ExplorerUtils.ICON_FOLDER_OPEN : ExplorerUtils.ICON_FOLDER;
                        context.blit(RenderPipelines.GUI_TEXTURED, identifier, this.getX(), this.getY(), 0, 0, this.width, this.height, 16, 16);
                    }
                });
            }
        }
    }
}