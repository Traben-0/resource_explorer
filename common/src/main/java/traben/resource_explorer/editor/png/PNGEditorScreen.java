package traben.resource_explorer.editor.png;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import traben.resource_explorer.editor.ConfirmExportScreen;

import java.io.IOException;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;

import static traben.resource_explorer.ResourceExplorerClient.MOD_ID;

import com.mojang.blaze3d.platform.NativeImage;

public class PNGEditorScreen extends Screen {
    final ColorTool colorTool = new ColorTool();
    private final Screen parent;
    private final ColorSliderWidget greenSlider = new ColorSliderWidget(Component.nullToEmpty("green: "),
            (value) -> colorTool.setColorGreen((int) (value * 255)));
    private final ColorSliderWidget redSlider = new ColorSliderWidget(Component.nullToEmpty("red: "),
            (value) -> colorTool.setColorRed((int) (value * 255)));
    private final ColorSliderWidget blueSlider = new ColorSliderWidget(Component.nullToEmpty("blue: "),
            (value) -> colorTool.setColorBlue((int) (value * 255)));
    private final ColorSliderWidget alphaSlider = new ColorSliderWidget(Component.nullToEmpty("alpha: "),
            (value) -> colorTool.setColorAlpha((int) (value * 255)));
    private final EditorWidget editorWidget;
    int lastSliderUpdate = 0;
    private Button undoButton = null;

    public PNGEditorScreen(final Screen parent, final Identifier pngToEdit, final Supplier<NativeImage> supplier) throws IOException, NullPointerException {
        super(Component.translatable(MOD_ID + ".png_editor.title"));
        this.parent = parent;

        if (pngToEdit == null) throw new NullPointerException("[PNG Editor] Identifier was null");
        if (supplier == null) throw new NullPointerException("[PNG Editor] Resource was null");

        editorWidget = new EditorWidget(colorTool, pngToEdit, supplier);
    }

    @Override
    public void onClose() {
        editorWidget.close();
        super.onClose();
    }

    @Override
    protected void init() {
        super.init();
        //init lower buttons
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.close"),
                        (button) -> Objects.requireNonNull(minecraft).gui.setScreen(parent))
                .bounds((int) (this.width * 0.1), (int) (this.height * 0.9), (int) (this.width * 0.2), 20)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.export_button"),
                        (button) -> Objects.requireNonNull(minecraft).gui.setScreen(new ConfirmExportScreen(this, editorWidget)))
                .bounds((int) (this.width * 0.6), (int) (this.height * 0.9), (int) (this.width * 0.3), 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.export_button.tooltip")))
                .build());


        //init editor
        editorWidget.setBounds(editorSize(), (int) (width * 0.1), (int) (height * 0.1));
        this.addRenderableWidget(editorWidget);


        var buttonWidth = 12 + (int) (this.width * 0.225);
        //fit image button
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.center_button"),
                        (button) -> editorWidget.fitImage())
                .bounds(getButtonAreaLeft(), (int) (this.height * 0.1), buttonWidth, 20)
                .build());

        //eraser button
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.eraser_button"),
                        (button) -> {
                            colorTool.setColor(0);
                            updateSliders();
                        })
                .bounds(getButtonAreaLeft(), (int) (this.height * 0.2), buttonWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.eraser_button.tooltip")))
                .build());

        //pick color button
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.pick_button"),
                        (button) -> editorWidget.setCtrl())
                .bounds(getButtonAreaLeft(), (int) (this.height * 0.3), buttonWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.pick_button.tooltip")))
                .build());


        int secondButtonRowX = getButtonAreaLeft() + buttonWidth + 4;
        int secondButtonRowWidth = (int) (buttonWidth / 1.5);
        //reset button
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.reset"),
                        (button) -> {
                            editorWidget.clearUndoHistory();
                            undoButton.active = false;
                            editorWidget.resetImage();
                        })
                .bounds(secondButtonRowX, (int) (this.height * 0.1), secondButtonRowWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.reset.tooltip")))
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.clear"),
                        (button) -> {
                            editorWidget.clearUndoHistory();
                            undoButton.active = false;
                            editorWidget.clearImage();
                        })
                .bounds(secondButtonRowX, (int) (this.height * 0.2), secondButtonRowWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.clear.tooltip")))
                .build());

        undoButton = Button.builder(
                        Component.translatable("resource_explorer.png_editor.undo"),
                        (button) -> {
                            editorWidget.undoLastPixel();
                            button.active = editorWidget.canUndo();
                        })
                .bounds(secondButtonRowX, (int) (this.height * 0.3), secondButtonRowWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.undo.tooltip")))
                .build();
        this.addRenderableWidget(undoButton);
        undoButton.active = editorWidget.canUndo();

        //init color sliders
        redSlider.setRectangle((int) (this.width * 0.2), 20,
                getButtonAreaLeft(), (int) (this.height * 0.4));
        greenSlider.setRectangle((int) (this.width * 0.2), 20,
                getButtonAreaLeft(), (int) (this.height * 0.5));
        blueSlider.setRectangle((int) (this.width * 0.2), 20,
                getButtonAreaLeft(), (int) (this.height * 0.6));
        alphaSlider.setRectangle((int) (this.width * 0.2), 20,
                getButtonAreaLeft(), (int) (this.height * 0.7));

        this.addRenderableWidget(redSlider);
        this.addRenderableWidget(greenSlider);
        this.addRenderableWidget(blueSlider);
        this.addRenderableWidget(alphaSlider);

        updateSliders();

        //background button
        this.addRenderableWidget(Button.builder(
                        Component.nullToEmpty(Component.translatable("resource_explorer.png_editor.background").getString() +
                                ": " + editorWidget.getBackgroundText().getString()),
                        (button) -> {
                            editorWidget.nextBackground();
                            button.setMessage(Component.nullToEmpty(Component.translatable("resource_explorer.png_editor.background").getString() +
                                    ": " + editorWidget.getBackgroundText().getString()));
                        })
                .bounds(getButtonAreaLeft(), (int) (this.height * 0.8), buttonWidth + 4 + secondButtonRowWidth, 20)
                .build());

        //init the color history buttons
        var colorDisplayX = secondButtonRowX + 1;
        int xOffset = 0;
        int count = 0;
        for (int j = 0; j < 5; j++) {
            int colorDisplayY = (int) (this.height * 0.4);
            int countPlus6 = count + 6;
            while (count < countPlus6) {
                this.addRenderableWidget(new ColorHistoryWidget(colorDisplayX + xOffset, colorDisplayY, colorTool, count));
                colorDisplayY += 16;
                count++;
            }
            xOffset += 16;
        }
    }


    private void updateSliders() {
        if (colorTool.getColor() != lastSliderUpdate) {
            lastSliderUpdate = colorTool.getColor();
            redSlider.setValue255(colorTool.getColorRed());
            greenSlider.setValue255(colorTool.getColorGreen());
            blueSlider.setValue255(colorTool.getColorBlue());
            alphaSlider.setValue255(colorTool.getColorAlpha());
        }
    }

    private int getButtonAreaLeft() {
        return editorWidget.getX() + editorWidget.getWidth() + (int) (this.width * 0.05);
    }

    private boolean isMouseOverEditor() {
        return editorWidget.isHovered();
    }

    private int editorSize() {
        return Math.min((int) (width * 0.7), (int) (height * 0.7));
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        boolean b = super.mouseClicked(event, doubleClick);
        if (isMouseOverEditor()) {
            updateSliders();
            if (undoButton != null) {
                undoButton.active = editorWidget.canUndo();
            }
        }
        return b;
    }
//1.20.5
//    @Override
//    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
//        renderBackgroundTexture(context);
//
//    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        final int mouseX = context.mouseX();
        final int mouseY = context.mouseY();
        super.extractRenderState(context);

        //title
        context.centeredText(this.font, this.title, this.width / 2, 8, -1);

        //image location
        context.text(this.font, Component.nullToEmpty(editorWidget.getImageIdentifier().toString()), editorWidget.getX(), editorWidget.getBottom() + 8, CommonColors.GRAY);

        //color display
        renderCurrentColorDisplay(context);

        //cursor
        if (isMouseOverEditor()) {
            PointerIcon pointer;
            if (Minecraft.getInstance().hasShiftDown()) {
                pointer = PointerIcon.HAND_MOVE;
            } else if (Minecraft.getInstance().hasControlDown() || editorWidget.isCtrl()) {
                pointer = PointerIcon.PICK;
            } else if (colorTool.getColorAlpha() == 0) {
                pointer = PointerIcon.ERASER;
            } else {
                pointer = PointerIcon.BRUSH;
            }
            pointer.render(context, mouseX, mouseY, colorTool.getColor());
        }
    }

    private void renderCurrentColorDisplay(GuiGraphicsExtractor context) {
        var colorDisplayX = getButtonAreaLeft() + (int) (this.width * 0.225);
        var colorDisplayY = (int) (this.height * 0.4);
        var colorDisplayX2 = colorDisplayX + 10;
        var colorDisplayY2 = colorDisplayY + (int) (this.height * 0.3) + 20;

        context.fill(colorDisplayX - 1, colorDisplayY - 1, colorDisplayX2 + 1, colorDisplayY2 + 1,
                CommonColors.WHITE);
        context.fill(colorDisplayX, colorDisplayY, colorDisplayX2, colorDisplayY2,
                CommonColors.BLACK);

//        RenderSystem.enableBlend();

        context.fill(colorDisplayX, colorDisplayY, colorDisplayX2, colorDisplayY2,
                colorTool.getColorARGB());
//        RenderSystem.disableBlend();
    }


    @Override
    public boolean keyPressed(final KeyEvent event) {
        final int keyCode = event.key();
        if (Minecraft.getInstance().hasControlDown() && keyCode == 90) {//z
            editorWidget.undoLastPixel();
            undoButton.active = editorWidget.canUndo();
        }
        return super.keyPressed(event);
    }
}
