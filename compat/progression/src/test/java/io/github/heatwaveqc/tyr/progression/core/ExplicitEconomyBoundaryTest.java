package io.github.heatwaveqc.tyr.progression.core;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.ChannelConfig;
import io.github.heatwaveqc.tyr.progression.data.ExperienceEconomyConfig;
import io.github.heatwaveqc.tyr.progression.data.ExperienceEconomyRuntime;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import io.github.heatwaveqc.tyr.progression.model.XpChannel;
import io.github.heatwaveqc.tyr.progression.state.Ledger;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExplicitEconomyBoundaryTest {
    private static final String SYSTEM="test:independent", PATH="test:path", SKILL="test:skill";
    private static ExperienceEconomyConfig.Catalog catalog(int threshold,String transition){
        return ExperienceEconomyConfig.read(JsonParser.parseString("""
            {"systems":[{"id":"test:independent","xp_per_point":%d,"growth_factor":1}],
             "default_path_change":{"on_leave":"%s","on_respec":"%s","wipe_unallocated":false},
             "skills":[{"path":"test:path","skill":"test:skill","total_rank_cap":3,
               "purchases":[{"system":"test:independent","max_ranks":3,"points_per_rank":1}]}]}
            """.formatted(threshold,transition,transition)).getAsJsonObject());
    }
    private static Definition.Path tree(){
        return new Definition.Path(PATH,"",List.of(0L,100L),0,List.of(),List.of(),
            List.of(new Definition.Skill(SKILL,3,1,1,0,List.of(),List.of(),List.of(),"",List.of(),List.of())));
    }
    private static XpChannel channel(){return XpChannel.generic(SYSTEM,1,SYSTEM,"Points");}
    private static ChannelConfig channels(){
        var ch=channel();return new ChannelConfig(Map.of(SYSTEM,ch),Map.of(PATH,ch),
            Map.of(new ChannelConfig.SkillKey(PATH,SKILL),new ChannelConfig.Binding(ch,ch)));
    }
    @Test void explicitCatalogOwnsInitializationProjectionAndPurchase(){
        var live=ExperienceEconomyRuntime.current();
        assertFalse(live.systems().containsKey(SYSTEM));
        var cheap=catalog(100,"refund");var costly=catalog(1000,"refund");var tree=tree();var config=channels();
        var joined=ChannelEngine.join(Ledger.empty(),tree,channel(),cheap);
        var earned=ChannelEngine.magic(joined,channel(),"test:source","test:tx",null,0,300,false,true,cheap);
        assertEquals(3,earned.wallet(SYSTEM,cheap).points());
        assertEquals(0,earned.wallet(SYSTEM,costly).points());
        assertEquals(4,ChannelEngine.view(earned,tree,config,cheap).rank());
        assertEquals(1,ChannelEngine.view(earned,tree,config,costly).rank());
        assertSame(earned,ChannelEngine.buy(earned,tree,config,SKILL,SYSTEM,costly));
        var bought=ChannelEngine.buy(earned,tree,config,SKILL,SYSTEM,cheap);
        assertNotSame(earned,bought);assertEquals(1,ChannelEngine.view(bought,tree,config,cheap).skillRank(SKILL));
        assertEquals(2,bought.wallet(SYSTEM,cheap).points());
        assertFalse(bought.wallets().containsKey(SYSTEM));
        assertSame(live,ExperienceEconomyRuntime.current());
    }
    @Test void respecAndDepartureUseSuppliedPolicies(){
        var refund=catalog(100,"refund");var retain=catalog(100,"retain");var tree=tree();var config=channels();
        var joined=ChannelEngine.join(Ledger.empty(),tree,channel(),refund);
        var funded=ChannelEngine.awardConfigured(joined,refund,SYSTEM,"test:source","test:fund",null,BigDecimal.valueOf(300),true,1);
        var bought=ChannelEngine.buy(funded,tree,config,SKILL,refund);
        assertEquals(1,ChannelEngine.view(bought,tree,config,refund).skillRank(SKILL));
        var refunded=ChannelEngine.refund(bought,tree,refund);
        assertEquals(3,refunded.wallet(SYSTEM,refund).points());
        assertEquals(0,ChannelEngine.view(refunded,tree,config,refund).skillRank(SKILL));
        var retained=ChannelEngine.refund(bought,tree,retain);
        assertEquals(1,ChannelEngine.view(retained,tree,config,retain).skillRank(SKILL));
        var departed=ChannelEngine.depart(bought,tree,retain);
        assertFalse(departed.get(PATH).joined());assertEquals(1,departed.get(PATH).skillRank(SKILL));
        assertEquals(2,departed.wallet(SYSTEM,retain).points());
    }
}
