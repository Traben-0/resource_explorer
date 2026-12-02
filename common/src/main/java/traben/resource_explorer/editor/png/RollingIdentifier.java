package traben.resource_explorer.editor.png;

import java.util.Random;
import net.minecraft.resources.Identifier;

class RollingIdentifier {

    private Identifier current = Identifier.fromNamespaceAndPath("resource_explorer", "png_editor/" + System.currentTimeMillis());
    private Identifier next = null;

    Identifier getCurrent() {
        return current;
    }

    Identifier getNext() {
        next = Identifier.fromNamespaceAndPath("resource_explorer", "png_editor/" + System.currentTimeMillis());
        while (next.equals(current)) {
            next = Identifier.fromNamespaceAndPath("resource_explorer", "png_editor/" + System.currentTimeMillis() + "/" + new Random().nextInt());
        }
        return next;
    }

    void confirmNext() {
        current = next == null ? getNext() : next;
    }

}
