package traben.resource_explorer.explorer.display.resources.entries;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import traben.resource_explorer.explorer.ExplorerUtils;

public class NavigateUpEntry extends ResourceFolderEntry {


    public NavigateUpEntry(String folderName) {
        super(folderName);
    }

    @Override
    public boolean mouseClickExplorer() {
        Screen parent = this.widget.explorerScreen.reParent;
        Minecraft.getInstance().gui.setScreen(parent);
        // this.widget.screen.close();
        return false;
    }

    @Override
    public boolean isEmpty() {
        return true;
    }

    @Override
    public Identifier getIcon(boolean hovered) {
        return hovered ? ExplorerUtils.ICON_FOLDER_UP_SELECTED : ExplorerUtils.ICON_FOLDER_UP;
    }

    @Override
    public Component[] getExtraText(boolean ignored) {
        return new Component[]{Component.translatable("resource_explorer.explorer.move_up")};
    }

    @Override
    protected boolean canExport() {
        return false;
    }

}
