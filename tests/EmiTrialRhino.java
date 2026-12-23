import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaClass;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

/** Run client callbacks in the pack's Rhino with real Java collections and predicate conversion. */
class EmiTrialRhino {
    public static final class Registry {
        public static Predicate<Object> filter;
        public void removeRecipes(Predicate<Object> predicate) { filter = predicate; }
        public void removeRecipes(String unused) { throw new AssertionError("Wrong overload"); }
    }

    public static void main(String[] args) throws Exception {
        var script = Files.readString(Path.of("scripts/qa-surveys/client_scripts/tmm_emi_trial.js"));
        var fixture = Files.readString(Path.of("tests/emi_trial_fixture.js"));
        for (String profile : new String[]{"stock", "jemi", "tmrv", "guarded"}) {
            Registry.filter = null;
            var cx = new ContextFactory().enter();
            var scope = cx.initStandardObjects();
            for (var cls : new Class<?>[]{HashSet.class, AtomicReference.class, Registry.class}) {
                scope.put(cx, cls.getSimpleName(), scope, new NativeJavaClass(cx, scope, cls));
            }
            scope.put(cx, "profile", scope, profile);
            cx.evaluateString(scope, fixture, "fixture", 1, null);
            cx.evaluateString(scope, script, "trial", 1, null);
            cx.evaluateString(scope, "exercise()", "assertions", 1, null);
            System.out.println("PASS Rhino EMI fixture " + profile);
        }
    }
}
