package frost;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class FrostScreen extends Screen {
    private static final String[] TABS = {"Visual", "HUD", "Cosmetic", "Utility", "Training", "Theme"};
    private static final int W = 340, H = 232;
    private static int tab, offsetX, offsetY;
    private Module selected;
    private float open;
    private long last = System.nanoTime();
    private boolean dragging;
    /** Clickable areas of the last drawn frame. */
    private final List<Area> areas = new ArrayList<>();

    private record Area(int x, int y, int w, int h, Runnable action) {}

    public FrostScreen() {
        super(Text.literal("Frost Visual"));
    }

    private int left() { return (width - W) / 2 + offsetX; }
    private int top() { return (height - H) / 2 + offsetY + Math.round((1 - open) * 18); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // keep the game visible behind the window
    }

    private void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(textRenderer, s, x, y, color, false);
    }

    private void button(DrawContext c, int x, int y, int w, int h, int color, int mx, int my, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        Draw.round(c, x, y, w, h, 6, hover ? Draw.mix(color, 0xFFFFFFFF, 0.12f) : color);
        areas.add(new Area(x, y, w, h, action));
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - last) / 1_000_000_000f * 12f);
        last = now;
        open += (1 - open) * step;
        areas.clear();

        c.fill(0, 0, width, height, (int) (open * 90) << 24);
        int x = left(), y = top();
        Draw.round(c, x, y, W, H, 12, 0xF01C1C20);
        Draw.round(c, x + 10, y + 9, 8, 8, 4, 0xFFFF5F57);
        areas.add(new Area(x + 8, y + 7, 12, 12, this::close));
        Draw.round(c, x + 22, y + 9, 8, 8, 4, 0xFFFEBC2E);
        Draw.round(c, x + 34, y + 9, 8, 8, 4, 0xFF28C840);
        text(c, "Frost Visual", x + W - 74, y + 9, Config.accent(255));

        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 10 + i * 54, index = i;
            button(c, tx, y + 26, 51, 16, i == tab ? Config.accent(150) : 0xFF2C2C31, mouseX, mouseY, () -> {
                tab = index;
                selected = null;
            });
            text(c, TABS[i], tx + 25 - textRenderer.getWidth(TABS[i]) / 2, y + 30, 0xFFFFFFFF);
        }

        if (selected != null) drawSettings(c, x, y, mouseX, mouseY);
        else if (tab == 4) drawTraining(c, x, y, mouseX, mouseY);
        else if (tab == 5) drawThemes(c, x, y, mouseX, mouseY);
        else drawModules(c, x, y, mouseX, mouseY, step);
    }

    private void drawModules(DrawContext c, int x, int y, int mx, int my, float step) {
        int n = 0;
        for (Module m : Module.values()) {
            if (m.tab != tab) continue;
            int cx = x + 10 + (n % 2) * 162, cy = y + 50 + (n / 2) * 27;
            n++;
            m.anim += ((m.on ? 1 : 0) - m.anim) * step;
            button(c, cx, cy, 158, 23, 0xFF2C2C31, mx, my, () -> selected = m);
            text(c, m.title, cx + 8, cy + 8, 0xFFFFFFFF);
            Draw.round(c, cx + 128, cy + 5, 24, 13, 6, Draw.mix(0xFF55555C, Config.accent(255), m.anim));
            Draw.round(c, cx + 130 + Math.round(11 * m.anim), cy + 7, 9, 9, 4, 0xFFFFFFFF);
            areas.add(new Area(cx + 124, cy, 34, 23, () -> toggle(m)));
        }
        text(c, "Переключатель включает. Название открывает настройки.", x + 10, y + H - 14, 0xFF8E8E93);
    }

    private void drawSettings(DrawContext c, int x, int y, int mx, int my) {
        Module m = selected;
        button(c, x + 10, y + 50, 50, 16, 0xFF2C2C31, mx, my, () -> selected = null);
        text(c, "< Назад", x + 16, y + 54, 0xFFFFFFFF);
        text(c, m.title, x + 70, y + 54, 0xFFFFFFFF);
        text(c, m.info, x + 10, y + 76, 0xFFB0B0B5);
        button(c, x + 10, y + 92, 320, 20, m.on ? Config.accent(170) : 0xFF3A3A40, mx, my, () -> toggle(m));
        String state = m.on ? "Включено" : "Выключено";
        text(c, state, x + 170 - textRenderer.getWidth(state) / 2, y + 98, 0xFFFFFFFF);
        if (m.styles.length == 0) return;
        text(c, "Вариант:", x + 10, y + 122, 0xFFB0B0B5);
        for (int i = 0; i < m.styles.length; i++) {
            int bx = x + 10 + (i % 2) * 162, by = y + 135 + (i / 2) * 25, index = i;
            button(c, bx, by, 158, 21, i == m.style ? Config.accent(200) : 0xFF2C2C31, mx, my, () -> {
                m.style = index;
                Config.save();
            });
            text(c, m.styles[i], bx + 8, by + 7, 0xFFFFFFFF);
        }
    }

    private void drawTraining(DrawContext c, int x, int y, int mx, int my) {
        boolean allowed = Dummy.allowed(client);
        button(c, x + 10, y + 50, 158, 20, Config.accent(170), mx, my, () -> Dummy.place(client, true));
        text(c, "Поставить манекен", x + 18, y + 56, 0xFFFFFFFF);
        button(c, x + 172, y + 50, 158, 20, 0xFF3A3A40, mx, my, () -> Dummy.place(client, false));
        text(c, "Убрать", x + 180, y + 56, 0xFFFFFFFF);
        int row = 0;
        for (Dummy.Option o : Dummy.Option.values()) {
            int cy = y + 76 + row++ * 20;
            button(c, x + 10, cy, 320, 17, 0xFF2C2C31, mx, my, () -> {
                o.index = (o.index + 1) % o.values.length;
                Config.save();
                Dummy.apply(client);
            });
            text(c, o.title, x + 18, cy + 5, 0xFFFFFFFF);
            text(c, o.value(), x + 322 - textRenderer.getWidth(o.value()), cy + 5, Config.accent(255));
        }
        if (!allowed) text(c, "Только в одиночном мире", x + 10, y + H - 14, 0xFFFF9F0A);
    }

    private void drawThemes(DrawContext c, int x, int y, int mx, int my) {
        text(c, "Цвет меню и всех эффектов:", x + 10, y + 52, 0xFFB0B0B5);
        for (int i = 0; i < Config.THEMES.length; i++) {
            int bx = x + 10 + (i % 2) * 162, by = y + 68 + (i / 2) * 29, index = i;
            button(c, bx, by, 158, 25, i == Config.theme ? 0xFF55555C : 0xFF2C2C31, mx, my, () -> {
                Config.theme = index;
                Config.save();
            });
            int old = Config.theme;
            Config.theme = i;
            Draw.round(c, bx + 8, by + 7, 11, 11, 5, Config.accent(255));
            Config.theme = old;
            text(c, Config.THEMES[i], bx + 26, by + 9, 0xFFFFFFFF);
        }
    }

    private void toggle(Module m) {
        m.on = !m.on;
        if (m == Module.FPS_BOOST) FrostClient.fpsBoost(client, m.on);
        Config.save();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        // the last added area is on top (the switch sits above its row)
        for (int i = areas.size() - 1; i >= 0; i--) {
            Area a = areas.get(i);
            if (mx >= a.x && mx < a.x + a.w && my >= a.y && my < a.y + a.h) {
                a.action.run();
                return true;
            }
        }
        if (mx >= left() && mx < left() + W && my >= top() && my < top() + 24) {
            dragging = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (!dragging) return false;
        offsetX += (int) Math.round(deltaX);
        offsetY += (int) Math.round(deltaY);
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
