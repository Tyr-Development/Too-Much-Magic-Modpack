package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.foundation.FlyingKickMath;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Skill-local configured contributions, never a prediction of total equipment/player stats. */
public final class SkillEffectPreview {
    private SkillEffectPreview(){}
    private static String human(String id){
        String s=id.substring(id.lastIndexOf(':')+1).replace('_',' ').replace('.',' ');
        return s.isEmpty()?"":Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private static String number(double n){
        return BigDecimal.valueOf(n).setScale(5,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    private static String amount(double n,String unit){return number(n)+unit;}
    private static double total(Definition.Effect e,int rank){
        return rank==0?0:e.atRank(rank).amountPerRank()*rank;
    }
    private static String value(Definition.Effect e,int rank){
        double n=total(e,rank);
        return switch(e.type()){
            case "attribute" -> {
                if(e.params().containsKey("max_contribution")&&n>0)n=Math.min(n,MechanicalSpec.number(e.params(),"max_contribution",0,0,1000000));
                yield amount(e.operation().equals("add_value")?n:100*n,e.operation().equals("add_value")?"":"%");
            }
            case "melee_bonus" -> amount(n," damage");
            case "direct_dodge","evasion" -> amount(100*Math.min(.75,Math.max(0,n)),"% chance");
            case "damage_multiplier" -> amount(100*Math.min(1,Math.max(0,n)),"% reduction");
            case "flying_kick" -> amount(FlyingKickMath.radius(MechanicalSpec.number(e.params(),"base_radius",0,0,16),e.atRank(rank).amountPerRank(),rank)," blocks");
            case "danger_sense" -> amount(Math.min(64,Math.max(0,n))," blocks");
            case "stunning_strike" -> amount(rank==0?0:Math.max(1,Math.floor(Math.min(60,Math.max(0,n))))/20.0," s");
            case "break_speed" -> amount(1+n,"x speed");
            case "virtual_fortune","virtual_looting" -> amount(Math.floor(Math.min(MechanicalSpec.integer(e.params(),"max_total",8,1,32),Math.max(0,n)))," levels");
            default -> "";
        };
    }
    public static JsonArray project(Definition.Skill skill,int owned){
        var rows=new JsonArray();
        int maximum=skill.maxRank(),current=Math.max(0,Math.min(owned,maximum));
        for(var e:skill.effects()){
            if(rows.size()>=24)break; // bounded snapshot, descriptions remain available
            var row=new JsonObject();
            String name=e.type().equals("attribute")?human(e.attribute())+" ("+e.attribute().split(":")[0]+")":human(e.type());
            row.addProperty("name",name);
            String now=value(e,current);
            if(!now.isEmpty()){
                row.addProperty("current",now);
                if(current<maximum)row.addProperty("next",value(e,current+1));
                row.addProperty("maximum",value(e,maximum));
            }
            var conditions=new ArrayList<String>();
            if(e.emptyHand())conditions.add("Empty hand");
            if(e.unarmored())conditions.add("Unarmored");
            if("true".equals(e.params().get("requires_sprinting")))conditions.add("Sprinting");
            if("true".equals(e.params().get("sneak_only")))conditions.add("Sneaking");
            if(!e.selector().isBlank()&&!e.selector().equals("*"))conditions.add("Target: "+e.selector());
            if(!conditions.isEmpty())row.addProperty("conditions",String.join(" · ",conditions));
            rows.add(row);
        }
        return rows;
    }
}
