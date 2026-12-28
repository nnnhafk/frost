package frost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class FrostClient implements ClientModInitializer {
    private static KeyBinding menuKey, zoomKey, ggKey, helloKey;
    private static boolean gaveNightVision;
    private static float zoom;
    private static long lastFrame = System.nanoTime();
    private static int oldView, oldSimulation, phraseCooldown;
    private static boolean oldShadows, boosted;

    /** Called every frame by the mixin: eases the zoom in and out. */
    public static float zoomFov(float fov) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - lastFrame) / 1_000_000_000f * 10f);
        lastFrame = now;
        boolean held = Module.ZOOM.on && zoomKey != null && zoomKey.isPressed();
        zoom += ((held ? 1 : 0) - zoom) * step;
        float power = Module.ZOOM.style == 0 ? 2 : Module.ZOOM.style == 2 ? 8 : 4;
        return fov / (1 + (power - 1) * zoom);
    }

    static void fpsBoost(MinecraftClient client, boolean on) {
        var options = client.options;
        if (on && !boosted) {
            oldView = options.getViewDistance().getValue();
            oldSimulation = options.getSimulationDistance().getValue();
            oldShadows = options.getEntityShadows().getValue();
            options.getViewDistance().setValue(Math.min(oldView, 6));
            options.getSimulationDistance().setValue(Math.min(oldSimulation, 5));
            options.getEntityShadows().setValue(false);
            boosted = true;
        } else if (!on && boosted) {
            options.getViewDistance().setValue(oldView);
            options.getSimulationDistance().setValue(oldSimulation);
            options.getEntityShadows().setValue(oldShadows);
            boosted = false;
        }
    }

    private static KeyBinding key(String name, int code, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.frostvisual." + name, InputUtil.Type.KEYSYM, code, category));
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        Dummy.register();
        WorldRenderEvents.AFTER_ENTITIES.register(World3D::render);
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("frostvisual", "main"));
        menuKey = key("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        zoomKey = key("zoom", GLFW.GLFW_KEY_C, category);
        ggKey = key("gg", GLFW.GLFW_KEY_G, category);
        helloKey = key("hello", GLFW.GLFW_KEY_H, category);

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.of("frostvisual", "hud"), (context, counter) -> Hud.draw(context));
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                World3D.hit(MinecraftClient.getInstance(), living);
            }
            return ActionResult.PASS;
        });
    }

    private void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) client.setScreen(new FrostScreen());
        if (client.player == null || client.world == null) {
            gaveNightVision = false;
            return;
        }
        if (phraseCooldown > 0) phraseCooldown--;
        while (ggKey.wasPressed()) phrase(client, "gg");
        while (helloKey.wasPressed()) phrase(client, "Привет!");

        boolean light = Module.FULLBRIGHT.on;
        if (light && (gaveNightVision || !client.player.hasStatusEffect(StatusEffects.NIGHT_VISION))) {
            client.player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
            gaveNightVision = true;
        } else if (!light && gaveNightVision) {
            client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            gaveNightVision = false;
        }
        if (Module.NIGHT.on) client.world.setTime(client.world.getTime(), new long[]{18000L, 6000L, 12500L, 23000L}[Module.NIGHT.style], false);
        if (Module.FPS_BOOST.on && !boosted) fpsBoost(client, true);
        World3D.tick(client);
    }

    private static void phrase(MinecraftClient client, String text) {
        if (!Module.PHRASES.on || phraseCooldown > 0) return;
        client.player.networkHandler.sendChatMessage(text);
        phraseCooldown = 60; // no chat spam
    }
}
