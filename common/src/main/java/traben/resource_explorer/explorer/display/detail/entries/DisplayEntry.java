package traben.resource_explorer.explorer.display.detail.entries;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import traben.resource_explorer.explorer.ExplorerUtils;

public abstract class DisplayEntry extends ObjectSelectionList.Entry<DisplayEntry> implements Comparable<DisplayEntry> {

    // space reserved above the content for the display widget title, list headers no longer exist in 26.x
    private int headerOffset = 0;

    public void setHeaderOffset(int headerOffset) {
        this.headerOffset = headerOffset;
    }

    @Override
    public int getContentY() {
        return super.getContentY() + headerOffset;
    }

    @Override
    public int getContentHeight() {
        return super.getContentHeight() - headerOffset;
    }

    protected int drawText(Component title, MultiLineLabel rawTextData, GuiGraphicsExtractor context, int offset, int displayX, int displayY) {
        offset += 11;
        context.text(Minecraft.getInstance().font, title, displayX, displayY + offset, -1);
        offset += 11;
        ExplorerUtils.renderLeftAligned(context, rawTextData, displayX, displayY + offset, 10, -8355712);
        offset += rawTextData.getLineCount() * 10;
        return offset;
    }

    protected int drawWidget(AbstractWidget widget, Component text, GuiGraphicsExtractor context, int offset, int displayX, int displayY, int mouseX, int mouseY) {
        return drawWidgetColoredText(widget, text, context, offset, displayX, displayY, mouseX, mouseY, -1);
    }

    protected int drawWidgetSubtleText(AbstractWidget widget, Component text, GuiGraphicsExtractor context, int offset, int displayX, int displayY, int mouseX, int mouseY) {
        return drawWidgetColoredText(widget, text, context, offset, displayX, displayY, mouseX, mouseY, CommonColors.GRAY);
    }

    protected int drawWidgetColoredText(AbstractWidget widget, Component text, GuiGraphicsExtractor context, int offset, int displayX, int displayY, int mouseX, int mouseY, int color) {
        if (widget != null) {
            offset += 11;
            context.text(Minecraft.getInstance().font, text, displayX, displayY + offset, color);
            return drawWidgetOnly(widget, context, offset, displayX, displayY, mouseX, mouseY);
        }
        return offset;
    }

    protected int drawWidgetOnly(AbstractWidget widget, GuiGraphicsExtractor context, int offset, int displayX, int displayY, int mouseX, int mouseY) {
        if (widget != null) {
            offset += 11;
            widget.setX(displayX);
            widget.setY(displayY + offset);
            widget.extractRenderState(context, mouseX, mouseY, 0);
            offset += 20;
        }
        return offset;
    }


    public abstract String getDisplayName();

    public abstract int getEntryHeight();

    @Override
    public Component getNarration() {
        return Component.nullToEmpty(getDisplayName());
    }
}
