
package dev.cergif.skins;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SkinsScreen extends Screen {
    private static final int PAGE_SIZE = 7;
    private final int page;
    private final int categoryIndex;
    private final int catalogPage;
    private final String filter;
    private final SkinCatalog.Entry selected;
    private TextFieldWidget searchField;

    public SkinsScreen() { this(0, 0, 0, "", null); }

    private SkinsScreen(int page, int categoryIndex, int catalogPage, String filter,
                        SkinCatalog.Entry selected) {
        super(new LiteralText("Cergif Skins"));
        this.page = page;
        this.categoryIndex = categoryIndex;
        this.catalogPage = catalogPage;
        this.filter = filter;
        this.selected = selected;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        if (page == 1) {
            List<String> categories = SkinCatalog.categories();
            String category = categories.isEmpty() ? "" : categories.get(Math.min(categoryIndex, categories.size() - 1));
            this.addButton(new ButtonWidget(cx - 145, 42, 90, 20, new LiteralText("< Раздел"), b -> {
                if (!categories.isEmpty()) {
                    int next = (categoryIndex + categories.size() - 1) % categories.size();
                    openCatalog(next, 0, filter, null);
                }
            }));
            this.addButton(new ButtonWidget(cx + 55, 42, 90, 20, new LiteralText("Раздел >"), b -> {
                if (!categories.isEmpty()) {
                    int next = (categoryIndex + 1) % categories.size();
                    openCatalog(next, 0, filter, null);
                }
            }));

            searchField = new TextFieldWidget(this.textRenderer, cx - 145, 68, 205, 20,
                    new LiteralText("Поиск по названию или ID"));
            searchField.setMaxLength(64);
            searchField.setText(filter);
            this.addChild(searchField);
            this.addButton(new ButtonWidget(cx + 65, 68, 80, 20, new LiteralText("Найти"), b ->
                    openCatalog(categoryIndex, 0, searchField.getText().trim(), null)));

            List<SkinCatalog.Entry> entries = filteredEntries(category);
            int start = catalogPage * PAGE_SIZE;
            for (int i = 0; i < PAGE_SIZE && start + i < entries.size(); i++) {
                final SkinCatalog.Entry entry = entries.get(start + i);
                String label = entry.name.length() > 39 ? entry.name.substring(0, 36) + "..." : entry.name;
                this.addButton(new ButtonWidget(cx - 145, 96 + i * 22, 290, 20,
                        new LiteralText(label), b -> openCatalog(categoryIndex, catalogPage, filter, entry)));
            }
            int navY = 96 + PAGE_SIZE * 22 + 3;
            this.addButton(new ButtonWidget(cx - 145, navY, 90, 20, new LiteralText("< Назад"), b ->
                    openCatalog(categoryIndex, Math.max(0, catalogPage - 1), filter, null)));
            this.addButton(new ButtonWidget(cx - 45, navY, 90, 20, new LiteralText("Далее >"), b -> {
                if ((catalogPage + 1) * PAGE_SIZE < entries.size()) {
                    openCatalog(categoryIndex, catalogPage + 1, filter, null);
                }
            }));
            this.addButton(new ButtonWidget(cx + 55, navY, 90, 20, new LiteralText("В меню"), b ->
                    this.client.openScreen(new SkinsScreen())));
            return;
        }

        int y = Math.max(24, this.height / 2 - 75);
        this.addButton(toggle("Небо", () -> Config.sky, v -> Config.sky = v, cx - 100, y));
        this.addButton(toggle("Трава", () -> Config.grass, v -> Config.grass = v, cx - 100, y + 25));
        this.addButton(toggle("Оптимизатор текстур", () -> Config.textureOptimizer,
                v -> Config.textureOptimizer = v, cx - 100, y + 50));
        this.addButton(new ButtonWidget(cx - 100, y + 83, 200, 20,
                new LiteralText("Каталог скинов"), b -> openCatalog(0, 0, "", null)));
        this.addButton(new ButtonWidget(cx - 100, y + 108, 200, 20,
                new LiteralText("Библиотека текстур"), b -> this.client.openScreen(new TextureLibraryScreen())));
        this.addButton(new ButtonWidget(cx - 100, y + 158, 200, 20,
                new LiteralText("Редактор текстур"), b -> this.client.openScreen(new TextureEditorScreen())));
        this.addButton(new ButtonWidget(cx - 100, y + 133, 200, 20,
                new LiteralText("Закрыть"), b -> this.close()));
    }

    private void openCatalog(int category, int page, String query, SkinCatalog.Entry entry) {
        this.client.openScreen(new SkinsScreen(1, category, page, query, entry));
    }

    private List<SkinCatalog.Entry> filteredEntries(String category) {
        List<SkinCatalog.Entry> source = SkinCatalog.entries(category);
        if (filter.isEmpty()) return source;
        String needle = filter.toLowerCase(Locale.ROOT);
        List<SkinCatalog.Entry> result = new ArrayList<SkinCatalog.Entry>();
        for (SkinCatalog.Entry entry : source) {
            if (entry.name.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.id.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.tag.toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(entry);
            }
        }
        return result;
    }

    private ButtonWidget toggle(String label, BoolGetter getter, BoolSetter setter, int x, int y) {
        return new ButtonWidget(x, y, 200, 20, toggleText(label, getter.get()), button -> {
            setter.set(!getter.get());
            Config.save();
            button.setMessage(toggleText(label, getter.get()));
        }) {
            @Override
            public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
                this.setMessage(toggleText(label, getter.get()));
                super.renderButton(matrices, mouseX, mouseY, delta);
            }
        };
    }

    private Text toggleText(String label, boolean value) {
        return new LiteralText(label + ": " + (value ? "ВКЛ" : "ВЫКЛ"))
                .formatted(value ? Formatting.GREEN : Formatting.GRAY);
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
        if (page == 1) {
            List<String> categories = SkinCatalog.categories();
            String category = categories.isEmpty() ? "нет данных" : categories.get(Math.min(categoryIndex, categories.size() - 1));
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Раздел: " + category + " | Страница " + (catalogPage + 1)),
                    this.width / 2, 29, 0xD0D0D0);
            List<SkinCatalog.Entry> entries = filteredEntries(category);
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Найдено: " + entries.size()), this.width / 2, 244, 0xAAAAAA);
            if (selected != null) {
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText("Выбрано: " + selected.name), this.width / 2,
                        this.height - 29, 0xFFCC66);
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText("ID: " + selected.id + " | Model: " + selected.model),
                        this.width / 2, this.height - 17, 0xAAAAAA);
            } else if (categories.isEmpty()) {
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText("Ошибка каталога: " + SkinCatalog.error()), this.width / 2, 90, 0xFF7777);
            } else if (entries.isEmpty()) {
                drawCenteredText(matrices, this.textRenderer,
                        new LiteralText("Ничего не найдено"), this.width / 2, 120, 0xFFCC66);
            }
        } else {
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Right Shift — открыть меню"), this.width / 2, 43, 0xAAAAAA);
            drawCenteredText(matrices, this.textRenderer,
                    new LiteralText("Настройки сохраняются автоматически"),
                    this.width / 2, 57, 0x777777);
        }
        super.render(matrices, mouseX, mouseY, delta);
    }

    @Override public boolean shouldPause() { return false; }
    interface BoolGetter { boolean get(); }
    interface BoolSetter { void set(boolean value); }
}
