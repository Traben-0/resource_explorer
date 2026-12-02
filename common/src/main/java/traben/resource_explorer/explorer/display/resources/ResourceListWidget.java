package traben.resource_explorer.explorer.display.resources;

import net.minecraft.client.input.MouseButtonEvent;
import traben.resource_explorer.explorer.display.ExplorerScreen;
import traben.resource_explorer.explorer.display.resources.entries.CreateResourceEntry;
import traben.resource_explorer.explorer.display.resources.entries.ResourceEntry;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;

public class ResourceListWidget extends ObjectSelectionList<ResourceEntry> {

    public ExplorerScreen explorerScreen;

    public ResourceListWidget(Minecraft minecraftClient, ExplorerScreen explorerScreen, int width, int height) {
        super(minecraftClient, width, height - 83, 32/*, height - 55 + 4*/, 36);
        this.centerListVertically = false;
        this.explorerScreen = explorerScreen;
        explorerScreen.getContentOfDirectoryAccordingToSearch().forEach(entry -> {
            entry.setWidget(this);
            addEntry(entry);
        });

        if (!explorerScreen.cumulativePath.isEmpty() && !explorerScreen.cumulativePath.equals("assets/")) {
            var entry = new CreateResourceEntry(explorerScreen);
            entry.setWidget(this);
            addEntry(entry);
        }

        //1.20.4
        Objects.requireNonNull(minecraft.font);
//        this.setRenderHeader(true, (int) (9.0F * 1.5F));
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        // clicks on the scrollbar should not also click the entry underneath it
        if (updateScrolling(event)) return true;
        return super.mouseClicked(event, doubleClick);
    }


    public void close() {
        this.explorerScreen = null;
        clearEntries();
    }

    public int getRowWidth() {
        return this.width;
    }


    protected int scrollBarX() {
        return this.getRight() - 6;
    }



    @Override
    protected void extractSelection(GuiGraphicsExtractor context, ResourceEntry entry, int outlineColor) {
        int x0 = entry.getX();
        int y0 = entry.getY();
        int x1 = x0 + entry.getWidth() - 10;
        int y1 = y0 + entry.getHeight();
        context.fill(x0, y0, x1, y1, outlineColor);
        context.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, -16777216);
    }

}
