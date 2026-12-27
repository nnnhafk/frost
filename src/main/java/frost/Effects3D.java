package frost;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;

/** Everything made of particles. Particles are hidden by walls, so nothing is seen through blocks. */
final class Effects3D {
    private static final DustParticleEffect PINK = new DustParticleEffect(0xC864FF, 0.6f);
    private static final DustParticleEffect RED = new DustParticleEffect(0xFF453A, 0.7f);
    static LivingEntity target;
    private static int targetTicks, age;
    private static boolean wasOnGround = true;

    private Effects3D() {}

    static void hit(MinecraftClient client, LivingEntity e) {
        target = e;
        targetTicks = 100;
        double y = e.getY() + e.getHeight() / 2;
        if (Module.HIT_SOUND.on) client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.6f);
        if (Module.HIT_PARTICLES.on) burst(client, ParticleTypes.END_ROD, e.getX(), y, e.getZ(), 10, 0.15);
        if (Module.HIT_BUBBLE.on) burst(client, ParticleTypes.BUBBLE_POP, e.getX(), y, e.getZ(), 20, 0.08);
    }

    private static void burst(MinecraftClient client, ParticleEffect p, double x, double y, double z,
                              int count, double speed) {
        for (int i = 0; i < count; i++) {
            client.world.addParticleClient(p, x, y, z,
                    (Math.random() - 0.5) * speed * 2, (Math.random() - 0.5) * speed * 2,
                    (Math.random() - 0.5) * speed * 2);
        }
    }

    private static void ring(MinecraftClient client, ParticleEffect p, double x, double y, double z,
                             double radius, int points, double spin) {
        for (int i = 0; i < points; i++) {
            double a = spin + Math.PI * 2 * i / points;
            client.world.addParticleClient(p, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0, 0);
        }
    }

    static void tick(MinecraftClient client) {
        age++;
        var player = client.player;
        if (targetTicks > 0) targetTicks--;
        if (target != null && (targetTicks == 0 || !target.isAlive() || target.getEntityWorld() != client.world)) {
            target = null;
        }
        double x = player.getX(), y = player.getY(), z = player.getZ();
        boolean thirdPerson = !client.options.getPerspective().isFirstPerson();

        if (Module.TARGET_ESP.on && target != null && player.canSee(target)) {
            double h = target.getHeight() * (0.5 + 0.4 * Math.sin(age * 0.2));
            ring(client, RED, target.getX(), target.getY() + h, target.getZ(), 0.6, 4, age * 0.25);
        }
        if (Module.CHINA_HAT.on && thirdPerson && age % 3 == 0) {
            double head = y + player.getHeight() + 0.05;
            for (int level = 0; level < 4; level++) {
                ring(client, PINK, x, head + level * 0.09, z, 0.55 - level * 0.16, 14 - level * 3, 0);
            }
        }
        if (Module.NIMBUS.on && thirdPerson) {
            ring(client, ParticleTypes.END_ROD, x, y + player.getHeight() + 0.45, z, 0.35, 1, age * 0.4);
        }
        boolean onGround = player.isOnGround();
        if (Module.JUMP_CIRCLES.on && wasOnGround && !onGround && player.getVelocity().y > 0) {
            ring(client, PINK, x, y + 0.05, z, 0.8, 32, 0);
        }
        wasOnGround = onGround;
        if (Module.WORLD_PARTICLES.on && age % 2 == 0) {
            client.world.addParticleClient(ParticleTypes.END_ROD,
                    x + (Math.random() - 0.5) * 16, y + Math.random() * 6, z + (Math.random() - 0.5) * 16,
                    0, 0.01, 0);
        }
    }
}
