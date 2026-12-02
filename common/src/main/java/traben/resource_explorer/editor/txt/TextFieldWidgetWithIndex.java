package traben.resource_explorer.editor.txt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

class TextFieldWidgetWithIndex extends EditBox {
    private final int index;

    private final Component actualLine;
    private final int lineIndex;


    private final int spaceForLineNum;

    public TextFieldWidgetWithIndex(final int index, final int actualLine, final int spaceForLineNum, final int x, final int y, final int width, final int height) {
        super(Minecraft.getInstance().font, x + spaceForLineNum, y, width - spaceForLineNum, height, Component.nullToEmpty(""));
        this.index = index;
        this.actualLine = Component.nullToEmpty(String.valueOf(actualLine + 1));
        this.lineIndex = actualLine;
        this.spaceForLineNum = spaceForLineNum;

        setMaxLength(Integer.MAX_VALUE);
        setBordered(false);
    }

    public int getActualLineIndex() {
        return lineIndex;
    }

    public int getIndexInDisplayList() {
        return index;
    }

    @Override
    public void extractWidgetRenderState(final GuiGraphicsExtractor context, final int mouseX, final int mouseY, final float delta) {
        super.extractWidgetRenderState(context, mouseX, mouseY, delta);
        context.text(Minecraft.getInstance().font, actualLine, getX() - spaceForLineNum, getY(), -8355712);
    }
}
