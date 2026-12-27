package frost;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class FrostScreen extends Screen {
    private static final String[] TABS = {"Visual", "HUD", "Cosmetic", "Utility"};
    private static final int W = 330, H = 190;
    private static int tab, offsetX, offsetY;
    private float open;
    private long last = System.nanoTime();
    private boolean dragging;

    public FrostScreen() {
        super(Text.literal("Frost Visual"));
    }

    private int left() { return (width - W) / 2 + offsetX; }
    private int top() { return (height - H) / 2 + offsetY + Math.round((1 - open) * 18); }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // keep the game visible behind the window
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - last) / 1_000_000_000f * 12f);
        last = now;
        open += (1 - open) * step;

        c.fill(0, 0, width, height, (int) (open * 110) << 24);
        int x = left(), y = top();
        Draw.round(c, x, y, W, H, 10, 0xF01E1E22);
        Draw.round(c, x + 10, y + 9, 8, 8, 4, 0xFFFF5F57); // close
        Draw.round(c, x + 22, y + 9, 8, 8, 4, 0xFFFEBC2E);
        Draw.round(c, x + 34, y + 9, 8, 8, 4, 0xFF28C840);
        c.drawText(textRenderer, "Frost Visual", x + W - 74, y + 9, 0xFF8E8E93, false);

        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 12 + i * 77;
            Draw.round(c, tx, y + 26, 74, 16, 6, i == tab ? 0xFF48484E : 0xFF2C2C31);
            c.drawText(textRenderer, TABS[i], tx + 37 - textRenderer.getWidth(TABS[i]) / 2, y + 30, 0xFFFFFFFF, false);
        }

        int n = 0;
        for (Module m : Module.values()) {
            if (m.tab != tab) continue;
            int cx = x + 12 + (n % 2) * 155, cy = y + 50 + (n / 2) * 27;
            n++;
            m.anim += ((m.on ? 1 : 0) - m.anim) * step;
            boolean hover = mouseX >= cx && mouseX < cx + 151 && mouseY >= cy && mouseY < cy + 23;
            Draw.round(c, cx, cy, 151, 23, 7, hover ? 0xFF3A3A40 : 0xFF2C2C31);
            c.drawText(textRenderer, m.title, cx + 8, cy + 8, 0xFFFFFFFF, false);
            Draw.round(c, cx + 121, cy + 5, 24, 13, 6, Draw.mix(0xFF55555C, 0xFF30D158, m.anim));
            Draw.round(c, cx + 123 + Math.round(11 * m.anim), cy + 7, 9, 9, 4, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        if (mx >= x + 10 && mx < x + 18 && my >= y + 9 && my < y + 17) {
            close();
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 12 + i * 77;
            if (mx >= tx && mx < tx + 74 && my >= y + 26 && my < y + 42) {
                tab = i;
                return true;
            }
        }
        int n = 0;
        for (Module m : Module.values()) {
            if (m.tab != tab) continue;
            int cx = x + 12 + (n % 2) * 155, cy = y + 50 + (n / 2) * 27;
            n++;
            if (mx >= cx && mx < cx + 151 && my >= cy && my < cy + 23) {
                m.on = !m.on;
                if (m == Module.FPS_BOOST) FrostClient.fpsBoost(client, m.on);
                Module.save();
                return true;
            }
        }
        if (mx >= x && mx < x + W && my >= y && my < y + 24) {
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
