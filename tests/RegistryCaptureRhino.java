import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Scriptable;
import java.nio.file.Files;
import java.nio.file.Path;

/** Executes fixtures in the actual pinned Rhino engine; no Minecraft classes/process. */
class RegistryCaptureRhino {
    public static void main(String[] paths) throws Exception {
        Context context = new ContextFactory().enter();
        Scriptable scope = context.initSafeStandardObjects();
        String broken = "(function(){try{function queue(x){return x;}return [1].map(x=>queue(x))[0];}catch(e){return String(e);}})()";
        System.out.println("Block function witness: " + context.evaluateString(scope, broken, "block-scope-witness", 1, null));
        for (String path : paths) {
            context.evaluateString(scope, Files.readString(Path.of(path)), path, 1, null);
            System.out.println("PASS Rhino execution: " + path);
        }
    }
}
