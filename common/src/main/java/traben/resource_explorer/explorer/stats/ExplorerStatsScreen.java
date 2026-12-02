package traben.resource_explorer.explorer.stats;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import static traben.resource_explorer.ResourceExplorerClient.MOD_ID;

public class ExplorerStatsScreen extends Screen {

    private final Screen parent;

    private final ExplorerStats stats;

    public ExplorerStatsScreen(Screen parent, ExplorerStats stats) {
        super(Component.translatable(MOD_ID + ".stats.title"));
        this.stats = stats;
        this.parent = parent;

    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.done"),
                        (button) -> Objects.requireNonNull(minecraft).gui.setScreen(parent))
                .bounds((int) (this.width * 0.7), (int) (this.height * 0.9), (int) (this.width * 0.2), 20)
                .build());

    }


    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        StatDisplayUtil statText = getStatDisplayUtil(context, (float) mouseY);

        statText.renderSubtitle("resource_explorer.explorer.stats.totals",
                Component.translatable("resource_explorer.explorer.stats.all").getString(),
                Component.translatable("resource_explorer.explorer.stats.files").getString());

        statText.renderValue("resource_explorer.explorer.stats.resources", stats.totalResources, stats.totalFileResources);
        statText.renderValue("resource_explorer.explorer.stats.all_textures", stats.totalTextureResources, stats.totalTextureFileResources);
        //statText.renderValue("resource_explorer.explorer.stats.post_filter", stats.totalAllowedResources, stats.totalAllowedFileResources);

        statText.renderSubtitle("resource_explorer.explorer.stats.filetype",
                Component.translatable("resource_explorer.explorer.stats.all").getString(), null);
        stats.totalPerFileType.forEach((k, v) -> statText.renderValue(k.name(), v, -1));

        statText.renderSubtitle("resource_explorer.explorer.stats.packs",
                Component.translatable("resource_explorer.explorer.stats.all").getString(),
                Component.translatable("resource_explorer.explorer.stats.textures").getString());
        stats.totalPerResourcepack.forEach((k, v) -> statText.renderValue(k, v, stats.totalTexturesPerResourcepack.getInt(k)));

        statText.renderSubtitle("resource_explorer.explorer.stats.namespace",
                Component.translatable("resource_explorer.explorer.stats.all").getString(),
                Component.translatable("resource_explorer.explorer.stats.textures").getString());
        stats.totalPerNameSpace.forEach((k, v) -> statText.renderValue(k, v, stats.totalTexturesPerNameSpace.getInt(k)));
    }

    @NotNull
    private StatDisplayUtil getStatDisplayUtil(final GuiGraphicsExtractor context, final float mouseY) {
        int offset;
        int projectedHeight = 110 + stats.totalPerFileType.size() * 11 + stats.totalPerNameSpace.size() * 11 + stats.totalPerResourcepack.size() * 11;
        if (projectedHeight > this.height * 0.7) {
            int offsetMax = (int) (projectedHeight - this.height * 0.8) + 64;
            float mouseScroll = (mouseY / this.height) * 1.15f;
            offset = (int) (this.height * 0.25 - (mouseScroll > 1 ? 1 : mouseScroll) * offsetMax);
        } else {
            offset = (int) (this.height * 0.15);
        }

        return new StatDisplayUtil(context, Minecraft.getInstance().font, this.width, this.height, offset);
    }

    private static class StatDisplayUtil {
        final int min;
        final int max;
        final private Font renderer;
        final private GuiGraphicsExtractor context;
        final private int width;
        int offset;

        StatDisplayUtil(GuiGraphicsExtractor context, Font renderer, int width, int height, int offset) {
            this.renderer = renderer;
            this.context = context;
            this.width = width;
            this.min = (int) (height * 0.05);
            this.max = (int) (height * 0.85);
            this.offset = offset;
        }

        private boolean inRenderRange() {
            return offset >= min && offset <= max;
        }

        void renderValue(String valueName, int value, int valueFile) {
            if (inRenderRange()) {
                context.text(Minecraft.getInstance().font, Component.translatable(valueName), width / 7, offset, 0xFFAAAAAA);

                if (value != -1) {
                    int renderLeftOffset = renderer.width(value + " ");
                    context.text(Minecraft.getInstance().font, Component.nullToEmpty(value + " "), (int) (width * 0.75) - renderLeftOffset, offset, -1);
                    if (valueFile != -1) {
                        context.text(Minecraft.getInstance().font, Component.nullToEmpty("| " + valueFile), (int) (width * 0.75), offset, -1);
                    }
                }
            }
            offset += 11;
        }

        @SuppressWarnings("SameParameterValue")
        void renderSubtitle(String text, @Nullable String dataType1, @Nullable String dataType2) {
            offset += 11;
            if (inRenderRange()) {
                context.text(Minecraft.getInstance().font, Component.nullToEmpty("§l" + Component.translatable(text).getString()), width / 8, offset, -1);
                if (dataType1 != null) {
                    int renderLeftOffset = renderer.width(dataType1 + " ");
                    context.text(Minecraft.getInstance().font, Component.translatable(dataType1), (int) (width * 0.75) - renderLeftOffset, offset, -1);
                    if (dataType2 != null) {
                        context.text(Minecraft.getInstance().font, Component.nullToEmpty("| " + Component.translatable(dataType2).getString()), (int) (width * 0.75), offset, -1);
                    }
                }
            }
            offset += 11;
        }
    }
}
