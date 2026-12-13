package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Trusted mode definitions and transitions; no player or game classes. */
public final class ModeRegistry<P> {
    public record Spec(String action,String savedKey,String effect,String defaultValue,String first,String second,
                       String terminal,String label,String unavailable,String adminZero){
        public Spec(String action,String savedKey,String effect,String defaultValue,String first,String second,
                    String terminal,String label,String unavailable){
            this(action,savedKey,effect,defaultValue,first,second,terminal,label,unavailable,first);
        }
        public Spec {
            for(String s:new String[]{action,savedKey,effect,defaultValue,first,second,label,unavailable})
                if(s==null||s.isBlank())throw new IllegalArgumentException("Missing mode field");
            if(!action.matches("[a-z0-9_]+")||!savedKey.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||
                first.equals(second)||(!defaultValue.equals(first)&&!defaultValue.equals(second))||
                (!first.equals(adminZero)&&!second.equals(adminZero))||
                terminal!=null&&(terminal.isBlank()||terminal.equals(first)||terminal.equals(second)))
                throw new IllegalArgumentException("Invalid mode definition");
        }
        public Set<String> values(){return terminal==null?Set.of(first,second):Set.of(first,second,terminal);}
        public boolean terminal(String value){return terminal!=null&&terminal.equals(value);}
        public String next(String value){return value.equals(first)?second:first;}
        public String adminValue(long index){return index==0?adminZero:adminZero.equals(first)?second:first;}
    }
    public interface Store<P>{
        String read(P player,String key,String fallback);
        boolean write(P player,String key,String value);
        boolean unlocked(P player,String effect);
        boolean serverThread(P player);
    }
    public interface Hooks<P>{
        default void beforeToggle(P p,String from,String to){}
        default void afterToggle(P p,String from,String to){}
        default void afterAdmin(P p,String from,String to){}
        default void forget(P p){}
    }
    private record Entry<P>(Spec spec,Hooks<P> hooks){}
    private final Store<P> store;
    private final Map<String,Entry<P>> entries=new LinkedHashMap<>();
    public ModeRegistry(Store<P> store){this.store=Objects.requireNonNull(store);}
    public void register(Spec spec,Hooks<P> hooks){
        Objects.requireNonNull(hooks);
        if(entries.containsKey(spec.action())||entries.values().stream().anyMatch(e->e.spec().savedKey().equals(spec.savedKey())))
            throw new IllegalArgumentException("Duplicate mode "+spec.action());
        entries.put(spec.action(),new Entry<>(spec,hooks));
    }
    private Entry<P> require(String action){
        var e=entries.get(action);
        if(e==null)throw new IllegalArgumentException("Unknown class mode");
        return e;
    }
    public Set<String> keys(){return Set.copyOf(entries.keySet());}
    public Spec spec(String action){return require(action).spec();}
    public String value(P p,String action){var s=spec(action);return store.read(p,s.savedKey(),s.defaultValue());}
    public boolean unlocked(P p,String action){return store.unlocked(p,spec(action).effect());}
    public boolean toggle(P p,String action){
        var e=entries.get(action);
        if(e==null||!unlocked(p,action))return false;
        String old=value(p,action);
        if(e.spec().terminal(old))return false;
        String next=e.spec().next(old);
        e.hooks().beforeToggle(p,old,next);
        boolean changed=store.write(p,e.spec().savedKey(),next);
        if(changed)e.hooks().afterToggle(p,old,next);
        return changed;
    }
    public void adminSet(P p,String action,String expected,String desired){
        if(!store.serverThread(p))throw new IllegalStateException("Server thread required");
        var e=require(action);var s=e.spec();
        if(!value(p,action).equals(expected))throw new IllegalStateException("Class mode changed");
        if(!s.values().contains(desired)||s.terminal(desired))throw new IllegalArgumentException("Unsupported mode");
        if(s.terminal(expected))throw new IllegalArgumentException("Completed ordeal is durable");
        if(!desired.equals(s.defaultValue())&&!unlocked(p,action))throw new IllegalArgumentException("Ability not unlocked");
        if(!store.write(p,s.savedKey(),desired))throw new IllegalStateException("Mode write rejected");
        e.hooks().afterAdmin(p,expected,desired);
    }
    public void forget(P p){entries.values().forEach(e->e.hooks().forget(p));}
}
