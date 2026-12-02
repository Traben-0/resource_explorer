package traben.resource_explorer.explorer.display;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.REConfig;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.explorer.display.detail.SingleDisplayWidget;
import traben.resource_explorer.explorer.display.resources.ResourceListWidget;
import traben.resource_explorer.explorer.display.resources.entries.ResourceEntry;
import traben.resource_explorer.explorer.display.resources.entries.ResourceFolderEntry;
import traben.resource_explorer.explorer.stats.ExplorerStats;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;

public class ExplorerScreen extends Screen {

    @Nullable
    static public SingleDisplayWidget currentDisplay = null;

    @Nullable
    static public ExplorerStats currentStats = null;
    static String searchTerm = "";
    private static REConfig.REFileFilter filterChoice = REConfig.getInstance().filterMode;
    @Nullable
    public final ExplorerScreen reParent;
    public final String cumulativePath;
    final EditBox searchBar = new EditBox(Minecraft.getInstance().font, 200, 20, Component.nullToEmpty(""));
    public ResourceFolderEntry resourceFolder;
    private ResourceListWidget fileList;
    private Button searchButton = null;
    public ExplorerScreen(Screen vanillaParent) {
        super(Component.translatable("resource_explorer.title"));
        this.cumulativePath = "";
        assertOptionsBackgroundTextureBeforeSearch();
        this.resourceFolder = ResourceFolderEntry.getRoot();
        ResourceExplorerClient.setExitScreen(vanillaParent);
        this.reParent = null;
        searchTerm = "";
        filterChoice = REConfig.getInstance().filterMode;
    }

    public ExplorerScreen(@NotNull ExplorerScreen reParent, ResourceFolderEntry resourceFolder, String cumulativePath) {
        super(Component.translatable("resource_explorer.title"));
        this.cumulativePath = cumulativePath;
        this.resourceFolder = resourceFolder;
        this.reParent = reParent;
    }

    public static String getSearchTerm() {
        return searchTerm;
    }

    //this texture can be made invalid by the resource search, ensure it is registered first
    //normally not an issue but at-least 1 mod I know of removes the options background from the options screen
    //meaning it does not get registered before the search breaks textures
    private void assertOptionsBackgroundTextureBeforeSearch() {
        assertTexture(Identifier.parse("minecraft:textures/gui/options_background.png"));
        assertTexture(Identifier.parse("widget/scroller"));
        assertTexture(Identifier.parse("widget/scroller_background"));
        assertTexture(Identifier.parse("textures/gui/menu_list_background.png"));
        assertTexture(Identifier.parse("textures/gui/inworld_menu_list_background.png"));
        assertTexture(Identifier.parse("textures/gui/menu_background.png"));
        assertTexture(Identifier.parse("textures/gui/header_separator.png"));
        assertTexture(Identifier.parse("textures/gui/footer_separator.png"));
        assertTexture(Identifier.parse("textures/gui/inworld_menu_background.png"));
        assertTexture(Identifier.parse("textures/gui/inworld_header_separator.png"));
        assertTexture(Identifier.parse("textures/gui/inworld_footer_separator.png"));
    }

    private static void assertTexture(Identifier id) {
        NativeImage background = ResourceExplorerClient.getNativeImageElseNull(id);
        if (background == null) return;
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(null, background));
    }

    public List<ResourceEntry> getContentOfDirectoryAccordingToSearch() {
        return resourceFolder.getContentViaSearch(searchTerm);
    }

    void doSearch() {
        searchTerm = searchBar.getValue();
        this.rebuildWidgets();
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        final int keyCode = event.key();
        if (keyCode == 257 && searchBar.isFocused()) {
            doSearch();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        testSearchButtonActive();
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseReleased(final MouseButtonEvent event) {
        testSearchButtonActive();
        return super.mouseReleased(event);
    }

    private void testSearchButtonActive() {
        if (searchButton == null) return;
        searchButton.active = (!searchTerm.equals(searchBar.getValue()) || filterChoice != REConfig.getInstance().filterMode);
    }

    protected void init() {
        if (currentDisplay == null) {
            currentDisplay = new SingleDisplayWidget(minecraft, 200, this.height, resourceFolder.getDetailEntryIfRoot());
        }

        this.fileList = new ResourceListWidget(this.minecraft, this, 200, this.height);
        this.fileList.updateSizeAndPosition(200, this.height - 83, this.width / 2 - 4 - 200, 32);
        this.addWidget(this.fileList);

        currentDisplay.setDimensions(width / 2 + 4, 200, this.height);
        this.addWidget(currentDisplay);

        this.addRenderableWidget(Button.builder(Component.translatable("resource_explorer.explorer.exit"),
                (button) -> this.onClose()).bounds(this.width / 2 + 104, this.height - 24, 98, 20).build());


        //search bar
        searchBar.setPosition(this.width / 2 - 4 - 200, this.height - 48);
        searchBar.setValue(searchTerm);
        this.addRenderableWidget(searchBar);

        //search button
        searchButton = this.addRenderableWidget(Button.builder(Component.translatable("resource_explorer.explorer.search"), (button) -> {
            REConfig.getInstance().filterMode = filterChoice;
            REConfig.saveConfig();
            doSearch();
        }).bounds(this.width / 2 - 4 - 46, this.height - 24, 46, 20).build());

        //filter
        this.addRenderableWidget(Button.builder(Component.translatable(REConfig.getInstance().filterMode.getKey()), (button) -> {
                    filterChoice = filterChoice.next();
                    button.setMessage(Component.translatable(filterChoice.getKey()));
                }).bounds(this.width / 2 - 4 - 200, this.height - 24, 150, 20)
                .tooltip(Tooltip.create(Component.translatable("resource_explorer.explorer.apply_warn"))).build());

        //settings
        this.addRenderableWidget(Button.builder(Component.translatable("resource_explorer.explorer.settings"), (button) -> {
            this.onClose();
            Minecraft.getInstance().gui.setScreen(new REConfig.REConfigScreen(this));
        }).bounds(this.width / 2 + 4, this.height - 24, 98, 20).build());

        //stats
        this.addRenderableWidget(Button.builder(Component.translatable("resource_explorer.explorer.stats"), (button) -> {
            if (currentStats != null) Minecraft.getInstance().gui.setScreen(currentStats.getAsScreen(this));
        }).bounds(this.width / 2 + 4, this.height - 48, 98, 20).build());
    }


    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        this.fileList.extractRenderState(context, mouseX, mouseY, delta);
        if (currentDisplay != null)
            currentDisplay.extractRenderState(context, mouseX, mouseY, delta);

        context.centeredText(this.font, this.title, this.width / 2, 8, -1);
        context.centeredText(this.font, Component.nullToEmpty(cumulativePath), this.width / 2, 20, CommonColors.GRAY);
    }

//1.20.5
//    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
//        this.renderBackgroundTexture(context);
//    }

    @Override
    public void onClose() {
        this.fileList.close();
        super.onClose();

        resourceFolder = null;

        ResourceExplorerClient.leaveModScreensAndResourceReload();
    }


}
