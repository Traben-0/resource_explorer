package traben.resource_explorer.editor.txt;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.editor.ConfirmExportScreen;

import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;

import static traben.resource_explorer.ResourceExplorerClient.MOD_ID;


public class TXTEditorScreen extends Screen {
    private final Screen parent;

    private final TextEditorWidget editorWidget;
    private Button validationButton = null;

    public TXTEditorScreen(final Screen parent, final Identifier txtToEdit, final String text) throws IllegalArgumentException, NullPointerException {
        this(parent, txtToEdit, text, null);
    }

    public TXTEditorScreen(final Screen parent, final Identifier txtToEdit, final String text, @Nullable String fileExtension) throws IllegalArgumentException, NullPointerException {
        super(Component.translatable(MOD_ID + ".txt_editor.title"));
        this.parent = parent;

        if (txtToEdit == null) throw new NullPointerException("[TXT Editor] Identifier was null");
        if (text == null) throw new NullPointerException("[TXT Editor] Resource was null");

        // if file extension is null try to extract the extension from the identifier.tostring()
        if (fileExtension == null || fileExtension.isEmpty()) {
            var identifierString = txtToEdit.toString();
            var lastDot = identifierString.lastIndexOf('.');
            if (lastDot == -1)
                throw new IllegalArgumentException("[TXT Editor] File extension was missing and could not be extracted from the identifier");
            fileExtension = identifierString.substring(lastDot);
        }

        editorWidget = new TextEditorWidget(txtToEdit, text, fileExtension);
    }

    @Override
    public void onClose() {
        editorWidget.clear();
        super.onClose();
    }

    private void updateValidationMessage(Button button) {
        if (editorWidget.isValidJson()) {
            button.setMessage(Component.translatable("resource_explorer.txt_editor.validator.valid"));
        } else {
            button.setMessage(Component.translatable("resource_explorer.txt_editor.validator.invalid"));
        }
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
                        (button) -> Objects.requireNonNull(minecraft).gui.setScreen(
                                new ConfirmExportScreen(this, TextEditorWidget.DisplayOnly.of(editorWidget))))
                .bounds((int) (this.width * 0.6), (int) (this.height * 0.9), (int) (this.width * 0.3), 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.png_editor.export_button.tooltip")))
                .build());


        //init editor
        editorWidget.setDimensions((int) (width * 0.1), (int) (height * 0.1), editorSize());
        this.addRenderableWidget(editorWidget);


        int secondButtonRowX = getButtonAreaLeft();
        int secondButtonRowWidth = 100;
        //reset button
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.txt_editor.reset"),
                        (button) -> {
                            clearValidationButton();
                            editorWidget.resetText();
                        })
                .bounds(secondButtonRowX, (int) (this.height * 0.1), secondButtonRowWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.txt_editor.reset.tooltip")))
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.txt_editor.clear"),
                        (button) -> {
                            clearValidationButton();
                            editorWidget.clearText();
                        })
                .bounds(secondButtonRowX, (int) (this.height * 0.2), secondButtonRowWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.txt_editor.clear.tooltip")))
                .build());

        if (editorWidget.isJsonFormat()) {

            validationButton = this.addRenderableWidget(Button.builder(
                            Component.translatable("resource_explorer.txt_editor.validator"),
                            this::updateValidationMessage)
                    .bounds(secondButtonRowX, (int) (this.height * 0.5), secondButtonRowWidth, 20)
                    .tooltip(Tooltip.create(Component.translatable("resource_explorer.txt_editor.validator.tooltip")))
                    .build());

            this.addRenderableWidget(Button.builder(
                            Component.translatable("resource_explorer.txt_editor.format"),
                            (button) -> {
                                //set validation button to show outcome
                                updateValidationMessage(validationButton);
                                editorWidget.formatText();
                            })
                    .bounds(secondButtonRowX, (int) (this.height * 0.4), secondButtonRowWidth, 20)
                    .tooltip(Tooltip.create(Component.translatable("resource_explorer.txt_editor.format.tooltip")))
                    .build());

        } else {
            validationButton = null;
        }

    }

    private void clearValidationButton() {
        if (validationButton != null)
            validationButton.setMessage(Component.translatable("resource_explorer.txt_editor.validator"));
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (!editorWidget.isHovered()) editorWidget.clearFocusedFields();
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        var result = super.keyPressed(event);
        if (result && editorWidget.isFocused()) {
            clearValidationButton();
        }
        return result;
    }

    @Override
    public boolean charTyped(final CharacterEvent event) {
        var result = super.charTyped(event);
        if (result && editorWidget.isFocused()) {
            clearValidationButton();
        }
        return result;
    }

    private int getButtonAreaLeft() {
        return editorWidget.getX() + editorWidget.getWidth() + (int) (this.width * 0.04);
    }

    private int editorSize() {
        return Math.min((int) (width * 0.7), (int) (height * 0.7));
    }

//1.20.5
//    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
//        this.renderBackgroundTexture(context);
//    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        //title
        context.centeredText(this.font, this.title, this.width / 2, 8, -1);

        //file location
        context.text(this.font, Component.nullToEmpty(editorWidget.getOriginalAssetIdentifier().toString()), editorWidget.getX(), editorWidget.getBottom() + 8, CommonColors.GRAY);
    }


}
