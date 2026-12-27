
package dev.cergif.skins;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    public static boolean sky = false;
    public static boolean grass = false;
    public static boolean textureOptimizer = false;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cergif-skins.properties");

    public static void load() {
        Properties p = new Properties();
        File file = FILE.toFile();
        if (!file.isFile()) return;
        try (InputStream in = new FileInputStream(file)) {
            p.load(in);
            sky = Boolean.parseBoolean(p.getProperty("sky", "false"));
            grass = Boolean.parseBoolean(p.getProperty("grass", "false"));
            textureOptimizer = Boolean.parseBoolean(p.getProperty("textureOptimizer", "false"));
        } catch (IOException e) {
            System.err.println("[Cergif Skins] Не удалось прочитать конфиг: " + e.getMessage());
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("sky", Boolean.toString(sky));
        p.setProperty("grass", Boolean.toString(grass));
        p.setProperty("textureOptimizer", Boolean.toString(textureOptimizer));
        File file = FILE.toFile();
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Не удалось создать папку config");
            }
            try (OutputStream out = new FileOutputStream(file)) {
                p.store(out, "Cergif Skins 1.16.5 settings");
            }
        } catch (IOException e) {
            System.err.println("[Cergif Skins] Не удалось сохранить конфиг: " + e.getMessage());
        }
    }
    private Config() {}
}
