package frost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class FrostClient implements ClientModInitializer {
    public static boolean fullbright, armorHud = true, crosshair, nightTime;
    private static KeyBinding menuKey, zoomKey;
    private static boolean gaveNightVision;

    public static boolean zooming() {
        return zoomKey != null && zoomKey.isPressed();
    }

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Frost: menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Frost Visual"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Frost: zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "Frost Visual"));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register((context, tickCounter) -> drawHud(context));
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            client.setScreen(new FrostScreen());
        }
        if (client.player == null || client.world == null) {
            gaveNightVision = false;
            return;
        }
        // Fullbright: client-side night vision, a real effect from the server is left alone
        if (fullbright && (gaveNightVision || !client.player.hasStatusEffect(StatusEffects.NIGHT_VISION))) {
            client.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
            gaveNightVision = true;
        } else if (!fullbright && gaveNightVision) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveNightVision = false;
        }
        // Time Changer: visible only to this player
        if (nightTime) {
            client.world.getLevelProperties().setTimeOfDay(18000L);
        }
    }

    private void drawHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        if (armorHud) {
            int y = 10;
            for (EquipmentSlot slot : new EquipmentSlot[]{
                    EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = client.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                context.drawItem(stack, 10, y);
                if (stack.isDamageable()) {
                    int left = stack.getMaxDamage() - stack.getDamage();
                    context.drawTextWithShadow(client.textRenderer, String.valueOf(left), 30, y + 4, 0xFFFFFFFF);
                }
                y += 18;
            }
        }
        if (crosshair) {
            int x = context.getScaledWindowWidth() / 2;
            int y = context.getScaledWindowHeight() / 2;
            context.fill(x - 1, y - 1, x + 1, y + 1, 0xFF55FFFF);
        }
    }
}
