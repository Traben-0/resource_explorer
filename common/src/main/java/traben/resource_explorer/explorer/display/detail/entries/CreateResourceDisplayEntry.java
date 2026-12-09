package traben.resource_explorer.explorer.display.detail.entries;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import org.jetbrains.annotations.NotNull;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.editor.png.PNGEditorScreen;
import traben.resource_explorer.editor.txt.TXTEditorScreen;
import traben.resource_explorer.explorer.display.ExplorerScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class CreateResourceDisplayEntry extends DisplayEntry {

    final String identifierPrefix;
    final List<AbstractWidget> widgets = new ArrayList<>();
    private final EditBox textInput = new EditBox(Minecraft.getInstance().font, 150, 20, Component.nullToEmpty("..."));
    private final EditBox widthInput = new EditBox(Minecraft.getInstance().font, 150, 20, Component.nullToEmpty("width..."));
    private final EditBox heightInput = new EditBox(Minecraft.getInstance().font, 150, 20, Component.nullToEmpty("height..."));
    private final Button pngButton;
    private final Button txtButton;
    private final Button jsonButton;
    private final Button propertiesButton;
    private final Button createButton;

    public CreateResourceDisplayEntry(ExplorerScreen screen) {
        identifierPrefix = screen.cumulativePath
                .replaceFirst("assets/", "")
                .replaceFirst("/", ":");
        pngButton = Button.builder(Component.nullToEmpty("png"), (button) -> setPNG())
                .bounds(0, 0, 50, 20).build();
        txtButton = Button.builder(Component.nullToEmpty("txt"), (button) -> setTXT())
                .bounds(0, 0, 50, 20).build();
        jsonButton = Button.builder(Component.nullToEmpty("json"), (button) -> setJSON())
                .bounds(0, 0, 50, 20).build();
        propertiesButton = Button.builder(Component.nullToEmpty("properties"), (button) -> setPROPERTIES())
                .bounds(0, 0, 50, 20).build();
        createButton = Button.builder(Component.translatable("resource_explorer.explorer.create"), (button) -> {
            if (!textInput.getValue().isEmpty()) {
                String txtExtension = getTxtExtensionChoice();
                try {
                    if (txtExtension == null) {
                        openPNGEditorScreen(screen, (str) -> button.setMessage(Component.translatable(str)));
                    } else {
                        openTXTEditorScreen(screen, txtExtension, (str) -> button.setMessage(Component.translatable(str)));
                    }
                } catch (Exception e) {
                    ResourceExplorerClient.log("create file failed: " + e.getMessage());
                    button.active = false;
                    button.setMessage(Component.translatable("resource_explorer.explorer.create.fail2"));
                }
            } else {
                button.setMessage(Component.translatable("resource_explorer.explorer.create.fail"));
            }

        }).bounds(0, 0, 150, 20).build();

        widgets.add(textInput);
        widgets.add(widthInput);
        widgets.add(heightInput);
        widgets.add(pngButton);
        widgets.add(txtButton);
        widgets.add(jsonButton);
        widgets.add(propertiesButton);
        widgets.add(createButton);
    }

    void openTXTEditorScreen(Screen parent, String txtExtension, Consumer<String> setMessage) {
        Optional<Identifier> validated = Identifier.read(identifierPrefix + textInput.getValue() + txtExtension).result();
        if (validated.isPresent()) {
            Minecraft.getInstance().gui.setScreen(new TXTEditorScreen(parent, validated.get(),
                    ".json".equals(txtExtension) ? "{\n\n}" : "", txtExtension));
        } else {
            ResourceExplorerClient.log("text resource creation invalid");
            setMessage.accept("resource_explorer.explorer.create.fail_name");
        }
    }

    void openPNGEditorScreen(Screen parent, Consumer<String> setMessage) {
        Optional<Identifier> validated = Identifier.read(identifierPrefix + textInput.getValue() + ".png").result();
        var width = getInputWidth();
        var height = getInputHeight();
        if (validated.isEmpty()) {
            setMessage.accept("resource_explorer.explorer.create.fail_name");
        } else if (width == null) {
            setMessage.accept("resource_explorer.explorer.create.fail_width");
        } else if (height == null) {
            setMessage.accept("resource_explorer.explorer.create.fail_height");
        } else {
            try {
                Minecraft.getInstance().gui.setScreen(new PNGEditorScreen(parent, validated.get(),
                        () -> ResourceExplorerClient.getEmptyNativeImage(width, height)));
            } catch (IOException e) {
                ResourceExplorerClient.log("image resource creation failed: " + e.getMessage());
                setMessage.accept("resource_explorer.explorer.create.fail2");
            }
        }
    }

    void setPNG() {
        setAllButtonsActiveAndWidthHeightFalse();
        getPngButton().active = false;
        setWidthHeight(true);
    }

    void setTXT() {
        setAllButtonsActiveAndWidthHeightFalse();
        getTxtButton().active = false;
    }

    void setJSON() {
        setAllButtonsActiveAndWidthHeightFalse();
        getJsonButton().active = false;
    }

    void setPROPERTIES() {
        setAllButtonsActiveAndWidthHeightFalse();
        getPropertiesButton().active = false;
    }

    private void setAllButtonsActiveAndWidthHeightFalse() {
        getPngButton().active = true;
        getTxtButton().active = true;
        getJsonButton().active = true;
        getPropertiesButton().active = true;
        setWidthHeight(false);
    }

    String getTxtExtensionChoice() {
        if (!getTxtButton().active) {
            return ".txt";
        } else if (!getJsonButton().active) {
            return ".json";
        } else if (!getPropertiesButton().active) {
            return ".properties";
        }
        return null;
    }

    Button getPngButton() {
        return pngButton;
    }

    Button getTxtButton() {
        return txtButton;
    }

    Button getJsonButton() {
        return jsonButton;
    }

    Button getPropertiesButton() {
        return propertiesButton;
    }

    void setWidthHeight(boolean set) {
        widthInput.active = set;
        widthInput.setEditable(set);
        heightInput.active = set;
        heightInput.setEditable(set);
    }

    Integer getInputWidth() {
        try {
            return Integer.parseInt(widthInput.getValue());
        } catch (Exception e) {
            return null;
        }
    }

    Integer getInputHeight() {
        try {
            return Integer.parseInt(heightInput.getValue());
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public int compareTo(@NotNull DisplayEntry o) {
        return 0;
    }


    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        focusHovered();
        for (AbstractWidget widget : widgets) {
            if (widget.isHovered() && widget.active) {
                return widget.mouseClicked(event, doubleClick);
            }
        }
        return false;
    }

    void focusHovered() {
        for (AbstractWidget widget : widgets) {
            widget.setFocused(widget.isHovered());
        }
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent event) {
        for (AbstractWidget widget : widgets) {
            if (widget.isHovered()) {
                return widget.mouseReleased(event);
            }
        }
        return false;
    }


    @Override
    public boolean charTyped(final CharacterEvent event) {
        for (AbstractWidget widget : widgets) {
            if (widget.isFocused()) {
                return widget.charTyped(event);
            }
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        for (AbstractWidget widget : widgets) {
            if (widget.isFocused()) {
                return widget.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        for (AbstractWidget widget : widgets) {
            if (widget.isFocused()) {
                return widget.keyReleased(event);
            }
        }
        return super.keyReleased(event);
    }

    @Override
    public void extractContent(GuiGraphicsExtractor context, boolean hovered) {
        final int mouseX = context.mouseX();
        final int mouseY = context.mouseY();
        final int y = getContentY();
        final int x = getX();
        int displayX = x + 8;
        int displayY = y + 8;

        int offset = 0;

        offset = drawWidget(textInput, Component.translatable("resource_explorer.explorer.file_name"), context, offset, displayX, displayY, mouseX, mouseY);

        offset = drawWidget(pngButton, Component.translatable("resource_explorer.explorer.tile_type"), context, offset, displayX, displayY, mouseX, mouseY);
        drawWidgetOnly(txtButton, context, offset - 33, displayX + 68, displayY, mouseX, mouseY);

        drawWidgetOnly(jsonButton, context, offset, displayX, displayY, mouseX, mouseY);
        drawWidgetOnly(propertiesButton, context, offset, displayX + 68, displayY, mouseX, mouseY);
        offset += 33;

        if (widthInput.active) {
            offset = drawWidget(widthInput, Component.translatable("resource_explorer.explorer.width"), context, offset, displayX, displayY, mouseX, mouseY);
            offset = drawWidget(heightInput, Component.translatable("resource_explorer.explorer.height"), context, offset, displayX, displayY, mouseX, mouseY);
        } else {
            offset = drawWidgetSubtleText(widthInput, Component.translatable("resource_explorer.explorer.width"), context, offset, displayX, displayY, mouseX, mouseY);
            offset = drawWidgetSubtleText(heightInput, Component.translatable("resource_explorer.explorer.height"), context, offset, displayX, displayY, mouseX, mouseY);
        }

        drawWidget(createButton, Component.translatable("resource_explorer.explorer.create_file"), context, offset, displayX, displayY, mouseX, mouseY);
    }

    @Override
    public String getDisplayName() {
        return "Create new resource";
    }

    @Override
    public int getEntryHeight() {
        return 600;
    }
}
