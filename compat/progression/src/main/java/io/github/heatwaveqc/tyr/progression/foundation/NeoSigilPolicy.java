package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.Set;

/** Explicit native type/context policies; a successful interaction is not always a spell. */
public final class NeoSigilPolicy {
    private NeoSigilPolicy(){}
    public enum Context { AIR, BLOCK, ENTITY }
    private static final Set<String> TOGGLES=Set.of("neovitae:fast_miner","neovitae:frost","neovitae:green_grove",
        "neovitae:magnetism","neovitae:phantom_bridge","neovitae:suppression");
    public static boolean toggle(String id,Boolean before,Boolean after){
        return id!=null&&TOGGLES.contains(id)&&Boolean.FALSE.equals(before)&&Boolean.TRUE.equals(after);
    }
    public static boolean directReturn(String id,Context context,boolean accepted){
        return accepted&&(("neovitae:air".equals(id)&&context==Context.AIR)
            ||("neovitae:green_grove".equals(id)&&context==Context.BLOCK)
            ||("neovitae:void".equals(id)&&(context==Context.AIR||context==Context.BLOCK))
            ||("neovitae:bound_treasures".equals(id)&&context==Context.AIR));
    }
    /** Dimension changes are valid only for the exact Teleposition receipt after arrival. */
    public static boolean completionWorld(String id,boolean sameWorld){
        return sameWorld||"neovitae:teleposition".equals(id);
    }
    public static boolean actualFill(boolean executing,boolean accepted){
        return executing&&accepted;
    }
    public static boolean scoped(String id,Context context){
        return ("neovitae:blood_light".equals(id)&&(context==Context.AIR||context==Context.BLOCK))
            ||("neovitae:necromancy".equals(id)&&context==Context.AIR)
            ||(("neovitae:water".equals(id)||"neovitae:lava".equals(id))&&(context==Context.AIR||context==Context.BLOCK))
            ||("neovitae:teleposition".equals(id)&&context==Context.AIR);
    }
}
