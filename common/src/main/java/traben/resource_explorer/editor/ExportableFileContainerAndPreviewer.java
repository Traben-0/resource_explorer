package traben.resource_explorer.editor;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public interface ExportableFileContainerAndPreviewer {

    boolean exportAsIdentifier(Identifier identifier);

    Identifier getOriginalAssetIdentifier();

//    String assertFileTypeOnEnd(String possiblyEndsWithFilenameAlready);

    void renderSimple(GuiGraphicsExtractor context, int x, int y, int x2, int y2);
}
