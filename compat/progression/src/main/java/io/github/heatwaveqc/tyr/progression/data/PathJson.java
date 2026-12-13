package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.model.Definition;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import io.github.heatwaveqc.tyr.progression.runtime.EffectHandlers;
import io.github.heatwaveqc.tyr.progression.foundation.CapabilityRegistry;
import java.util.Set;

/** Strict data-only parser. Unknown effect types fail closed rather than silently executing. */
public final class PathJson {
    private PathJson() {}

    private static String str(JsonObject j, String key, String fallback) {
        return j.has(key) ? j.get(key).getAsString() : fallback;
    }
    private static int number(JsonObject j, String key, int fallback) {
        return j.has(key) ? j.get(key).getAsInt() : fallback;
    }
    private static double decimal(JsonObject j, String key, double fallback) {
        return j.has(key) ? j.get(key).getAsDouble() : fallback;
    }
    private static boolean flag(JsonObject j, String key) {
        return j.has(key) && j.get(key).getAsBoolean();
    }
    private static boolean strictFlag(JsonObject j, String key) {
        if (!j.has(key)) return false;
        var value=j.get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean())
            throw new IllegalArgumentException("Expected boolean "+key);
        return value.getAsBoolean();
    }
    private static JsonArray entries(JsonObject j, String key) {
        return j.has(key) ? j.getAsJsonArray(key) : new JsonArray();
    }
    private static List<String> strings(JsonObject j, String key) {
        List<String> out = new ArrayList<>();
        for (JsonElement entry : entries(j, key)) out.add(entry.getAsString());
        return out;
    }
    private static String id(String text) {
        String body = text.startsWith("#") ? text.substring(1) : text;
        if (!body.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Expected namespaced ID/tag: " + text);
        return text;
    }
    private static String selector(String text) {
        return "*".equals(text) ? text : id(text);
    }
    private static String event(String text) {
        if (!Set.of("kill", "unarmed_kill", "block_break", "barehand_block_break", "external", "food_consumed", "food_discovered", "animal_petted", "advancement", "item_crafted", "dimension_entered", "material_harvest_trial", "height_fall_trial", "observed_trial", "animal_petted_unique", "arrow_dodged", "strict_fist_victory", "submerged_barehand_harvest", "native_harvest_success", "animal_bred").contains(text))
            throw new IllegalArgumentException("Unsupported event " + text);
        return text;
    }

    public static Definition.Path read(String pathId, JsonObject source) {
        return read(pathId, source, EffectHandlers.registry().beginCompilation());
    }

    /** Same parser for a reload-local candidate or isolated extension fixture. */
    public static Definition.Path read(String pathId, JsonObject source, CapabilityRegistry.Compilation<?> handlers) {
        id(pathId);
        if (number(source,"schema",0) != 1) throw new IllegalArgumentException("schema must be 1");
        if (!Set.of("admin","manual","sunset","potion","automatic","food","entity_offering").contains(str(source,"enrollment","admin")))
            throw new IllegalArgumentException("Unknown enrollment mechanism");
        FoodRiteSpec.parse(source);
        EntityOfferingSpec.parse(source);
        PotionEnrollmentTrigger.parse(source); // fail closed before path is accepted
        HunterXpPolicy.parse(source); // strictly validate any dynamic XP policy
        HunterMutationPolicy.parse(source); // blacklist, hunger and target must be safe
        List<Long> thresholds = new ArrayList<>();
        for (JsonElement el : entries(source,"rank_xp")) {
            long n = el.getAsLong();
            if (n < 0 || (!thresholds.isEmpty() && n <= thresholds.getLast()))
                throw new IllegalArgumentException("rank_xp must be strictly increasing");
            thresholds.add(n);
        }
        if (thresholds.isEmpty() || thresholds.size() > 200 || thresholds.getFirst() != 0)
            throw new IllegalArgumentException("rank_xp must start at 0 and contain 1..200 entries");
        int declaredMax = number(source,"max_level",thresholds.size());
        if (declaredMax != thresholds.size())
            throw new IllegalArgumentException("max_level must equal rank_xp length");
        int pointsPerRank = number(source,"points_per_rank",1);
        if (pointsPerRank < 0 || pointsPerRank > 1000)
            throw new IllegalArgumentException("Bad points_per_rank");

        List<Definition.Activity> activities = new ArrayList<>();
        for (JsonElement el : entries(source,"activities")) {
            JsonObject j = el.getAsJsonObject();
            long xp = j.get("xp").getAsLong();
            int cooldown = number(j,"cooldown_ticks",0);
            if (xp < 0 || xp > 1000000 || cooldown < 0 || cooldown > 72000)
                throw new IllegalArgumentException("Bad activity award/cooldown");
            activities.add(new Definition.Activity(event(str(j,"event","")),
                selector(str(j,"target","")),xp,cooldown));
        }

        List<Definition.Milestone> milestones = new ArrayList<>();
        Set<String> milestonesSeen = new HashSet<>();
        for (JsonElement el : entries(source,"milestones")) {
            JsonObject j = el.getAsJsonObject();
            String mid = id(str(j,"id",""));
            if (!milestonesSeen.add(mid)) throw new IllegalArgumentException("Duplicate milestone " + mid);
            List<Definition.Criterion> criteria = new ArrayList<>();
            for (JsonElement child : entries(j,"criteria")) {
                JsonObject c = child.getAsJsonObject();
                int n = number(c,"count",1);
                if (n < 1 || n > 1000000) throw new IllegalArgumentException("Bad criterion count");
                String kind=event(str(c,"event",""));
                String target=selector(str(c,"target",""));
                if((kind.equals("animal_petted_unique")||kind.equals("arrow_dodged")||kind.equals("animal_bred"))&&n>256)
                    throw new IllegalArgumentException("Distinct trial count exceeds 256");
                if(kind.equals("material_harvest_trial")&&(!strictFlag(j,"strict_order")
                    ||target.startsWith("#")||target.equals("*")))
                    throw new IllegalArgumentException("Material trial requires strict_order and an exact representative tool ID");
                if(kind.equals("submerged_barehand_harvest")&&!strictFlag(j,"strict_order"))
                    throw new IllegalArgumentException("Submerged harvest trial requires strict_order");
                criteria.add(new Definition.Criterion(kind,target,n));
            }
            if (criteria.isEmpty()) throw new IllegalArgumentException("No criteria for " + mid);
            long xp = j.has("xp") ? j.get("xp").getAsLong() : 0;
            int points = number(j,"points",0);
            if (xp < 0 || xp > 1000000 || points < 0 || points > 10000)
                throw new IllegalArgumentException("Unsafe milestone reward");
            String fixedSystem="";
            long fixedAmount=0;
            if(j.has("fixed_reward")){
                JsonObject reward=j.getAsJsonObject("fixed_reward");
                if(!reward.keySet().equals(Set.of("system","xp")))
                    throw new IllegalArgumentException("Invalid fixed milestone reward");
                fixedSystem=id(reward.get("system").getAsString());
                fixedAmount=reward.get("xp").getAsBigDecimal().longValueExact();
            }
            milestones.add(new Definition.Milestone(mid,criteria,strings(j,"after"),xp,points,
                str(j,"title",""),flag(j,"notify_progress"),fixedSystem,fixedAmount,strictFlag(j,"strict_order"),strings(j,"completion_aliases")));
        }

        List<Definition.Skill> skills = new ArrayList<>();
        Set<String> skillsSeen = new HashSet<>();
        for (JsonElement el : entries(source,"skills")) {
            JsonObject j = el.getAsJsonObject();
            String sid = id(str(j,"id",""));
            if (!skillsSeen.add(sid)) throw new IllegalArgumentException("Duplicate skill " + sid);
            int max = number(j,"max_rank",1);
            int required = number(j,"required_rank",1);
            int base = number(j,"base_cost",1);
            int step = number(j,"step_cost",0);
            if (max < 1 || max > 100 || required < 1 || required > thresholds.size()
                || base < 0 || step < 0 || (long) base + (long) max * step > Integer.MAX_VALUE)
                throw new IllegalArgumentException("Invalid skill budget for " + sid);
            List<Integer> prices=new ArrayList<>();
            for(var cost:entries(j,"rank_costs")){
                int n=cost.getAsBigDecimal().intValueExact();
                if(n<0)throw new IllegalArgumentException("Negative rank price");
                prices.add(n);
            }
            if(j.has("rank_costs")&&(prices.size()!=max||j.has("base_cost")||j.has("step_cost")))
                throw new IllegalArgumentException("rank_costs must cover every rank and replace linear cost");
            List<Integer> rankRequirements=new ArrayList<>();
            for(var need:entries(j,"rank_level_requirements")){
                int n=need.getAsBigDecimal().intValueExact();
                if(n<1||n>thresholds.size()||!rankRequirements.isEmpty()&&n<rankRequirements.getLast())
                    throw new IllegalArgumentException("Invalid rank level gate");
                rankRequirements.add(n);
            }
            if(j.has("rank_level_requirements")&&(rankRequirements.size()!=max||j.has("required_rank")))
                throw new IllegalArgumentException("rank_level_requirements must cover all ranks and replace required_rank");
            List<Integer> investedRequirements=new ArrayList<>();
            for(var need:entries(j,"rank_invested_requirements")){
                if(!need.isJsonPrimitive()||!need.getAsJsonPrimitive().isNumber())
                    throw new IllegalArgumentException("Invested rank gate must be an integer");
                investedRequirements.add(need.getAsBigDecimal().intValueExact());
            }
            if(j.has("rank_invested_requirements")&&(investedRequirements.size()!=max
                || j.has("auto_achievements") || j.has("refundable")&&!flag(j,"refundable")))
                throw new IllegalArgumentException("Invested gates require a refundable purchased rank schedule");
            RankPurchaseSpec.gates(j,max);
            if(j.has("live_rank_when")){
                var schedule=j.get("live_rank_when");
                if(!schedule.isJsonArray()||schedule.getAsJsonArray().size()!=max||j.has("auto_achievements")||j.has("auto_ranks")||j.has("activation"))
                    throw new IllegalArgumentException("live_rank_when requires a passive purchased skill and one condition per rank");
                for(var condition:schedule.getAsJsonArray()){
                    if(!condition.isJsonObject())throw new IllegalArgumentException("live_rank_when requires condition objects");
                    var typeNode=condition.getAsJsonObject().get("type");
                    if(typeNode==null||!typeNode.isJsonPrimitive()||!typeNode.getAsJsonPrimitive().isString()||typeNode.getAsString().isBlank())
                        throw new IllegalArgumentException("live_rank_when requires a condition type");
                    // The native registry compiles every condition before publishing the snapshot.
                    // Keep PathJson free of server-only classes for offline schema checks.
                }
            }
            List<Definition.Effect> effects = new ArrayList<>();
            for (JsonElement effect : entries(j,"effects")) {
                JsonObject f = effect.getAsJsonObject();
                String type = str(f,"type","");
                if (!handlers.known(type))
                    throw new IllegalArgumentException("Unregistered effect handler: " + type);
                String attribute = str(f,"attribute","");
                String target = str(f,"target","");
                String weapon = str(f,"weapon","");
                String damageTag = str(f,"damage_tag","");
                if (!attribute.isEmpty()) id(attribute);
                if (!target.isEmpty()) selector(target);
                if (!weapon.isEmpty()) selector(weapon);
                if (!damageTag.isEmpty()) selector(damageTag);
                String operation = str(f,"operation","add_value");
                if (!Set.of("add_value","add_multiplied_base","add_multiplied_total").contains(operation))
                    throw new IllegalArgumentException("Bad attribute operation");
                double amount = decimal(f,"per_rank",0);
                int tier = number(f,"tier",0);
                if (!Double.isFinite(amount) || Math.abs(amount) > 10000 || tier < 0 || tier > 5)
                    throw new IllegalArgumentException("Unsafe effect value");
                Map<String,String> params = new HashMap<>();
                if (f.has("params")) {
                    f.getAsJsonObject("params").entrySet().forEach(entry -> {
                        String value = entry.getValue().getAsString();
                        if (entry.getKey().length() > 80 || value.length() > 1024)
                            throw new IllegalArgumentException("Effect parameter too long");
                        params.put(entry.getKey(),value);
                    });
                }
                List<Double> rankValues=new ArrayList<>();
                for(var value:entries(f,"rank_values")){
                    double n=value.getAsDouble();
                    if(!Double.isFinite(n)||Math.abs(n)>1000000)throw new IllegalArgumentException("Unsafe rank value");
                    rankValues.add(n);
                }
                if(f.has("rank_values")&&(rankValues.size()!=max||f.has("per_rank")))
                    throw new IllegalArgumentException("rank_values must cover every rank and replace per_rank");
                // A trial may expose only the specified effect of a single-rank
                // achievement-backed skill, never ownership or its other effects.
                if(params.containsKey("trial_milestone")){
                    String trial=params.get("trial_milestone");
                    var achievement=entries(j,"auto_achievements");
                    if(max!=1||achievement.size()!=1||!achievement.get(0).getAsString().equals(trial)
                            ||j.has("auto_ranks")||j.has("activation")
                            ||params.containsKey("requires_milestone")
                            ||milestones.stream().noneMatch(m->m.id().equals(trial)&&m.strictOrder()))
                        throw new IllegalArgumentException("Trial effect must belong to a single-rank achievement skill with matching strict milestone: "+sid);
                }
                if(j.has("live_rank_when")&&(!type.equals("attribute")||params.containsKey("trial_milestone")))
                    throw new IllegalArgumentException("live_rank_when currently supports passive attribute effects only");
                var parsedEffect=new Definition.Effect(type,attribute,operation,target,weapon,damageTag,
                    amount,tier,flag(f,"empty_hand"),flag(f,"unarmored"),params,rankValues);
                handlers.validateSkill(parsedEffect,sid,j.has("activation"),()->ActivationSpec.read(j));
                if(rankValues.isEmpty())handlers.validate(parsedEffect);
                else{
                    // Only handlers whose numeric contribution is explicitly rank-scaled opt into this schema.
                    if(!handlers.supportsRankValues(type))
                        throw new IllegalArgumentException("rank_values not supported for "+type);
                    for(int rank=1;rank<=max;rank++){
                        var effective=parsedEffect.atRank(rank);
                        if(Math.abs(effective.amountPerRank())>10000)
                            throw new IllegalArgumentException("Unsafe rank value for "+type);
                        handlers.validate(effective);
                    }
                }
                effects.add(parsedEffect);
            }
            List<Integer> auto = new ArrayList<>();
            for (JsonElement r : entries(j,"auto_ranks")) {
                int at = r.getAsInt();
                if (at < 1 || at > thresholds.size() || (!auto.isEmpty() && at <= auto.getLast()))
                    throw new IllegalArgumentException("auto_ranks must ascend within path ranks");
                auto.add(at);
            }
            String choiceGroup = str(j,"choice_group","");
            if (!choiceGroup.isEmpty()) id(choiceGroup);
            List<String> anySkills = strings(j,"requires_any_skills");
            if (auto.size() > max || (!auto.isEmpty() && (!strings(j,"requires_skills").isEmpty()
                    || !anySkills.isEmpty() || !strings(j,"requires_milestones").isEmpty()
                    || !choiceGroup.isEmpty())))
                throw new IllegalArgumentException("Automatic baseline cannot have paid prerequisites or choices");
            if(j.has("live_rank_when")&&effects.isEmpty())throw new IllegalArgumentException("live_rank_when requires an attribute effect");
            skills.add(new Definition.Skill(sid,max,required,base,step,strings(j,"requires_skills"),
                anySkills, strings(j,"requires_milestones"),choiceGroup,auto,effects,prices,rankRequirements,investedRequirements));
        }
        for (Definition.Skill skill : skills) {
            for (String needed : skill.requiresSkills()) {
                if (!skillsSeen.contains(needed))
                    throw new IllegalArgumentException("Unknown required skill " + needed);
                if (!skill.choiceGroup().isEmpty() && skills.stream().anyMatch(other ->
                    other.id().equals(needed) && other.choiceGroup().equals(skill.choiceGroup())))
                    throw new IllegalArgumentException("Choice cannot require mutually exclusive skill " + needed);
            }
            for (String needed : skill.requiresAnySkills())
                if (!skillsSeen.contains(needed))
                    throw new IllegalArgumentException("Unknown alternative required skill " + needed);
            if (!skill.choiceGroup().isEmpty() && !skill.requiresAnySkills().isEmpty() &&
                skill.requiresAnySkills().stream().allMatch(needed -> skills.stream().anyMatch(other ->
                    other.id().equals(needed) && other.choiceGroup().equals(skill.choiceGroup()))))
                throw new IllegalArgumentException("All alternatives mutually exclusive with " + skill.id());
            if (!skill.choiceGroup().isEmpty() &&
                    skill.requiresSkills().contains(skill.id()))
                throw new IllegalArgumentException("Self-required skill " + skill.id());
            for (String needed : skill.requiresMilestones())
                if (!milestonesSeen.contains(needed))
                    throw new IllegalArgumentException("Unknown required milestone " + needed);
        }
        for (Definition.Milestone m : milestones)
            for (String prereq : m.after())
                if (!milestonesSeen.contains(prereq))
                    throw new IllegalArgumentException("Unknown milestone prerequisite " + prereq);
        Set<String> receiptIds=new HashSet<>(milestonesSeen);
        for(var milestone:milestones)for(String alias:milestone.completionAliases())
            if(!receiptIds.add(alias))throw new IllegalArgumentException("Duplicate milestone receipt ID "+alias);
        // Milestone prerequisites must be reachable, including strict sequences.
        Map<String,Integer> milestoneVisits = new HashMap<>();
        for (var milestone : milestones) checkMilestoneAcyclic(milestone.id(),milestones,milestoneVisits);
        // Fail closed on circular dependency graphs, even via alternative branches.
        Map<String,Integer> visits = new HashMap<>();
        for (Definition.Skill skill : skills) checkAcyclic(skill.id(),skills,visits);
        return new Definition.Path(pathId,str(source,"exclusive_group",""),
            thresholds,pointsPerRank,activities,milestones,skills);
    }
    private static void checkMilestoneAcyclic(String id,List<Definition.Milestone> milestones,
                                              Map<String,Integer> visits) {
        int visit=visits.getOrDefault(id,0);
        if(visit==2)return;
        if(visit==1)throw new IllegalArgumentException("Cyclic milestone prerequisites at "+id);
        visits.put(id,1);
        for(var milestone:milestones)if(milestone.id().equals(id))
            for(String prerequisite:milestone.after())checkMilestoneAcyclic(prerequisite,milestones,visits);
        visits.put(id,2);
    }
    private static void checkAcyclic(String id, List<Definition.Skill> skills,
                                     Map<String,Integer> visits) {
        int visit = visits.getOrDefault(id,0);
        if (visit == 2) return;
        if (visit == 1) throw new IllegalArgumentException("Cyclic skill prerequisites at " + id);
        visits.put(id,1);
        for (Definition.Skill skill : skills) {
            if (!skill.id().equals(id)) continue;
            for (String prerequisite : skill.requiresSkills())
                checkAcyclic(prerequisite,skills,visits);
            for (String prerequisite : skill.requiresAnySkills())
                checkAcyclic(prerequisite,skills,visits);
        }
        visits.put(id,2);
    }

}
