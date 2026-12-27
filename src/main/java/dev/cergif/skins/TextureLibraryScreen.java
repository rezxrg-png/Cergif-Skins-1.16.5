
package dev.cergif.skins;

import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TextureLibraryScreen extends Screen {
    private static final int PAGE_SIZE = 7;
    private final int groupIndex;
    private final int page;
    private final String filter;
    private final TextureCatalog.TextureEntry selected;
    private TextFieldWidget searchField;

    public TextureLibraryScreen() { this(0, 0, "", null); }

    private TextureLibraryScreen(int groupIndex, int page, String filter,
                                 TextureCatalog.TextureEntry selected) {
        super(new LiteralText("Библиотека текстур"));
        this.groupIndex = groupIndex;
        this.page = page;
        this.filter = filter;
        this.selected = selected;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        List<String> groups = TextureCatalog.groups();
        String group = groups.isEmpty() ? "" : groups.get(Math.min(groupIndex, groups.size() - 1));

        this.addButton(new ButtonWidget(cx - 280, 42, 90, 20, new LiteralText("< Раздел"), b -> {
            if (!groups.isEmpty()) {
                int next = (groupIndex + groups.size() - 1) % groups.size();
                open(next, 0, filter, null);
            }
        }));
        this.addButton(new ButtonWidget(cx - 85, 42, 90, 20, new LiteralText("Раздел >"), b -> {
            if (!groups.isEmpty()) {
                int next = (groupIndex + 1) % groups.size();
                open(next, 0, filter, null);
            }
        }));
        this.addButton(new ButtonWidget(cx + 105, 42, 90, 20, new LiteralText("В меню"), b ->
                this.client.openScreen(new SkinsScreen())));

        searchField = new TextFieldWidget(this.textRenderer, cx - 280, 68, 275, 20,
                new LiteralText("Поиск по имени файла"));
        searchField.setMaxLength(80);
        searchField.setText(filter);
        this.addChild(searchField);
        this.addButton(new ButtonWidget(cx + 5, 68, 90, 20, new LiteralText("Найти"), b ->
                open(groupIndex, 0, searchField.getText().trim(), null)));

        List<TextureCatalog.TextureEntry> entries = filtered(group);
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < entries.size(); i++) {
            final TextureCatalog.TextureEntry entry = entries.get(start + i);
            String label = entry.fileName();
            if (label.length() > 36) label = label.substring(0, 33) + "...";
            this.addButton(new ButtonWidget(cx - 280, 96 + i * 22, 375, 20,
                    new LiteralText(label), b -> open(groupIndex, page, filter, entry)));
        }

        int navY = 96 + PAGE_SIZE * 22 + 3;
        this.addButton(new ButtonWidget(cx - 280, navY, 90, 20, new LiteralText("< Назад"), b ->
                open(groupIndex, Math.max(0, page - 1), filter, null)));
        this.addButton(new ButtonWidget(cx - 85, navY, 90, 20, new LiteralText("Далее >"), b -> {
            if ((page + 1) * PAGE_SIZE < entries.size()) open(groupIndex, page + 1, filter, null);
        }));
    }

    private void open(int group, int nextPage, String query, TextureCatalog.TextureEntry entry) {
        this.client.openScreen(new TextureLibraryScreen(group, nextPage, query, entry));
    }

    private List<TextureCatalog.TextureEntry> filtered(String group) {
        List<TextureCatalog.TextureEntry> source = TextureCatalog.entries(group);
        if (filter.isEmpty()) return source;
        String needle = filter.toLowerCase(Locale.ROOT);
        List<TextureCatalog.TextureEntry> result = new ArrayList<TextureCatalog.TextureEntry>();
        for (TextureCatalog.TextureEntry entry : source) {
            if (entry.path.toLowerCase(Locale.ROOT).contains(needle)) result.add(entry);
        }
        return result;
    }

    @Override
    public void tick() {
        super.tick();
        if (searchField != null) searchField.tick();
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        this.renderBackground(matrices);
        drawCenteredText(matrices, this.textRenderer, this.title, this.width / 2, 18, 0xFFFFFF);

        List<String> groups = TextureCatalog.groups();
        String group = groups.isEmpty() ? "" : groups.get(Math.min(groupIndex, groups.size() - 1));
        List<TextureCatalog.TextureEntry> entries = filtered(group);
        drawCenteredText(matrices, this.textRenderer,
                new LiteralText(TextureCatalog.displayName(group) + " | " + entries.size() + " текстур | Стр. " + (page + 1)),
                this.width / 2, 29, 0xD0D0D0);

        if (selected != null) {
            int maxW = 150;
            int maxH = 150;
            int w = Math.max(1, selected.width);
            int h = Math.max(1, selected.height);
            float scale = Math.min((float) maxW / w, (float) maxH / h);
            if (scale > 1.0f) scale = Math.min(scale, 16.0f);
            int drawW = Math.max(1, Math.round(w * scale));
            int drawH = Math.max(1, Math.round(h * scale));
            int x = this.width / 2 + 112 + (maxW - drawW) / 2;
            int y = 118 + (maxH - drawH) / 2;
            try {
                Identifier id = selected.identifier();
                this.client.getTextureManager().bindTexture(id);
                matrices.push();
                matrices.translate(x, y, 0.0D);
                matrices.scale(scale, scale, 1.0F);
                DrawableHelper.drawTexture(matrices, 0, 0, 0.0F, 0.0F, w, h, w, h);
                matrices.pop();
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText(w + " × " + h), x + drawW / 2, 278, 0xAAAAAA);
            } catch (Exception ignored) {
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText("Не удалось показать текстуру"), this.width / 2 + 185, 170, 0xFF7777);
            }
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText(selected.fileName()), this.width / 2 + 185, 294, 0xFFCC66);
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("assets/cergifskins/textures/" + selected.path),
                    this.width / 2 + 185, 306, 0x888888);
        } else if (groups.isEmpty()) {
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Ошибка: " + TextureCatalog.error()), this.width / 2, 120, 0xFF7777);
        } else {
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Выбери текстуру слева для предпросмотра"),
                    this.width / 2 + 185, 170, 0xAAAAAA);
        }

        drawCenteredText(matrices, this.textRenderer,
                new LiteralText("Всего в библиотеке: 6055 PNG + 310 файлов анимации"),
                this.width / 2, this.height - 12, 0x777777);
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
}
