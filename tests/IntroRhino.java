import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.type.TypeInfo;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** java -cp <pinned rhino.jar> tests/IntroRhino.java
 * Real scripts and Java callback dispatch. FTB, player state and commands are fixtures.
 */
public class IntroRhino {
    public interface Pre {
        Bus EVENT = new Bus();
        boolean onClaim(Reward reward, Player player);
    }
    public static class Bus {
        Pre handler;
        public void register(Object listener) { handler = (Pre)listener; }
    }
    public static class Player {
        Set<String> checks = new HashSet<>();
        boolean diamond, full, creative, graduated;
        public boolean isAdvancementDone(String key) { return diamond && key.equals("minecraft:story/mine_diamond"); }
        public boolean isCreative() { return creative; }
        public boolean isSpectator() { return false; }
        public Player getInventory() { return this; }
        public int getFreeSlot() { return full ? -1 : 0; }
        public void tell(String s) {}
    }
    public static class Bridge {
        public static boolean isNewbie(Player player) { return !player.graduated && player.checks.size() < 2; }
        public static boolean pass() { return true; }
        public static boolean interruptFalse() { return false; }
        public static Object cast(Context cx, Class<?> type, Object callback) {
            return cx.jsToJava(callback, TypeInfo.of(type));
        }
    }
    public record Reward(String id) {
        public String getCodeString() { return id; }
        public boolean hasTag(String tag) { return !id.equals("xp") && tag.equals("tmm_skip"); }
    }
    public static class Completion {
        public final Completion event = this;
        Player player;
        String id;
        public Completion getData() { return this; }
        public Completion getObject() { return this; }
        public Player getPlayer() { return player; }
        public Collection<Reward> getRewards() {
            return Collections.unmodifiableList(List.of(new Reward("xp"), new Reward(id)));
        }
        public void claimReward(Player who, Reward reward, boolean all) {
            if (who != player || all || !id.equals(reward.id())) throw new AssertionError("wrong claim");
            who.checks.add(id);
        }
    }
    static void require(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) throws Exception {
        Context cx = new ContextFactory().enter();
        var scope = cx.initStandardObjects();
        cx.addToScope(scope, "Pre", cx.wrapJavaClass(scope, Pre.class));
        cx.addToScope(scope, "Bridge", cx.wrapJavaClass(scope, Bridge.class));
        cx.evaluateString(scope, """
            var Java = { cast: Bridge.cast, loadClass: function(id) {
                return id.endsWith('$Pre') ? Pre : Bridge
            }};
            var handlers = {};
            var FTBQuestsEvents = { completed: function(id, fn) {handlers[id] = fn} };
            """, "fixture", 1, null);
        for (String file : List.of("startup_scripts/intro_graduation.js", "server_scripts/intro_skip.js"))
            cx.evaluateString(scope, Files.readString(Path.of("kubejs",file)), file, 1, null);
        var event = new Completion();
        cx.addToScope(scope, "completion", event);
        Reward graduate = new Reward("544D709000100001"), house = new Reward("544D7A1000000001");
        Reward ring = new Reward("544D701000100003"), hardXp = new Reward("544DE11900000003");
        Pre handler = Pre.EVENT.handler;
        var a = new Player();
        var b = new Player();
        require(handler.onClaim(new Reward("other"),a));
        require(handler.onClaim(new Reward("544D701000100002"),a));
        require(!handler.onClaim(ring,a) && !handler.onClaim(hardXp,a));
        require(!handler.onClaim(graduate,a) && !handler.onClaim(house,a));
        for (int i = 0; i < 4; i++) {
            event.id = (i == 0 || i == 3) ? "544D820100000009" : "544D82010000000A";
            event.player = (i == 0 || i == 2) ? a : b;
            cx.evaluateString(scope, "handlers['"+event.id+"'](completion)", "check", 1, null);
            require(a.checks.size() == (i >= 2 ? 2 : 1));
            require(b.checks.size() == (i == 3 ? 2 : i == 0 ? 0 : 1));
            require(handler.onClaim(house,a) == (i >= 2));
            require(handler.onClaim(house,b) == (i == 3));
            require(handler.onClaim(ring,a) == (i >= 2) && handler.onClaim(hardXp,a) == (i >= 2));
            require(handler.onClaim(ring,b) == (i == 3) && handler.onClaim(hardXp,b) == (i == 3));
        }
        a.full = true;
        b.creative = true;
        require(!handler.onClaim(house,a) && !handler.onClaim(house,b));
        var c = new Player();
        c.diamond = true;
        require(handler.onClaim(graduate,c) && !handler.onClaim(house,c));
        require(!handler.onClaim(ring,c) && !handler.onClaim(hardXp,c));
        c.graduated = true;
        require(handler.onClaim(ring,c) && handler.onClaim(hardXp,c));
        var returning = new Player();
        returning.graduated = true;
        require(handler.onClaim(ring,returning) && handler.onClaim(hardXp,returning));
        System.out.println("PASS: both orders, personal confirmations, tag filter, diamond, house and Hard Mode guards");
    }
}
