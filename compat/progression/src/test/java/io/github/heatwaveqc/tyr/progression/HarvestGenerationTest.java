package io.github.heatwaveqc.tyr.progression;

import com.google.gson.JsonParser;
import io.github.heatwaveqc.tyr.progression.data.HarvestGeneration;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HarvestGenerationTest {
    private static final String PATH="test:path", FAMILY="test:mining";
    private static final String JSON="""
        {"schema":1,"rank_xp":[0],"milestones":[{"id":"test:wood_speed",
         "criteria":[{"event":"barehand_block_break","target":"#minecraft:logs","count":5}]}],
         "harvest_generation":[{"id":"test:mining","item_selector":"#test:pickaxes",
         "block_selector":"#minecraft:mineable/pickaxe","after":["test:wood_speed"],
         "prefer_tools":["test:wood"],"count":5,"training_blocks":{"test:wood":["test:stone"]}}]}
        """;
    private static Map<String,Set<String>> survey(){
        return Map.of("test:wood",Set.of("test:stone"),"test:gold",Set.of("test:stone"),
          "test:iron",Set.of("test:stone","test:iron_ore"),
          "test:crystal",Set.of("test:stone","test:crystal_ore"),
          "test:union",Set.of("test:stone","test:iron_ore","test:crystal_ore"),
          "test:final",Set.of("test:stone","test:iron_ore","test:crystal_ore","test:obsidian"));
    }
    private static HarvestGeneration.Result expand(String json,Map<String,Set<String>> survey){
        return HarvestGeneration.expand(PATH,JsonParser.parseString(json).getAsJsonObject(),(i,b)->survey);
    }
    @Test void generatesOnlyNovelCapabilitiesAndRewiresRedundantUnion(){
        var result=expand(JSON,survey());
        assertEquals(Set.of("test:wood","test:iron","test:crystal","test:final"),result.trials().keySet());
        assertEquals(Set.of("test:stone"),result.trials().get("test:wood"));
        assertEquals(Set.of("test:obsidian"),result.trials().get("test:final"));
        var path=TestPaths.read(PATH,result.path());
        assertEquals(4,path.skills().size());assertEquals(5,path.milestones().size());
        var wood=path.milestones().stream().filter(m->m.id().equals(HarvestGeneration.receipt(PATH,FAMILY,"test:wood"))).findFirst().orElseThrow();
        assertEquals(List.of(HarvestGeneration.receipt(PATH,FAMILY,"test:gold")),wood.completionAliases());
        assertEquals(List.of("test:wood_speed"),wood.after());
        var last=path.milestones().stream().filter(m->m.id().equals(HarvestGeneration.receipt(PATH,FAMILY,"test:final"))).findFirst().orElseThrow();
        assertEquals(Set.of("test:wood_speed",HarvestGeneration.receipt(PATH,FAMILY,"test:iron"),
            HarvestGeneration.receipt(PATH,FAMILY,"test:crystal")),Set.copyOf(last.after()));
        assertTrue(path.skills().stream().allMatch(s->s.maxRank()==1&&s.effects().getFirst().type().equals("native_harvest")));
        assertFalse(result.path().has("harvest_generation"));
        assertEquals(result.path(),expand(JSON,survey()).path());
    }
    @Test void rejectsInvalidOrUnmatchedTrainingOverrides(){
        assertThrows(IllegalArgumentException.class,()->expand(JSON.replace("test:stone\"]","test:obsidian\"]"),survey()));
        assertThrows(IllegalArgumentException.class,()->expand(JSON.replace("\"test:wood\":[\"test:stone\"]","\"test:missing\":[\"test:stone\"]"),survey()));
    }
    @Test void generatedObjectivesUseTheRealTrainingDeltaAndOptInLane(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        raw.add("challenge_hud",JsonParser.parseString("[{\"id\":\"harvest\",\"title\":\"Harvesting\"}]"));
        raw.getAsJsonArray("harvest_generation").get(0).getAsJsonObject().addProperty("hud_group","harvest");
        var result=HarvestGeneration.expand(PATH,raw,(i,b)->survey());
        var path=TestPaths.read(PATH,result.path());
        var lanes=io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec.parse(result.path(),path);
        var track=io.github.heatwaveqc.tyr.progression.state.Track.empty().joinedAtRankOne(0);
        assertTrue(io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec.select(path,track,lanes).isEmpty());
        track=track.complete("test:wood_speed");
        var rows=io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec.select(path,track,lanes);
        assertEquals(1,rows.size());
        assertEquals(5,rows.getFirst().total());
        assertTrue(rows.getFirst().objective().text().contains("test stone"));
        track=track.complete(HarvestGeneration.receipt(PATH,FAMILY,"test:gold"));
        var next=io.github.heatwaveqc.tyr.progression.data.ChallengeHudSpec.select(path,track,lanes);
        assertFalse(next.getFirst().objective().text().contains("test wood:"));
    }
    @Test void sameReceiptGrantsNativeCompanionToolsWithoutChangingTrainingGraph(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=raw.getAsJsonArray("harvest_generation").get(0).getAsJsonObject();
        row.addProperty("harvest_selector","#test:mineable");
        row.add("companion_tools",JsonParser.parseString("{\"test:wood\":[\"test:wood_axe\",\"test:wood_shovel\",\"test:wood_hoe\"]}"));
        var baseline=expand(JSON,survey());
        var actual=HarvestGeneration.expand(PATH,raw,(i,b)->survey());
        assertEquals(baseline.trials(),actual.trials());
        assertEquals(baseline.path().get("milestones"),actual.path().get("milestones"));
        var path=TestPaths.read(PATH,actual.path());
        var wood=path.skill(HarvestGeneration.receipt(PATH,FAMILY,"test:wood")+"/skill");
        assertEquals(4,wood.effects().size());
        assertEquals(Set.of("test:wood","test:wood_axe","test:wood_shovel","test:wood_hoe"),
            wood.effects().stream().map(e->e.params().get("tool")).collect(java.util.stream.Collectors.toSet()));
        assertTrue(wood.effects().stream().allMatch(e->e.emptyHand()&&e.type().equals("native_harvest")));
        assertEquals("#minecraft:mineable/pickaxe",wood.effects().getFirst().selector());
        assertTrue(wood.effects().subList(1,4).stream().allMatch(e->e.selector().equals("#test:mineable")));
        row.add("companion_tools",JsonParser.parseString("{\"test:missing\":[\"test:wood_axe\"]}"));
        assertThrows(IllegalArgumentException.class,()->HarvestGeneration.expand(PATH,raw,(i,b)->survey()));
        row.add("companion_tools",JsonParser.parseString("{\"test:wood\":[\"test:iron\"]}"));
        assertThrows(IllegalArgumentException.class,()->HarvestGeneration.expand(PATH,raw,(i,b)->survey()));
    }
    @Test void unrestrictedTrainingUsesCompleteNewCapabilityDelta(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        raw.getAsJsonArray("harvest_generation").get(0).getAsJsonObject().remove("training_blocks");
        var fixture=new HashMap<>(survey());
        fixture.replaceAll((tool,blocks)->{
            var result=new HashSet<>(blocks);
            result.add("test:cobblestone");
            if(result.contains("test:iron_ore"))result.add("test:deepslate_iron_ore");
            return Set.copyOf(result);
        });
        var actual=HarvestGeneration.expand(PATH,raw,(i,b)->fixture);
        assertEquals(Set.of("test:stone","test:cobblestone"),actual.trials().get("test:wood"));
        assertEquals(Set.of("test:iron_ore","test:deepslate_iron_ore"),actual.trials().get("test:iron"));
        assertEquals(Set.of("test:obsidian"),actual.trials().get("test:final"));
    }
    @Test void advancedFamilySubtractsRequiredBaselineAndRetainsIndependentBranches(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var defs=raw.getAsJsonArray("harvest_generation");
        defs.add(JsonParser.parseString("""
          {"id":"test:advanced","item_selector":"#test:all","block_selector":"#minecraft:mineable/pickaxe",
           "baseline_families":["test:mining"],"after":["test:wood_speed"],"phase":"unlimited","prefer_tools":["test:netherite"]}
          """));
        var advanced=new HashMap<>(survey());
        advanced.put("test:equal",survey().get("test:final"));
        advanced.put("test:netherite",Set.of("test:stone","test:obsidian","test:malachite"));
        advanced.put("test:dark",Set.of("test:stone","test:obsidian","test:malachite","test:dark_block"));
        advanced.put("test:dark_alias",advanced.get("test:dark"));
        advanced.put("test:red",Set.of("test:stone","test:obsidian","test:malachite","test:dark_block","test:red_block"));
        advanced.put("test:other",Set.of("test:stone","test:other_block"));
        var result=HarvestGeneration.expand(PATH,raw,(i,b)->i.equals("#test:all")?advanced:survey());
        assertEquals(Set.of("test:wood","test:iron","test:crystal","test:final","test:netherite","test:dark","test:red","test:other"),result.trials().keySet());
        assertEquals(Set.of("test:malachite"),result.trials().get("test:netherite"));
        assertEquals(Set.of("test:dark_block"),result.trials().get("test:dark"));
        assertEquals(Set.of("test:red_block"),result.trials().get("test:red"));
        var path=TestPaths.read(PATH,result.path());
        var netherite=HarvestGeneration.receipt(PATH,"test:advanced","test:netherite");
        var dark=HarvestGeneration.receipt(PATH,"test:advanced","test:dark");
        var red=path.milestones().stream().filter(m->m.id().equals(HarvestGeneration.receipt(PATH,"test:advanced","test:red"))).findFirst().orElseThrow();
        assertTrue(red.after().contains(dark));assertFalse(red.after().contains(netherite));
        assertTrue(red.after().contains(HarvestGeneration.receipt(PATH,FAMILY,"test:final")));
        assertEquals(4,result.path().getAsJsonArray("skills").asList().stream().filter(e->e.getAsJsonObject().has("phase")&&e.getAsJsonObject().get("phase").getAsString().equals("unlimited")).count());
    }
    @Test void baselineMustPrecedeAndMatchBlockSelectorAndMayHaveNoNewCapabilities(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=JsonParser.parseString("""
          {"id":"test:advanced","item_selector":"#test:all","block_selector":"#minecraft:mineable/pickaxe","baseline_families":["test:mining"]}
          """).getAsJsonObject();
        raw.getAsJsonArray("harvest_generation").add(row);
        assertEquals(4,HarvestGeneration.expand(PATH,raw,(i,b)->survey()).trials().size());
        row.addProperty("block_selector","#test:other_blocks");
        assertThrows(IllegalArgumentException.class,()->HarvestGeneration.expand(PATH,raw,(i,b)->survey()));
        row.addProperty("block_selector","#minecraft:mineable/pickaxe");
        row.add("baseline_families",JsonParser.parseString("[\"test:missing\"]"));
        assertThrows(IllegalArgumentException.class,()->HarvestGeneration.expand(PATH,raw,(i,b)->survey()));
    }
    @Test void specialMaterialReservationsAndSpeedExposeOnlySpeedDuringTrial(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=raw.getAsJsonArray("harvest_generation").get(0).getAsJsonObject();
        row.remove("training_blocks");row.addProperty("unarmored",true);
        row.add("training_blocks",JsonParser.parseString("{\"test:dark\":[\"test:dark_block\"],\"test:red\":[\"test:red_block\"]}"));
        row.add("exclusive_blocks",JsonParser.parseString("{\"#test:dark\":[\"test:dark\",\"test:red\"],\"#test:red\":[\"test:red\"]}"));
        row.add("speed_exceptions",JsonParser.parseString("{\"test:dark\":{\"floor\":1200000,\"target\":\"#test:dark\",\"title\":\"Dark Palm\"},\"test:red\":{\"floor\":1200000,\"target\":\"#test:red\",\"title\":\"Red Palm\"}}"));
        var all=Map.of("test:wood",Set.of("test:stone"),"test:dark",Set.of("test:stone","test:dark_block"),"test:red",Set.of("test:stone","test:dark_block","test:red_block"),"test:other",Set.of("test:stone","test:dark_block","test:red_block","test:other_block"));
        var result=HarvestGeneration.expand(PATH,raw,(i,b)->switch(b){
            case "#test:dark" -> Map.of("test:dark",Set.of("test:dark_block"),"test:other",Set.of("test:dark_block"));
            case "#test:red" -> Map.of("test:red",Set.of("test:red_block"),"test:other",Set.of("test:red_block"));
            default -> all;
        });
        assertEquals(Set.of("test:dark_block"),result.trials().get("test:dark"));
        assertEquals(Set.of("test:red_block"),result.trials().get("test:red"));
        assertEquals(Set.of("test:other_block"),result.trials().get("test:other"));
        var path=TestPaths.read(PATH,result.path());
        var darkReceipt=HarvestGeneration.receipt(PATH,FAMILY,"test:dark");
        var dark=path.skills().stream().filter(s->s.id().equals(darkReceipt+"/skill")).findFirst().orElseThrow();
        var woodReceipt=HarvestGeneration.receipt(PATH,FAMILY,"test:wood");
        var track=io.github.heatwaveqc.tyr.progression.state.Track.empty().joinedAtRankOne(0).complete("test:wood_speed").complete(woodReceipt);
        assertEquals(0,io.github.heatwaveqc.tyr.progression.core.ProgressionMath.effectRank(path,track,dark,dark.effects().get(0)));
        assertEquals(1,io.github.heatwaveqc.tyr.progression.core.ProgressionMath.effectRank(path,track,dark,dark.effects().get(1)));
        assertEquals(0,io.github.heatwaveqc.tyr.progression.core.ProgressionMath.effectRank(path,track,dark,dark.effects().get(2)));
        var other=path.skills().stream().filter(s->s.id().equals(HarvestGeneration.receipt(PATH,FAMILY,"test:other")+"/skill")).findFirst().orElseThrow();
        assertEquals("#test:dark,#test:red",other.effects().getFirst().params().get("exclude_selectors"));
        var rules=List.of(new io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.Rule("native_speed","test:dark_block","test:dark",1200000,true,true),
            new io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.Rule("native","#test:pickaxe","test:other",0,true,true,"#test:dark,#test:red"));
        assertEquals(Set.copyOf(rules),Set.copyOf(io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.decode(io.github.heatwaveqc.tyr.progression.core.MiningPredictionRules.encode(rules))));
    }
    @Test void stableIdentityDoesNotDependOnRegistryOrdering(){
        var a=HarvestGeneration.receipt(PATH,FAMILY,"test:wood");
        assertEquals(a,HarvestGeneration.receipt(PATH,FAMILY,"test:wood"));
        assertNotEquals(a,HarvestGeneration.receipt("test:other",FAMILY,"test:wood"));
        assertNotEquals(a,HarvestGeneration.receipt(PATH,FAMILY,"test:gold"));
        var shuffled=new LinkedHashMap<String,Set<String>>();
        survey().entrySet().stream().sorted(Map.Entry.<String,Set<String>>comparingByKey().reversed())
            .forEach(e->shuffled.put(e.getKey(),e.getValue()));
        assertEquals(expand(JSON,survey()).path(),expand(JSON,shuffled).path());
    }
    @Test void companionToolCannotBypassExplicitMaterialReservation(){
        var raw=JsonParser.parseString(JSON).getAsJsonObject();
        var row=raw.getAsJsonArray("harvest_generation").get(0).getAsJsonObject();
        row.add("companion_tools",JsonParser.parseString("""
            {"test:wood":["test:wood_axe"]}
            """));
        row.add("exclusive_blocks",JsonParser.parseString("""
            {"#test:reserved":["test:final"]}
            """));
        var result=HarvestGeneration.expand(PATH,raw,(i,b)->b.equals("#test:reserved")
            ?Map.of("test:final",Set.of("test:obsidian")):survey());
        var path=TestPaths.read(PATH,result.path());
        var wood=path.skill(HarvestGeneration.receipt(PATH,FAMILY,"test:wood")+"/skill");
        assertEquals(2,wood.effects().size());
        assertTrue(wood.effects().stream().allMatch(e->"#test:reserved".equals(e.params().get("exclude_selectors"))));
        var last=path.skill(HarvestGeneration.receipt(PATH,FAMILY,"test:final")+"/skill");
        assertFalse(last.effects().getFirst().params().containsKey("exclude_selectors"));
        assertEquals(Set.of("test:obsidian"),result.trials().get("test:final"));
    }
}
