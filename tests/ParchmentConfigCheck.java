// Offline actual HammerLib ConfiguredLib parser regression. No Minecraft boot.
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import org.zeith.hammerlib.util.configured.ConfigFile;
import org.zeith.hammerlib.util.configured.ConfiguredLib;

class ParchmentConfigCheck {
    static boolean effective(ConfigFile cfg) {
        return cfg.setupCategory("Gameplay")
            .getElement(ConfiguredLib.CATEGORY, "Parchment Fragment")
            .getElement(ConfiguredLib.BOOLEAN, "Do Generation")
            .withDefault(true).getValue();
    }

    static ConfigFile load(Path path) {
        var cfg = new ConfigFile(path.toFile());
        cfg.load().ifPresent(e -> { throw new IllegalStateException("Config read error: " + path, e); });
        return cfg;
    }

    public static void main(String[] args) throws Exception {
        Path supplied = Path.of(args[0]);
        String text = Files.readString(supplied);
        Path dir = Files.createTempDirectory("tmm-parchment-config");
        Path old = dir.resolve("old.cfg");
        Path corrected = dir.resolve("corrected.cfg");
        try {
            String broken = text.replace("C \"Gameplay\"={", "C Gameplay={");
            if (broken.equals(text)) throw new AssertionError("Expected quoted category in shipping config");
            Files.writeString(old, broken);
            if (!effective(load(old))) throw new AssertionError("Old malformed category should lose false and use native default true");
            Files.writeString(corrected, text);
            var parsed = load(corrected);
            if (effective(parsed)) throw new AssertionError("Corrected category failed to disable generation");
            parsed.save();
            if (effective(load(corrected))) throw new AssertionError("False failed native write/read round trip");
            System.out.println("PASS actual HammerLib parser: old syntax loses false; corrected syntax retains false after save/reload");
        } finally {
            Files.deleteIfExists(old);
            Files.deleteIfExists(corrected);
            Files.deleteIfExists(dir);
        }
    }
}
