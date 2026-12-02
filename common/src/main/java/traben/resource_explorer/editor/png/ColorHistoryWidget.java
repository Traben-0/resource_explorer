package traben.resource_explorer.editor.png;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;

class ColorHistoryWidget extends AbstractWidget {

    private final ColorTool colorSource;
    private final int index;

    public ColorHistoryWidget(int x, int y, ColorTool colorTool, int index) {
        super(x, y, 10, 10, Component.nullToEmpty(""));
        colorSource = colorTool;
        this.index = index;
    }


    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        Integer color = colorSource.getFromIndex(index);
        if (color != null) {
            //render outline
            context.fill(getX() - 1, getY() - 1, getX() + width + 1, getY() + height + 1,
                    isHovered() ? CommonColors.WHITE : CommonColors.BLACK);
            //render backfill
            context.fill(getX(), getY(), getX() + width, getY() + height, CommonColors.BLACK);

            //render color
//            RenderSystem.enableBlend();
            context.fill(getX(), getY(), getX() + width, getY() + height, color);
//            RenderSystem.disableBlend();
        }
    }


    @Override
    public void onClick(final MouseButtonEvent event, final boolean doubleClick) {
        colorSource.setFromIndex(index);
        super.onClick(event, doubleClick);
    }


    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {

    }
}
