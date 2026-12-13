package io.github.heatwaveqc.tyr.progression.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.heatwaveqc.tyr.progression.foundation.HarvestCapabilityGraph;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BiFunction;

/** Expands configured tool families into ordinary achievement-backed skills.
 * Pure compiler; the caller supplies a native registry survey after tag binding. */
public final class HarvestGeneration {
    private HarvestGeneration(){}
    public record Result(JsonObject path,Map<String,Set<String>> trials) {
        public Result {trials=Map.copyOf(trials);}
    }
    private static final Set<String> FIELDS=Set.of("id","item_selector","block_selector",
        "count","after","prefer_tools","exclude_tools","training_blocks","companion_tools","harvest_selector","lane","unarmored","hud_group","baseline_families","phase","exclusive_blocks","speed_exceptions");
    private record Baseline(String blockSelector,Set<String> blocks,Set<String> tools,Set<String> receipts) {}
    private static String id(String value,boolean tag){
        if(!value.matches((tag?"#?":"")+"[a-z0-9_.-]+:[a-z0-9_./-]+"))
            throw new IllegalArgumentException("Invalid harvest generation ID/selector "+value);
        return value;
    }
    private static String value(JsonObject row,String key){
        if(!row.has(key)||!row.get(key).isJsonPrimitive()||!row.get(key).getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Missing/invalid harvest generation "+key);
        return row.get(key).getAsString();
    }
    private static JsonArray array(JsonObject row,String key){
        return row.has(key)?row.getAsJsonArray(key):new JsonArray();
    }
    private static List<String> ids(JsonObject row,String key){
        var list=new ArrayList<String>();
        for(var e:array(row,key)){
            if(!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isString())
                throw new IllegalArgumentException("Expected harvest generation ID");
            list.add(id(e.getAsString(),false));
        }
        if(new HashSet<>(list).size()!=list.size())throw new IllegalArgumentException("Duplicate "+key);
        return List.copyOf(list);
    }
    private static JsonArray strings(Collection<String> values){
        var array=new JsonArray();values.forEach(array::add);return array;
    }
    private static boolean bool(JsonObject row,String key,boolean fallback){
        if(!row.has(key))return fallback;
        if(!row.get(key).isJsonPrimitive()||!row.get(key).getAsJsonPrimitive().isBoolean())
            throw new IllegalArgumentException("Expected boolean "+key);
        return row.get(key).getAsBoolean();
    }
    /** Additional exact native tool representatives share the same earned receipt.
     * The training graph continues to use its original representative and scope.
     */
    private static Map<String,List<String>> companions(JsonObject row,Set<String> candidates){
        if(!row.has("companion_tools"))return Map.of();
        var raw=row.getAsJsonObject("companion_tools");
        if(raw.size()>256)throw new IllegalArgumentException("Too many companion material groups");
        var result=new TreeMap<String,List<String>>();
        for(var entry:raw.entrySet()){
            var key=id(entry.getKey(),false);
            if(!candidates.contains(key))throw new IllegalArgumentException("Unknown companion representative "+key);
            var list=new TreeSet<String>();
            var values=entry.getValue().getAsJsonArray();
            if(values.isEmpty()||values.size()>8)throw new IllegalArgumentException("Companion tool count");
            for(var e:values){
                if(!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isString())
                    throw new IllegalArgumentException("Expected exact companion tool ID");
                String tool=id(e.getAsString(),false);
                if(candidates.contains(tool)||!list.add(tool))
                    throw new IllegalArgumentException("Duplicate or graph representative companion "+tool);
            }
            result.put(key,List.copyOf(list));
        }
        return Map.copyOf(result);
    }
    /** Stable identity per path, family and exact tool ID, not graph order or fingerprint. */
    public static String receipt(String path,String family,String tool){
        return "tyr_progression:harvest/"+UUID.nameUUIDFromBytes(
            (path+"|"+family+"|"+tool).getBytes(StandardCharsets.UTF_8));
    }
    public static Result expand(String pathId,JsonObject input,
            BiFunction<String,String,Map<String,Set<String>>> survey){
        var copy=input.deepCopy();
        if(!copy.has("harvest_generation"))return new Result(copy,Map.of());
        var definitions=copy.remove("harvest_generation").getAsJsonArray();
        if(definitions.size()<1||definitions.size()>8)throw new IllegalArgumentException("Harvest generator count");
        var milestones=array(copy,"milestones");
        var skills=array(copy,"skills");
        var trials=new LinkedHashMap<String,Set<String>>();
        var families=new HashSet<String>();
        var candidateIds=new HashSet<String>();
        var baselines=new HashMap<String,Baseline>();
        for(var element:definitions){
            var row=element.getAsJsonObject();
            if(!FIELDS.containsAll(row.keySet()))throw new IllegalArgumentException("Unknown harvest generation field");
            String family=id(value(row,"id"),false);
            if(!families.add(family))throw new IllegalArgumentException("Duplicate harvest generator "+family);
            String items=id(value(row,"item_selector"),true),blocks=id(value(row,"block_selector"),true);
            int count=row.has("count")?row.get("count").getAsBigDecimal().intValueExact():5;
            if(count<1||count>1000)throw new IllegalArgumentException("Harvest trial count");
            var after=new TreeSet<>(ids(row,"after"));
            var baselineFamilies=ids(row,"baseline_families");
            var covered=new TreeSet<String>();
            var priorTools=new TreeSet<String>();
            for(String lower:baselineFamilies){
                var prior=baselines.get(lower);
                if(prior==null||!prior.blockSelector().equals(blocks))
                    throw new IllegalArgumentException("Baseline must be an earlier harvest family with the same block selector: "+lower);
                covered.addAll(prior.blocks());priorTools.addAll(prior.tools());after.addAll(prior.receipts());
            }
            var preferred=ids(row,"prefer_tools");
            var excluded=ids(row,"exclude_tools");
            var overrides=row.has("training_blocks")?row.getAsJsonObject("training_blocks"):new JsonObject();
            boolean unarmored=bool(row,"unarmored",false);
            String lane=row.has("lane")?value(row,"lane"):"Harvesting";
            String hudGroup=row.has("hud_group")?value(row,"hud_group"):"";
            String phase=row.has("phase")?value(row,"phase"):"";
            if(!Set.of("","classic","unlimited").contains(phase))throw new IllegalArgumentException("Invalid harvest phase");
            var fingerprints=new TreeMap<>(survey.apply(items,blocks));
            excluded.forEach(fingerprints::remove);
            var companionTools=companions(row,fingerprints.keySet());
            String harvestSelector=row.has("harvest_selector")?id(value(row,"harvest_selector"),true):blocks;
            // Opt-in native compatibility restrictions, applied to the graph and to the earned effect.
            var reservations=row.has("exclusive_blocks")?row.getAsJsonObject("exclusive_blocks"):new JsonObject();
            if(reservations.size()>8)throw new IllegalArgumentException("Too many exclusive block selectors");
            var exclusions=new TreeMap<String,Set<String>>();
            for(var entry:reservations.entrySet()){
                String selector=id(entry.getKey(),true);
                var permitted=new TreeSet<String>();
                for(var tool:entry.getValue().getAsJsonArray())permitted.add(id(tool.getAsString(),false));
                if(permitted.isEmpty()||!fingerprints.keySet().containsAll(permitted))
                    throw new IllegalArgumentException("Exclusive blocks need present native representatives");
                var reserved=new TreeSet<String>();
                survey.apply(items,selector).values().forEach(reserved::addAll);
                if(!Collections.disjoint(covered,reserved))
                    throw new IllegalArgumentException("Exclusive blocks already covered by baseline");
                fingerprints.replaceAll((tool,states)->{
                    if(permitted.contains(tool))return states;
                    exclusions.computeIfAbsent(tool,k->new TreeSet<>()).add(selector);
                    var remaining=new TreeSet<>(states);remaining.removeAll(reserved);return Set.copyOf(remaining);
                });
            }
            var speedExceptions=row.has("speed_exceptions")?row.getAsJsonObject("speed_exceptions"):new JsonObject();
            var usedSpeed=new HashSet<String>();
            // Earlier fully required families already provide their union; remove only those tools and blocks.
            priorTools.forEach(fingerprints::remove);
            var fullBlocks=new TreeSet<>(covered);
            fingerprints.values().forEach(fullBlocks::addAll);
            var fullTools=new TreeSet<>(priorTools);fullTools.addAll(fingerprints.keySet());
            if(!baselineFamilies.isEmpty())fingerprints.replaceAll((tool,states)->{
                var novel=new TreeSet<>(states);novel.removeAll(covered);return Set.copyOf(novel);
            });
            // The same exact signal cannot serve unrelated families in one path.
            for(String tool:fingerprints.keySet())if(!candidateIds.add(tool))
                throw new IllegalArgumentException("Representative used by multiple harvest generators "+tool);
            var groups=HarvestCapabilityGraph.plan(fingerprints,preferred);
            if(groups.isEmpty()&&baselineFamilies.isEmpty())throw new IllegalArgumentException("No harvest capabilities for "+family);
            var familyReceipts=new TreeSet<String>(after);
            var byId=new HashMap<String,HarvestCapabilityGraph.Group>();
            groups.forEach(g->byId.put(g.representative(),g));
            var resolved=new HashMap<String,List<String>>();
            var usedOverrides=new HashSet<String>();
            for(var group:groups){
                var tool=group.representative();
                var parentIds=new TreeSet<String>();
                parentIds.addAll(after);
                for(String lower:group.predecessors())parentIds.addAll(resolved.get(lower));
                var delta=HarvestCapabilityGraph.trainingBlocks(group,byId);
                if(delta.isEmpty()){
                    // Union of already-required branches supplies this whole capability.
                    // No impossible trial; forward its actual dependencies to descendants.
                    resolved.put(tool,List.copyOf(parentIds));
                    continue;
                }
                var selected=new TreeSet<>(delta);
                for(String equivalent:group.equivalents())if(overrides.has(equivalent)){
                    if(!usedOverrides.add(equivalent))throw new IllegalArgumentException("Duplicate training override");
                    var allowed=new TreeSet<String>();
                    for(var b:overrides.getAsJsonArray(equivalent))allowed.add(id(b.getAsString(),false));
                    if(allowed.isEmpty()||!delta.containsAll(allowed))
                        throw new IllegalArgumentException("Training blocks must be a nonempty subset of new capability: "+equivalent);
                    selected.retainAll(allowed);
                }
                if(selected.isEmpty())throw new IllegalArgumentException("Incompatible training block overrides "+tool);
                String receipt=receipt(pathId,family,tool);
                JsonObject speed=speedExceptions.has(tool)?speedExceptions.getAsJsonObject(tool):null;
                String speedTitle=null;
                if(speed!=null){
                    if(!Set.of("floor","target","title").equals(speed.keySet())||!overrides.has(tool)||selected.size()!=1||!unarmored)
                        throw new IllegalArgumentException("Special speed requires one explicit unarmored training block");
                    double floor=speed.get("floor").getAsDouble();
                    if(!Double.isFinite(floor)||floor<1||floor>2000000)throw new IllegalArgumentException("Invalid native speed floor");
                    id(value(speed,"target"),true);speedTitle=value(speed,"title");
                    if(speedTitle.isBlank()||speedTitle.length()>100)throw new IllegalArgumentException("Invalid speed trial title");
                    usedSpeed.add(tool);
                }
                var aliases=group.equivalents().stream().filter(t->!t.equals(tool))
                    .map(t->receipt(pathId,family,t)).sorted().toList();
                var criterion=new JsonObject();
                criterion.addProperty("event","material_harvest_trial");
                criterion.addProperty("target",tool);
                criterion.addProperty("count",count);
                var milestone=new JsonObject();
                milestone.addProperty("id",receipt);
                milestone.addProperty("strict_order",true);
                milestone.addProperty("notify_progress",true);
                milestone.addProperty("title",speedTitle==null?title("Harvesting: ",tool):"Trial: "+speedTitle);
                milestone.add("after",strings(parentIds));
                if(!hudGroup.isEmpty()){
                    var hud=new JsonObject();hud.addProperty("group",hudGroup);
                    var objective=new JsonObject();
                    var examples=selected.stream().limit(2).map(HarvestGeneration::readableId).toList();
                    String message="Break "+String.join(" or ",examples)+(unarmored?" barehanded and unarmored":" barehanded");
                    if(selected.size()>examples.size())message+=" (or other eligible blocks)";
                    objective.addProperty("text",message.length()<=240?message:message.substring(0,240));
                    var objectives=new JsonArray();objectives.add(objective);hud.add("objectives",objectives);
                    milestone.add("hud",hud);
                }
                milestone.add("completion_aliases",strings(aliases));
                var criteria=new JsonArray();criteria.add(criterion);milestone.add("criteria",criteria);
                milestones.add(milestone);
                var effect=new JsonObject();
                effect.addProperty("type","native_harvest");effect.addProperty("target",blocks);
                effect.addProperty("empty_hand",true);effect.addProperty("unarmored",unarmored);
                var params=new JsonObject();params.addProperty("tool",tool);
                var denied=exclusions.getOrDefault(tool,Set.of());
                if(!denied.isEmpty())params.addProperty("exclude_selectors",String.join(",",denied));
                effect.add("params",params);
                var skill=new JsonObject();
                skill.addProperty("id",receipt+"/skill");skill.addProperty("title",speedTitle==null?title("Harvest: ",tool):speedTitle);
                skill.addProperty("description",speed==null?"Complete the material harvesting challenge. Grants native drop eligibility, not mining speed.":"Grants native drop eligibility and compatible material-only mining speed after the sacrifice.");
                skill.addProperty("lane",lane);if(!phase.isEmpty())skill.addProperty("phase",phase);skill.addProperty("max_rank",1);skill.addProperty("base_cost",0);
                skill.add("auto_achievements",strings(List.of(receipt)));
                var effects=new JsonArray();effects.add(effect);
                if(speed!=null){
                    effects.add(speedEffect(tool,selected.iterator().next(),speed.get("floor").getAsDouble(),receipt));
                    effects.add(speedEffect(tool,value(speed,"target"),speed.get("floor").getAsDouble(),null));
                }
                // A collapsed equal-capability group shares its explicit companion
                // representatives. The ordinary native predicate is still decisive
                // for each individual block, never a numerical tier override.
                var extra=new TreeSet<String>();
                for(String equivalent:group.equivalents())
                    extra.addAll(companionTools.getOrDefault(equivalent,List.of()));
                if(extra.size()>32)throw new IllegalArgumentException("Too many companions for one material receipt");
                for(String companion:extra){
                    var companionEffect=new JsonObject();
                    companionEffect.addProperty("type","native_harvest");companionEffect.addProperty("target",harvestSelector);
                    companionEffect.addProperty("empty_hand",true);companionEffect.addProperty("unarmored",unarmored);
                    var companionParams=new JsonObject();companionParams.addProperty("tool",companion);
                    // Only named graph representatives may bypass a reserved block selector.
                    if(!reservations.isEmpty())companionParams.addProperty("exclude_selectors",String.join(",",new TreeSet<>(reservations.keySet())));
                    companionEffect.add("params",companionParams);effects.add(companionEffect);
                }
                skill.add("effects",effects);
                skills.add(skill);
                if(trials.putIfAbsent(tool,Set.copyOf(selected))!=null)
                    throw new IllegalArgumentException("Duplicate generated tool "+tool);
                resolved.put(tool,List.of(receipt));familyReceipts.add(receipt);
            }
            if(!usedOverrides.equals(overrides.keySet()))
                throw new IllegalArgumentException("Training override did not match an active material group");
            if(!usedSpeed.equals(speedExceptions.keySet()))throw new IllegalArgumentException("Speed exception did not match a unique representative");
            baselines.put(family,new Baseline(blocks,Set.copyOf(fullBlocks),Set.copyOf(fullTools),Set.copyOf(familyReceipts)));
        }
        // Prevent a manual milestone using the same tool signal from inheriting the generated scope.
        var seen=new HashSet<String>();
        for(var e:milestones)for(var c:array(e.getAsJsonObject(),"criteria")){
            var q=c.getAsJsonObject();
            if(q.has("event")&&q.get("event").getAsString().equals("material_harvest_trial")){
                String target=q.get("target").getAsString();
                if(trials.containsKey(target)&&!seen.add(target))
                    throw new IllegalArgumentException("Manual/generated material criterion collision "+target);
            }
        }
        copy.add("milestones",milestones);copy.add("skills",skills);
        return new Result(copy,trials);
    }
    private static JsonObject speedEffect(String tool,String target,double floor,String trial){
        var effect=new JsonObject();
        effect.addProperty("type","native_speed_floor");effect.addProperty("target",target);
        effect.addProperty("empty_hand",true);effect.addProperty("unarmored",true);
        var params=new JsonObject();params.addProperty("tool",tool);params.addProperty("floor",floor);
        if(trial!=null)params.addProperty("trial_milestone",trial);
        effect.add("params",params);return effect;
    }
    private static String readableId(String id){
        String[] parts=id.split(":",2);String name=parts[parts.length-1].replace('_',' ').replace('/',' ');
        return parts.length==2&&!parts[0].equals("minecraft")?parts[0].replace('_',' ')+" "+name:name;
    }
    private static String title(String prefix,String tool){
        String name=readableId(tool);String title=prefix+java.util.Arrays.stream(name.split(" ")).filter(s->!s.isBlank()).map(s->Character.toUpperCase(s.charAt(0))+s.substring(1)).collect(java.util.stream.Collectors.joining(" "));
        return title.length()<=120?title:title.substring(0,120);
    }
}
