package traben.resource_explorer.editor.txt;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import com.google.gson.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import traben.resource_explorer.ResourceExplorerClient;
import traben.resource_explorer.editor.ExportableFileContainerAndPreviewer;
import traben.resource_explorer.explorer.ExplorerUtils;

import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Mth;

public class TextEditorWidget extends AbstractWidget implements ExportableFileContainerAndPreviewer {


    protected final List<String> currentTextLines = new ArrayList<>();
    private final Identifier identifier;
    private final String initialText;
    private final String fileExtension;
    List<TextFieldWidgetWithIndex> textFields = new ArrayList<>();
    int topLineOfEditor = 0;
    final int textHeight = 12;
    private int textOffset = 0;

    public TextEditorWidget(@NotNull Identifier identifier, @NotNull String initialText, @NotNull String fileExtension) {
        super(0, 0, 1, 1, Component.nullToEmpty(""));


        if (fileExtension.isEmpty()) throw new IllegalArgumentException("fileTypeEnd must not be empty");
        if (!fileExtension.startsWith(".")) fileExtension = "." + fileExtension;

        this.identifier = identifier;
        this.fileExtension = fileExtension;

        if (isJsonFormat()) {
            setText(initialText);
            formatText();
            this.initialText = getText();
            updateTextWidgets();
        } else {

            this.initialText = initialText
                    // format out weird whitespaces for our editor
                    .replace("\r\n", "\n")
                    .replace("\r", "\n")
                    // use spaces in our editor just as a visual preference with the limited horizontal space and
                    // odd horizontal scrolling per line behaviour
                    .replace("\t", " ");
            resetText();
        }


    }

    public boolean isJsonFormat() {
        return ".json".equals(fileExtension) || ".jem".equals(fileExtension) || ".jpm".equals(fileExtension);
    }

    @Override
    public boolean mouseScrolled(final double mouseX, final double mouseY, final double horizontalAmount, final double verticalAmount) {
        // if vertical amount isn't zero tick the top line of the editor up or down clamping the minimum to 0
        if (verticalAmount != 0) {
            topLineOfEditor = Mth.clamp(topLineOfEditor + (verticalAmount > 0 ? -1 : 1), 0, currentTextLines.size() - textFields.size());
            updateTextWidgets();
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    // method to get the text field given a screen space mouse y
    // returning null if the mouse is not over a text field
    @Nullable
    private TextFieldWidgetWithIndex getTextField(double mouseY) {
        double relativeMouseY = mouseY - getY();
        int textFieldIndex = (int) (relativeMouseY / textHeight);
        if (textFieldIndex < textFields.size()) {
            var field = textFields.get(textFieldIndex);
            clearFocusedFields();
            field.setFocused(true);
            return field;
        }
        return null;
    }

    @Nullable
    private TextFieldWidgetWithIndex getTextFieldFocused() {
        for (TextFieldWidgetWithIndex textField : textFields) {
            if (textField.isFocused()) return textField;
        }
        return null;
    }

    void clearFocusedFields() {
        for (EditBox textField : textFields) {
            textField.setFocused(false);
        }
    }

    @Override
    public boolean isFocused() {
        return getTextFieldFocused() != null;
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        final double mouseY = event.y();
        if (isHovered()) {
            var textField = getTextField(mouseY);
            if (textField != null) {
                setFocused(true);
                textField.moveCursorToStart(false);
                return textField.mouseClicked(event, doubleClick);
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(final KeyEvent event) {
        final int keyCode = event.key();
        var textField = getTextFieldFocused();
        if (textField != null) {
            int displayLine = textField.getIndexInDisplayList();
            switch (keyCode) {
                case 265 -> {//up
                    moveUpLine(displayLine, textField, textField.getCursorPosition());
                    return true;
                }
                case 264 -> {//down
                    moveDownLine(displayLine, textField, textField.getCursorPosition());
                    return true;
                }
                //right will move to the next line if at the end of the text
                case 262 -> {
                    String text = textField.getValue();
                    if (textField.getCursorPosition() >= text.length()) {
                        moveDownLine(displayLine, textField, 0);
                        textField.moveCursorToStart(false);
                        return true;
                    }
                }
                //same with left but to the previous line
                case 263 -> {
                    if (textField.getCursorPosition() <= 0) {
                        moveUpLine(displayLine, textField, Integer.MAX_VALUE);
                        return true;
                    }
                }
                //enter
                case 257 -> {
                    //insert a new line in the next index but also remove any text after the current cursor and put it in the new line
                    String text = textField.getValue();
                    int cursor = textField.getCursorPosition();
                    String textBeforeCursor = text.substring(0, cursor);
                    String textAfterCursor = text.substring(cursor);
                    int actualLine = textField.getActualLineIndex();
                    clearChangedListeners();
                    setTextOfActualTextLine(actualLine, textBeforeCursor);
                    insertNewActualTextLine(actualLine + 1, textAfterCursor);
                    updateTextWidgets();
                    moveDownLine(displayLine, textField, 0);
                    return true;
                }
                //backspace will remove this line if the line is empty
                // it will alternatively append this line to the end of the previous line if not empty
                case 259 -> {
                    String text = textField.getValue();
                    int actualLine = textField.getActualLineIndex();
                    if (actualLine > 0) {
                        if (text.isEmpty()) {
                            clearChangedListeners();
                            currentTextLines.remove(actualLine);
                            updateTextWidgets();
                            moveUpLine(displayLine, textField, Integer.MAX_VALUE);
                            return true;
                        } else if (textField.getCursorPosition() <= 0) {
                            String previousLine = currentTextLines.get(actualLine - 1);
                            clearChangedListeners();
                            currentTextLines.set(actualLine - 1, previousLine + text);
                            currentTextLines.remove(actualLine);
                            updateTextWidgets();
                            moveUpLine(displayLine, textField, previousLine.length());
                            return true;
                        }
                    }
                }
                //delete will remove this line if the line is empty
                // or append the next line to the end of this line if not empty
                case 261 -> {
                    String text = textField.getValue();
                    int actualLine = textField.getActualLineIndex();
                    if (actualLine < currentTextLines.size() - 1) {
                        if (text.isEmpty()) {
                            clearChangedListeners();
                            currentTextLines.remove(actualLine);
                            updateTextWidgets();
                            textFields.get(displayLine).setFocused(true);
                            return true;
                        } else if (textField.getCursorPosition() >= text.length()) {
                            String nextLine = currentTextLines.get(actualLine + 1);
                            clearChangedListeners();
                            currentTextLines.set(actualLine, text + nextLine);
                            currentTextLines.remove(actualLine + 1);
                            updateTextWidgets();
                            textFields.get(displayLine).setFocused(true);
                            textFields.get(displayLine).moveCursorTo(text.length(), false);
                            return true;
                        }
                    }
                }
                //page down will move the vertical offset down by the text field index length
                case 267 -> {
                    if (topLineOfEditor >= currentTextLines.size() - textFields.size()) return true;
                    topLineOfEditor += textFields.size() - 1;
                    updateTextWidgets();
                    textFields.get(displayLine).setFocused(true);
                    return true;
                }
                //page up will move the vertical offset up by the text field index length
                case 266 -> {
                    if (topLineOfEditor <= 0) return true;
                    topLineOfEditor = Math.max(0, topLineOfEditor - textFields.size() + 1);
                    updateTextWidgets();
                    textFields.get(displayLine).setFocused(true);
                    return true;
                }
                //tab will insert only 1 space as a style choice
                case 258 -> {
                    charTyped(new CharacterEvent(' '));
                    return true;
                }
            }
            return textField.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    private void moveUpLine(int line, TextFieldWidgetWithIndex oldField, int cursor) {
        TextFieldWidgetWithIndex newField;
        if (line <= 0) {
            if (topLineOfEditor <= 0) return;
            topLineOfEditor = Math.max(0, topLineOfEditor - 1);
            updateTextWidgets();
            newField = textFields.get(0);
        } else {
            newField = textFields.get(line - 1);
            oldField.setFocused(false);
            oldField.moveCursorToStart(false);
        }
        newField.setFocused(true);
        newField.moveCursorTo(cursor, false);
    }

    private void moveDownLine(int line, TextFieldWidgetWithIndex oldField, int cursor) {
        TextFieldWidgetWithIndex newField;
        if (line >= textFields.size() - 1) {
            if (topLineOfEditor >= currentTextLines.size() - textFields.size()) return;
            topLineOfEditor++;
            updateTextWidgets();
            newField = textFields.get(textFields.size() - 1);
        } else {
            newField = textFields.get(line + 1);
            oldField.setFocused(false);
            oldField.moveCursorToStart(false);
        }
        newField.setFocused(true);
        newField.moveCursorTo(cursor, false);
    }

    @Override
    public boolean charTyped(final CharacterEvent event) {
        var textField = getTextFieldFocused();
        if (textField != null) {
            return textField.charTyped(event);
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyReleased(final KeyEvent event) {
        var textField = getTextFieldFocused();
        if (textField != null) {
            setFocused(true);
            return textField.keyReleased(event);
        }
        return super.keyReleased(event);
    }

    protected void updateTextWidgets() {
        //ensure no remaining pointers in the old text fields
        clearChangedListeners();

        List<TextFieldWidgetWithIndex> textFields = new ArrayList<>();

        //calculate space for line numbers
        int widthTest = Math.max(currentTextLines.size(), 100);
        textOffset = Minecraft.getInstance().font.width(String.valueOf(widthTest)) + 3;

        int amount = this.height / textHeight;
        for (int displayIndex = 0; displayIndex < amount; displayIndex++) {
            textFields.add(getTextFieldWidgetWithIndex(displayIndex));
        }
        this.textFields = textFields;
    }

    @NotNull
    TextFieldWidgetWithIndex getTextFieldWidgetWithIndex(final int displayIndex) {
        if (topLineOfEditor < 0) topLineOfEditor = 0;
        final int lineInActualText = displayIndex + topLineOfEditor;

        TextFieldWidgetWithIndex textField = new TextFieldWidgetWithIndex(displayIndex, lineInActualText, textOffset, getX(), getY() + (displayIndex * textHeight), width, textHeight);

        //set text for the line
        if (currentTextLines.size() > lineInActualText) {
            textField.setValue(currentTextLines.get(lineInActualText));
            textField.moveCursorToStart(false);
        } else {
            textField.setValue("");
        }

        textField.setResponder((string) -> this.setTextOfActualTextLine(lineInActualText, string));
        return textField;
    }

    //a method called when the text is changed
    // uses the int index to apply changes to that line in the currentTextLines list
    public void setTextOfActualTextLine(int index, String newText) {
        //System.out.println("set@"+index+": "+newText);
        if (index < 0) return;
        while (currentTextLines.size() <= index) {
            currentTextLines.add("");
        }
        currentTextLines.set(index, newText);
    }

    //same method as above but this one is called when a new line is inserted shifting all lines after it down
    public void insertNewActualTextLine(int index, String newText) {

        //System.out.println("insert@ "+index+": "+newText);
        if (index < 0) return;
        while (currentTextLines.size() <= index) {
            currentTextLines.add("");
        }
        currentTextLines.add(index, newText);
    }

    //set all text field change listeners to null
    private void clearChangedListeners() {
        for (EditBox textField : textFields) {
            textField.setResponder(null);
        }
    }


    //clears all references to text fields
    void clear() {
        clearChangedListeners();
        textFields.clear();
    }

    @Override
    public boolean exportAsIdentifier(final Identifier identifier) {
        return ExplorerUtils.outputResourceToPackInternal(identifier == null ? this.identifier : identifier, (file) -> {
            try (var writer = new FileWriter(file)) {
                writer.write(getText());
                ResourceExplorerClient.log("Exported file: " + file.getAbsolutePath());
                return true;
            } catch (Exception e) {
                ResourceExplorerClient.log("Failed to export file: " + file.getAbsolutePath() + ",\nbecause of an exception: " + e.getMessage());
                return false;
            }
        });
    }

    public void resetText() {
        setText(initialText);
        updateTextWidgets();
    }

    public void clearText() {
        currentTextLines.clear();
        updateTextWidgets();
    }

    public String getText() {
        StringBuilder concatenatedText = new StringBuilder();
        for (String line : currentTextLines) {
            concatenatedText.append(line).append("\n");
        }
        return concatenatedText.toString().replaceFirst("\n$", "");
    }

    public void setText(String text) {
        currentTextLines.clear();
        currentTextLines.addAll(List.of(text.split("\n")));
    }


    //method to stylise text according to .json formatting
    public void formatText() {
        String input = getText();
        if (input.isBlank()) setText("{\n\n}");
        try {
            Gson gson = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
            JsonElement el = gson.fromJson(input, JsonElement.class);
            String output = gson.toJson(el);
            if (output != null && !output.isEmpty() && !output.equals(input)) {
                if ("null".equals(output)) output = "{\n\n}";
                setText(output);
                updateTextWidgets();
            }
        } catch (Exception e) {
            ResourceExplorerClient.log("Failed to format text: " + e.getMessage());
        }
    }


    public boolean isValidJson() {
        String input = getText();
        if (input.isEmpty()) return true;
        try {
            JsonElement el = JsonParser.parseString(input);
            if (el != null && !el.isJsonNull()) {
                return true;
            } else {
                ResourceExplorerClient.log("Json parsed into empty result");
                return false;
            }
        } catch (JsonSyntaxException e) {
            ResourceExplorerClient.log("Json was not valid: " + e.getMessage());
        }
        return false;
    }


    public void setDimensions(int x, int y, int widthHeight) {
        setRectangle((int) (widthHeight * 1.5), widthHeight, x, y);
        updateTextWidgets();
    }

    @Override
    public Identifier getOriginalAssetIdentifier() {
        return identifier;
    }


//    @Override
//    public String assertFileTypeOnEnd(final String possiblyEndsWithFilenameAlready) {
//        if (isJsonFormat() &&
//                (possiblyEndsWithFilenameAlready.endsWith(".jem")
//                        || possiblyEndsWithFilenameAlready.endsWith(".jpm"))) {
//            return possiblyEndsWithFilenameAlready;
//        }
//        if (possiblyEndsWithFilenameAlready.endsWith(fileExtension)) {
//            return possiblyEndsWithFilenameAlready;
//        }
//        return possiblyEndsWithFilenameAlready + fileExtension;
//    }

    @Override
    public void renderSimple(final GuiGraphicsExtractor context, final int x, final int y, final int x2, final int y2) {
        extractWidgetRenderState(context, 0, 0, 0);
    }

    @Override
    protected void extractWidgetRenderState(final GuiGraphicsExtractor context, final int mouseX, final int mouseY, final float delta) {
        //render the background as 2 fills one white and inflated by 1 more and one black
        context.fill(getX() - 2, getY() - 2, getRight() + 2, getBottom() + 2, CommonColors.WHITE);
        context.fill(getX() - 1, getY() - 1, getRight() + 1, getBottom() + 1, CommonColors.BLACK);


        //render each text field
        for (EditBox textField : textFields) {
            textField.extractRenderState(context, mouseX, mouseY, delta);
        }

        //line number separator
        context.fill(getX() + textOffset - 2, getY() - 1, getX() + textOffset - 1, getBottom() + 1, -8355712);

    }

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput builder) {

    }

    static class DisplayOnly extends TextEditorWidget {

        private long lastTimeScrolled = 0;

        private DisplayOnly(@NotNull final Identifier identifier, @NotNull final String initialText, @NotNull final String fileExtension) {
            super(identifier, initialText, fileExtension);
        }

        static DisplayOnly of(TextEditorWidget widget) {
            return new DisplayOnly(widget.identifier, widget.getText(), widget.fileExtension);
        }

        @Override
        public void renderSimple(final GuiGraphicsExtractor context, final int x, final int y, final int x2, final int y2) {
            if (x != getX() || y != getY() || x2 != getRight() || y2 != getBottom()) {
                setRectangle(x2 - x, y2 - y, x, y);
                updateTextWidgets();
            }
            if (System.currentTimeMillis() > lastTimeScrolled + 1000) {
                lastTimeScrolled = System.currentTimeMillis();
                topLineOfEditor = (topLineOfEditor + 1) % Math.max(1, currentTextLines.size() - textFields.size() + 1);
                updateTextWidgets();
            }

            super.renderSimple(context, x, y, x2, y2);
        }
    }
}
