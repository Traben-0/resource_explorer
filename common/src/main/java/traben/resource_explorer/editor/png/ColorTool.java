package traben.resource_explorer.editor.png;

import org.jetbrains.annotations.Nullable;
import java.util.LinkedList;
import net.minecraft.util.ARGB;
import traben.resource_explorer.explorer.ExplorerUtils;

class ColorTool {
    private final LinkedList<Integer> colorHistory = new LinkedList<>();

    private int current = ARGB.color(255, 255, 0, 0);

    ColorTool() {
        colorHistory.add(current);
        initHistory(
                ARGB.color(255, 255, 0, 0),
                ARGB.color(255, 0, 255, 0),
                ARGB.color(255, 0, 0, 255),
                ARGB.color(255, 0, 0, 0),
                ARGB.color(255, 255, 255, 255),
                ARGB.color(255, 255, 255, 0),
                ARGB.color(255, 0, 255, 255),
                ARGB.color(255, 255, 0, 255),
                ARGB.color(255, 192, 192, 192),
                ARGB.color(255, 128, 128, 128),
                ARGB.color(255, 64, 64, 64),
                ARGB.color(255, 128, 0, 0),
                ARGB.color(255, 128, 128, 0),
                ARGB.color(255, 0, 128, 0),
                ARGB.color(255, 128, 0, 128),
                ARGB.color(255, 0, 128, 128),
                ARGB.color(255, 0, 0, 128));



    }

    void initHistory(int... colors) {
        for (int color : colors) {
            colorHistory.add(color);
        }
    }

    int getColor() {
        return current;
    }

    void setColor(int color) {
        if (current == color) return;
        current = color;
    }

    int getColorARGB() {
        return current;
    }



    int getColorRed() {
        return ARGB.red(current);
    }

    void setColorRed(int red255) {
        setColor(ARGB.color(
                getColorAlpha(),
                red255,
                getColorGreen(),
                getColorBlue()));
    }

    int getColorGreen() {
        return ARGB.green(current);
    }

    void setColorGreen(int green255) {
        setColor(ARGB.color(
                getColorAlpha(),
                getColorRed(),
                green255,
                getColorBlue()
                ));
    }

    int getColorBlue() {
        return ARGB.blue(current);
    }

    void setColorBlue(int blue255) {
        setColor(ARGB.color(
                getColorAlpha(),
                getColorRed(),
                getColorGreen(),
                blue255));
    }

    int getColorAlpha() {
        return ARGB.alpha(current);
    }

    void setColorAlpha(int alpha255) {
        setColor(ARGB.color(
                alpha255,
                getColorRed(),
                getColorGreen(),
                getColorBlue()));
    }

    void saveColorInHistory() {
        if (getColorAlpha() == 0) return;
        if (!colorHistory.contains(current)) {
            colorHistory.addFirst(current);
            if (colorHistory.size() > 30) colorHistory.removeLast();
        }
    }

    void setFromIndex(int i) {
        if (i < colorHistory.size()) {
            setColor(colorHistory.get(i));
        }
    }

    @Nullable
    Integer getFromIndex(int i) {
        if (i < colorHistory.size()) {
            return colorHistory.get(i);
        }
        return null;
    }

    int blendOver(int underColor) {

        if (ARGB.alpha(underColor) == 0) return getColor();

        var underR = ARGB.red(underColor);
        var underG = ARGB.green(underColor);
        var underB = ARGB.blue(underColor);

        int alpha = getColorAlpha();
        double alphaDelta = -alpha / 255f;

        int redDifference = (int) Math.round((underR - getColorRed()) * alphaDelta);
        int greenDifference = (int) Math.round((underG - getColorGreen()) * alphaDelta);
        int blueDifference = (int) Math.round((underB - getColorBlue()) * alphaDelta);

        return ARGB.color(
                ExplorerUtils.clamp(ARGB.alpha(underColor) + alpha, 0, 255),
                ExplorerUtils.clamp(underR + redDifference, 0, 255),
                ExplorerUtils.clamp(underG + greenDifference, 0, 255),
                ExplorerUtils.clamp(underB + blueDifference, 0, 255)
        );
    }
}
