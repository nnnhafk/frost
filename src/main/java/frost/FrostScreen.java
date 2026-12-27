package frost;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class FrostScreen extends Screen {
    public FrostScreen() {
        super(Text.literal("Frost Visual"));
    }

    @Override
    protected void init() {
        toggle(0, "Fullbright", () -> FrostClient.fullbright, () -> FrostClient.fullbright ^= true);
        toggle(1, "Armor HUD", () -> FrostClient.armorHud, () -> FrostClient.armorHud ^= true);
        toggle(2, "Crosshair", () -> FrostClient.crosshair, () -> FrostClient.crosshair ^= true);
        toggle(3, "Night (Time Changer)", () -> FrostClient.nightTime, () -> FrostClient.nightTime ^= true);
    }

    private void toggle(int row, String name, BooleanSupplier state, Runnable flip) {
        addDrawableChild(ButtonWidget.builder(label(name, state), button -> {
            flip.run();
            button.setMessage(label(name, state));
        }).dimensions(width / 2 - 100, 40 + row * 24, 200, 20).build());
    }

    private static Text label(String name, BooleanSupplier state) {
        return Text.literal(name + ": " + (state.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
