package traben.resource_explorer.editor.png;

import net.minecraft.client.input.MouseButtonEvent;
import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.jetbrains.annotations.NotNull;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.editor.ExportableFileContainerAndPreviewer;
import traben.resource_explorer.explorer.ExplorerUtils;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Stack;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

class EditorWidget extends AbstractWidget implements ExportableFileContainerAndPreviewer {

    private final ColorTool colorSource;
    private final RollingIdentifier renderImage = new RollingIdentifier();
    private final Supplier<NativeImage> imageSource;
    private final Identifier imageIdentifier;
    private final Stack<ImmutableTriple<Integer, Integer, Integer>> undoHistory = new Stack<>();
    double renderXOffset = 0;
    double renderYOffset = 0;
    double flashRedDelta = 0;
    private int imageRenderWidth = 0;
    private int imageRenderHeight = 0;
    private int uOffset = 0;
    private int vOffset = 0;
    private boolean overrideCtrl = false;
    private double renderScale = 1.0;
    private int lastClickX = Integer.MAX_VALUE;
    private int lastClickY = Integer.MAX_VALUE;
    @NotNull
    private NativeImage image;
    private BackgroundMode backgroundMode = BackgroundMode.CHECKER;

    public EditorWidget(ColorTool colorSource, Identifier identifier, final Supplier<NativeImage> supplier) throws IOException {
        super(0, 0, 0, 0, Component.nullToEmpty(""));
        this.colorSource = colorSource;
        this.imageIdentifier = identifier;
        this.imageSource = supplier;

        var image = supplier.get();
        if (image == null) throw new IOException("[PNG Editor] Image could not be loaded: " + identifier);

        this.image = image;
        fitImage();
        updateRenderedImage();
    }

    public Identifier getImageIdentifier() {
        return imageIdentifier;
    }

    void close() {
        image.close();
    }

    void updateRenderedImage() {
        NativeImage closableImage = new NativeImage(image.getWidth(), image.getHeight(), true);
        closableImage.copyFrom(image);

        Minecraft.getInstance().getTextureManager().register(
                renderImage.getNext(), new DynamicTexture(null,closableImage));
        renderImage.confirmNext();

        closableImage.close();
    }

    void resetImage() {
        setImageFromSupplier(imageSource);
        clearUndoHistory();
    }

    void clearImage() {
        setImageFromSupplier(() -> ResourceExplorerClient.getEmptyNativeImage(image.getWidth(), image.getHeight()));
        clearUndoHistory();
    }

    void setImageFromSupplier(Supplier<NativeImage> supplier) {
        NativeImage newImage = supplier.get();
        if (newImage == null) {
            ResourceExplorerClient.log("[PNG Editor] Image could not be set: " + imageIdentifier);
        } else {
            var oldImg = image;
            image = newImage;
            oldImg.close();
            updateRenderedImage();
        }
    }


    void fitImage() {
        double max = Math.max(image.getWidth(), image.getHeight());
        renderXOffset = 0;
        renderYOffset = 0;
        renderScale = height / max;
    }

    void setCtrl() {
        overrideCtrl = true;
    }

    boolean isCtrl() {
        return overrideCtrl;
    }

    public void setBounds(int size, int x, int y) {
        super.setRectangle(size, size, x, y);
        fitImage();
    }

    Component getBackgroundText() {
        return Component.translatable(backgroundMode.getNameKey());
    }

    void nextBackground() {
        backgroundMode = backgroundMode.next();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        // image editor bounds
        backgroundMode.render(context, getX(), getY(), getRight(), getBottom());

        //image itself render
        renderNonTilingImageInEditor(context);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        //it's an image...
    }

    @Override
    public boolean mouseDragged(final MouseButtonEvent event, final double deltaX, final double deltaY) {
        final double mouseX = event.x();
        final double mouseY = event.y();
        if (Minecraft.getInstance().hasShiftDown()) {
            renderXOffset -= deltaX / renderScale;
            renderYOffset -= deltaY / renderScale;
            return true;
        } else {
            if (Minecraft.getInstance().hasControlDown() || overrideCtrl) {
                return pickPixel(mouseX, mouseY);
            } else {
                return paintPixel(mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount != 0) {
            renderScale *= verticalAmount > 0 ? 1.11111 : 0.9;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        final double mouseX = event.x();
        final double mouseY = event.y();
        if (!Minecraft.getInstance().hasShiftDown()) {
            if (Minecraft.getInstance().hasControlDown() || overrideCtrl) {
                return pickPixel(mouseX, mouseY);
            } else {
                return paintPixel(mouseX, mouseY);
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent event) {
        //reset some context values used in drag and pixel picking
        lastClickX = Integer.MAX_VALUE;
        lastClickY = Integer.MAX_VALUE;
        overrideCtrl = false;
        return super.mouseReleased(event);
    }

    private boolean paintPixel(double mouseX, double mouseY) {
        return pixelAction(mouseX, mouseY, (x, y) -> {
            colorSource.saveColorInHistory();
            int oldColor = image.getPixel(x, y);
            if (colorSource.getColorAlpha() == 255 || colorSource.getColorAlpha() == 0) {
                //solid pixel or eraser
                image.setPixel(x, y, colorSource.getColor());
            } else {
                //blend
                image.setPixel(x, y, colorSource.blendOver(oldColor));
            }
            updateRenderedImage();
            undoHistory.push(ImmutableTriple.of(x, y, oldColor));
            return true;
        });
    }

    void clearUndoHistory() {
        undoHistory.clear();
    }

    boolean canUndo() {
        return !undoHistory.isEmpty();
    }

    void undoLastPixel() {
        var lastAction = undoHistory.pop();
        try {
            image.setPixel(lastAction.left, lastAction.middle, lastAction.right);
            updateRenderedImage();
        } catch (Exception e) {
            //return to stack
            undoHistory.push(lastAction);
            ResourceExplorerClient.log("Undo action failed: " + e.getMessage());
        }
    }

    private boolean pickPixel(double mouseX, double mouseY) {
        return pixelAction(mouseX, mouseY, (x, y) -> {
            colorSource.saveColorInHistory();
            colorSource.setColor(image.getPixel(x, y));
            //flatten transparency to black transparency, good habit for png compression
            if (colorSource.getColorAlpha() == 0) colorSource.setColor(0);
            return true;
        });
    }

    private boolean pixelAction(double mouseX, double mouseY, BiFunction<Integer, Integer,
            Boolean> insideImageAction) {
        int imageX = getInImageXOfMouseX(mouseX);
        int imageY = getInImageYOfMouseY(mouseY);

        //cancel repeated drag clicks on the same pixel
        if (imageX == lastClickX && imageY == lastClickY) return false;
        lastClickX = imageX;
        lastClickY = imageY;

        try {
            if (imageX < image.getWidth() && imageY < image.getHeight() && imageX >= 0 && imageY >= 0) {
                return insideImageAction.apply(imageX, imageY);
            } else if (isMouseOver(mouseX, mouseY)) {
                flashRedDelta = 1;
            }
        } catch (Exception e) {
            ResourceExplorerClient.log(e.getMessage());
            return false;
        }
        return false;
    }

    private int getInImageXOfMouseX(double mouseX) {
        var fromEditorLeft = mouseX - getX();
        var fromImageLeft = fromEditorLeft + uOffset;
        var asWidthPercentage = fromImageLeft / imageRenderWidth;
        var result = asWidthPercentage * image.getWidth();
        return (int) (result < 0 ? result - 1 : result);
    }

    private int getInImageYOfMouseY(double mouseY) {
        var fromEditorTop = mouseY - getY();
        var fromImageTop = fromEditorTop + vOffset;
        var asHeightPercentage = fromImageTop / imageRenderHeight;
        var result = asHeightPercentage * image.getHeight();
        return (int) (result < 0 ? result - 1 : result);
    }

    private void renderNonTilingImageInEditor(GuiGraphicsExtractor context) {
        try {
            //infinite tiling render
//            context.drawTexture(renderImage.getCurrent(),
//                    editorLeft, editorTop, uOffset, vOffset,
//                    editorRight - editorLeft, editorBottom - editorTop, imageRenderWidth, imageRenderHeight);

            //image scaling
            imageRenderWidth = (int) (image.getWidth() * renderScale);
            imageRenderHeight = (int) (image.getHeight() * renderScale);

            //image offsets
            uOffset = (int) (renderXOffset * renderScale);
            vOffset = (int) (renderYOffset * renderScale);

            //handle top left render bound behaviour
            //image bounds start
            int imageBoxX = Mth.clamp((getX() - uOffset), getX(), getRight());
            int imageBoxY = Mth.clamp((getY() - vOffset), getY(), getBottom());
            //uv start
            int imageU2 = Math.max(uOffset, 0);
            int imageV2 = Math.max(vOffset, 0);

            //handle bottom right render bound behaviour
            int renderWidthMax = Mth.clamp(width + uOffset, 0, width);
            int renderHeightMax = Mth.clamp(height + vOffset, 0, height);
            int imageWidth2 = Mth.clamp(imageRenderWidth - imageU2, 0, renderWidthMax);
            int imageHeight2 = Mth.clamp(imageRenderHeight - imageV2, 0, renderHeightMax);

            //allow transparency then render
//            RenderSystem.enableBlend();
            context.blit(RenderPipelines.GUI_TEXTURED, renderImage.getCurrent(),
                    imageBoxX, imageBoxY, imageU2, imageV2,
                    imageWidth2, imageHeight2, imageRenderWidth, imageRenderHeight);

            if (flashRedDelta > 0) {
                int color = ARGB.color((int) (255 * flashRedDelta), 255, 0, 0);
                context.fill(imageBoxX, imageBoxY, imageBoxX + imageWidth2, imageBoxY + imageHeight2, color);//argb

                int fpsFactor = Minecraft.getInstance().getFps() / 4;
                flashRedDelta = Mth.clamp(flashRedDelta - (flashRedDelta / fpsFactor), 0, 1);
            }
//            RenderSystem.disableBlend();

        } catch (Exception e) {
            context.text(Minecraft.getInstance().font, Component.nullToEmpty("image broken..."),
                    getX() + 6, getY() + 6, -1);
        }
    }

    @Override
    public boolean exportAsIdentifier(Identifier identifier) {
        return ExplorerUtils.outputResourceToPackInternal(identifier, (file) -> {
            try {
                image.writeToFile(file);
                return true;
            } catch (IOException e) {
                return false;
            }
        });
    }

    @Override
    public Identifier getOriginalAssetIdentifier() {
        return imageIdentifier;
    }

//    @Override
//    public String assertFileTypeOnEnd(String possiblyEndsWithFilenameAlready) {
//        return possiblyEndsWithFilenameAlready.endsWith(".png") ?
//                possiblyEndsWithFilenameAlready : possiblyEndsWithFilenameAlready + ".png";
//    }

    @Override
    public void renderSimple(GuiGraphicsExtractor context, int x, int y, int x2, int y2) {
        fitImage();
        extractWidgetRenderState(context, 0, 0, 0);
        isHovered = false;
    }
}
