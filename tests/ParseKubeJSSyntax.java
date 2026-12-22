import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Parser;
import dev.latvian.mods.rhino.ScriptableObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

/** Parse every file, then load each KubeJS phase and exercise its callbacks offline. */
class ParseKubeJSSyntax {
    public static void main(String[] paths) throws Exception {
        Context context = new ContextFactory().enter();
        int failures = 0;
        var scopes = new LinkedHashMap<String, ScriptableObject>();
        String fixture = Files.readString(Path.of("tests/rhino/handlers.js"));
        for (String path : paths) {
            String name = Path.of("kubejs").toAbsolutePath().relativize(Path.of(path).toAbsolutePath())
                    .toString().replace('\\', '/');
            String phase = name.split("/", 2)[0];
            var scope = scopes.computeIfAbsent(phase, key -> {
                var globals = context.initStandardObjects();
                context.evaluateString(globals, fixture, "handlers.js", 1, null);
                return globals;
            });
            try {
                String source = Files.readString(Path.of(path));
                new Parser(context).parse(source, name, 1);
                scope.put(context, "fixturePath", scope, name);
                context.evaluateString(scope, source, name, 1, null);
            } catch (RuntimeException failure) {
                failures++;
                System.err.println("FAIL Rhino load: " + name + " — " + failure);
            }
        }
        for (String required : new String[]{"startup_scripts", "server_scripts"}) {
            if (!scopes.containsKey(required)) throw new AssertionError("Missing phase: " + required);
        }
        for (var phase : scopes.entrySet()) {
            try {
                var count = context.evaluateString(phase.getValue(), "exerciseHandlers()", "callback tests", 1, null);
                System.out.println(phase.getKey() + " callbacks exercised: " + context.toString(count));
            } catch (RuntimeException failure) {
                failures++;
                System.err.println("FAIL Rhino callbacks: " + phase.getKey() + " — " + failure);
            }
        }
        if (failures != 0) throw new AssertionError("Pinned Rhino failures: " + failures);
        System.out.println("PASS pinned Rhino parse and callbacks: " + paths.length + " script(s), simulated APIs");
    }
}
