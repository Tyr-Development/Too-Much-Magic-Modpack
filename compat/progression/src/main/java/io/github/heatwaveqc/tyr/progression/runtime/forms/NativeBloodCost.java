package io.github.heatwaveqc.tyr.progression.runtime.forms;

import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpPlayerPolicy;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.MxpReflect;
import net.minecraft.server.level.ServerPlayer;
import io.github.heatwaveqc.tyr.progression.data.ActivationSpec;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;

/** Use the existing JAWR debit method; never create, mirror, directly assign or refill blood. */
public final class NativeBloodCost {
    private static final String ROOT="dev.sterner.witchery.feature.blood_pool.";
    private NativeBloodCost(){}
    private record Balance(int current,int max){}
    private static Balance read(ServerPlayer p){
        try{
            if(!MxpPlayerPolicy.eligible(p)||!ModList.get().getModContainerById("witchery")
                    .filter(c->c.getModInfo().getVersion().toString().startsWith("0.5.39")).isPresent()
                ||!JawrFormState.present(p,"vampire"))return null;
            Object d=MxpReflect.staticCall(ROOT+"BloodPoolAttachment","getData",p);
            Object c=MxpReflect.call(d,"getBloodPool"),m=MxpReflect.call(d,"getMaxBlood");
            return c instanceof Integer current&&m instanceof Integer max&&max>0&&current>=0&&current<=max?
                new Balance(current,max):null;
        }catch(RuntimeException|LinkageError e){return null;}
    }
    /** Native activation adapter; payment and post-commit healing remain separate phases. */
    public static boolean activationUseful(ServerPlayer p,ActivationSpec spec){
        return !(spec.jawrHealOnActivation()>0&&p.getHealth()>=p.getMaxHealth());
    }
    public static boolean activationAffordable(ServerPlayer p,ActivationSpec spec,java.util.function.BooleanSupplier alreadyActive){
        return spec.jawrBloodCost()==0||alreadyActive.getAsBoolean()||affordable(p,spec.jawrBloodCost());
    }
    public static boolean payActivation(ServerPlayer p,ActivationSpec spec,boolean alreadyActive){
        return spec.jawrBloodCost()==0||alreadyActive||pay(p,spec.jawrBloodCost());
    }
    public static void afterActivation(ServerPlayer p,ActivationSpec spec,boolean alreadyActive){
        if(spec.jawrHealOnActivation()>0&&!alreadyActive&&p.isAlive())
            p.heal((float)Math.min(spec.jawrHealOnActivation(),Math.max(0,p.getMaxHealth()-p.getHealth())));
    }
    public static boolean affordable(ServerPlayer p,int price){
        int charged=VampireEffects.price(p,price);
        Balance b=read(p);return charged>0&&b!=null&&b.current>=charged;
    }
    public static boolean pay(ServerPlayer p,int price){
        int charged=VampireEffects.price(p,price);
        Balance before=read(p);
        if(charged<=0||before==null||before.current<charged)return false;
        try{
            var nativeDebit=Class.forName(ROOT+"BloodPoolHandler")
                .getMethod("decreaseBlood",LivingEntity.class,int.class);
            VampireEffects.quoted(p,price,charged,value->{
                try{nativeDebit.invoke(null,p,value);}
                catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
            });
            Balance after=read(p);
            return after!=null&&before.max==after.max&&before.current-after.current==charged;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return false;}
    }
}
