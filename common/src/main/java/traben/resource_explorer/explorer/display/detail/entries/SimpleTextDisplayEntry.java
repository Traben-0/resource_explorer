package traben.resource_explorer.explorer.display.detail.entries;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.network.chat.Component;

public class SimpleTextDisplayEntry extends DisplayEntry {

    private final MultiLineLabel text;
    private final String title;

    public static final SimpleTextDisplayEntry exportWaitMessage = new SimpleTextDisplayEntry(
            Component.translatable("resource_explorer.export.wait.title").getString(),
            Component.translatable("resource_explorer.export.wait.1").getString(),
            Component.translatable("resource_explorer.export.wait.2").getString(),
            Component.translatable("resource_explorer.export.wait.3").getString());

    public SimpleTextDisplayEntry(String title, String... reasonSource) {
        List<Component> textsSplitByLine = new ArrayList<>();
        for (String line : reasonSource) {
            textsSplitByLine.add(Component.nullToEmpty(line));
        }
        this.title = title;
        text = MultiLineLabel.create(Minecraft.getInstance().font, textsSplitByLine.toArray(new Component[0]));
    }

    @Override
    public String getDisplayName() {
        return title;
    }

    @Override
    public int getEntryHeight() {
        return text.getLineCount() * 11 + 60;
    }

    @Override
    public int compareTo(@NotNull final DisplayEntry o) {
        return 0;
    }


    @Override
    public void extractContent(final GuiGraphicsExtractor context, final int mouseX, final int mouseY, final boolean hovered, final float tickDelta) {
        final int y = getContentY();
        final int x = getX();
        drawText(Component.translatable("resource_explorer.explorer.feedback.info"), text, context, 0, x + 8, y + 8);
    }

}
