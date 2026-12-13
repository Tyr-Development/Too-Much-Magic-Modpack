package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.*;
import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.PathJson;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ModeAndInventoryMigrationTest {
    private static final class Player {
        Map<String,String> values=new HashMap<>();
        Set<String> unlocked=new HashSet<>();
        boolean thread=true,write=true;
        List<String> hooks=new ArrayList<>();
    }
    private static ModeRegistry<Player> registry(){
        return new ModeRegistry<>(new ModeRegistry.Store<>(){
            public String read(Player p,String key,String fallback){return p.values.getOrDefault(key,fallback);}
            public boolean write(Player p,String key,String value){if(!p.write)return false;p.values.put(key,value);return true;}
            public boolean unlocked(Player p,String effect){return p.unlocked.contains(effect);}
            public boolean serverThread(Player p){return p.thread;}
        });
    }
    private static ModeRegistry.Spec spec(String action,String saved,String terminal){
        return new ModeRegistry.Spec(action,saved,"fixture:power","off","on","off",terminal,"Fixture","Unavailable");
    }
    @Test void extensionUsesRegistrationAloneAndRetainsSavedKey(){
        var registry=registry();var s=spec("fixture","fixture:stored",null);
        registry.register(s,new ModeRegistry.Hooks<>(){});
        var p=new Player();
        assertEquals(Set.of("fixture"),registry.keys());
        assertEquals("off",registry.value(p,"fixture"));
        assertFalse(registry.toggle(p,"missing"));
        assertFalse(registry.toggle(p,"fixture"));
        p.unlocked.add("fixture:power");
        assertTrue(registry.toggle(p,"fixture"));assertEquals("on",p.values.get("fixture:stored"));
        assertTrue(registry.toggle(p,"fixture"));assertEquals("off",registry.value(p,"fixture"));
        assertThrows(IllegalArgumentException.class,()->registry.register(s,new ModeRegistry.Hooks<>(){}));
        assertThrows(IllegalArgumentException.class,()->registry.register(spec("different","fixture:stored",null),new ModeRegistry.Hooks<>(){}));
    }
    @Test void repairGuardsTerminalStateAndHookOrdering(){
        var r=registry();r.register(spec("fixture","fixture:stored","done"),new ModeRegistry.Hooks<>(){
            public void beforeToggle(Player p,String from,String to){p.hooks.add("before:"+p.values.get("fixture:stored"));}
            public void afterToggle(Player p,String from,String to){p.hooks.add("after:"+p.values.get("fixture:stored"));}
            public void afterAdmin(Player p,String from,String to){p.hooks.add("admin:"+to);}
            public void forget(Player p){p.hooks.add("forget");}
        });
        var p=new Player();
        assertThrows(IllegalArgumentException.class,()->r.adminSet(p,"fixture","off","on"));
        assertThrows(IllegalStateException.class,()->r.adminSet(p,"fixture","wrong","off"));
        assertThrows(IllegalArgumentException.class,()->r.adminSet(p,"fixture","off","done"));
        p.thread=false;assertThrows(IllegalStateException.class,()->r.adminSet(p,"fixture","off","off"));p.thread=true;
        p.unlocked.add("fixture:power");p.values.put("fixture:stored","invalid");
        assertTrue(r.toggle(p,"fixture"));assertEquals(List.of("before:invalid","after:on"),p.hooks);
        p.write=false;assertFalse(r.toggle(p,"fixture"));assertEquals("before:on",p.hooks.getLast());p.write=true;
        r.adminSet(p,"fixture","on","off");assertEquals("admin:off",p.hooks.getLast());
        p.values.put("fixture:stored","done");assertFalse(r.toggle(p,"fixture"));
        assertThrows(IllegalArgumentException.class,()->r.adminSet(p,"fixture","done","off"));
        r.forget(p);assertEquals("forget",p.hooks.getLast());
    }
    @Test void safeInventoryCapacityAndReservedSlot(){
        assertEquals(-1,InventoryRestrictionPolicy.firstFree(i->i==0));
        assertEquals(1,InventoryRestrictionPolicy.firstFree(i->true));
        assertEquals(35,InventoryRestrictionPolicy.firstFree(i->i==35));
        assertEquals(64,InventoryRestrictionPolicy.capacity(true,false,64,0));
        assertEquals(1,InventoryRestrictionPolicy.capacity(false,true,64,63));
        assertEquals(0,InventoryRestrictionPolicy.capacity(false,true,64,70));
        assertEquals(0,InventoryRestrictionPolicy.capacity(false,false,64,0));
    }
    @Test void migratedIdsParseWithoutMinecraftAndOrdealConfigRetainsBlankSemantics(){
        for(String id:List.of("armor_lock","reserved_fist","treasure_hand","blindness_ordeal","withering_stare")){
            var source="""
                {"schema":1,"rank_xp":[0,10],"skills":[{"id":"fixture:mode","max_rank":2,"effects":[{"type":"%s"}]}]}
                """.formatted(id);
            var e=PathJson.read("fixture:path",JsonParser.parseString(source).getAsJsonObject()).skills().getFirst().effects().getFirst();
            assertEquals(id,e.type());
            if(id.equals("blindness_ordeal")){
                var p=BlindnessOrdealPolicy.decode(e);
                assertFalse(p.hasCompletion());assertFalse(p.hasKillEvent());assertTrue(p.due(20));assertFalse(p.due(19));
            }
        }
    }
}
