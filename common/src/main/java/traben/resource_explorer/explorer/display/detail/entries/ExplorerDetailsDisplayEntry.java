package traben.resource_explorer.explorer.display.detail.entries;

import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;
import traben.resource_explorer.ResourceExplorerClient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.network.chat.Component;

public class ExplorerDetailsDisplayEntry extends DisplayEntry {

    private final MultiLineLabel reason;

    private final Button logButton;

    public ExplorerDetailsDisplayEntry(String[] reasonSource) {
        List<Component> textsSplitByLine = new ArrayList<>();
        for (String line : reasonSource) {
            textsSplitByLine.add(Component.nullToEmpty(line));
        }
        reason = MultiLineLabel.create(Minecraft.getInstance().font, textsSplitByLine.toArray(new Component[0]));
        logButton = Button.builder(Component.translatable("resource_explorer.explorer.log_feedback"),
                (button) -> {
                    StringBuilder out = new StringBuilder();
                    for (String line : reasonSource) {
                        out.append("\n").append(line);
                    }
                    ResourceExplorerClient.log(out.toString());
                    button.active = false;
                }
        ).bounds(0, 0, 150, 20).build();
    }

    @Override
    public String getDisplayName() {
        return Component.translatable("resource_explorer.explorer.feedback.title").getString();
    }

    @Override
    public int getEntryHeight() {
        return reason.getLineCount() * 11 + 60;
    }

    @Override
    public int compareTo(@NotNull final DisplayEntry o) {
        return 0;
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (logButton.isHovered() && logButton.active) {
            logButton.onClick(event, doubleClick);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractContent(final GuiGraphicsExtractor context, final boolean hovered) {
        final int mouseX = context.mouseX();
        final int mouseY = context.mouseY();
        final int y = getContentY();
        final int x = getX();
        int offset = drawWidgetOnly(logButton, context, 0, x + 8, y + 8, mouseX, mouseY);
        drawText(Component.translatable("resource_explorer.explorer.feedback.info"), reason, context, offset, x + 8, y + 8);
    }
}
