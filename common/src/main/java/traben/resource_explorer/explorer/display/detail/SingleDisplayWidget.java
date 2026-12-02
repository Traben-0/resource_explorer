package traben.resource_explorer.explorer.display.detail;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.explorer.display.detail.entries.DisplayEntry;

import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;

public class SingleDisplayWidget extends ObjectSelectionList<DisplayEntry> {


    private static final int HEADER_HEIGHT = 10;

    private boolean renderHeader = true;
    private Component title = null;

    public SingleDisplayWidget(Minecraft minecraftClient, int width, int height, @Nullable DisplayEntry initialDisplay) {
        super(minecraftClient, width, height - 83, 32/*, height - 55 + 4*/, 32);
        this.centerListVertically = false;
        //1.20.4
        Objects.requireNonNull(minecraft.font);
        //this.setRenderHeader(true, (int) (9.0F * 1.5F));

        if (initialDisplay != null) {
            setSelectedEntry(initialDisplay);
        }
    }

    public void setSelectedEntry(@Nullable DisplayEntry newFile) {
        setScrollAmount(0);
        clearEntries();
        if (newFile != null) {
            // list headers were removed in 26.x, so the title space is reserved inside the entry instead
            newFile.setHeaderOffset(HEADER_HEIGHT);
            title = Component.nullToEmpty(newFile.getDisplayName());
//            setRenderHeader(true, 10);
            renderHeader = true;
            addEntry(newFile, newFile.getEntryHeight() + HEADER_HEIGHT);

        } else {
//            setRenderHeader(false, 0);
            renderHeader = true;
            title = null;
        }
    }

    public void setDimensions(int x, int width, int height) {
        this.updateSizeAndPosition(width, height - 83, x, 32);
    }




    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }

    public void close() {
        clearEntries();
    }

    public @Nullable DisplayEntry getFirstEntryOrNull() {
        return children().isEmpty() ? null : children().getFirst();
    }

    public int getRowWidth() {
        return this.width;
    }

    protected int scrollBarX() {
        return this.getRight() - 6;
    }


    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        this.setScrollAmount(this.scrollAmount() - verticalAmount * 18);
        return true;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
    }

    @Override
    public boolean charTyped(final CharacterEvent event) {
        if (getItemCount() > 0) {
            return children().getFirst().charTyped(event);
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        if (getItemCount() > 0) {
            return children().getFirst().keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        if (getItemCount() > 0) {
            return children().getFirst().keyReleased(event);
        }
        return super.keyReleased(event);
    }

    @Override
    protected void extractSelection(GuiGraphicsExtractor context, DisplayEntry entry, int outlineColor) {
//        super.drawSelectionHighlight(context, y, entryWidth, entryHeight, borderColor, fillColor);
    }

    @Override
    protected void extractListItems(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractListItems(context, mouseX, mouseY, delta);
        if (title != null && renderHeader && getItemCount() > 0) {
            int x = getRowLeft();
            int y = children().getFirst().getY() + 2;
            Component text = Component.empty().append(this.title).withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD);
            context.text(this.minecraft.font, text, x + this.width / 2 - this.minecraft.font.width(text) / 2, Math.min(this.getY() + 3, y), -1, false);
        }
    }

}
