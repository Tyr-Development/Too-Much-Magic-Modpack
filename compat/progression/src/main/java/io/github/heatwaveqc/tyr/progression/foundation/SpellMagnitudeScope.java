package io.github.heatwaveqc.tyr.progression.foundation;

/** Synchronous, one-use native action-to-carrier binding.
 * No retained player state, no ambient owner inference; nested calls shadow
 * the outer frame and close in finally via try-with-resources. */
public final class SpellMagnitudeScope implements AutoCloseable {
    private static final ThreadLocal<SpellMagnitudeScope> ACTIVE=new ThreadLocal<>();
    private final SpellMagnitudeScope previous;
    private final Object action,actor,world;
    private final float factor;
    private boolean claimed;
    private SpellMagnitudeScope(Object action,Object actor,Object world,float factor){
        previous=ACTIVE.get();
        this.action=action;this.actor=actor;this.world=world;
        this.factor=valid(factor)?factor:1;
        ACTIVE.set(this);
    }
    public static SpellMagnitudeScope open(Object action,Object actor,Object world,float factor){
        return new SpellMagnitudeScope(action,actor,world,factor);
    }
    public static float claim(Object action,Object actor,Object world){
        var s=ACTIVE.get();
        if(s==null||s.claimed||action==null||actor==null||world==null||
           s.action!=action||s.actor!=actor||s.world!=world)return 1;
        s.claimed=true;
        return s.factor;
    }
    public static boolean valid(float factor){return Float.isFinite(factor)&&factor>=.05f&&factor<=5f;}
    public static float scale(float nativeMagnitude,float factor){
        if(!Float.isFinite(nativeMagnitude)||nativeMagnitude<=0||!valid(factor)||factor==1)return nativeMagnitude;
        return (float)Math.min(Float.MAX_VALUE,(double)nativeMagnitude*factor);
    }
    @Override public void close(){
        if(ACTIVE.get()!=this){ACTIVE.remove();return;}
        if(previous==null)ACTIVE.remove();else ACTIVE.set(previous);
    }
    /** Only the exact native carrier implements this interface. */
    public interface Carrier { void tyr$bindSpellMagnitude(float factor); }
}
