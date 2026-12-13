package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.PrimalSourceProbe;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the production reflection probe with no Minecraft class initialization. */
public class PrimalDirectIdentityTest {
    public record Source(String id){public String getId(){return id;}}
    public record Component(boolean active,Source source){
        public boolean isActive(){return active;}
        public Source getSource(){return source;}
    }
    public record Configured(Component component){public Component getComponent(){return component;}}
    public record Package(Configured vehicle,Configured payload){}
    private static Package spell(boolean vehicle,boolean payload,String source){
        return new Package(new Configured(new Component(vehicle,new Source("primalmagick:earth"))),
            new Configured(new Component(payload,new Source(source))));
    }
    @Test void activePayloadRatherThanVehicleDeterminesDirectIdentity(){
        for(String source:List.of("earth","sea","sky","sun","moon","blood","infernal","void","hallowed")){
            String expected="primalmagick:"+source;
            assertEquals(expected,PrimalSourceProbe.source(spell(true,true,expected),true));
            var id=new MagicActionIdentity("primalmagick",List.of(new Action("payload_source",expected)),Evidence.NATIVE_EFFECT_RETURN);
            assertEquals(expected,id.actions().getFirst().id());
        }
    }
    @Test void inactiveAndIncompletePackagesNeverObserve(){
        assertNull(PrimalSourceProbe.source(spell(false,true,"primalmagick:hallowed"),true));
        assertNull(PrimalSourceProbe.source(spell(true,false,"primalmagick:hallowed"),true));
        assertNull(PrimalSourceProbe.source(new Package(null,null),true));
        assertNull(PrimalSourceProbe.source(null,true));
        assertEquals("primalmagick:hallowed",PrimalSourceProbe.source(spell(true,false,"primalmagick:hallowed"),false));
        assertThrows(IllegalArgumentException.class,()->new Action("payload_source","not an id"));
    }
}
