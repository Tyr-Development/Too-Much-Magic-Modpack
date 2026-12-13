package io.github.heatwaveqc.tyr.progression.foundation;

import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.data.FormEffectSpec;
import io.github.heatwaveqc.tyr.progression.data.ActivationSpec;
import java.util.function.Supplier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Trusted registration, candidate compilation and immutable dispatch snapshot.
 * H is the host's event-handler contract; this component has no game dependency.
 * Bindings are configuration-owned, never player-owned, and must be stateless
 * with respect to players and worlds.
 */
public final class CapabilityRegistry<H> {
    public interface Capability<C,H> {
        C decode(Definition.Effect effect);
        H bind(C configuration);
        default boolean supportsRankValues() { return false; }
        default CapabilityContext context(){return CapabilityContext.DEFAULT;}
    }

    public interface RankedEffect {
        Definition.Effect effect();
        int rank();
    }

    @FunctionalInterface public interface Invoker<H> {
        void call(H handler, Definition.Effect effect, int rank);
    }

    /** Some stateful mechanics require the original occurrence identity, not just its value. */
    @FunctionalInterface public interface LocatedInvoker<H,A extends RankedEffect>{
        void call(H handler,A active);
    }

    public static final String DEFAULT_ROUTE="default";
    public enum Multiplicity { EACH, FIRST_PER_TYPE }

    private record Entry<H>(Function<Definition.Effect,H> bind, Consumer<Definition.Effect> validate,
                            boolean rankValues, Set<String> routes, Multiplicity multiplicity,CapabilityContext context) {}
    private record Binding<H>(H handler,Set<String> routes,Multiplicity multiplicity) {}

    private final Predicate<String> legacyKnown;
    private final Consumer<Definition.Effect> commonValidation;
    private final Map<String,Entry<H>> entries = new ConcurrentHashMap<>();

    public CapabilityRegistry(Predicate<String> legacyKnown, Consumer<Definition.Effect> commonValidation) {
        this.legacyKnown = Objects.requireNonNull(legacyKnown);
        this.commonValidation = Objects.requireNonNull(commonValidation);
    }

    public void register(String id,H handler) {
        Objects.requireNonNull(handler,"handler");
        insert(id,new Entry<>(effect -> handler,effect->{},false,Set.of(DEFAULT_ROUTE),Multiplicity.EACH,CapabilityContext.DEFAULT),false);
    }

    public <C> void registerCapability(String id,Capability<C,H> capability) {
        registerTyped(id,capability,Set.of(DEFAULT_ROUTE),Multiplicity.EACH,false);
    }

    /** An existing native service owns execution; register only its data schema.
     * No binding, route, dummy handler or runtime allocation is created.
     */
    public void registerBuiltinSchema(String id,boolean rankValues,Consumer<Definition.Effect> validator){
        registerBuiltinSchema(id,rankValues,validator,CapabilityContext.DEFAULT);
    }
    public void registerBuiltinSchema(String id,boolean rankValues,Consumer<Definition.Effect> validator,CapabilityContext context){
        insert(id,new Entry<>(null,Objects.requireNonNull(validator),rankValues,Set.of(),Multiplicity.EACH,Objects.requireNonNull(context)),true);
    }

    /** Engine-owned historical IDs only; existing legacy reservations remain protected. */
    public <C> void registerBuiltin(String id,Capability<C,H> capability,String route,Multiplicity multiplicity,String... additionalRoutes) {
        var routes=new HashSet<String>();
        routes.add(route);
        for(String other:additionalRoutes)if(!routes.add(other))throw new IllegalArgumentException("Duplicate dispatch route");
        if(routes.stream().anyMatch(value->value==null||value.isBlank()))throw new IllegalArgumentException("Missing dispatch route");
        registerTyped(id,capability,Set.copyOf(routes),multiplicity,true);
    }

    private <C> void registerTyped(String id,Capability<C,H> capability,Set<String> routes,
                                  Multiplicity multiplicity,boolean builtin) {
        Objects.requireNonNull(capability,"capability");
        Objects.requireNonNull(multiplicity,"multiplicity");
        insert(id,new Entry<>(effect -> {
            C configuration=Objects.requireNonNull(capability.decode(effect),"capability configuration");
            return Objects.requireNonNull(capability.bind(configuration),"bound capability handler");
        },effect->{},capability.supportsRankValues(),routes,multiplicity,Objects.requireNonNull(capability.context())),builtin);
    }

    private void insert(String id,Entry<H> entry,boolean builtin) {
        String pattern=builtin?"[a-z0-9_]+":"[a-z0-9_.-]+:[a-z0-9_./-]+";
        if(id==null||!id.matches(pattern))
            throw new IllegalArgumentException(builtin?"Invalid built-in effect ID":"Custom effect requires namespaced type");
        if(legacyKnown.test(id)||entries.putIfAbsent(id,entry)!=null)
            throw new IllegalArgumentException("Duplicate effect type "+id);
    }

    public boolean known(String id) {
        return id!=null&&(legacyKnown.test(id)||entries.containsKey(id));
    }

    /** Compatibility lookup; reload validation uses the frozen candidate instead. */
    public CapabilityContext context(String id){
        Entry<H> entry=entries.get(id);
        return entry==null?CapabilityContext.DEFAULT:entry.context();
    }

    /** Registrations made after this point are visible only to future candidates. */
    public Compilation<H> beginCompilation() {
        return new Compilation<>(Map.copyOf(entries),legacyKnown,commonValidation);
    }

    /**
     * Candidate-local work. The caller discards the entire candidate on a failed
     * Path or cross-reference validation. There is no live/global cache mutation.
     */
    public static final class Compilation<H> {
        private final Map<String,Entry<H>> entries;
        private final Predicate<String> legacyKnown;
        private final Consumer<Definition.Effect> commonValidation;
        private final Map<Definition.Effect,Binding<H>> bound = new HashMap<>();
        private boolean closed;

        private Compilation(Map<String,Entry<H>> entries,Predicate<String> legacyKnown,
                            Consumer<Definition.Effect> commonValidation) {
            this.entries=entries;
            this.legacyKnown=legacyKnown;
            this.commonValidation=commonValidation;
        }

        public boolean known(String id) {
            return id!=null&&(legacyKnown.test(id)||entries.containsKey(id));
        }

        public boolean supportsRankValues(String id) {
            Entry<H> entry=entries.get(id);
            return entry!=null&&entry.rankValues();
        }

        public CapabilityContext context(String id){
            Entry<H> entry=entries.get(id);
            return entry==null?CapabilityContext.DEFAULT:entry.context();
        }

        public void validateSkill(Definition.Effect effect,String skill,boolean declared,Supplier<ActivationSpec> activation){
            if(closed)throw new IllegalStateException("Compilation already finished");
            if(!known(effect.type()))throw new IllegalArgumentException("Unregistered effect handler: "+effect.type());
            context(effect.type()).validateSkill(effect,skill,declared,activation);
        }

        /** The parser supplies each effective rank value after its common schema checks. */
        public void validate(Definition.Effect effect) {
            if(closed)throw new IllegalStateException("Compilation already finished");
            if(!known(effect.type()))
                throw new IllegalArgumentException("Unregistered effect handler: "+effect.type());
            FormEffectSpec.validate(effect,context(effect.type()));
            commonValidation.accept(effect);
            Entry<H> entry=entries.get(effect.type());
            if(entry!=null){
                entry.validate().accept(effect);
                if(entry.bind()!=null)bound.computeIfAbsent(effect,key ->
                    new Binding<>(entry.bind().apply(key),entry.routes(),entry.multiplicity()));
            }
        }

        public Compiled<H> finish() {
            if(closed)throw new IllegalStateException("Compilation already finished");
            closed=true;
            return new Compiled<>(Map.copyOf(bound));
        }
    }

    /** Bounded by the accepted configured effects and effective rank values. */
    public static final class Compiled<H> {
        private final Map<Definition.Effect,Binding<H>> bound;
        private final Map<String,Set<String>> routesByType;
        private final Set<String> routes;
        private Compiled(Map<Definition.Effect,Binding<H>> bound) {
            this.bound=bound;
            var byType=new HashMap<String,Set<String>>();
            var all=new HashSet<String>();
            bound.forEach((effect,binding)->{
                byType.put(effect.type(),binding.routes());
                all.addAll(binding.routes());
            });
            routesByType=Map.copyOf(byType);
            routes=Set.copyOf(all);
        }

        public static <H> Compiled<H> empty() { return new Compiled<>(Map.of()); }
        public boolean isEmpty() { return bound.isEmpty(); }
        public int size() { return bound.size(); }
        public boolean hasRoute(String route) { return routes.contains(route); }
        /** Reload-only structural lookup; live rank and eligibility are never indexed. */
        public Set<String> routesOfType(String type){return routesByType.getOrDefault(type,Set.of());}
        /** Single-route compatibility query; multi-route consumers must use routesOfType. */
        public String routeOfType(String type){var found=routesOfType(type);return found.size()==1?found.iterator().next():null;}

        /** No decode, bind, lazy insertion or registration lookup during execution. */
        public void dispatch(Iterable<? extends RankedEffect> activeEffects,Invoker<H> call) {
            dispatch(DEFAULT_ROUTE,activeEffects,call);
        }

        /** Preserve caller order; apply explicitly registered per-type multiplicity. */
        public void dispatch(String route,Iterable<? extends RankedEffect> activeEffects,Invoker<H> call) {
            dispatchLocated(route,activeEffects,(handler,active)->call.call(handler,active.effect(),active.rank()));
        }

        public <A extends RankedEffect> void dispatchLocated(String route,Iterable<A> activeEffects,LocatedInvoker<H,A> call){
            if(!hasRoute(route))return;
            Set<String> seen=null;
            for(A active:activeEffects) {
                if(active.rank()<1)continue;
                Binding<H> binding=bound.get(active.effect());
                if(binding==null||!binding.routes().contains(route))continue;
                if(binding.multiplicity()==Multiplicity.FIRST_PER_TYPE) {
                    if(seen==null)seen=new HashSet<>();
                    if(!seen.add(active.effect().type()))continue;
                }
                call.call(binding.handler(),active);
            }
        }
    }
}
