package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath;
import io.github.heatwaveqc.tyr.progression.mxp.core.AnsThriftMath.Leg;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AnsPaymentOwnershipTest{
    @Test void onlySharedNativeSchoolsAreHeld(){
        assertTrue(AnsThriftMath.nativeQuoteHeld("ars_nouveau:spell",true));
        assertTrue(AnsThriftMath.nativeQuoteHeld("irons_spellbooks:spell",true));
        assertFalse(AnsThriftMath.nativeQuoteHeld("ars_nouveau:spell",false));
        for(String source:List.of("psi:cad_cast","rootsclassic:terra","goety:soul_energy","hexcasting:media","mahoutsukai:personal_mana"))
            assertFalse(AnsThriftMath.nativeQuoteHeld(source,true));
    }
    private static AnsThriftMath.Movement move(double before,double price,double after){
        return new AnsThriftMath.Movement(before,price,after,before-after,true);
    }
    @Test void receiptUsesTypedActualPaymentNotVisiblePool(){
        var split=List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",11));
        var moves=List.of(move(100,7,93),move(100,11,89));
        assertEquals(18,AnsThriftMath.settledMana(split,List.of(new Leg("IRONS_MANA",11),new Leg("ARS_MANA",7)),moves));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",18)),moves));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",10)),moves));
        assertEquals(0,AnsThriftMath.settledMana(split,List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",11),new Leg("LP",1)),moves));
        assertEquals(7,AnsThriftMath.settledMana(List.of(new Leg("ARS_MANA",7),new Leg("IRONS_MANA",0)),List.of(new Leg("ARS_MANA",7)),List.of(move(100,7,93),move(100,0,100))));
        assertEquals(0,AnsThriftMath.settledMana(List.of(new Leg("ARS_MANA",0)),List.of(),List.of(move(100,0,100))));
        assertEquals(0,AnsThriftMath.settledMana(split,null,moves));
        assertEquals(0,AnsThriftMath.settledMana(split,split,List.of(move(100,7,93),move(100,11,90))));
    }
    @Test void nativeFloatSubtractionCanDifferFromQuotedAmount(){
        double before=(double)1.1f;
        double after=(double)((float)before-0.1f);
        double paid=before-after;
        assertNotEquals(.1d,paid);
        assertEquals(paid,AnsThriftMath.settledMana(List.of(new Leg("IRONS_MANA",.1)),List.of(new Leg("IRONS_MANA",paid)),List.of(move(before,.1,after))));
    }
}
