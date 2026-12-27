package frost;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public enum Module {
    FULLBRIGHT("Fullbright", 0), ZOOM("Zoom (C)", 0), NIGHT("Time Changer", 0), HIT_SOUND("Hit Sound", 0),
    HIT_BUBBLE("Hit Bubble", 0), HIT_PARTICLES("Hit Particles", 0), WORLD_PARTICLES("World Particles", 0),
    TARGET_ESP("Target ESP", 0),
    WATERMARK("Watermark", 1), ARMOR("Armor HUD", 1), EFFECTS("Effects HUD", 1), SATURATION("Saturation HUD", 1),
    COOLDOWNS("Cooldowns HUD", 1), TARGET_HUD("Target HUD", 1), HOTKEYS("Hotkeys", 1), CROSSHAIR("Crosshair", 1),
    CHINA_HAT("China Hat", 2), JUMP_CIRCLES("Jump Circles", 2), NIMBUS("Nimbus", 2),
    PHRASES("Quick Phrases", 3), FPS_BOOST("FPS Boost", 3);

    public final String title;
    public final int tab;
    public boolean on;
    float anim; // 0..1, switch animation

    Module(String title, int tab) {
        this.title = title;
        this.tab = tab;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("frostvisual.properties");
    }

    static void load() {
        WATERMARK.on = ARMOR.on = true;
        if (!Files.exists(file())) return;
        try (Reader in = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(in);
            for (Module m : values()) {
                m.on = Boolean.parseBoolean(p.getProperty(m.name(), String.valueOf(m.on)));
                m.anim = m.on ? 1 : 0;
            }
        } catch (Exception e) {
            System.err.println("Frost Visual: config not loaded: " + e);
        }
    }

    static void save() {
        Properties p = new Properties();
        for (Module m : values()) p.setProperty(m.name(), String.valueOf(m.on));
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, "Frost Visual");
        } catch (Exception e) {
            System.err.println("Frost Visual: config not saved: " + e);
        }
    }
}
