import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.nio.file.Files;
import java.nio.file.Path;

/** Run registration and nonempty simulated chest rolls on the pinned Rhino binary. */
class ReactiveRhinoRegistration {
    // Inherited Object.equals is not a callable method on these Rhino wrappers.
    public record Location(String id) {
        @Override public String toString() { return id; }
    }
    public static final class Item {
        private final String id;
        Item(String id) { this.id = id; }
        @Override public String toString() { return id; }
    }
    public static final class Providers {
        private final Item book = new Item("minecraft:enchanted_book");
        public Item book() { return book; }
        public Item ordinary() { return new Item("primalmagick:static_book"); }
        public Location location(String id) { return new Location(id); }
    }
    private static final String STUBS = """
        var registrations = 0, loads = 0, actions = 0;
        var ars = true, lootjs = true;
        var Platform = { isLoaded: function(id) {
            return id === 'ars_nouveau' ? ars : id === 'lootjs' && lootjs;
        }};
        var roll, errors = [], console = { error: e => errors.push(String(e)) };
        function Mutable(original) {
            this.entries = original.entries.slice()
            this.set = (holder, level) => {
                this.entries = this.entries.filter(h => h !== holder)
                if (level) this.entries.push(holder)
            }
            this.toImmutable = () => stored(this.entries)
        }
        var Java = { loadClass: function(id) {
            loads++;
            if (id.endsWith('ItemEnchantments$Mutable')) return Mutable
            if (id.endsWith('.Items')) return {ENCHANTED_BOOK: providers.book()}
            if (id.endsWith('BuiltInRegistries')) return {DATA_COMPONENT_TYPE: {get: () => 'caster'}}
            if (id.endsWith('DataComponents')) return {STORED_ENCHANTMENTS: 'stored'}
            if (id.endsWith('.Enchantment')) return {areCompatible: () => true}
            return {
                ENCHANTMENT: 'enchantment',
                parse: function(value) { return providers.location(value); },
                create: function(registry, value) { return value; }
            };
        }};
        var LootType = { CHEST: 'chest' };
        var LootJS = { modifiers: function(callback) {
            registrations++;
            callback({ addTableModifier: function(type) {
                if (type !== LootType.CHEST) throw new Error('wrong loot type');
                return { name: function(name) {
                    if (name !== 'tmm:unconfigured_reactive_books') throw new Error('wrong modifier');
                    return { customAction: function(action) {
                        if (typeof action !== 'function') throw new Error('missing action');
                        actions++; roll = action;
                    }};
                }};
            }});
        }};
        """;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected Reactive script path");
        String source = Files.readString(Path.of(args[0]));
        Context context = new ContextFactory().enter();
        var scope = context.initStandardObjects();
        scope.put(context, "providers", scope, context.javaToJS(new Providers(), scope));
        context.evaluateString(scope, STUBS, "registration-stubs", 1, null);
        context.evaluateString(scope, source, args[0], 1, null);
        context.evaluateString(scope, source, args[0], 1, null);
        context.evaluateString(scope, """
            if (registrations !== 2 || actions !== 2 || loads !== 16)
                throw new Error('incorrect enabled/repeated registration counts');
            if (typeof TMMReactiveComponents !== 'undefined')
                throw new Error('Reactive declarations leaked into global scope');
            function list(entries) {
                return {iterator: function() {
                    let i = 0
                    return {hasNext: () => i < entries.length, next: () => entries[i++],
                            set: value => { entries[i-1] = value }}
                }}
            }
            function enchant(id) {
                return {unwrapKey: () => ({isPresent: () => true,
                    get: () => ({location: () => providers.location(id)})}),
                    value: () => ({getMinLevel: () => 1, getMaxLevel: () => 1})}
            }
            function stored(entries) {
                return {entries: entries, keySet: () => list(entries), getLevel: h => entries.includes(h) ? 1 : 0}
            }
            function stack(entries, configured) {
                return {getItem: () => providers.book(), has: () => configured,
                    get: () => stored(entries), copy: () => ({set: function(k, v) { this.result = v }})}
            }
            var bad = enchant('ars_nouveau:reactive'), keep = enchant('minecraft:sharpness')
            var good = enchant('minecraft:unbreaking')
            var registry = {getTagOrEmpty: () => list([bad, good])}
            var ctx = {getLevel: () => ({registryAccess: () => ({registryOrThrow: () => registry})}),
                       getRandom: () => ({nextInt: bound => 0})}
            var ordinary = {getItem: () => providers.ordinary()}
            var configured = stack([bad], true), plain = stack([keep], false)
            var mixed = stack([bad, keep], false), only = stack([bad], false)
            var first = [ordinary, configured, plain, mixed], second = [only]
            roll(ctx, list(first))
            roll(ctx, list(second))
            if (errors.length || first[0] !== ordinary || first[1] !== configured || first[2] !== plain ||
                    first[3] === mixed || second[0] === only ||
                    first[3].result.entries.length !== 2 || first[3].result.entries[0] !== keep ||
                    first[3].result.entries[1] !== good || second[0].result.entries[0] !== good)
                throw new Error('nonempty chest rolls failed: ' + errors.join(','))
            ars = false;
            """, "enabled-assertions", 1, null);
        context.evaluateString(scope, source, args[0], 1, null);
        context.evaluateString(scope, "ars = true; lootjs = false;", "disable-lootjs", 1, null);
        context.evaluateString(scope, source, args[0], 1, null);
        context.evaluateString(scope, """
            if (registrations !== 2 || actions !== 2 || loads !== 16)
                throw new Error('optional mod guard registered or loaded classes');
            """, "disabled-assertions", 1, null);
        System.out.println("PASS pinned Rhino Reactive registration: enabled, repeat, both optional guards, isolated scope");
    }
}
