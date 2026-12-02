package traben.resource_explorer.editor;

import traben.resource_explorer.ResourceExplorerClient;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;

public class ConfirmExportScreen extends Screen {

    private Screen parent;

    private ExportableFileContainerAndPreviewer fileData;

    public ConfirmExportScreen(Screen parent, ExportableFileContainerAndPreviewer fileData) {
        super(Component.translatable("resource_explorer.png_editor.export.title"));
        this.parent = parent;
        this.fileData = fileData;
    }


    @Override
    protected void init() {
        super.init();
        //init lower buttons
        this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.back"),
                        (button) -> {
                            clearWidgets();
                            Objects.requireNonNull(minecraft).gui.setScreen(parent);
                            parent = null;
                            fileData = null;
                        })
                .bounds((int) (this.width * 0.1), (int) (this.height * 0.9), (int) (this.width * 0.2), 20)
                .build());

        var txt = new EditBox(Minecraft.getInstance().font,
                (int) (this.width * 0.61), (int) (this.height * 0.2), (int) (this.width * 0.35), 20,
                Component.translationArg(fileData.getOriginalAssetIdentifier()));
        txt.setMaxLength(256);
        txt.setValue(fileData.getOriginalAssetIdentifier().toString());

        this.addRenderableWidget(txt);
        this.addRenderableWidget(Button.builder(
                        Component.translatable("resource_explorer.png_editor.export_button"),
                        (button) -> {
//                            var id = Identifier.validate(fileData.assertFileTypeOnEnd(txt.getText())).result();
                            var id = Identifier.read(txt.getValue()).result();
                            if (id.isPresent()) {
                                if (fileData.exportAsIdentifier(id.get())) {
                                    Minecraft.getInstance().getTextureManager().release(id.get());
                                    ResourceExplorerClient.leaveModScreensAndResourceReload();
                                    button.active = false;
                                } else {
                                    button.setMessage(Component.nullToEmpty("resource_explorer.png_editor.export_button.fail"));
                                }
                            } else if (txt.getValue().isBlank()) {
                                if (fileData.exportAsIdentifier(fileData.getOriginalAssetIdentifier())) {
                                    Minecraft.getInstance().getTextureManager().release(fileData.getOriginalAssetIdentifier());
                                    ResourceExplorerClient.leaveModScreensAndResourceReload();
                                    button.active = false;
                                } else {
                                    button.setMessage(Component.nullToEmpty("resource_explorer.png_editor.export_button.fail"));
                                }
                            } else {
                                button.setMessage(Component.nullToEmpty("resource_explorer.png_editor.export_button.fail"));
                            }
                        })
                .bounds((int) (this.width * 0.61), (int) (this.height * 0.3), (int) (this.width * 0.2), 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        if (fileData != null) {
            context.text(Minecraft.getInstance().font, Component.translatable("resource_explorer.png_editor.export_save")
                    , (int) (this.width * 0.61), (int) (this.height * 0.1), CommonColors.WHITE);

            String[] lines = Component.translatable("resource_explorer.png_editor.export_button.warn").getString().split("\n");
            int heightLines = (int) (this.height * 0.4);
            for (String line : lines) {
                context.text(Minecraft.getInstance().font, Component.nullToEmpty(line)
                        , (int) (this.width * 0.61), heightLines, CommonColors.LIGHT_GRAY);
                heightLines += 11;
            }

            int size = Math.min((int) (width * 0.6), (int) (height * 0.7));
            int x = (int) (width * 0.05);
            int y = (int) (height * 0.1);

            fileData.renderSimple(context, x, y, x + size, y + size);
        }
    }
//1.20.5
//    @Override
//    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
//        renderBackgroundTexture(context);
//    }
}
