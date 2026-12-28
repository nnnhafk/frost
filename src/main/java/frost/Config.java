package frost;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

final class Config {
    static final String[] THEMES = {"Фиолетовый", "Синий", "Розовый", "Зелёный", "Красный", "Белый"};
    private static final int[] COLORS = {0xB14CFF, 0x0A84FF, 0xFF4FA3, 0x30D158, 0xFF453A, 0xF2F2F7};
    static int theme;

    private Config() {}

    static int accent(int alpha) {
        return (alpha << 24) | COLORS[theme];
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("frostvisual.properties");
    }

    static void load() {
        Module.WATERMARK.on = Module.ARMOR.on = true;
        if (!Files.exists(file())) return;
        try (Reader in = Files.newBufferedReader(file())) {
            Properties p = new Properties();
            p.load(in);
            theme = number(p, "theme", 0, THEMES.length);
            for (Module m : Module.values()) {
                m.on = Boolean.parseBoolean(p.getProperty(m.name(), String.valueOf(m.on)));
                m.style = number(p, m.name() + ".style", 0, Math.max(1, m.styles.length));
                m.anim = m.on ? 1 : 0;
            }
            for (Dummy.Option o : Dummy.Option.values()) {
                o.index = number(p, "dummy." + o.name(), o.index, o.values.length);
            }
        } catch (Exception e) {
            System.err.println("Frost Visual: config not loaded: " + e);
        }
    }

    private static int number(Properties p, String key, int fallback, int size) {
        try {
            int n = Integer.parseInt(p.getProperty(key, String.valueOf(fallback)));
            return n >= 0 && n < size ? n : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static void save() {
        Properties p = new Properties();
        p.setProperty("theme", String.valueOf(theme));
        for (Module m : Module.values()) {
            p.setProperty(m.name(), String.valueOf(m.on));
            p.setProperty(m.name() + ".style", String.valueOf(m.style));
        }
        for (Dummy.Option o : Dummy.Option.values()) p.setProperty("dummy." + o.name(), String.valueOf(o.index));
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, "Frost Visual");
        } catch (Exception e) {
            System.err.println("Frost Visual: config not saved: " + e);
        }
    }
}
