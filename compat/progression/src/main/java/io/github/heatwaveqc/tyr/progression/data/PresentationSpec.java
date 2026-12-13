package io.github.heatwaveqc.tyr.progression.data;
import com.google.gson.JsonObject;
import java.util.*;

/** Human-facing node metadata, separate from ownership and mechanical identity. */
public record PresentationSpec(String title,String description,String lane,String phase,String role,List<String> laneOrder) {
    public PresentationSpec(String title,String description,String lane,String phase,String role){this(title,description,lane,phase,role,List.of());}
    public PresentationSpec(String title,String description,String lane,String phase){this(title,description,lane,phase,"");}
    public PresentationSpec(String title,String description,String lane){this(title,description,lane,"");}
    public PresentationSpec {if(!java.util.Set.of("","classic","unlimited").contains(phase))throw new IllegalArgumentException("Invalid skill phase");if(!java.util.Set.of("","capstone").contains(role))throw new IllegalArgumentException("Invalid node role");
        laneOrder=List.copyOf(laneOrder);
        if(laneOrder.size()>32||new HashSet<>(laneOrder).size()!=laneOrder.size()||laneOrder.stream().anyMatch(x->x.isBlank()||x.length()>120||x.chars().anyMatch(Character::isISOControl)))throw new IllegalArgumentException("Invalid presentation lane order");
    }
    public static PresentationSpec parse(JsonObject j){
        String title=read(j,"title",120),description=read(j,"description",1200),lane=read(j,"lane",120);
        var order=new ArrayList<String>();
        if(j.has("lane_order"))for(var item:j.getAsJsonArray("lane_order")){
            if(!item.isJsonPrimitive()||!item.getAsJsonPrimitive().isString())throw new IllegalArgumentException("Expected lane name");
            order.add(item.getAsString());
        }
        return new PresentationSpec(title,description,lane,read(j,"phase",16),read(j,"presentation_role",16),order);
    }
    private static String read(JsonObject j,String field,int max){
        String s=j.has(field)?j.get(field).getAsString():"";
        if(s.length()>max)throw new IllegalArgumentException("Oversize "+field);return s;
    }
    public static PresentationSpec empty(){return new PresentationSpec("","","");}
}
