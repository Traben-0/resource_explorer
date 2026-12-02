package traben.resource_explorer.explorer.display.resources.entries;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import traben.resource_explorer.explorer.ExplorerUtils;
import traben.resource_explorer.explorer.display.ExplorerScreen;
import traben.resource_explorer.explorer.display.detail.entries.SimpleTextDisplayEntry;
import traben.resource_explorer.explorer.display.resources.ResourceListWidget;

public abstract class ResourceEntry extends ObjectSelectionList.Entry<ResourceEntry> implements Comparable<ResourceEntry> {

    protected final Button exportButton;
    protected ResourceListWidget widget = null;

    ResourceEntry() {
        exportButton = Button.builder(Component.translatable("resource_explorer.export"), button -> {
                    if (ExplorerUtils.canExportToOutputPack()) {
                        ExplorerUtils.REExportContext context = new ExplorerUtils.REExportContext();
                        button.active = !ExplorerUtils.tryExportToOutputPack(() -> {
                            if (isFolder()) context.sendLargeFolderWarning();
                            this.exportToOutputPack(context);
                            context.showExportToast();
                        });
                    } else if (ExplorerScreen.currentDisplay != null) {
                            ExplorerScreen.currentDisplay.setSelectedEntry(SimpleTextDisplayEntry.exportWaitMessage);
                    }
                }).tooltip(Tooltip.create(Component.translatable("resource_explorer.export.tooltip." + (isFolder() ? "folder" : "file"))))
                .bounds(0, 0, 42, 15).build();
    }

    protected static Component trimmedTextToWidth(String string) {
        Component text = Component.nullToEmpty(string);
        Minecraft client = Minecraft.getInstance();
        int i = client.font.width(text);
        if (i > 150) {
            FormattedText stringVisitable = FormattedText.composite(client.font.substrByWidth(text, 157 - client.font.width("...")), FormattedText.of("..."));
            return Component.nullToEmpty(stringVisitable.getString());
        } else {
            return text;
        }
    }

    @SuppressWarnings("SameParameterValue")
    protected static String trimmedStringToWidth(String string, int width) {
        Component text = Component.nullToEmpty(string);
        Minecraft client = Minecraft.getInstance();
        int i = client.font.width(text);
        if (i > width) {
            FormattedText stringVisitable = FormattedText.composite(client.font.substrByWidth(text, width - client.font.width("...")), FormattedText.of("..."));
            return stringVisitable.getString();
        } else {
            return string;
        }
    }

    public abstract boolean isEmpty();

    @Override
    public int compareTo(@NotNull ResourceEntry o) {
        return getDisplayName().compareTo(o.getDisplayName());
    }

    boolean isFolder() {
        return false;
    }

    protected abstract boolean canExport();

    abstract String getDisplayName();

    abstract FormattedCharSequence getDisplayText();

    abstract Component[] getExtraText(boolean smallMode);

    abstract String toString(int indent);

    abstract Identifier getIcon(boolean hovered);

    Identifier getIcon2OrNull(boolean hovered) {
        return null;
    }

    Identifier getIcon3OrNull(boolean hovered) {
        return null;
    }

    @Override
    public Component getNarration() {
        return Component.nullToEmpty(getDisplayName());
    }

    public void setWidget(ResourceListWidget widget) {
        this.widget = widget;
    }


    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        final double mouseX = event.x();
        final double mouseY = event.y();
        if (exportButton != null && isMouseOverExportButtonSkipActiveCheck(mouseX, mouseY)) {
            if (exportButton.active) exportButton.onPress(event);
            return true;
        } else {
            return mouseClickExplorer();
        }
    }

    private boolean isMouseOverExportButtonSkipActiveCheck(double mouseX, double mouseY) {
        return exportButton.visible
                && mouseX >= exportButton.getX()
                && mouseY >= exportButton.getY()
                && mouseX < (exportButton.getX() + exportButton.getWidth())
                && mouseY < (exportButton.getY() + exportButton.getHeight());
    }

    abstract boolean matchesSearch(final String search);

    abstract boolean mouseClickExplorer();

    abstract void exportToOutputPack(ExplorerUtils.REExportContext context);


    protected String translated(String key) {
        return Component.translatable(key).getString();
    }

    public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        final int y = getContentY();
        final int x = getX();
        final int entryWidth = getWidth();

        int entryWidthSmaller = entryWidth - 14;

        if ((hovered || this.widget.getSelected() == this && this.widget.isFocused())) {
            context.fill(x, y, x + entryWidthSmaller, y + 32, -1601138544);
            if (canExport() && hovered) {
                exportButton.setX(x + entryWidthSmaller - 44);
                exportButton.setY(y + 15);
                exportButton.extractRenderState(context, mouseX, mouseY, tickDelta);
            }
        }

        context.blit(RenderPipelines.GUI_TEXTURED, getIcon(hovered), x, y, 0.0F, 0.0F, 32, 32, 32, 32);

        Identifier secondaryIcon = getIcon2OrNull(hovered);
        if (secondaryIcon != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, secondaryIcon, x, y, 0.0F, 0.0F, 32, 32, 32, 32);
        }
        Identifier thirdIcon = getIcon3OrNull(hovered);
        if (thirdIcon != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, thirdIcon, x, y, 0.0F, 0.0F, 32, 32, 32, 32);
        }
        FormattedCharSequence orderedText = getDisplayText();
        MultiLineLabel multilineText = MultiLineLabel.create(Minecraft.getInstance().font, getExtraText(true));

        context.text(Minecraft.getInstance().font, orderedText, x + 32 + 2, y + 1, -1);
        ExplorerUtils.renderLeftAligned(context, multilineText, x + 32 + 2, y + 12, 10, -8355712);
    }


}
