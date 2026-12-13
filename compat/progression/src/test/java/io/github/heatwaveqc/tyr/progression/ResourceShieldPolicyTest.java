package io.github.heatwaveqc.tyr.progression;

import io.github.heatwaveqc.tyr.progression.foundation.ResourceShieldPolicy;
import io.github.heatwaveqc.tyr.progression.foundation.ResourceShieldPolicy.Pool;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResourceShieldPolicyTest {
    private static final List<String> PRIORITY=List.of("iron","mahou","psi");
    private static Pool pool(String id,double max,double ref) {
        return new Pool(id,id,Set.of(id),true,max,ref);
    }
    private static String winner(List<Pool> pools,Set<String> bindings) {
        return ResourceShieldPolicy.select(pools,bindings,PRIORITY).orElseThrow().provider();
    }
    @Test void equalNormalizedMaximaHonorOwnerPriorityNotRawUnits() {
        var pools=List.of(pool("roots",240,40),pool("psi",30000,5000),
            pool("ars",600,100),pool("mahou",600,100),pool("iron",600,100));
        assertEquals("iron",winner(pools,Set.of("iron","mahou","psi","ars","roots")));
        assertEquals("mahou",winner(pools,Set.of("mahou","psi","ars","roots")));
        assertEquals("psi",winner(pools,Set.of("psi","ars","roots")));
        assertEquals("ars",winner(pools,Set.of("ars","roots")));
        assertEquals("mahou",winner(List.of(pool("iron",600,100),pool("mahou",700,100)),Set.of("iron","mahou")));
        assertEquals("future",winner(List.of(pool("iron",600,100),pool("future",7,1)),Set.of("iron","future")));
    }
    @Test void invalidAndObjectPoolsAreExcludedAndAliasesDeduplicated() {
        var iron=new Pool("iron","shared",Set.of("iron"),true,600,100);
        var ars=new Pool("ars","shared",Set.of("ars"),true,600,100);
        var object=new Pool("object","object",Set.of("object"),false,1000000,1);
        assertEquals("iron",winner(List.of(iron,ars,object,pool("invalid",500,0)),
            Set.of("iron","ars","object","invalid")));
        assertTrue(ResourceShieldPolicy.select(List.of(iron,new Pool("ars","shared",Set.of("ars"),true,601,100)),
            Set.of("iron","ars"),PRIORITY).isEmpty());
        assertTrue(ResourceShieldPolicy.select(List.of(object,pool("bad",Double.NaN,100)),
            Set.of("object","bad"),PRIORITY).isEmpty());
    }
    @Test void sameShieldCreditAndMxpAcrossNativeUnits() {
        for(double reference:new double[]{100,5000,40}){
            var req=ResourceShieldPolicy.request(0,200,.05,10000,reference,0,0);
            assertEquals(reference/10,req.nativeAmount(),1e-8);
            var settlement=ResourceShieldPolicy.settle(req.nativeAmount(),req.nativeAmount(),reference);
            assertEquals(10,settlement.shieldCredit(),1e-8);
            assertEquals(100,settlement.baseMxp(),1e-8);
        }
        var partial=ResourceShieldPolicy.settle(500,200,5000);
        assertEquals(4,partial.shieldCredit(),1e-8);
        assertEquals(40,partial.baseMxp(),1e-8);
        assertEquals(0,ResourceShieldPolicy.settle(500,0,5000).baseMxp());
        assertEquals(0,ResourceShieldPolicy.settle(500,501,5000).shieldCredit());
        assertEquals(0,ResourceShieldPolicy.settle(500,Double.NaN,5000).shieldCredit());
    }
    @Test void noFallbackOrUnpaidIntegerRechargeAndNoOverDebit() {
        assertEquals(0,ResourceShieldPolicy.request(0,600,.05,0,100,1,0).nativeAmount());
        var a=ResourceShieldPolicy.request(0,1,.05,10,100,1,0);
        assertEquals(0,a.nativeAmount());assertEquals(.05,a.carry(),1e-8);
        var b=ResourceShieldPolicy.request(0,1,.05,10,100,1,.95);
        assertEquals(1,b.nativeAmount());assertEquals(0,b.carry(),1e-8);
        assertEquals(0,ResourceShieldPolicy.request(99.5,100,.05,100,100,1,0).nativeAmount());
        assertEquals(0,ResourceShieldPolicy.request(100,100,.05,100,100,1,0).nativeAmount());
        assertEquals(2,ResourceShieldPolicy.request(0,200,.05,2,100,1,0).nativeAmount());
    }
    @Test void sharedArsPhysicalPoolDoesNotInheritIronsTiePriority() {
        var ironAlias=new Pool("iron","shared",Set.of("iron"),true,600,100,"ars");
        var ars=new Pool("ars","shared",Set.of("ars"),true,600,100,"ars");
        assertEquals("mahou",winner(List.of(ironAlias,ars,pool("mahou",600,100)),
            Set.of("iron","ars","mahou")));
        var arsAlias=new Pool("ars","shared",Set.of("ars"),true,600,100,"iron");
        var iron=new Pool("iron","shared",Set.of("iron"),true,600,100,"iron");
        var chosen=ResourceShieldPolicy.select(List.of(arsAlias,iron,pool("mahou",600,100)),
            Set.of("iron","ars","mahou"),PRIORITY).orElseThrow();
        assertEquals("iron",chosen.priorityProvider());
        assertEquals("shared",chosen.identity());
    }
    @Test void nativeRoundingNeverSpendsMoreThanRequest() {
        for(double before:new double[]{1,50,1000,1e6})for(double requested:new double[]{.001,.1,.5,1}){
            double amount=ResourceShieldPolicy.boundedDebit(before,requested,true);
            assertTrue(amount>=0&&amount<=requested);
            double after=(float)(before-amount);
            assertEquals(amount,before-after,1e-9);
            double exact=ResourceShieldPolicy.boundedDebit(before,requested,false);
            assertTrue(exact>=0&&exact<=requested);
        }
        assertEquals(0,ResourceShieldPolicy.boundedDebit(1,2,true));
    }
    @Test void capRanksSpilloverAndDelay() {
        var iron=pool("iron",600,100);
        assertEquals(75,ResourceShieldPolicy.capacity(iron,.125),1e-8);
        assertEquals(600,ResourceShieldPolicy.capacity(iron,1),1e-8);
        assertEquals(400,ResourceShieldPolicy.clamp(550,400),1e-8);
        var hit=ResourceShieldPolicy.damage(150,600,220);
        assertEquals(0,hit.charge());assertEquals(70,hit.remaining());assertEquals(150,hit.absorbed());
        assertFalse(ResourceShieldPolicy.rechargeDue(99,0,-1,100,20));
        assertTrue(ResourceShieldPolicy.rechargeDue(100,0,-1,100,20));
        assertFalse(ResourceShieldPolicy.rechargeDue(119,0,100,100,20));
        assertFalse(ResourceShieldPolicy.rechargeDue(99,100,100,100,20));
    }
}
