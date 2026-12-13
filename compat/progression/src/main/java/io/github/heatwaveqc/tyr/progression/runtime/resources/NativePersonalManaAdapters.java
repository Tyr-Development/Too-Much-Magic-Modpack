package io.github.heatwaveqc.tyr.progression.runtime.resources;

import io.github.heatwaveqc.tyr.progression.foundation.ResourceShieldPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.RootsResourceMath;
import io.github.heatwaveqc.tyr.progression.mxp.MxpSourceConfig;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** Optional, exact-version personal resource adapters. No inventory, item,
 * world, or alternative cast-payment APIs are invoked. */
final class NativePersonalManaAdapters {
    private NativePersonalManaAdapters(){}
    private static final String IRON="irons_spellbooks:mana",ARS="ars_nouveau:mana",
        MAHOU="mahoutsukai:personal_mana",PSI="psi:personal",ROOTS="rootsclassic:terra";
    private static final String BRIDGE="com.otectus.arsnspells.bridge.BridgeManager",
        ACCESS="com.otectus.arsnspells.bridge.NativeManaAccess",
        INTERFACE="com.otectus.arsnspells.bridge.IManaBridge",
        UNIT="com.otectus.arsnspells.contract.ResourceUnit";
    private static final String MAHOU_MANAGER="stepsword.mahoutsukai.mana.PlayerManaManager";
    private static final String MAHOU_SKILLS="io.github.heatwaveqc.tyr.progression.mxp.hooks.MahouResourceSkills";
    private static final String ROOTS_NETWORK="io.github.heatwaveqc.tyr.progression.network.RootsResourceNetwork";
    private static final String MAGIC_SKILLS="io.github.heatwaveqc.tyr.progression.runtime.MagicSkillRuntime";
    static void register(){
        PersonalManaRegistry.register(new Ans(true));
        PersonalManaRegistry.register(new Ans(false));
        PersonalManaRegistry.register(new Mahou());
        PersonalManaRegistry.register(new Psi());
        PersonalManaRegistry.register(new Roots());
    }
    private static boolean pinned(String id,String version){
        return ModList.get().getModContainerById(id)
            .filter(c->c.getModInfo().getVersion().toString().equals(version)).isPresent();
    }
    private static boolean present(String name){
        try{Class.forName(name,false,NativePersonalManaAdapters.class.getClassLoader());return true;}
        catch(ClassNotFoundException|LinkageError unavailable){return false;}
    }
    private static double n(Object o){return MxpReflect.number(o);}
    private static Optional<PersonalManaRegistry.Snapshot> snapshot(String identity,String provider,
            double max,double current,double reference,double quantum){
        var s=new PersonalManaRegistry.Snapshot(identity,provider,max,current,reference,quantum);
        return s.valid()?Optional.of(s):Optional.empty();
    }

    /** ANS routing snapshot identifies the authoritative physical reservoir.
     * Separate/disabled modes keep independent pools; no dual-cost cast route
     * is used. Native access scope prevents mixin aliasing/recursive bridging. */
    private static final class Ans implements PersonalManaRegistry.Adapter {
        private final boolean iron;
        Ans(boolean iron){this.iron=iron;}
        public String id(){return iron?IRON:ARS;}
        public Set<String> bindings(){return iron?Set.of("attribute:irons_spellbooks:max_mana"):
            Set.of("attribute:ars_nouveau:ars_nouveau.perk.max_mana","resource:ars_nouveau:personal_mana");}
        private record Route(Object unit,Object bridge,String provider,String identity){}
        private Optional<Route> route(){
            if(!pinned("ars_n_spells","3.3.5")||!pinned("ars_nouveau","5.13.5")
                ||!pinned("irons_spellbooks","1.21.1-3.16.3"))return Optional.empty();
            Object routing=MxpReflect.staticCall(BRIDGE,"getRoutingSnapshot");
            Object unified=MxpReflect.call(routing,"isUnified"),dual=MxpReflect.call(routing,"isDualCost");
            if(!(unified instanceof Boolean u)||!(dual instanceof Boolean d))return Optional.empty();
            Object unit;
            if(u&&!d)unit=MxpReflect.call(routing,"authoritativeUnit");
            else unit=enumUnit(iron?"IRONS_MANA":"ARS_MANA");
            if(!(unit instanceof Enum<?> e)||!e.name().equals("IRONS_MANA")&&!e.name().equals("ARS_MANA"))return Optional.empty();
            boolean actualIron=e.name().equals("IRONS_MANA");
            Object bridge=MxpReflect.staticCall(BRIDGE,"getNativeBridge",unit);
            if(bridge==null)return Optional.empty();
            String provider=actualIron?IRON:ARS;
            return Optional.of(new Route(unit,bridge,provider,"ans:"+e.name().toLowerCase(java.util.Locale.ROOT)));
        }
        @SuppressWarnings({"rawtypes","unchecked"})
        private static Object enumUnit(String value){
            try{return Enum.valueOf((Class)Class.forName(UNIT),value);}
            catch(ClassNotFoundException|LinkageError unavailable){return null;}
        }
        private static Object bridgeCall(Route r,ServerPlayer p,String name,Double amount){
            Supplier<Object> call=()->{
                try{
                    Class<?> api=Class.forName(INTERFACE);
                    return amount==null?api.getMethod(name,Player.class).invoke(r.bridge(),p):
                        api.getMethod(name,Player.class,double.class).invoke(r.bridge(),p,amount);
                }catch(ReflectiveOperationException|LinkageError unavailable){return null;}
            };
            return MxpReflect.staticCall(ACCESS,"with",p,r.unit(),call);
        }
        public Optional<PersonalManaRegistry.Snapshot> snapshot(ServerPlayer p){
            return route().flatMap(r->NativePersonalManaAdapters.snapshot(r.identity(),r.provider(),
                n(bridgeCall(r,p,"transactionMax",null)),n(bridgeCall(r,p,"transactionMana",null)),
                r.provider().equals(IRON)?MxpSourceConfig.IRON_FIRST_POOL.get():MxpSourceConfig.ARS_FIRST_POOL.get(),0));
        }
        public boolean debit(ServerPlayer p,PersonalManaRegistry.Snapshot expected,double request){
            var r=route().orElse(null);
            if(r==null||!r.identity().equals(expected.identity())||!r.provider().equals(expected.priorityProvider()))return false;
            double before=n(bridgeCall(r,p,"transactionMana",null));
            if(Double.compare(before,expected.current())!=0)return false;
            double amount=ResourceShieldPolicy.boundedDebit(before,request,r.provider().equals(IRON));
            if(amount<=0)return false;
            // Iron's transactionDebit narrows the amount to float; ensure
            // the exact native representable movement cannot exceed budget.
            if(r.provider().equals(IRON)&&(double)(float)amount>request)return false;
            if(!Boolean.TRUE.equals(bridgeCall(r,p,"transactionDebit",amount)))return false;
            MxpReflect.staticCall("com.otectus.arsnspells.bridge.NativeManaSync","send",p);
            return true;
        }
    }
    private static final class Mahou implements PersonalManaRegistry.Adapter {
        public String id(){return MAHOU;}
        public Set<String> bindings(){return Set.of("resource:mahoutsukai:personal_mana");}
        private Object data(ServerPlayer p){
            return pinned("mahoutsukai","1.21.1-v1.36.31")&&present(MAHOU_SKILLS)
                ?MxpReflect.staticCall("stepsword.mahoutsukai.util.Utils","getPlayerMahou",p):null;
        }
        public Optional<PersonalManaRegistry.Snapshot> snapshot(ServerPlayer p){
            Object data=data(p),learned=MxpReflect.call(data,"getMaxMana");
            if(!(learned instanceof Integer base))return Optional.empty();
            // The effective capacity is owned by the already-reviewed #836
            // adapter; never duplicate its formula or modify earned maximum.
            double effective=n(MxpReflect.staticCall(MAHOU_SKILLS,"capacity",p,base));
            return NativePersonalManaAdapters.snapshot(MAHOU,MAHOU,effective,
                n(MxpReflect.call(data,"getStoredMana")),MxpSourceConfig.MAHOU_INITIAL_POOL.get(),1);
        }
        public boolean debit(ServerPlayer p,PersonalManaRegistry.Snapshot expected,double request){
            Object data=data(p),stored=MxpReflect.call(data,"getStoredMana");
            if(!(stored instanceof Integer before)||before!=expected.current()||request!=(int)request
                ||request<=0||request>before)return false;
            // Native drainMana also consults gems/batteries and spell practice.
            // Here only the actual player attachment and native sync are used.
            MxpReflect.call(data,"setStoredMana",before-(int)request);
            if(n(MxpReflect.call(data,"getStoredMana"))!=before-request)return false;
            MxpReflect.call(data,"setManaFull",false);
            MxpReflect.staticCall(MAHOU_MANAGER,"updateClientMahou",p,data);
            return true;
        }
    }
    private static final class Psi implements PersonalManaRegistry.Adapter {
        public String id(){return PSI;}
        public Set<String> bindings(){return Set.of("attribute:psi:total_psi");}
        private Object data(ServerPlayer p){
            return pinned("psi","1.21.1-110")
                ?MxpReflect.staticCall("vazkii.psi.common.core.handler.PlayerDataHandler","get",p):null;
        }
        public Optional<PersonalManaRegistry.Snapshot> snapshot(ServerPlayer p){
            Object data=data(p);
            return NativePersonalManaAdapters.snapshot(PSI,PSI,n(MxpReflect.call(data,"getTotalPsi")),
                n(MxpReflect.call(data,"getAvailablePsi")),MxpSourceConfig.PSI_INITIAL_POOL.get(),1);
        }
        public boolean debit(ServerPlayer p,PersonalManaRegistry.Snapshot expected,double request){
            Object data=data(p),available=MxpReflect.call(data,"getAvailablePsi");
            if(!(available instanceof Integer before)||before!=expected.current()||request!=(int)request
                ||request<=0||request>before)return false;
            // Exact deductPsi(IIZZ)V first deducts personal availablePsi; CAD
            // storage is reached ONLY on a negative personal remainder. Full
            // precheck, server thread, no overdraw, native owner sync/save.
            MxpReflect.call(data,"deductPsi",(int)request,0,true,true);
            double after=n(MxpReflect.call(data,"getAvailablePsi"));
            return Double.isFinite(after)&&after>=0&&after<before&&before-after<=request;
        }
    }
    private static final class Roots implements PersonalManaRegistry.Adapter {
        public String id(){return ROOTS;}
        public Set<String> bindings(){return Set.of("resource:rootsclassic:terra");}
        private Object data(ServerPlayer p){
            if(!pinned("rootsclassic","1.21.1-1.5.10")||!present(ROOTS_NETWORK)||!present(MAGIC_SKILLS))return null;
            try{
                Object entry=MxpReflect.field(Class.forName("elucent.rootsclassic.attachment.RootsAttachments"),"MANA");
                return entry instanceof Supplier<?> supplier?MxpReflect.call(p,"getData",supplier.get()):null;
            }catch(ClassNotFoundException|LinkageError unavailable){return null;}
        }
        public Optional<PersonalManaRegistry.Snapshot> snapshot(ServerPlayer p){
            Object data=data(p);
            double max=n(MxpReflect.call(data,"getMaxMana"));
            // Wait until #836's native regen reconciliation has applied the
            // current skill capacity; never choose using a stale base cap.
            double effective=n(MxpReflect.staticCall(MAGIC_SKILLS,"capacity",p,ROOTS,(double)RootsResourceMath.NATIVE_MAX,RootsResourceMath.CAPACITY_LIMIT));
            if(!Double.isFinite(effective)||Math.abs(max-(float)effective)>1e-4)return Optional.empty();
            return NativePersonalManaAdapters.snapshot(ROOTS,ROOTS,max,n(MxpReflect.call(data,"getMana")),
                MxpSourceConfig.ROOTS_TERRA_POOL.get(),0);
        }
        public boolean debit(ServerPlayer p,PersonalManaRegistry.Snapshot expected,double request){
            Object data=data(p);
            double before=n(MxpReflect.call(data,"getMana"));
            if(Double.compare(before,expected.current())!=0)return false;
            double amount=ResourceShieldPolicy.boundedDebit(before,request,true);
            if(amount<=0)return false;
            float target=(float)(before-amount);
            MxpReflect.call(data,"setMana",target);
            double after=n(MxpReflect.call(data,"getMana"));
            if(!Double.isFinite(after)||after>=before||before-after>request)return false;
            MxpReflect.staticCall(ROOTS_NETWORK,"send",p,(float)after,(float)expected.maximum());
            return true;
        }
    }
}
