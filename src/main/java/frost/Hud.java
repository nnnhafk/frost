package frost;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

final class Hud {
    private static final int BG = 0xC01E1E22, WHITE = 0xFFFFFFFF;

    private Hud() {}

    static void draw(DrawContext c) {
        MinecraftClient client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || client.world == null || client.options.hudHidden) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();

        if (Module.WATERMARK.on) {
            var handler = client.getNetworkHandler();
            var entry = handler == null ? null : handler.getPlayerListEntry(player.getUuid());
            String text = "Frost  |  " + (entry == null ? 0 : entry.getLatency()) + " ms  |  "
                    + client.getCurrentFps() + " FPS";
            int w = client.textRenderer.getWidth(text) + 16;
            panel(c, sw / 2 - w / 2, 24, w, 16);
            c.drawText(client.textRenderer, text, sw / 2 - w / 2 + 8, 28, WHITE, false);
        }
        if (Module.ARMOR.on) {
            int y = sh / 2 - 36;
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                c.drawItem(stack, sw - 46, y);
                if (stack.isDamageable()) {
                    String left = String.valueOf(stack.getMaxDamage() - stack.getDamage());
                    c.drawText(client.textRenderer, left, sw - 26, y + 5, WHITE, true);
                }
                y += 18;
            }
        }

        List<String> lines = new ArrayList<>();
        if (Module.EFFECTS.on) {
            for (StatusEffectInstance e : player.getStatusEffects()) {
                if (e.getDuration() < 0) continue;
                int seconds = e.getDuration() / 20;
                lines.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1)
                        + "  " + seconds / 60 + ":" + String.format("%02d", seconds % 60));
            }
        }
        if (Module.SATURATION.on) {
            lines.add(String.format("Food %d  Saturation %.1f",
                    player.getHungerManager().getFoodLevel(), player.getHungerManager().getSaturationLevel()));
        }
        list(c, client, 6, 6, lines);

        if (Module.HOTKEYS.on) {
            list(c, client, 6, sh / 2, List.of("RShift  Menu", "C  Zoom", "G  gg", "H  hello"));
        }
        if (Module.COOLDOWNS.on) {
            int x = sw / 2 + 100;
            for (int i = 0; i < 9; i++) {
                ItemStack stack = player.getInventory().getStack(i);
                if (stack.isEmpty()) continue;
                float progress = player.getItemCooldownManager().getCooldownProgress(stack, 0f);
                if (progress <= 0) continue;
                panel(c, x, sh - 44, 22, 34);
                c.drawItem(stack, x + 3, sh - 41);
                c.drawText(client.textRenderer, Math.round(progress * 100) + "%", x + 2, sh - 21, WHITE, false);
                x += 24;
            }
        }
        LivingEntity target = client.targetedEntity instanceof LivingEntity living ? living : Effects3D.target;
        if (Module.TARGET_HUD.on && target != null) {
            int x = sw / 2 + 16, y = sh / 2 + 16;
            panel(c, x, y, 120, 34);
            c.drawText(client.textRenderer, target.getName().getString(), x + 7, y + 6, WHITE, false);
            float part = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
            Draw.round(c, x + 7, y + 20, 106, 7, 3, 0xFF48484E);
            if (part > 0) Draw.round(c, x + 7, y + 20, Math.max(4, Math.round(106 * part)), 7, 3, 0xFF30D158);
        }
        if (Module.CROSSHAIR.on && client.options.getPerspective().isFirstPerson()) {
            int x = sw / 2, y = sh / 2;
            c.fill(x - 6, y, x - 2, y + 1, 0xFF55FFFF);
            c.fill(x + 3, y, x + 7, y + 1, 0xFF55FFFF);
            c.fill(x, y - 6, x + 1, y - 2, 0xFF55FFFF);
            c.fill(x, y + 3, x + 1, y + 7, 0xFF55FFFF);
        }
    }

    private static void panel(DrawContext c, int x, int y, int w, int h) {
        Draw.round(c, x, y, w, h, 6, BG);
    }

    private static void list(DrawContext c, MinecraftClient client, int x, int y, List<String> lines) {
        if (lines.isEmpty()) return;
        int w = 0;
        for (String line : lines) w = Math.max(w, client.textRenderer.getWidth(line));
        panel(c, x, y, w + 14, lines.size() * 11 + 8);
        for (int i = 0; i < lines.size(); i++) {
            c.drawText(client.textRenderer, lines.get(i), x + 7, y + 5 + i * 11, WHITE, false);
        }
    }
}
