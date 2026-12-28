package frost;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Real geometry instead of particles. The layer is depth tested, so walls hide it. */
final class World3D {
    private record Wave(Vec3d pos, long born, boolean sphere, boolean jump) {}

    private static final List<Wave> waves = new ArrayList<>();
    static LivingEntity target;
    private static long targetUntil;
    private static boolean wasOnGround = true;

    private static VertexConsumer buffer;
    private static MatrixStack.Entry entry;
    private static Vec3d camera;

    private World3D() {}

    static void hit(MinecraftClient client, LivingEntity e) {
        target = e;
        long now = System.currentTimeMillis();
        targetUntil = now + 5000;
        if (Module.HIT_SOUND.on) {
            var sound = switch (Module.HIT_SOUND.style) {
                case 1 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
                case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
                default -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            };
            client.player.playSound(sound, 0.6f, 1.5f);
        }
        Vec3d at = new Vec3d(e.getX(), e.getY(), e.getZ());
        if (Module.HIT_WAVE.on) waves.add(new Wave(at.add(0, 0.05, 0), now, false, false));
        if (Module.HIT_BUBBLE.on) waves.add(new Wave(at.add(0, e.getHeight() / 2, 0), now, true, false));
    }

    static void tick(MinecraftClient client) {
        var player = client.player;
        if (target != null && (System.currentTimeMillis() > targetUntil || !target.isAlive()
                || target.getEntityWorld() != client.world)) {
            target = null;
        }
        boolean onGround = player.isOnGround();
        if (Module.JUMP_CIRCLES.on && wasOnGround && !onGround && player.getVelocity().y > 0) {
            waves.add(new Wave(new Vec3d(player.getX(), player.getY() + 0.05, player.getZ()),
                    System.currentTimeMillis(), false, true));
        }
        wasOnGround = onGround;
    }

    static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || client.world == null) return;
        buffer = context.consumers().getBuffer(RenderLayers.debugQuads());
        entry = context.matrices().peek();
        camera = context.worldState().cameraRenderState.pos;

        long now = System.currentTimeMillis();
        double time = (now % 1_000_000L) / 1000.0;
        float partial = client.getRenderTickCounter().getTickProgress(false);

        waves.removeIf(w -> now - w.born > 700);
        for (Wave w : waves) {
            double age = (now - w.born) / 700.0;
            int alpha = (int) (200 * (1 - age));
            if (w.sphere) {
                double r = 0.3 + age;
                sphere(w.pos, r, alpha);
                if (Module.HIT_BUBBLE.style == 1) sphere(w.pos, r * 0.6, alpha);
            } else {
                double r = 0.3 + age * 1.5;
                if (w.jump && Module.JUMP_CIRCLES.style == 2) ring(w.pos, 0, r, alpha / 2);
                else ring(w.pos, r - 0.1, r, alpha);
                if (w.jump && Module.JUMP_CIRCLES.style == 1) ring(w.pos, r * 0.6 - 0.06, r * 0.6, alpha);
                if (!w.jump && Module.HIT_WAVE.style == 1) {
                    ring(w.pos, r * 0.65 - 0.06, r * 0.65, alpha);
                    ring(w.pos, r * 0.3 - 0.05, r * 0.3, alpha);
                }
            }
        }

        if (Module.TARGET_ESP.on && target != null && player.canSee(target)) {
            targetMarker(target.getLerpedPos(partial), target.getHeight(), time);
        }
        Vec3d me = player.getLerpedPos(partial);
        boolean third = !client.options.getPerspective().isFirstPerson();
        if (Module.CHINA_HAT.on && third) {
            double radius = Module.CHINA_HAT.style == 1 ? 0.85 : 0.6;
            double height = Module.CHINA_HAT.style == 2 ? 0.55 : 0.3;
            double base = player.getHeight() + 0.02;
            cone(me.add(0, base, 0), radius, height);
        }
        if (Module.NIMBUS.on && third) {
            Vec3d top = me.add(0, player.getHeight() + 0.45 + Math.sin(time * 2) * 0.04, 0);
            ring(top, 0.27, Module.NIMBUS.style == 1 ? 0.45 : 0.34, 220);
            if (Module.NIMBUS.style == 2) ring(top.add(0, 0.12, 0), 0.18, 0.23, 180);
        }
        if (Module.SHAPES.on) {
            Vec3d center = new Vec3d(Math.floor(me.x / 8) * 8, me.y, Math.floor(me.z / 8) * 8);
            for (int i = 0; i < 24; i++) {
                double x = center.x + (i * 37 % 23) - 7, z = center.z + (i * 53 % 29) - 10;
                double y = center.y + 1 + (i * 17 % 7) * 0.5 + Math.sin(time + i) * 0.3;
                Vec3d p = new Vec3d(x, y, z);
                if (Module.SHAPES.style == 0) crystal(p, 0.08, 0.18, time + i, 150);
                else box(p, 0.08, 150);
            }
        }
    }

    private static void targetMarker(Vec3d feet, double height, double time) {
        Vec3d mid = feet.add(0, height * 0.6, 0);
        switch (Module.TARGET_ESP.style) {
            case 0 -> { // four glowing corners turned to the camera
                Vec3d look = camera.subtract(mid).normalize();
                Vec3d side = new Vec3d(-look.z, 0, look.x).normalize();
                Vec3d up = look.crossProduct(side).normalize();
                Vec3d center = mid.add(look.multiply(0.45));
                double angle = time * 1.5, size = 0.42 + Math.sin(time * 4) * 0.04;
                Vec3d a = side.multiply(Math.cos(angle)).add(up.multiply(Math.sin(angle)));
                Vec3d b = side.multiply(-Math.sin(angle)).add(up.multiply(Math.cos(angle)));
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        for (int layer = 0; layer < 2; layer++) {
                            double t = layer == 0 ? 0.11 : 0.06;
                            int color = Config.accent(layer == 0 ? 80 : 240);
                            Vec3d corner = center.add(a.multiply(sx * size)).add(b.multiply(sy * size));
                            bar(corner, a.multiply(-sx * 0.25), b.multiply(-sy * t), color);
                            bar(corner, b.multiply(-sy * 0.25), a.multiply(-sx * t), color);
                        }
                    }
                }
            }
            case 1 -> {
                double y = height * (0.5 + 0.45 * Math.sin(time * 3));
                ring(feet.add(0, y, 0), 0.55, 0.65, 230);
                ring(feet.add(0, y - Math.cos(time * 3) * 0.15, 0), 0.57, 0.63, 90);
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) {
                    double a = time * 2.5 + i * Math.PI * 2 / 3;
                    crystal(mid.add(Math.cos(a) * 0.75, Math.sin(a * 2) * 0.25, Math.sin(a) * 0.75),
                            0.09, 0.17, time * 4, 230);
                }
            }
            default -> {
                for (int i = 0; i < 4; i++) {
                    double x = (i & 1) == 0 ? -0.45 : 0.45, z = (i & 2) == 0 ? -0.45 : 0.45;
                    bar(feet.add(x, 0, z), new Vec3d(0, height, 0), new Vec3d(0.03, 0, 0), Config.accent(220));
                }
                ring(feet.add(0, 0.03, 0), 0.55, 0.62, 200);
                ring(feet.add(0, height, 0), 0.55, 0.62, 200);
            }
        }
    }

    private static void vertex(Vec3d p, int color) {
        buffer.vertex(entry, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                .color(color);
    }

    private static void quad(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int color) {
        vertex(a, color);
        vertex(b, color);
        vertex(c, color);
        vertex(d, color);
    }

    private static void bar(Vec3d start, Vec3d along, Vec3d across, int color) {
        quad(start, start.add(along), start.add(along).add(across), start.add(across), color);
    }

    private static Vec3d circle(Vec3d c, double r, int i, int n) {
        double a = Math.PI * 2 * i / n;
        return c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private static void ring(Vec3d c, double inner, double outer, int alpha) {
        int color = Config.accent(Math.max(0, Math.min(255, alpha)));
        for (int i = 0; i < 40; i++) {
            quad(circle(c, inner, i, 40), circle(c, outer, i, 40),
                    circle(c, outer, i + 1, 40), circle(c, inner, i + 1, 40), color);
        }
    }

    private static void sphere(Vec3d c, double r, int alpha) {
        int color = Config.accent(Math.max(0, alpha / 3));
        for (int j = -4; j < 4; j++) {
            double a = j * Math.PI / 8, b = (j + 1) * Math.PI / 8;
            Vec3d low = c.add(0, Math.sin(a) * r, 0), high = c.add(0, Math.sin(b) * r, 0);
            for (int i = 0; i < 20; i++) {
                quad(circle(low, Math.cos(a) * r, i, 20), circle(low, Math.cos(a) * r, i + 1, 20),
                        circle(high, Math.cos(b) * r, i + 1, 20), circle(high, Math.cos(b) * r, i, 20), color);
            }
        }
    }

    private static void cone(Vec3d base, double r, double height) {
        Vec3d tip = base.add(0, height, 0);
        for (int i = 0; i < 40; i++) {
            Vec3d a = circle(base, r, i, 40), b = circle(base, r, i + 1, 40);
            quad(tip, a, b, tip, Config.accent(i % 2 == 0 ? 150 : 130));
        }
        ring(base, r - 0.04, r, 255);
    }

    private static void crystal(Vec3d c, double r, double h, double spin, int alpha) {
        Vec3d top = c.add(0, h, 0), bottom = c.add(0, -h, 0);
        for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2, b = a + Math.PI / 2;
            Vec3d p = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Vec3d q = c.add(Math.cos(b) * r, 0, Math.sin(b) * r);
            int color = Config.accent(i % 2 == 0 ? alpha : alpha * 2 / 3);
            quad(top, p, q, top, color);
            quad(bottom, q, p, bottom, color);
        }
    }

    private static void box(Vec3d c, double s, int alpha) {
        Vec3d[] v = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            v[i] = c.add((i & 1) == 0 ? -s : s, (i & 2) == 0 ? -s : s, (i & 4) == 0 ? -s : s);
        }
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        for (int f = 0; f < 6; f++) {
            quad(v[faces[f][0]], v[faces[f][1]], v[faces[f][2]], v[faces[f][3]], Config.accent(alpha - f * 12));
        }
    }
}
