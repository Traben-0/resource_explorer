package traben.resource_explorer.explorer.display.detail.entries;

import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.editor.png.PNGEditorScreen;
import traben.resource_explorer.editor.txt.TXTEditorScreen;
import traben.resource_explorer.explorer.ExplorerUtils;
import traben.resource_explorer.explorer.display.ExplorerScreen;
import traben.resource_explorer.explorer.display.resources.entries.ResourceFileEntry;

import com.mojang.blaze3d.platform.NativeImage;
import traben.resource_explorer.RETextureUtil;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public class FileDisplayEntry extends DisplayEntry {
    private final ResourceFileEntry fileEntry;
    private Button multiUseButton = null;
    private Button editorButton = null;

    public FileDisplayEntry(ResourceFileEntry fileEntry) {
        this.fileEntry = fileEntry;

        // image sizes come from the GPU texture in 26.4+, make sure they are known before laying out the image
        if (fileEntry.fileType == ResourceFileEntry.FileType.PNG || fileEntry.isRegisteredTexture) {
            fileEntry.updateSizeFromTexture();
        }

        //does button need to be initiated?
        if (fileEntry.fileType == ResourceFileEntry.FileType.OGG) {
            SoundPlayer easySound = new SoundPlayer(fileEntry);
            multiUseButton = Button.builder(Component.translatable("resource_explorer.play_sound"),
                    (button) -> Minecraft.getInstance().getSoundManager().play(easySound)
            ).bounds(0, 0, 150, 20).build();
            multiUseButton.active = fileEntry.resource != null;
        } else if (fileEntry.resource != null && (fileEntry.fileType.isRawTextType() || fileEntry.fileType == ResourceFileEntry.FileType.PNG)) {
            multiUseButton = Button.builder(Component.translatable("resource_explorer.export_single"),
                    (button) -> {
                        if(ExplorerUtils.canExportToOutputPack()) {
                            ExplorerUtils.REExportContext context = new ExplorerUtils.REExportContext();
                            button.active = !ExplorerUtils.tryExportToOutputPack(() -> {
                                fileEntry.exportToOutputPack(context);
                                context.showExportToast();
                                button.setMessage(Component.translatable(
                                        context.getTotalExported() == 1 ?
                                                "resource_explorer.export_single.success" :
                                                "resource_explorer.export_single.fail"
                                ));
                            });
                        } if (ExplorerScreen.currentDisplay != null) {//always true but just to be safe
                            ExplorerScreen.currentDisplay.setSelectedEntry(SimpleTextDisplayEntry.exportWaitMessage);
                        }
                    }
            ).bounds(0, 0, 150, 20).tooltip(Tooltip.create(Component.translatable("resource_explorer.export.tooltip.file"))).build();
        }

        initImageEditorButton();
        initTextEditorButton();
    }

    private void initImageEditorButton() {
        if (fileEntry.fileType == ResourceFileEntry.FileType.PNG) {
            editorButton = Button.builder(Component.translatable("resource_explorer.edit_png"),
                    (button) -> {
                        if (fileEntry.resource != null) {
                            openImageEditor(button, () -> ResourceExplorerClient.getNativeImageElseNull(fileEntry.resource));
                        } else {
                            openImageEditorFromGpu(button);
                        }
                    }
            ).bounds(0, 0, 150, 20).build();
            editorButton.active = fileEntry.resource != null || fileEntry.isRegisteredTexture;
            if (!editorButton.active) {
                editorButton.setMessage(Component.translatable("resource_explorer.edit_png.fail"));
            }
        }
    }

    private void openImageEditor(Button button, Supplier<NativeImage> imageSupplier) {
        try {
            Minecraft.getInstance().gui.setScreen(
                    new PNGEditorScreen(Minecraft.getInstance().gui.screen(), fileEntry.identifier, imageSupplier));
        } catch (Exception e) {
            ResourceExplorerClient.log("edit button failed: " + e.getMessage());
            button.active = false;
            button.setMessage(Component.translatable("resource_explorer.edit_png.fail"));
        }
    }

    /**
     * Textures registered at runtime, such as atlases, have no resource file to read and 26.4+ keeps no CPU side
     * copy of texture pixels, so they are read back from the GPU before opening the editor.
     */
    private void openImageEditorFromGpu(Button button) {
        button.active = false;
        Screen screenAtPress = Minecraft.getInstance().gui.screen();
        RETextureUtil.readTextureFromGpu(fileEntry.identifier).whenComplete((image, error) -> {
            // completes on the render thread
            if (error != null || image == null) {
                ResourceExplorerClient.log("reading texture from GPU failed: " + fileEntry.identifier + ", " + (error == null ? "no image" : error.getMessage()));
                button.setMessage(Component.translatable("resource_explorer.edit_png.fail"));
                return;
            }
            // keep the pixels on the heap so the editor can re-create the image on reset without a native image to close
            final int width = image.getWidth();
            final int height = image.getHeight();
            final int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    pixels[x + y * width] = image.getPixel(x, y);
                }
            }
            image.close();

            button.active = true;
            // don't open the editor if the user already left the screen this button was pressed in
            if (Minecraft.getInstance().gui.screen() != screenAtPress) return;
            openImageEditor(button, () -> {
                NativeImage copy = new NativeImage(width, height, false);
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        copy.setPixel(x, y, pixels[x + y * width]);
                    }
                }
                return copy;
            });
        });
    }

    private void initTextEditorButton() {
        if (fileEntry.fileType.isRawTextType()) {
            editorButton = Button.builder(Component.translatable("resource_explorer.edit_txt"),
                    (button) -> {
                        try {
                            Minecraft.getInstance().gui.setScreen(
                                    new TXTEditorScreen(
                                            Minecraft.getInstance().gui.screen(),
                                            fileEntry.identifier,
                                            getRawInputText()));
                        } catch (Exception e) {
                            ResourceExplorerClient.log("edit button failed: " + e.getMessage());
                            button.active = false;
                            button.setMessage(Component.translatable("resource_explorer.edit_txt.fail"));
                        }
                    }
            ).bounds(0, 0, 150, 20).build();
            editorButton.active = fileEntry.resource != null;
            if (!editorButton.active) {
                editorButton.setMessage(Component.translatable("resource_explorer.edit_txt.fail"));
            }
        }
    }

    private String getRawInputText() {
        if (fileEntry.resource != null) {
            try (InputStream in = fileEntry.resource.open()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        return null;
    }


    public ResourceFileEntry getFileEntry() {
        return fileEntry;
    }

    public int getEntryHeight() {
        int entryWidth = 178;
        int heightMargin = 100 + (fileEntry.getExtraText(false).length * 11);
        return (int) (heightMargin + switch (fileEntry.fileType) {
            case PNG -> 82 + fileEntry.height * ((entryWidth + 0f) / fileEntry.width);
            case TXT, PROPERTIES, JEM, JPM, JSON -> 106 + fileEntry.getTextLines().getLineCount() * 10;
            case OTHER ->
                    50 + fileEntry.height * ((entryWidth + 0f) / fileEntry.width) + fileEntry.getTextLines().getLineCount() * 10;
            case OGG, BLANK, ZIP -> 100;
        });
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        final double mouseX = event.x();
        final double mouseY = event.y();
        if (multiUseButton != null && multiUseButton.active && multiUseButton.isMouseOver(mouseX, mouseY)) {
            multiUseButton.onPress(event);
        }
        if (editorButton != null && editorButton.active && editorButton.isMouseOver(mouseX, mouseY)) {
            editorButton.onPress(event);
        }
        return false;
    }

    @Override
    public void extractContent(GuiGraphicsExtractor context, boolean hovered) {
        final int mouseX = context.mouseX();
        final int mouseY = context.mouseY();
        final float tickDelta = context.partialTicks();
        final int y = getContentY();
        final int x = getX();
        final int entryWidth = getWidth();
        final int entryHeight = getContentHeight();
        //super.render(context, index, y, x, entryWidth, entryHeight, mouseX, mouseY, hovered, tickDelta);


        int displayX = x + 8;
        int displayY = y + 8;
        int displaySquareMaximum = Math.min(entryHeight, entryWidth) - 22;

        int offset = 0;

        context.text(Minecraft.getInstance().font, Component.translatable("resource_explorer.explorer.details.resource_path"), displayX, displayY + offset, -1);
        offset += 11;

        MultiLineLabel identifierText = MultiLineLabel.create(Minecraft.getInstance().font, Component.nullToEmpty("§o" + fileEntry.identifier), entryWidth - 20);
        ExplorerUtils.renderLeftAligned(context, identifierText, displayX + 4, displayY + offset, 11, -8355712);
        offset += 11 + identifierText.getLineCount() * 11;

        context.text(Minecraft.getInstance().font, Component.translatable("resource_explorer.explorer.details.details"), displayX, displayY + offset, -1);
        offset += 11;

        MultiLineLabel extraText = MultiLineLabel.create(Minecraft.getInstance().font, fileEntry.getExtraText(false));
        ExplorerUtils.renderLeftAligned(context, extraText, displayX, displayY + offset, 10, -8355712);
        offset += extraText.getLineCount() * 11;

        switch (fileEntry.fileType) {
            case PNG -> {
                offset = drawAsImage(context, offset, displaySquareMaximum, displayX, displayY);
                offset = drawWidget(multiUseButton, Component.translatable("resource_explorer.explorer.details.export"), context, offset, displayX, displayY, mouseX, mouseY);
                drawWidget(editorButton, Component.translatable("resource_explorer.explorer.details.edit_and_export"), context, offset, displayX, displayY, mouseX, mouseY);
            }
            case TXT, PROPERTIES, JEM, JPM, JSON -> {
                offset = drawText(Component.translatable("resource_explorer.explorer.details.text"), fileEntry.getTextLines(), context, offset, displayX, displayY);
                offset = drawWidget(multiUseButton, Component.translatable("resource_explorer.explorer.details.export"), context, offset, displayX, displayY, mouseX, mouseY);
                drawWidget(editorButton, Component.translatable("resource_explorer.explorer.details.edit_and_export"), context, offset, displayX, displayY, mouseX, mouseY);
            }
            case OTHER -> {
                offset = drawText(Component.translatable("resource_explorer.explorer.details.text"), fileEntry.getTextLines(), context, offset, displayX, displayY);
                drawAsImage(context, offset, displaySquareMaximum, displayX, displayY);
            }
            case OGG ->
                    drawWidget(multiUseButton, Component.translatable("resource_explorer.explorer.details.sound"), context, offset, displayX, displayY, mouseX, mouseY);
        }
    }

    private int drawAsImage(GuiGraphicsExtractor context, int offset, int displaySquareMaximum, int displayX, int displayY) {
        float sizeScale = ((float) displaySquareMaximum) / fileEntry.width;

        int displayX2 = (int) (fileEntry.width * sizeScale);
        int displayY2 = (int) (fileEntry.height * sizeScale);

        //title
        offset += 11;
        context.text(Minecraft.getInstance().font, Component.translatable("resource_explorer.explorer.details.image"), displayX, displayY + offset, -1);
        offset += 13;

        //outline
        context.fill(displayX - 2, displayY + offset - 2, displayX + displayX2 + 2, displayY + offset + displayY2 + 2, ARGB.color(255, 255, 255, 255));
        context.fill(displayX, displayY + offset, displayX + displayX2, displayY + offset + displayY2, -16777216);
        //image
        context.blit(GuiPipeline.TEXTURED, fileEntry.identifier, displayX, displayY + offset, 0, 0, displayX2, displayY2, displayX2, displayY2);

        offset += displayY2;
        return offset;
    }

    @Override
    public int compareTo(@NotNull DisplayEntry o) {
        return 0;
//            return fileEntry.getDisplayName().compareTo(o.fileEntry.getDisplayName());
    }

    @Override
    public Component getNarration() {
        return Component.nullToEmpty(fileEntry.getDisplayName());
    }

    @Override
    public String getDisplayName() {
        return getFileEntry().getDisplayName();
    }


}
