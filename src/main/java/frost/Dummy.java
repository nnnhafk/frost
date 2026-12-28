package frost;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

/** Training dummy. Works only in the player's own single-player world, never on servers. */
final class Dummy {
    enum Option {
        MAIN("Правая рука", "Меч", "Топор", "Булава", "Пусто"),
        OFF("Левая рука", "Щит", "Тотем", "Пусто"),
        SHIELD("Щит поднят", "Да", "Нет"),
        ARMOR("Броня", "Незерит", "Алмаз", "Железо", "Нет"),
        HP("Здоровье манекена", "20", "40", "100", "200"),
        IMMORTAL("Бессмертный", "Да", "Нет"),
        MY_HP("Моё здоровье", "20", "40", "60", "100");

        final String title;
        final String[] values;
        int index;

        Option(String title, String... values) {
            this.title = title;
            this.values = values;
        }

        String value() { return values[index]; }
    }

    private static LivingEntity dummy;

    private Dummy() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (dummy == null || !dummy.isAlive()) return;
            if (Option.IMMORTAL.index == 0) dummy.setHealth(dummy.getMaxHealth());
            boolean raise = Option.SHIELD.index == 0 && Option.OFF.index == 0;
            if (raise && !dummy.isUsingItem()) dummy.setCurrentHand(Hand.OFF_HAND);
            if (!raise && dummy.isUsingItem()) dummy.clearActiveItem();
        });
        // do not leave the dummy in the saved world
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> remove());
    }

    private static void remove() {
        if (dummy != null) dummy.discard();
        dummy = null;
    }

    static boolean allowed(MinecraftClient client) {
        return client.isIntegratedServerRunning() && client.getServer() != null && client.world != null;
    }

    /** spawn=true puts a new dummy in front of the player, false only removes it. */
    static void place(MinecraftClient client, boolean spawn) {
        if (!allowed(client)) {
            client.player.sendMessage(Text.literal("Манекен работает только в одиночном мире"), true);
            return;
        }
        var server = client.getServer();
        var key = client.world.getRegistryKey();
        double yaw = Math.toRadians(client.player.getYaw());
        double x = client.player.getX() - Math.sin(yaw) * 3, y = client.player.getY();
        double z = client.player.getZ() + Math.cos(yaw) * 3;
        float facing = client.player.getYaw() + 180;
        server.execute(() -> {
            remove();
            ServerWorld world = server.getWorld(key);
            if (!spawn || world == null) return;
            LivingEntity e = EntityType.MANNEQUIN.create(world, SpawnReason.COMMAND);
            if (e == null) return;
            e.refreshPositionAndAngles(x, y, z, facing, 0);
            e.setHeadYaw(facing);
            e.setBodyYaw(facing);
            dummy = e;
            equip();
            world.spawnEntity(e);
        });
    }

    /** Applies the chosen options to the dummy and to the player. */
    static void apply(MinecraftClient client) {
        if (!allowed(client)) return;
        var server = client.getServer();
        var id = client.player.getUuid();
        double myHp = Double.parseDouble(Option.MY_HP.value());
        server.execute(() -> {
            var player = server.getPlayerManager().getPlayer(id);
            if (player != null) {
                var max = player.getAttributeInstance(EntityAttributes.MAX_HEALTH);
                if (max != null) max.setBaseValue(myHp);
                player.setHealth((float) myHp);
            }
            if (dummy != null) equip();
        });
    }

    private static void equip() {
        Item main = switch (Option.MAIN.index) {
            case 0 -> Items.NETHERITE_SWORD;
            case 1 -> Items.NETHERITE_AXE;
            case 2 -> Items.MACE;
            default -> Items.AIR;
        };
        Item off = switch (Option.OFF.index) {
            case 0 -> Items.SHIELD;
            case 1 -> Items.TOTEM_OF_UNDYING;
            default -> Items.AIR;
        };
        Item[] armor = switch (Option.ARMOR.index) {
            case 0 -> new Item[]{Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
            case 1 -> new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
            case 2 -> new Item[]{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};
            default -> new Item[]{Items.AIR, Items.AIR, Items.AIR, Items.AIR};
        };
        dummy.clearActiveItem();
        dummy.equipStack(EquipmentSlot.MAINHAND, new ItemStack(main));
        dummy.equipStack(EquipmentSlot.OFFHAND, new ItemStack(off));
        dummy.equipStack(EquipmentSlot.HEAD, new ItemStack(armor[0]));
        dummy.equipStack(EquipmentSlot.CHEST, new ItemStack(armor[1]));
        dummy.equipStack(EquipmentSlot.LEGS, new ItemStack(armor[2]));
        dummy.equipStack(EquipmentSlot.FEET, new ItemStack(armor[3]));
        var max = dummy.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(Double.parseDouble(Option.HP.value()));
        dummy.setHealth(dummy.getMaxHealth());
    }
}
