package dev.cergif.skins;

import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** Pixel-art editor with 16/32/64px canvases and basic material-shading tools. */
public class TextureEditorScreen extends Screen {
    private static final int[] PALETTE = new int[] {
            0xFFFFFFFF, 0xFF000000, 0xFF202020, 0xFF777777,
            0xFFFF0000, 0xFFFF8800, 0xFFFFFF00, 0xFF00AA00,
            0xFF00CCFF, 0xFF2255FF, 0xFFAA33FF, 0xFFFF55AA,
            0xFF8B4513, 0xFFB87333, 0xFFCCCCCC, 0xFF55FF55
    };

    private enum Tool { PENCIL, ERASER, LIGHT, SHADOW, FILL, PICKER }

    private BufferedImage image;
    private int size = 16;
    private int paletteIndex = 0;
    private int brushSize = 1;
    private Tool tool = Tool.PENCIL;
    private boolean drawing = false;
    private TextFieldWidget nameField;
    private TextFieldWidget hexField;
    private String status = "Выбери размер и рисуй по пикселям";
    private int canvasX, canvasY, cell;
    private final Deque<int[]> undo = new ArrayDeque<int[]>();

    public TextureEditorScreen() {
        super(new LiteralText("Редактор текстур"));
        createCanvas(16);
    }

    private void createCanvas(int newSize) {
        size = newSize;
        image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        undo.clear();
    }

    @Override
    protected void init() {
        cell = Math.max(2, Math.min(8, (this.height - 105) / size));
        canvasX = 8;
        canvasY = 58;
        int panelX = Math.min(this.width - 108, canvasX + size * cell + 12);
        panelX = Math.max(8, panelX);
        int y = 48;

        nameField = new TextFieldWidget(this.textRenderer, panelX, y, 100, 18, new LiteralText("Имя PNG"));
        nameField.setMaxLength(48);
        nameField.setText("my_texture");
        this.addChild(nameField);
        y += 21;
        hexField = new TextFieldWidget(this.textRenderer, panelX, y, 100, 18, new LiteralText("Цвет HEX"));
        hexField.setMaxLength(7);
        hexField.setText(String.format("#%06X", PALETTE[paletteIndex] & 0xFFFFFF));
        this.addChild(hexField);
        y += 21;

        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Размер: " + size + "x" + size), b -> {
            int next = size == 16 ? 32 : size == 32 ? 64 : 16;
            createCanvas(next);
            cell = 128 / size;
            canvasX = 8;
            canvasY = 58;
            b.setMessage(new LiteralText("Размер: " + size + "x" + size));
            status = "Новый холст " + size + "x" + size;
        }));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Инструмент: " + toolName()), b -> {
            tool = Tool.values()[(tool.ordinal() + 1) % Tool.values().length];
            b.setMessage(new LiteralText("Инструмент: " + toolName()));
        }));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Кисть: " + brushSize + " px"), b -> {
            brushSize = brushSize == 1 ? 2 : brushSize == 2 ? 3 : 1;
            b.setMessage(new LiteralText("Кисть: " + brushSize + " px"));
        }));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Следующий цвет"), b -> {
            paletteIndex = (paletteIndex + 1) % PALETTE.length;
            hexField.setText(String.format("#%06X", PALETTE[paletteIndex] & 0xFFFFFF));
            status = "Цвет " + hexField.getText();
        }));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Применить HEX"), b -> applyHex()));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Отменить"), b -> undo()));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Очистить"), b -> {
            pushUndo();
            for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) image.setRGB(px, py, 0x00000000);
            status = "Холст очищен";
        }));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Сохранить PNG"), b -> saveTexture()));
        y += 21;
        this.addButton(new ButtonWidget(panelX, y, 100, 19, new LiteralText("Назад"), b -> this.client.openScreen(new SkinsScreen())));
    }

    private String toolName() {
        switch (tool) {
            case ERASER: return "Ластик";
            case LIGHT: return "Блик";
            case SHADOW: return "Тень";
            case FILL: return "Заливка";
            case PICKER: return "Пипетка";
            default: return "Карандаш";
        }
    }

    private void applyHex() {
        try {
            String value = hexField.getText().trim().replace("#", "");
            if (value.length() != 6) throw new IllegalArgumentException();
            paletteIndex = -1;
            int rgb = (int) Long.parseLong(value, 16);
            customColor = 0xFF000000 | rgb;
            status = "Выбран цвет #" + value.toUpperCase();
        } catch (Exception ex) {
            status = "Введи HEX в формате #RRGGBB";
        }
    }

    private int customColor = 0xFFFFFFFF;
    private int currentColor() { return paletteIndex >= 0 ? PALETTE[paletteIndex] : customColor; }

    private void pushUndo() {
        int[] pixels = image.getRGB(0, 0, size, size, null, 0, size);
        undo.push(pixels);
        while (undo.size() > 20) undo.removeLast();
    }

    private void undo() {
        if (undo.isEmpty()) { status = "Нет действий для отмены"; return; }
        int[] pixels = undo.pop();
        image.setRGB(0, 0, size, size, pixels, 0, size);
        status = "Последнее действие отменено";
    }

    private int shade(int color, float factor) {
        int a = (color >>> 24) & 255;
        int r = (color >>> 16) & 255;
        int g = (color >>> 8) & 255;
        int b = color & 255;
        r = Math.min(255, Math.max(0, Math.round(r * factor)));
        g = Math.min(255, Math.max(0, Math.round(g * factor)));
        b = Math.min(255, Math.max(0, Math.round(b * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void paintAt(double mouseX, double mouseY) {
        int x = (int) ((mouseX - canvasX) / cell);
        int y = (int) ((mouseY - canvasY) / cell);
        if (x < 0 || x >= size || y < 0 || y >= size) return;
        if (tool == Tool.PICKER) {
            int picked = image.getRGB(x, y);
            if ((picked >>> 24) != 0) { customColor = picked; paletteIndex = -1; hexField.setText(String.format("#%06X", picked & 0xFFFFFF)); }
            status = "Цвет взят пипеткой";
            return;
        }
        if (tool == Tool.FILL) { floodFill(x, y, currentColor()); return; }
        for (int oy = -brushSize / 2; oy <= brushSize / 2; oy++) {
            for (int ox = -brushSize / 2; ox <= brushSize / 2; ox++) {
                int px = x + ox, py = y + oy;
                if (px < 0 || px >= size || py < 0 || py >= size) continue;
                int color = currentColor();
                if (tool == Tool.ERASER) color = 0x00000000;
                else if (tool == Tool.LIGHT) color = shade(image.getRGB(px, py) >>> 24 == 0 ? currentColor() : image.getRGB(px, py), 1.35f);
                else if (tool == Tool.SHADOW) color = shade(image.getRGB(px, py) >>> 24 == 0 ? currentColor() : image.getRGB(px, py), 0.58f);
                image.setRGB(px, py, color);
            }
        }
    }

    private int enqueue(int index, int target, int[] queue, boolean[] seen, int tail) {
        if (!seen[index]) {
            seen[index] = true;
            int x = index % size, y = index / size;
            if (image.getRGB(x, y) == target) queue[tail++] = index;
        }
        return tail;
    }

    private void floodFill(int startX, int startY, int replacement) {
        int target = image.getRGB(startX, startY);
        if (target == replacement) return;
        int[] queue = new int[size * size];
        boolean[] seen = new boolean[size * size];
        int head = 0, tail = 0;
        int first = startY * size + startX;
        queue[tail++] = first;
        seen[first] = true;
        while (head < tail) {
            int index = queue[head++];
            int x = index % size, y = index / size;
            if (image.getRGB(x, y) != target) continue;
            image.setRGB(x, y, replacement);
            if (x > 0) tail = enqueue(index - 1, target, queue, seen, tail);
            if (x + 1 < size) tail = enqueue(index + 1, target, queue, seen, tail);
            if (y > 0) tail = enqueue(index - size, target, queue, seen, tail);
            if (y + 1 < size) tail = enqueue(index + size, target, queue, seen, tail);
        }
        status = "Область залита цветом";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= canvasX && mouseX < canvasX + size * cell
                && mouseY >= canvasY && mouseY < canvasY + size * cell) {
            if (tool != Tool.PICKER) pushUndo();
            drawing = true;
            paintAt(mouseX, mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (drawing && button == 0) { paintAt(mouseX, mouseY); return true; }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) drawing = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void saveTexture() {
        String name = nameField == null ? "my_texture" : nameField.getText().trim();
        name = name.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        if (name.isEmpty()) name = "my_texture";
        File folder = new File(this.client.runDirectory, "config/cergifskins/created_textures");
        if (!folder.exists() && !folder.mkdirs()) { status = "Не удалось создать папку"; return; }
        File output = new File(folder, name + "_" + size + "x" + size + ".png");
        try {
            ImageIO.write(image, "png", output);
            status = "PNG сохранён: " + output.getName();
        } catch (IOException exception) { status = "Ошибка сохранения PNG"; }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        this.renderBackground(matrices);
        drawCenteredText(matrices, this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
        drawCenteredText(matrices, this.textRenderer,
                new LiteralText(size + "x" + size + " | пиксельный редактор материалов"), this.width / 2, 29, 0xCCCCCC);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                int x = canvasX + px * cell, y = canvasY + py * cell;
                DrawableHelper.fill(matrices, x, y, x + cell, y + cell,
                        ((px + py) & 1) == 0 ? 0xFF777777 : 0xFFAAAAAA);
                int color = image.getRGB(px, py);
                if ((color >>> 24) != 0) DrawableHelper.fill(matrices, x, y, x + cell, y + cell, color);
                if (cell >= 4) DrawableHelper.fill(matrices, x + cell - 1, y, x + cell, y + cell, 0x33222222);
            }
        }
        DrawableHelper.fill(matrices, canvasX - 1, canvasY - 1,
                canvasX + size * cell + 1, canvasY + size * cell + 1, 0xFFFFFFFF);
        drawCenteredText(matrices, this.textRenderer,
                new LiteralText("Кисть " + brushSize + "px | " + toolName()), canvasX + size * cell / 2, canvasY + size * cell + 8, 0xFFFFFF);
        drawCenteredText(matrices, this.textRenderer, new LiteralText(status), this.width / 2, this.height - 12, 0xFFCC66);
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override public void tick() {
        super.tick();
        if (nameField != null) nameField.tick();
        if (hexField != null) hexField.tick();
    }
    @Override public boolean shouldPause() { return false; }
}
