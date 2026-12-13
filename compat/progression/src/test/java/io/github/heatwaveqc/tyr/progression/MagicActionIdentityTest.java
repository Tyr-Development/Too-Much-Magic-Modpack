package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity;
import io.github.heatwaveqc.tyr.progression.data.MagicActionIdentity.Evidence;
import io.github.heatwaveqc.tyr.progression.data.MagicAffinityCatalog.Action;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
class MagicActionIdentityTest {
    @Test void immutableOriginAndDeduplicatedTags(){
        var school=new Action("school","irons_spellbooks:holy");
        var actions=new ArrayList<Action>();actions.add(school);actions.add(school);
        var identity=new MagicActionIdentity("irons_spellbooks",actions,Evidence.PAID_EFFECT_RETURN);
        actions.clear();
        assertEquals(2,identity.actions().size());
        assertEquals(Set.of("tyr_progression:magic/holy"),identity.affinities(Map.of(
            school,Set.of("tyr_progression:magic/holy"),
            new Action("provider","botania:magic"),Set.of("tyr_progression:magic/nature"))));
        assertThrows(UnsupportedOperationException.class,()->identity.actions().clear());
        assertThrows(IllegalArgumentException.class,()->MagicActionIdentity.of("bad:provider",Evidence.PAID_CAST));
    }
    @Test void directEvidenceIsNotSettlementEvidence(){
        assertTrue(Evidence.NATIVE_EFFECT_RETURN.direct());
        assertTrue(Evidence.NATIVE_EFFECT_ACCEPTED.direct());
        assertFalse(Evidence.PAID_CAST.direct());
        assertFalse(Evidence.PAID_EFFECT_RETURN.direct());
        assertFalse(Evidence.RITUAL_SETTLED.direct());
        var bite=new Action("ability","witchery:bite");
        var identity=new MagicActionIdentity("witchery",java.util.List.of(bite),Evidence.NATIVE_EFFECT_ACCEPTED);
        assertEquals(Set.of("tyr_progression:magic/lunar","tyr_progression:magic/witchy"),identity.affinities(Map.of(
            bite,Set.of("tyr_progression:magic/lunar"),
            new Action("provider","witchery:magic"),Set.of("tyr_progression:magic/witchy"))));
    }
    @Test void evidenceKindsRemainDistinct(){
        var paid=MagicActionIdentity.of("hexcasting",Evidence.PAID_CAST);
        assertNotEquals(paid.evidence(),Evidence.PAID_EFFECT_RETURN);
        assertNotEquals(paid.evidence(),Evidence.RITUAL_SETTLED);
    }
}
