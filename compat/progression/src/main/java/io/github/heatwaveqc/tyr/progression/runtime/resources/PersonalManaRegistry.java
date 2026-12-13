package io.github.heatwaveqc.tyr.progression.runtime.resources;

import io.github.heatwaveqc.tyr.progression.foundation.ResourceShieldPolicy;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.mxp.MxpService;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** Trusted server-side adapter boundary. A provider must expose the actual
 * personal reservoir, not a casting quote, item balance or mirrored bar.
 * Missing discovered providers suspend selection rather than falling back. */
public final class PersonalManaRegistry {
    private PersonalManaRegistry() {}
    public static final String XP_SOURCE="tyr_progression:shield_recharge";
    private static final Map<String,Adapter> ADAPTERS=new TreeMap<>();
    private static final Map<String,String> DECLARED=new TreeMap<>();
    private static final ThreadLocal<ServerPlayer> DEBITING=new ThreadLocal<>();
    public record Snapshot(String identity,String priorityProvider,double maximum,double current,double reference,double quantum) {
        public boolean valid(){
            return identity!=null&&!identity.isBlank()&&priorityProvider!=null&&!priorityProvider.isBlank()&&Double.isFinite(maximum)&&maximum>0
                &&Double.isFinite(current)&&current>=0&&Double.isFinite(reference)&&reference>0
                &&Double.isFinite(quantum)&&quantum>=0;
        }
    }
    public interface Adapter {
        String id();
        /** Exact capacity effect keys: attribute:<registry ID> or resource:<selector>. */
        Set<String> bindings();
        /** Empty for unavailable/uninitialized provider, never create a pool on read. */
        Optional<Snapshot> snapshot(ServerPlayer player);
        /** One bounded native debit of the selected physical pool, no spell event,
         * item payment, network transfer, growth discount or fabricated receipt.
         * Return true only on confirmed successful native completion. Caller checks
         * synchronous before/after balance and identity. Native sync is adapter-owned. */
        boolean debit(ServerPlayer player,Snapshot expected,double requested);
    }
    public record Selected(Adapter adapter,Snapshot snapshot,ResourceShieldPolicy.Pool pool){}
    public record Paid(ResourceShieldPolicy.Settlement settlement,MxpService.AwardStatus award){}
    /** Declare known capacity keys even while an adapter is unavailable, so a
     * missing implementation cannot silently select a weaker payer. */
    public static void declare(String provider,Set<String> bindings){
        if(provider==null||provider.isBlank()||bindings.isEmpty())throw new IllegalArgumentException("Invalid mana provider");
        for(String key:bindings){
            if(!key.matches("(attribute|resource):[a-z0-9_.-]+:[a-z0-9_./-]+"))
                throw new IllegalArgumentException("Invalid capacity binding "+key);
            String previous=DECLARED.get(key);
            if(previous!=null&&!previous.equals(provider))throw new IllegalArgumentException("Ambiguous capacity binding "+key);
        }
        bindings.forEach(key->DECLARED.put(key,provider));
    }
    public static void register(Adapter adapter){
        Objects.requireNonNull(adapter);
        if(ADAPTERS.containsKey(adapter.id()))throw new IllegalArgumentException("Duplicate mana provider "+adapter.id());
        declare(adapter.id(),Set.copyOf(adapter.bindings()));
        ADAPTERS.put(adapter.id(),adapter);
    }
    /** Discovery is from configured capacity effects, not a list of Monk IDs.
     * All typed resource-capacity selectors are recognized; native attributes
     * require their provider's declared capacity binding, never guessed by name. */
    public static Set<String> discover(Definition.Path path){
        var keys=new TreeSet<String>();
        for(var skill:path.skills())for(var effect:skill.effects()){
            String key=switch(effect.type()){
                case "attribute" -> "attribute:"+effect.attribute();
                case "magic_resource_capacity" -> "resource:"+effect.selector();
                default -> "";
            };
            if(key.startsWith("resource:")||DECLARED.containsKey(key))keys.add(key);
        }
        return Set.copyOf(keys);
    }
    public static Optional<Selected> select(ServerPlayer player,Set<String> keys,List<String> priority){
        if(!MxpPlayerPolicy.eligible(player)||keys.isEmpty())return Optional.empty();
        var ids=new TreeSet<String>();
        for(String key:keys){
            String id=DECLARED.get(key);
            if(id==null||!ADAPTERS.containsKey(id))return Optional.empty();
            ids.add(id);
        }
        var pools=new ArrayList<ResourceShieldPolicy.Pool>();
        var selected=new HashMap<String,Selected>();
        for(String id:ids){
            var adapter=ADAPTERS.get(id);
            var snapshot=read(adapter,player);
            if(snapshot.isEmpty())return Optional.empty();
            var s=snapshot.get();
            var pool=new ResourceShieldPolicy.Pool(id,s.identity(),adapter.bindings(),true,s.maximum(),s.reference(),s.priorityProvider());
            if(!pool.valid())return Optional.empty();
            pools.add(pool);selected.put(id,new Selected(adapter,s,pool));
        }
        return ResourceShieldPolicy.select(pools,keys,priority).map(p->selected.get(p.provider()));
    }
    private static Optional<Snapshot> read(Adapter adapter,ServerPlayer player){
        try{return adapter.snapshot(player).filter(Snapshot::valid);}
        catch(RuntimeException|LinkageError unavailable){return Optional.empty();}
    }
    /** Re-read current balance without re-selecting. Changed identity/reference
     * invalidates the selected snapshot until the next authorized selection. */
    public static Optional<Snapshot> current(ServerPlayer player,Selected selected){
        if(!MxpPlayerPolicy.eligible(player))return Optional.empty();
        var expected=selected.snapshot();
        return read(selected.adapter(),player).filter(s->s.identity().equals(expected.identity())&&s.priorityProvider().equals(expected.priorityProvider())
            &&Double.compare(s.reference(),expected.reference())==0);
    }
    public static boolean debiting(ServerPlayer player){return DEBITING.get()==player;}
    /** Actual before/after movement from one confirmed native operation. Award
     * once using ordinary MXP routing with nominal=actual, not a cast quote. */
    public static Optional<Paid> pay(ServerPlayer player,Selected selected,double requested){
        if(DEBITING.get()!=null||!Double.isFinite(requested)||requested<=0)return Optional.empty();
        var before=current(player,selected);
        if(before.isEmpty()||before.get().current()<requested)return Optional.empty();
        var s=before.get();
        String tx="shield:"+UUID.randomUUID();
        boolean committed;
        DEBITING.set(player);
        try{committed=selected.adapter().debit(player,s,requested);}
        catch(RuntimeException|LinkageError failure){return Optional.empty();}
        finally{DEBITING.remove();}
        if(!committed)return Optional.empty();
        var after=current(player,selected);
        if(after.isEmpty())return Optional.empty();
        var result=ResourceShieldPolicy.settle(requested,s.current()-after.get().current(),s.reference());
        if(result.nativeDebit()<=0)return Optional.empty();
        // Shield credit must not be withheld just because the ledger has a
        // configured earning gate. Payment and XP have distinct result fields.
        MxpService.AwardStatus award=null;
        try{award=MxpService.resource(player,XP_SOURCE,tx,result.nativeDebit(),s.reference(),result.nativeDebit());}
        catch(RuntimeException failure){
            io.github.heatwaveqc.tyr.progression.ProgressionMod.LOGGER.error("Verified shield debit MXP settlement failed",failure);
        }
        return Optional.of(new Paid(result,award));
    }
}
