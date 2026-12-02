package traben.resource_explorer.editor.png;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

class ColorSliderWidget extends AbstractSliderButton {

    private final Component message;
    private final Consumer<Double> setter;

    public ColorSliderWidget(Component text, Consumer<Double> setter) {
        super(0, 0, 1, 1, text, 1);
        message = text;
        this.setter = setter;
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.nullToEmpty(message.getString() + (int) (value * 255)));
    }

    @Override
    protected void applyValue() {
        setter.accept(value);
    }

    public void setValue255(int value255) {
        value = value255 / 255D;
        updateMessage();
    }
}
