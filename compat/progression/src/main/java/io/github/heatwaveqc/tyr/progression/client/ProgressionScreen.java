package io.github.heatwaveqc.tyr.progression.client;

import com.google.gson.*;
import io.github.heatwaveqc.tyr.progression.foundation.SkillGraph;
import io.github.heatwaveqc.tyr.progression.network.ProgressionMenuNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

/** Epiphany-inspired connected module/tree browser, backed solely by server snapshots.
 * Uses the attributed Epiphany-derived TreeLayout. No upstream LDLib2 UI or assets required.
 */
public final class ProgressionScreen extends Screen {
    private static final int NODE_W=88,NODE_H=34,GAP_X=8,GAP_Y=16;
    private String pathId,selection="";
    private JsonObject data;
    private List<String> paths=List.of();
    private final Map<String,JsonObject> nodes=new LinkedHashMap<>();
    private SkillGraph.Graph graph;
    private int layoutColumns;
    private boolean noActivePaths;
    private boolean hideMastered,inspectorOpen;
    private int zoomStep=2,inspectorScroll;
    private static final float[] ZOOM={.75f,.875f,1f,1.125f,1.25f,1.5f};
    private float zoom(){return ZOOM[zoomStep];}
    private Button zoomOut,zoomIn,masteredFilter,details;
    private String lane(JsonObject n){return n.has("lane")&&!n.get("lane").getAsString().isBlank()?n.get("lane").getAsString():"General";}
    private void changeZoom(int delta){int next=Math.max(0,Math.min(ZOOM.length-1,zoomStep+delta));if(next==zoomStep)return;zoomStep=next;if(data!=null){relayout();clampPan();}}
    private void toggleMastered(){hideMastered=!hideMastered;if(data!=null){relayout();if(!graph.layout().positions().containsKey(selection)){selection="";currencyChoice="";}clampPan();}}
    private void closeInspector(){inspectorOpen=false;inspectorScroll=0;}
    private void openInspector(){if(nodes.containsKey(selection)||selectedChallenge()!=null){inspectorOpen=true;inspectorScroll=0;}}
    private boolean unlimitedView,challengeOnly;
    private String challengeSelection="";
    private int leftScroll,rightScroll;
    private Button phaseToggle,railToggle;
    private static final int RAIL_W=110,RAIL_ROW=28;
    private List<JsonObject> challengeLanes(){
        if(data==null||!data.has("challenge_lanes")||unlimitedView)return List.of();
        var result=new ArrayList<JsonObject>();for(var e:data.getAsJsonArray("challenge_lanes"))result.add(e.getAsJsonObject());return result;
    }
    private List<JsonObject> railLanes(String side){return challengeLanes().stream().filter(g->g.get("side").getAsString().equals(side)).toList();}
    private boolean wideRails(){return width>=480&&!challengeLanes().isEmpty();}
    private boolean railsOnly(){return !wideRails()&&challengeOnly&&!challengeLanes().isEmpty();}
    private boolean graduationVisible(){return phased()&&!unlimitedView;}
    private boolean capstone(JsonObject n){return n.has("presentation_role")&&n.get("presentation_role").getAsString().equals("capstone");}
    private String localized(JsonObject n,String text,String key){String fallback=n.get(text).getAsString();return n.has(key)&&!n.get(key).getAsString().isEmpty()?Component.translatableWithFallback(n.get(key).getAsString(),fallback).getString():fallback;}
    private boolean phased(){return data!=null&&data.has("phase_gate");}
    private boolean phaseUnlocked(){return phased()&&data.get("phase_unlocked").getAsBoolean();}
    private boolean visiblePhase(JsonObject node){return !phased()||(node.has("phase")&&node.get("phase").getAsString().equals("unlimited"))==unlimitedView;}
    private boolean railReward(JsonObject node){
        if(challengeLanes().isEmpty()||!reward(node)||node.has("activation_mode")||node.get("maximum").getAsInt()!=1)return false;
        var achievements=strings(node,"auto_achievements");
        if(achievements.size()!=1)return false;
        return challengeLanes().stream().anyMatch(g->{for(var e:g.getAsJsonArray("entries"))if(e.getAsJsonObject().get("id").getAsString().equals(achievements.getFirst()))return true;return false;});
    }
    private boolean onCanvas(JsonObject node){return visiblePhase(node)&&!railReward(node)&&(!hideMastered||!mastered(node)||node.has("activation_mode")||capstone(node));}
    private void resetView(){challengeSelection="";selection="";currencyChoice="";closeChoice();panX=0;panY=0;relayout();clampPan();}
    private void resetRails(){leftScroll=0;rightScroll=0;challengeSelection="";challengeOnly=false;unlimitedView=false;}
    private JsonObject selectedChallenge(){for(var g:challengeLanes())for(var e:g.getAsJsonArray("entries")){var n=e.getAsJsonObject();if(n.get("id").getAsString().equals(challengeSelection))return n;}return null;}
    private List<String> challengeRewards(String id){return nodes.entrySet().stream().filter(e->strings(e.getValue(),"auto_achievements").contains(id)).map(e->title(e.getValue(),e.getKey())).toList();}
    private Button previousPath,nextPath;
    private String choiceGroup="",choiceCandidate="",choiceCurrency="";
    private int choiceScroll;
    private boolean choicePending;
    private final Map<String,List<String>> choiceNodes=new LinkedHashMap<>();
    private static boolean reward(JsonObject n){return n.has("auto")&&n.get("auto").getAsBoolean();}
    private static boolean toggle(JsonObject n){return n.has("activation_mode")&&n.get("activation_mode").getAsString().equals("toggle")&&n.get("owned").getAsInt()>0;}
    private static boolean mastered(JsonObject n){return n.get("owned").getAsInt()>=n.get("maximum").getAsInt();}
    private int columns(){return Math.max(1,Math.min(16,(int)((((viewportRight()-viewportLeft()-16)/zoom())+GAP_X)/(NODE_W+GAP_X))));}
    private static String group(JsonObject n){return n.has("choice_group")?n.get("choice_group").getAsString():"";}
    private List<String> options(String group){return nodes.entrySet().stream().filter(e->group(e.getValue()).equals(group)&&onCanvas(e.getValue())&&e.getValue().get("owned").getAsInt()==0).map(Map.Entry::getKey).toList();}
    private boolean unresolved(String group){return !group.isEmpty()&&nodes.values().stream().noneMatch(n->group(n).equals(group)&&n.get("owned").getAsInt()>0);}
    private void closeChoice(){choiceGroup="";choiceCandidate="";choiceCurrency="";choiceScroll=0;choicePending=false;}
    private void openChoice(String group){closeChoice();choiceGroup=group;}
    private void relayout(){
        layoutColumns=columns();
        choiceNodes.clear();
        var suppressed=new HashSet<String>();
        for(var n:nodes.values()){
            String group=group(n);
            if(!onCanvas(n)||!unresolved(group))continue;
            var ids=options(group);
            if(ids.size()>1&&!choiceNodes.containsKey(ids.getFirst())){
                choiceNodes.put(ids.getFirst(),ids);
                suppressed.addAll(ids.subList(1,ids.size()));
            }
        }
        var specs=new ArrayList<SkillGraph.Skill>();
        var lanes=new LinkedHashMap<String,Integer>();
        if(data!=null)for(String lane:strings(data,"lane_order"))lanes.putIfAbsent(lane,lanes.size());
        for(var row:nodes.values()){
            String id=row.get("id").getAsString();
            if(suppressed.contains(id)||!onCanvas(row))continue;
            String lane=lane(row);
            int order=lanes.computeIfAbsent(lane,k->lanes.size());
            // A collapsed choice is not an earned prerequisite. Show only common real edges.
            var members=choiceNodes.getOrDefault(id,List.of(id));
            var all=strings(row,"requires").stream().filter(k->nodes.containsKey(k)&&onCanvas(nodes.get(k))&&!suppressed.contains(k)&&members.stream().allMatch(m->strings(nodes.get(m),"requires").contains(k))).toList();
            var any=strings(row,"requires_any").stream().filter(k->nodes.containsKey(k)&&onCanvas(nodes.get(k))&&!suppressed.contains(k)&&members.stream().allMatch(m->strings(nodes.get(m),"requires_any").contains(k))).toList();
            specs.add(new SkillGraph.Skill(id,order,all,any));
        }
        graph=SkillGraph.arrangeGrouped(specs,layoutColumns,NODE_W,NODE_H,GAP_X,GAP_Y);
    }
    private final Map<String,int[]> panByPath=new HashMap<>();
    private int panX,panY,ticks;
    private Button purchase,respec,activate,currencyButton,bindKey;
    private String capturePath="",captureSkill="",bindingNotice="";
    private String currencyChoice="";
    private boolean confirmRespec;
    public ProgressionScreen(String pathId){super(Component.literal("Progression"));this.pathId=pathId;}
    private void request(){PacketDistributor.sendToServer(new ProgressionMenuNetwork.Request(pathId));}
    private static List<String> strings(JsonObject row,String key){
        List<String> result=new ArrayList<>();
        if(row.has(key))for(var entry:row.getAsJsonArray(key))result.add(entry.getAsString());
        return result;
    }
    private static List<JsonObject> purchaseSources(JsonObject node){
        if(node==null||!node.has("purchase_sources"))return List.of();
        var result=new ArrayList<JsonObject>();
        for(var row:node.getAsJsonArray("purchase_sources"))result.add(row.getAsJsonObject());
        return result;
    }
    private JsonObject selectedSource(JsonObject node){
        var sources=purchaseSources(node);
        if(sources.isEmpty())return null;
        return sources.stream().filter(row->row.get("system").getAsString().equals(currencyChoice))
                .findFirst().orElse(sources.getFirst());
    }
    private String selectedCurrency(JsonObject node){
        var selected=selectedSource(node);
        return selected==null?"":selected.get("system").getAsString();
    }
    private boolean selectedBuyable(JsonObject node){
        var selected=selectedSource(node);
        return selected!=null && selected.get("buyable").getAsBoolean();
    }
    private void cycleCurrency(){
        var sources=purchaseSources(nodes.get(selection));
        if(sources.size()<2)return;
        int current=0;
        for(int i=0;i<sources.size();i++)
            if(sources.get(i).get("system").getAsString().equals(currencyChoice))current=i;
        currencyChoice=sources.get((current+1)%sources.size()).get("system").getAsString();
    }
    private static String label(String id){
        String name=id.substring(id.lastIndexOf(':')+1).replace('_',' ');
        return name.isEmpty()?"":Character.toUpperCase(name.charAt(0))+name.substring(1);
    }
    private static String title(JsonObject row,String fallback){
        return row!=null&&row.has("title")&&!row.get("title").getAsString().isEmpty()?row.get("title").getAsString():label(fallback);
    }
    public static void receive(String json){
        if(!(Minecraft.getInstance().screen instanceof ProgressionScreen screen))return;
        try{
            JsonObject parsed=JsonParser.parseString(json).getAsJsonObject();
            String received=parsed.get("path").getAsString();
            if(!screen.pathId.isEmpty()&&!screen.pathId.equals(received)&&strings(parsed,"paths").contains(screen.pathId))return;
            boolean switched=!screen.pathId.equals(received);
            screen.pathId=received;screen.paths=List.copyOf(strings(parsed,"paths"));
            screen.noActivePaths=received.isEmpty();
            if(switched||screen.noActivePaths){screen.resetRails();screen.closeChoice();screen.closeInspector();screen.selection="";screen.currencyChoice="";screen.capturePath="";screen.captureSkill="";screen.bindingNotice="";screen.panX=0;screen.panY=0;screen.confirmRespec=false;if(screen.respec!=null)screen.respec.setMessage(Component.literal("Respec"));}
            if(screen.noActivePaths){screen.nodes.clear();screen.choiceNodes.clear();screen.graph=null;screen.data=null;return;}
            var next=new LinkedHashMap<String,JsonObject>();
            for(var entry:parsed.getAsJsonArray("skills")){
                var row=entry.getAsJsonObject();String id=row.get("id").getAsString();
                next.put(id,row);
            }
            // Filter only alternatives made impossible by an already committed choice.
            var hidden=io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.hiddenChoices(next.values().stream().map(n->new io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.Choice(n.get("id").getAsString(),n.has("choice_group")?n.get("choice_group").getAsString():"",n.get("owned").getAsInt(),strings(n,"requires"),strings(n,"requires_any"))).toList());
            hidden.forEach(next::remove);
            screen.nodes.clear();screen.nodes.putAll(next);screen.data=parsed;
            if(!screen.phaseUnlocked())screen.unlimitedView=false;
            if(screen.challengeLanes().isEmpty())screen.challengeOnly=false;
            screen.relayout();
            if(!next.containsKey(screen.selection)||!screen.graph.layout().positions().containsKey(screen.selection)){screen.selection="";screen.currencyChoice="";if(screen.selectedChallenge()==null)screen.closeInspector();}
            var current=screen.nodes.get(screen.selection);
            if(current!=null)screen.currencyChoice=screen.selectedCurrency(current);
            if(!screen.choiceGroup.isEmpty()){
                if(!screen.unresolved(screen.choiceGroup)||screen.options(screen.choiceGroup).isEmpty())screen.closeChoice();
                else{screen.choicePending=false;if(!screen.nodes.containsKey(screen.choiceCandidate)){screen.choiceCandidate="";screen.choiceCurrency="";}}
            }
            screen.clampPan();
        }catch(RuntimeException ignored){/* malformed or incomplete network update does not replace the last valid view */}
    }
    @Override protected void init(){
        int x=10,y=28;
        previousPath=addRenderableWidget(Button.builder(Component.literal("<"),b->cycle(-1)).bounds(x,y,24,20).build());
        nextPath=addRenderableWidget(Button.builder(Component.literal(">"),b->cycle(1)).bounds(x+29,y,24,20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(Math.max(10,width-66),height-25,56,20).build());
        purchase=addRenderableWidget(Button.builder(Component.literal("Learn rank"),b->{
            JsonObject n=nodes.get(selection);
            if(n!=null&&selectedBuyable(n)){
                if(n.has("external_reward") && n.get("external_reward").getAsBoolean())
                    PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"external_buy",selection,selectedCurrency(n)));
                else PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"buy",selection,selectedCurrency(n)));
            }
        }).bounds(10,height-25,90,20).build());
        respec=addRenderableWidget(Button.builder(Component.literal("Respec"),b->{
            if(data==null||!data.get("joined").getAsBoolean())return;
            if(!confirmRespec){confirmRespec=true;respec.setMessage(Component.literal("Confirm reset"));}
            else{confirmRespec=false;respec.setMessage(Component.literal("Respec"));
                PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"respec","",""));}
        }).bounds(105,height-25,94,20).build());
        activate=addRenderableWidget(Button.builder(Component.literal("Activate"),b->{
            var node=nodes.get(selection);
            if(node!=null&&node.has("activation_ready")&&node.get("activation_ready").getAsBoolean())
                PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"activate",selection,""));
        }).bounds(204,height-25,80,20).build());
        currencyButton=addRenderableWidget(Button.builder(Component.literal("Currency"),b->
            cycleCurrency()).bounds(289,height-25,126,20).build());
        bindKey=addRenderableWidget(Button.builder(Component.literal("Bind key"),b->{
            if(!captureSkill.isEmpty()){capturePath="";captureSkill="";bindingNotice="";return;}
            var node=nodes.get(selection);
            if(node!=null&&node.has("activation_mode")){
                if(NativeSkillKeys.has(pathId,selection)){
                    bindingNotice="Configure this key in Options > Controls";return;
                }
                capturePath=pathId;captureSkill=selection;bindingNotice="";
            }
        }).bounds(Math.max(12,width-150),6,138,20).build());
        phaseToggle=addRenderableWidget(Button.builder(Component.literal("Classic"),b->{if(phaseUnlocked()){unlimitedView=!unlimitedView;challengeOnly=false;resetView();}}).bounds(Math.max(4,width-124),28,114,20).build());
        railToggle=addRenderableWidget(Button.builder(Component.literal("Challenges"),b->{challengeOnly=!challengeOnly;resetView();}).bounds(Math.max(4,width-228),28,100,20).build());
        zoomOut=addRenderableWidget(Button.builder(Component.literal("-"),b->changeZoom(-1)).bounds(Math.max(4,width-168),50,24,14).build());
        zoomIn=addRenderableWidget(Button.builder(Component.literal("+"),b->changeZoom(1)).bounds(Math.max(4,width-141),50,24,14).build());
        masteredFilter=addRenderableWidget(Button.builder(Component.literal("Hide max"),b->toggleMastered()).bounds(Math.max(4,width-114),50,62,14).build());
        details=addRenderableWidget(Button.builder(Component.literal("Details"),b->openInspector()).bounds(Math.max(4,width-49),50,45,14).build());
        if(data!=null&&layoutColumns!=columns())relayout();
        clampPan();request();
    }
    @Override public void tick(){if(++ticks%40==0)request();}
    private void cycle(int delta){
        if(paths.size()<2)return;
        String next=paths.get(Math.floorMod(paths.indexOf(pathId)+delta,paths.size()));
        if(next.equals(pathId))return;
        panByPath.put(pathId,new int[]{panX,panY});pathId=next;
        var pos=panByPath.getOrDefault(next,new int[2]);panX=pos[0];panY=pos[1];
        data=null;graph=null;nodes.clear();choiceNodes.clear();resetRails();closeChoice();closeInspector();selection="";currencyChoice="";confirmRespec=false;
        capturePath="";captureSkill="";bindingNotice="";
        if(respec!=null)respec.setMessage(Component.literal("Respec"));request();
    }
    private int viewportLeft(){return 10+(wideRails()&&!railLanes("left").isEmpty()?RAIL_W+6:0);}
    private int viewportRight(){return width-10-(wideRails()&&!railLanes("right").isEmpty()?RAIL_W+6:0);}
    private int viewportTop(){return graduationVisible()?94:76;}
    private int viewportBottom(){return height>=200?height-65:height-32;}
    private boolean inside(double x,double y){return x>=viewportLeft()&&x<viewportRight()&&y>=viewportTop()&&y<viewportBottom();}
    private void clampPan(){
        if(graph==null)return;
        int vw=Math.max(1,viewportRight()-viewportLeft()),vh=Math.max(1,viewportBottom()-viewportTop());
        panX=Math.max(0,Math.min(panX,Math.max(0,(int)Math.ceil(graph.layout().width()*zoom())+16-vw)));
        panY=Math.max(0,Math.min(panY,Math.max(0,(int)Math.ceil(graph.layout().height()*zoom())+22-vh)));
    }
    private int originX(){return viewportLeft()+Math.max(8,(viewportRight()-viewportLeft()-(int)Math.ceil(graph.layout().width()*zoom()))/2)-panX;}
    private int originY(){return viewportTop()+14-panY;}
    private void line(GuiGraphics g,String text,int x,int y,int available,int color){
        if(available>0)g.drawString(font,font.plainSubstrByWidth(text,available),x,y,color,false);
    }
    private static int color(JsonObject n){
        return switch(io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.state(n.get("owned").getAsInt(),n.get("maximum").getAsInt(),n.get("buyable").getAsBoolean())){
            case MASTERED -> 0xFF51401F;
            case IN_PROGRESS -> 0xFF203C57;
            case AVAILABLE -> 0xFF234937;
            case LOCKED -> 0xFF292632;
        };
    }
    private static int accent(JsonObject n){
        return switch(io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.state(n.get("owned").getAsInt(),n.get("maximum").getAsInt(),n.get("buyable").getAsBoolean())){
            case MASTERED -> 0xFFF1CF71;
            case IN_PROGRESS -> 0xFF81B9EF;
            case AVAILABLE -> 0xFF78CA93;
            case LOCKED -> 0xFF827D90;
        };
    }
    /**
     * Our progression canvas supplies its own opaque backdrop in render().
     * Screen.render() calls renderBackground() before rendering widgets;
     * invoking the vanilla implementation here would draw the menu blur
     * OVER the already-painted skills when super.render() runs at the end.
     * Keep this no-op so super.render() still draws buttons and handles
     * narration without a second blur/darkening pass.
     */
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        // Intentionally no blur, panorama or additional background draw.
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        // Fully opaque: never show a blurred/dimmed world through the skills.
        g.fill(0,0,width,height,0xFF13101D);
        g.fill(4,4,width-4,height-4,0xFF1A1725);
        line(g,"PROGRESSION · "+title(data,pathId),12,12,Math.max(20,width-160),0xFFE8DFC9);
        int titleSpace=width-80-(phased()?118:0)-(!wideRails()&&!challengeLanes().isEmpty()?104:0);
        line(g,title(data,pathId)+(data==null?"":data.get("eligible").getAsBoolean()?"":"  [locked]"),69,34,titleSpace,0xFFD4C4F0);
        if(phaseToggle!=null){phaseToggle.visible=phased();phaseToggle.active=phaseUnlocked();phaseToggle.setMessage(Component.literal(unlimitedView?"Unlimited → Classic":phaseUnlocked()?"Classic → Unlimited":"Unlimited locked"));}
        if(railToggle!=null){railToggle.visible=!wideRails()&&!challengeLanes().isEmpty();railToggle.active=railToggle.visible;railToggle.setMessage(Component.literal(challengeOnly?"Skills":"Challenges"));}
        JsonObject chosen=nodes.get(selection);
        boolean controls=data!=null&&graph!=null;
        if(zoomOut!=null){zoomOut.visible=controls&&!railsOnly();zoomOut.active=zoomStep>0;zoomOut.setMessage(Component.literal("-"));}
        if(zoomIn!=null){zoomIn.visible=controls&&!railsOnly();zoomIn.active=zoomStep<ZOOM.length-1;}
        if(masteredFilter!=null){masteredFilter.visible=controls&&!railsOnly();masteredFilter.setMessage(Component.literal(hideMastered?"Show max":"Hide max"));}
        if(details!=null){details.visible=controls;details.active=chosen!=null||selectedChallenge()!=null;}
        if(previousPath!=null)previousPath.visible=paths.size()>1;
        if(nextPath!=null)nextPath.visible=paths.size()>1;
        if(purchase!=null)purchase.active=selectedBuyable(chosen)&&!choiceNodes.containsKey(selection);
        if(currencyButton!=null){
            currencyButton.visible=chosen!=null&&purchaseSources(chosen).size()>1&&width>=450;
            if(currencyButton.visible)currencyButton.setMessage(
                Component.literal("Pay: "+label(selectedCurrency(chosen))));
        }
        if(respec!=null)respec.active=data!=null&&data.get("joined").getAsBoolean();
        if(activate!=null){
            activate.visible=chosen!=null&&chosen.has("activation_mode")&&width>=355;
            activate.active=activate.visible&&chosen.get("activation_ready").getAsBoolean();
            if(activate.visible)activate.setMessage(Component.literal(chosen.get("activation_active").getAsBoolean()?"Active / off":"Activate"));
        }
        if(bindKey!=null){
            bindKey.visible=chosen!=null&&chosen.has("activation_mode");
            bindKey.active=bindKey.visible;
            if(bindKey.visible)bindKey.setMessage(Component.literal(!captureSkill.isEmpty()?"Press key (Esc cancels)":
                "Key: "+SkillKeybindings.label(pathId,selection)));
        }
        if(!captureSkill.isEmpty())line(g,"Press a key; Delete clears, Esc cancels",12,65,width-24,0xFFF0D997);
        if(data!=null&&graph!=null&&viewportBottom()>viewportTop()){
            line(g,(data.get("joined").getAsBoolean()?"Enrolled":"Not enrolled")+"   |   "+label(data.get("xp_channel").getAsString())+
                " level "+data.get("rank").getAsInt()+"   |   "+data.get("points").getAsInt()+" points"+(data.has("debt")&&data.get("debt").getAsLong()>0?" | debt "+data.get("debt").getAsLong():""),12,53,Math.max(0,width-184),0xFFDBC895);
            if(data.has("next_challenge")){
                JsonObject challenge=data.getAsJsonObject("next_challenge");
                line(g,"Next challenge: "+challenge.get("title").getAsString()+
                    " ("+challenge.get("progress").getAsInt()+"/"+challenge.get("goal").getAsInt()+")",
                    12,65,width-24,0xFFB8B3C6);
            } else line(g,"Drag to pan · scroll vertically · select a skill",12,65,width-24,0xFFB8B3C6);
            if(!captureSkill.isEmpty()||!bindingNotice.isEmpty()){
                g.fill(10,63,width-10,75,0xFF1A1725);
                line(g,!captureSkill.isEmpty()?(bindingNotice.isEmpty()?"Press key · Delete clears · Esc cancels":bindingNotice+" · Esc cancels"):bindingNotice,12,65,width-24,0xFFF0D997);
            }
            if(graduationVisible()){
                int a=phaseUnlocked()?0xFFF1CF71:data.get("graduation_ready").getAsBoolean()?0xFF78CA93:0xFF827D90;
                g.fill(10,76,width-10,91,a);g.fill(11,77,width-11,90,phaseUnlocked()?0xFF51401F:0xFF292432);
                String status=phaseUnlocked()?" — Complete":data.get("graduation_ready").getAsBoolean()?" — Ready":" — Mastery required";
                line(g,"◆ "+data.get("graduation_title").getAsString()+status,15,79,width-30,a);
            }
            if(!railsOnly()){
            g.fill(viewportLeft(),viewportTop(),viewportRight(),viewportBottom(),0xFF100F19);
            clampPan();
            g.enableScissor(viewportLeft(),viewportTop(),viewportRight(),viewportBottom());
            g.pose().pushPose();g.pose().translate(originX(),originY(),0);g.pose().scale(zoom(),zoom(),1);
            int ox=0,oy=0;
            for(var edge:graph.connections()){
                var parent=graph.layout().positions().get(edge.parent());var child=graph.layout().positions().get(edge.child());
                int ax=ox+parent.x()+NODE_W/2,ay=oy+parent.y()+NODE_H,bx=ox+child.x()+NODE_W/2,by=oy+child.y(),mid=(ay+by)/2;
                int c=edge.alternative()?0xFFAF92D9:0xFF748896;
                g.fill(ax,ay,ax+1,mid+1,c);g.fill(Math.min(ax,bx),mid,Math.max(ax,bx)+1,mid+1,c);g.fill(bx,mid,bx+1,by,c);
            }
            renderLaneHeaders(g);
            for(var row:nodes.entrySet()){
                var n=row.getValue();var pos=graph.layout().positions().get(row.getKey());
                if(pos==null)continue;
                int x=ox+pos.x(),y=oy+pos.y();
                var choices=choiceNodes.get(row.getKey());
                if(choices!=null){
                    boolean available=choices.stream().anyMatch(k->nodes.get(k).get("buyable").getAsBoolean());
                    int a=available?0xFF78CA93:0xFF827D90;
                    g.fill(x,y,x+NODE_W,y+NODE_H,a);g.fill(x+1,y+1,x+NODE_W-1,y+NODE_H-1,available?0xFF234937:0xFF292632);
                    String name=label(group(n));String first=font.plainSubstrByWidth(name,NODE_W-8);
                    line(g,first,x+4,y+3,NODE_W-8,0xFFF2EDEA);
                    if(first.length()<name.length())line(g,name.substring(first.length()).stripLeading(),x+4,y+12,NODE_W-8,0xFFF2EDEA);
                    line(g,"Choose ("+choices.size()+")",x+4,y+23,NODE_W-8,a);continue;
                }
                int a=accent(n),border=row.getKey().equals(selection)?0xFFF4F0E7:a;
                g.fill(x,y,x+NODE_W,y+NODE_H,border);g.fill(x+1,y+1,x+NODE_W-1,y+NODE_H-1,color(n));
                String name=title(n,row.getKey());
                if(capstone(n)){g.fill(x+2,y+1,x+NODE_W-2,y+3,0xFFD4A64F);name="★ "+name;}
                else if(reward(n))name="◆ "+name;
                String first=font.plainSubstrByWidth(name,NODE_W-8);
                line(g,first,x+4,y+3,NODE_W-8,0xFFF2EDEA);
                if(first.length()<name.length())line(g,name.substring(first.length()).stripLeading(),x+4,y+12,NODE_W-8,0xFFF2EDEA);
                int rank=n.get("owned").getAsInt(),max=n.get("maximum").getAsInt();
                String status=reward(n)?(mastered(n)?"Earned":"Challenge"):rank+"/"+max;
                if(mastered(n)&&!reward(n))status+=" ✓";
                line(g,status,x+4,y+21,NODE_W-(toggle(n)?32:8),a);
                if(toggle(n)){
                    boolean on=n.get("activation_active").getAsBoolean(),ready=n.get("activation_ready").getAsBoolean();
                    int sx=x+NODE_W-24,sy=y+20;
                    g.fill(sx,sy,sx+20,sy+10,ready?(on?0xFF388755:0xFF55515E):0xFF383641);
                    int thumb=on?sx+11:sx+2;
                    g.fill(thumb,sy+2,thumb+7,sy+8,0xFFF2F0F5);
                }
                if(!reward(n)&&max>0){
                    g.fill(x+4,y+31,x+NODE_W-4,y+33,0xFF171720);
                    int progress=(int)((long)(NODE_W-8)*Math.min(rank,max)/max);
                    if(progress>0)g.fill(x+4,y+31,x+4+progress,y+33,a);
                }
            }
            g.pose().popPose();
            if(graph.layout().positions().isEmpty())line(g,hideMastered?"No unfinished skills to display.":unlimitedView?"No advanced skills configured yet.":"No configured skills in this tree.",viewportLeft()+10,viewportTop()+10,viewportRight()-viewportLeft()-20,0xFFB8B3C6);
            g.disableScissor();
            }
            if(wideRails()||railsOnly()){renderRail(g,"left",mx,my);renderRail(g,"right",mx,my);}
            var challenge=selectedChallenge();
            if(challenge!=null){
                int y=viewportBottom()+4;line(g,title(challenge,challengeSelection)+" | "+challenge.get("status").getAsString(),12,y,width-24,0xFFF0D997);
                var criteria=challenge.getAsJsonArray("criteria");if(!criteria.isEmpty()){var objective=criteria.get(0).getAsJsonObject();line(g,localized(objective,"text","key")+" ("+objective.get("current").getAsInt()+"/"+objective.get("goal").getAsInt()+")",12,y+11,width-24,0xFFD0CCDD);}
            }else if(chosen!=null){
                int y=viewportBottom()+4;
                var source=selectedSource(chosen);
                int price=source==null?chosen.get("price").getAsInt():source.get("price").getAsInt();
                String detail=reward(chosen)?(mastered(chosen)?"Challenge earned":"Challenge reward"):mastered(chosen)?"Mastered":price+" point"+(price==1?"":"s")+" via "+label(selectedCurrency(chosen));
                if(!reward(chosen)&&!mastered(chosen)&&data.has("wallets"))for(var walletEntry:data.getAsJsonArray("wallets")){
                    var wallet=walletEntry.getAsJsonObject();
                    if(wallet.get("id").getAsString().equals(selectedCurrency(chosen))){detail+=" · "+wallet.get("points").getAsInt()+" available";break;}
                }
                if(!mastered(chosen)&&chosen.has("required_invested_ranks"))detail+=" | Path ranks "+chosen.get("invested_ranks").getAsLong()+"/"+chosen.get("required_invested_ranks").getAsInt();
                line(g,title(chosen,selection)+" | "+detail,12,y,width-24,0xFFF0D997);
                line(g,chosen.has("description")?chosen.get("description").getAsString():"",12,y+11,width-24,0xFFD0CCDD);
            }
            if(!railsOnly()&&!inspectorOpen&&choiceGroup.isEmpty()&&inside(mx,my)){
                double gx=(mx-originX())/zoom(),gy=(my-originY())/zoom();int ox=0,oy=0;
                for(var row:nodes.entrySet()){
                    var pos=graph.layout().positions().get(row.getKey());if(pos==null)continue;int x=ox+pos.x(),y=oy+pos.y();
                    if(gx>=x&&gx<x+NODE_W&&gy>=y&&gy<y+NODE_H){
                        var n=row.getValue();List<Component> tooltip=new ArrayList<>();
                        if(choiceNodes.containsKey(row.getKey())){tooltip.add(Component.literal(label(group(n))));tooltip.add(Component.literal("Select to view alternatives"));g.renderComponentTooltip(font,tooltip,mx,my);break;}
                        tooltip.add(Component.literal(title(n,row.getKey())));
                        if(n.has("activation_mode"))tooltip.add(Component.literal("Key: "+SkillKeybindings.label(pathId,row.getKey())+
                            (NativeSkillKeys.has(pathId,row.getKey())?" (Controls)":" (Progression)")));
                        if(n.has("lane")&&!n.get("lane").getAsString().isBlank())tooltip.add(Component.literal(n.get("lane").getAsString()));
                        if(n.has("description")&&!n.get("description").getAsString().isBlank()){
                            for(String wordLine:n.get("description").getAsString().split("\\n")){
                                String remaining=wordLine;
                                while(!remaining.isEmpty()&&tooltip.size()<18){
                                    String chunk=font.plainSubstrByWidth(remaining,220);
                                    if(chunk.isEmpty())break;
                                    tooltip.add(Component.literal(chunk));remaining=remaining.substring(chunk.length()).stripLeading();
                                }
                            }
                        }
                        if(!reward(n)&&!mastered(n))for(var source:purchaseSources(n))
                            tooltip.add(Component.literal(
                                label(source.get("system").getAsString())+": "+
                                source.get("owned").getAsInt()+"/"+source.get("max_ranks").getAsInt()+
                                " ranks, "+source.get("price").getAsInt()+" pts/rank"));
                        if(!mastered(n)&&!reward(n)&&n.has("external_reward"))tooltip.add(Component.literal("Requires native Astral mastery"));
                        else if(!mastered(n)&&!reward(n)&&n.get("required_rank").getAsInt()>1)tooltip.add(Component.literal("Level: "+n.get("level_system").getAsString()+" "+n.get("required_rank").getAsInt()));
                        if(n.has("required_invested_ranks"))tooltip.add(Component.literal("Path ranks invested: "+n.get("invested_ranks").getAsLong()+" / "+n.get("required_invested_ranks").getAsInt()));
                        if(!strings(n,"requires").isEmpty())tooltip.add(Component.literal("All: "+String.join(", ",strings(n,"requires").stream().map(ProgressionScreen::label).toList())));
                        if(!strings(n,"requires_any").isEmpty())tooltip.add(Component.literal("Any: "+String.join(", ",strings(n,"requires_any").stream().map(ProgressionScreen::label).toList())));
                        if(!strings(n,"milestones").isEmpty())tooltip.add(Component.literal("Milestones: "+String.join(", ",strings(n,"milestones").stream().map(ProgressionScreen::label).toList())));
                        if(!n.get("eligible").getAsBoolean())tooltip.add(Component.literal("Eligibility condition not met"));
                        g.renderComponentTooltip(font,tooltip,mx,my);break;
                    }
                }
            }
        }else line(g,noActivePaths?"No active Paths":"Requesting skill data from server...",12,65,width-24,0xFFBBB5CB);
        super.render(g,mx,my,partial);
        if(!choiceGroup.isEmpty())renderChoice(g);
        else if(inspectorOpen)renderInspector(g);
    }
    /** Repeated labels mark contiguous lane runs without inventing dependencies or changing ranks. */
    private void renderLaneHeaders(GuiGraphics g){
        var rows=new TreeMap<Integer,List<Map.Entry<String,io.github.heatwaveqc.tyr.progression.foundation.TreeLayout.Point>>>();
        for(var e:graph.layout().positions().entrySet())rows.computeIfAbsent(e.getValue().y(),k->new ArrayList<>()).add(e);
        for(var row:rows.values()){
            row.sort(Comparator.comparingInt(e->e.getValue().x()));
            for(int i=0;i<row.size();){
                int end=i+1;String name=lane(nodes.get(row.get(i).getKey()));
                while(end<row.size()&&lane(nodes.get(row.get(end).getKey())).equals(name))end++;
                var first=row.get(i).getValue();var last=row.get(end-1).getValue();
                int x=first.x(),y=first.y()-11,w=last.x()+NODE_W-x;
                g.fill(x,y,x+w,y+10,0xFF292432);line(g,name,x+3,y+1,w-6,0xFFD4C4F0);i=end;
            }
        }
    }
    private void wrapInspector(List<String> lines,String message,int width){
        for(String part:message.split("\\n")){
            String remaining=part;
            while(!remaining.isEmpty()&&lines.size()<300){String chunk=font.plainSubstrByWidth(remaining,width);if(chunk.isEmpty())break;lines.add(chunk);remaining=remaining.substring(chunk.length()).stripLeading();}
        }
    }
    private List<String> inspectorLines(int w){
        var lines=new ArrayList<String>();
        var n=nodes.get(selection);var challenge=selectedChallenge();
        if(challenge!=null){
            wrapInspector(lines,title(challenge,challengeSelection)+" · "+challenge.get("status").getAsString(),w);
            for(var e:challenge.getAsJsonArray("criteria")){var o=e.getAsJsonObject();wrapInspector(lines,localized(o,"text","key")+" ("+o.get("current").getAsInt()+"/"+o.get("goal").getAsInt()+")",w);}
            for(String reward:challengeRewards(challengeSelection))wrapInspector(lines,"Reward: "+reward,w);
            if(challenge.get("xp").getAsLong()>0)lines.add("Reward: "+challenge.get("xp").getAsLong()+" XP");
            if(challenge.get("fixed_xp").getAsLong()>0)wrapInspector(lines,"Reward: "+challenge.get("fixed_xp").getAsLong()+" "+label(challenge.get("fixed_system").getAsString())+" XP",w);
            if(challenge.get("points").getAsInt()>0)lines.add("Reward: "+challenge.get("points").getAsInt()+" points");
            if(!strings(challenge,"after").isEmpty())wrapInspector(lines,"Requires: "+String.join(", ",strings(challenge,"after").stream().map(ProgressionScreen::label).toList()),w);
        }else if(n!=null){
            wrapInspector(lines,title(n,selection)+" · "+lane(n),w);
            lines.add("Rank "+n.get("owned").getAsInt()+" / "+n.get("maximum").getAsInt());
            if(n.has("description"))wrapInspector(lines,n.get("description").getAsString(),w);
            lines.add("");
            if(n.has("effect_preview")){
                lines.add("Configured skill contributions (not total stats)");
                for(var e:n.getAsJsonArray("effect_preview")){
                    var fx=e.getAsJsonObject();wrapInspector(lines,fx.get("name").getAsString(),w);
                    if(fx.has("current"))wrapInspector(lines,"Current: "+fx.get("current").getAsString()+(fx.has("next")?"  |  Next: "+fx.get("next").getAsString():"")+"  |  Max: "+fx.get("maximum").getAsString(),w);
                    if(fx.has("conditions"))wrapInspector(lines,fx.get("conditions").getAsString(),w);
                }
            }else for(String effect:strings(n,"effects"))wrapInspector(lines,effect,w);
            if(!mastered(n)&&!reward(n)){
                lines.add("");var source=selectedSource(n);
                if(source!=null)wrapInspector(lines,"Next rank: "+source.get("price").getAsInt()+" point(s) via "+label(selectedCurrency(n)),w);
                if(n.get("required_rank").getAsInt()>1)wrapInspector(lines,"Required level: "+n.get("level_system").getAsString()+" "+n.get("required_rank").getAsInt(),w);
                if(n.has("required_invested_ranks"))lines.add("Invested ranks: "+n.get("invested_ranks").getAsLong()+"/"+n.get("required_invested_ranks").getAsInt());
            }
            if(n.has("external_reward"))lines.add("Requires native Astral mastery");
            for(String key:List.of("requires","requires_any","milestones","auto_achievements"))if(!strings(n,key).isEmpty())wrapInspector(lines,label(key)+": "+String.join(", ",strings(n,key).stream().map(ProgressionScreen::label).toList()),w);
            if(!n.get("eligible").getAsBoolean())lines.add("Eligibility condition not met");
        }
        return lines;
    }
    private int inspectorRows(){return Math.max(1,(modalHeight()-44)/11);}
    private void renderInspector(GuiGraphics g){
        int x=modalX(),y=modalY(),w=modalWidth(),h=modalHeight();
        var lines=inspectorLines(w-20);inspectorScroll=Math.max(0,Math.min(inspectorScroll,Math.max(0,lines.size()-inspectorRows())));
        g.fill(0,0,width,height,0xC0100F19);g.fill(x,y,x+w,y+h,0xFF827D90);g.fill(x+1,y+1,x+w-1,y+h-1,0xFF24202F);
        line(g,"SKILL DETAILS",x+8,y+7,w-16,0xFFF1CF71);
        for(int i=0;i<inspectorRows()&&i+inspectorScroll<lines.size();i++)line(g,lines.get(i+inspectorScroll),x+8,y+21+i*11,w-16,0xFFE8DFC9);
        g.fill(x+6,y+h-20,x+w-6,y+h-5,0xFF403A4C);line(g,"Close · scroll for more",x+12,y+h-17,w-24,0xFFE8DFC9);
    }
    private int railX(String side){return side.equals("left")?10:railsOnly()?width/2+2:width-10-RAIL_W;}
    private int railWidth(String side){return railsOnly()?(side.equals("left")?width/2-12:width-width/2-12):RAIL_W;}
    private boolean overRail(String side,double mx,double my){return (wideRails()||railsOnly())&&!railLanes(side).isEmpty()&&mx>=railX(side)&&mx<railX(side)+railWidth(side)&&my>=viewportTop()&&my<viewportBottom();}
    private int railLength(String side){int total=4;for(var g:railLanes(side))total+=15+g.getAsJsonArray("entries").size()*RAIL_ROW;return total;}
    private int railScroll(String side){return side.equals("left")?leftScroll:rightScroll;}
    private void setRailScroll(String side,int scroll){int value=Math.max(0,Math.min(scroll,Math.max(0,railLength(side)-(viewportBottom()-viewportTop()))));if(side.equals("left"))leftScroll=value;else rightScroll=value;}
    private void renderRail(GuiGraphics g,String side,int mx,int my){
        var groups=railLanes(side);if(groups.isEmpty())return;int x=railX(side),w=railWidth(side);
        setRailScroll(side,railScroll(side));int y=viewportTop()+4-railScroll(side);JsonObject hovered=null;
        g.fill(x,viewportTop(),x+w,viewportBottom(),0xFF16131F);g.enableScissor(x,viewportTop(),x+w,viewportBottom());
        for(var group:groups){
            line(g,localized(group,"title","title_key"),x+4,y+2,w-8,0xFFC7A3ED);y+=15;
            for(var entry:group.getAsJsonArray("entries")){
                var n=entry.getAsJsonObject();String status=n.get("status").getAsString(),id=n.get("id").getAsString();
                int a=status.equals("complete")?0xFFF1CF71:status.equals("active")?0xFFC7A3ED:0xFF827D90;
                int bg=status.equals("complete")?0xFF51401F:status.equals("active")?0xFF342746:0xFF292632;
                g.fill(x+2,y,x+w-2,y+RAIL_ROW-3,id.equals(challengeSelection)?0xFFF4F0E7:a);g.fill(x+3,y+1,x+w-3,y+RAIL_ROW-4,bg);
                line(g,"◆ "+title(n,id),x+5,y+3,w-10,0xFFF2EDEA);
                var criteria=n.getAsJsonArray("criteria");String progress=status.equals("complete")?"Completed":status.equals("locked")?"Locked":"Active";
                if(status.equals("active"))for(var e:criteria){var o=e.getAsJsonObject();if(o.get("current").getAsInt()<o.get("goal").getAsInt()){progress=o.get("current").getAsInt()+"/"+o.get("goal").getAsInt();break;}}
                line(g,progress,x+5,y+13,w-10,a);
                if(overRail(side,mx,my)&&my>=y&&my<y+RAIL_ROW-3)hovered=n;y+=RAIL_ROW;
            }
        }
        g.disableScissor();
        if(hovered!=null&&!inspectorOpen&&choiceGroup.isEmpty()){
            List<Component> tooltip=new ArrayList<>();String id=hovered.get("id").getAsString();tooltip.add(Component.literal(title(hovered,id)));
            for(var e:hovered.getAsJsonArray("criteria")){var o=e.getAsJsonObject();String objective=localized(o,"text","key");while(!objective.isEmpty()&&tooltip.size()<20){String chunk=font.plainSubstrByWidth(objective,220);if(chunk.isEmpty())break;tooltip.add(Component.literal(chunk));objective=objective.substring(chunk.length()).stripLeading();}tooltip.add(Component.literal(o.get("current").getAsInt()+"/"+o.get("goal").getAsInt()));}
            var rewards=challengeRewards(id);for(String reward:rewards)tooltip.add(Component.literal("Reward: "+reward));
            if(hovered.get("fixed_xp").getAsLong()>0)tooltip.add(Component.literal("Reward: "+hovered.get("fixed_xp").getAsLong()+" "+label(hovered.get("fixed_system").getAsString())+" XP"));
            if(hovered.get("xp").getAsLong()>0)tooltip.add(Component.literal("Reward: "+hovered.get("xp").getAsLong()+" XP"));
            if(hovered.get("points").getAsInt()>0)tooltip.add(Component.literal("Reward: "+hovered.get("points").getAsInt()+" points"));
            if(!strings(hovered,"after").isEmpty())tooltip.add(Component.literal("Requires preceding challenge(s)"));
            g.renderComponentTooltip(font,tooltip,mx,my);
        }
    }
    private boolean clickRail(String side,double mx,double my){
        if(!overRail(side,mx,my))return false;int y=viewportTop()+4-railScroll(side);
        for(var group:railLanes(side)){y+=15;for(var entry:group.getAsJsonArray("entries")){if(my>=y&&my<y+RAIL_ROW-3){challengeSelection=entry.getAsJsonObject().get("id").getAsString();selection="";currencyChoice="";return true;}y+=RAIL_ROW;}}return true;
    }
    private int modalWidth(){return Math.min(350,width-16);}
    private int modalHeight(){return Math.min(270,height-12);}
    private int modalX(){return (width-modalWidth())/2;}
    private int modalY(){return (height-modalHeight())/2;}
    private int modalRows(){return Math.max(1,(modalHeight()-103)/18);}
    private void clampChoice(){choiceScroll=Math.max(0,Math.min(choiceScroll,Math.max(0,options(choiceGroup).size()-modalRows())));}
    private JsonObject choiceSource(){var node=nodes.get(choiceCandidate);return purchaseSources(node).stream().filter(s->s.get("system").getAsString().equals(choiceCurrency)).findFirst().orElse(null);}
    private void selectChoice(String id){choiceCandidate=id;var sources=purchaseSources(nodes.get(id));choiceCurrency=sources.stream().filter(s->s.get("buyable").getAsBoolean()).findFirst().or(()->sources.stream().findFirst()).map(s->s.get("system").getAsString()).orElse("");}
    private boolean confirmable(){var source=choiceSource();return !choicePending&&source!=null&&source.get("buyable").getAsBoolean()&&unresolved(choiceGroup);}
    private void renderChoice(GuiGraphics g){
        int x=modalX(),y=modalY(),w=modalWidth(),h=modalHeight();
        g.fill(0,0,width,height,0xC0100F19);g.fill(x,y,x+w,y+h,0xFF827D90);g.fill(x+1,y+1,x+w-1,y+h-1,0xFF24202F);
        line(g,label(choiceGroup),x+8,y+7,w-16,0xFFF1CF71);
        clampChoice();var ids=options(choiceGroup);
        for(int i=0;i<modalRows()&&i+choiceScroll<ids.size();i++){
            String id=ids.get(i+choiceScroll);var n=nodes.get(id);int ry=y+21+i*18;
            g.fill(x+6,ry,x+w-6,ry+16,id.equals(choiceCandidate)?0xFF51401F:0xFF302C3B);
            line(g,title(n,id),x+10,ry+4,w-82,n.get("buyable").getAsBoolean()?0xFF78CA93:0xFFD0CCDD);
            line(g,n.get("buyable").getAsBoolean()?"Available":"Locked",x+w-69,ry+4,60,0xFFB8B3C6);
        }
        var n=nodes.get(choiceCandidate);var source=choiceSource();
        if(n!=null){
            String description=n.has("description")?n.get("description").getAsString():"";String first=font.plainSubstrByWidth(description,w-16);
            line(g,first,x+8,y+h-75,w-16,0xFFD0CCDD);
            if(first.length()<description.length())line(g,description.substring(first.length()).stripLeading(),x+8,y+h-64,w-16,0xFFD0CCDD);
            if(!n.get("buyable").getAsBoolean()){
                var req=new ArrayList<String>();for(String key:List.of("requires","requires_any","milestones"))if(!strings(n,key).isEmpty())req.add(label(key)+": "+String.join(", ",strings(n,key).stream().map(ProgressionScreen::label).toList()));
                if(n.get("required_rank").getAsInt()>1)req.add("Level "+n.get("required_rank").getAsInt());
                if(!req.isEmpty())line(g,String.join(" | ",req),x+8,y+h-49,w-16,0xFFC7A3ED);
            }
            if(source!=null)line(g,"Pay: "+label(choiceCurrency)+" · "+source.get("price").getAsInt()+" point(s)"+(purchaseSources(n).size()>1?" (click to change)":""),x+8,y+h-38,w-16,0xFFE8DFC9);
        }else line(g,"Select an option; scroll to see more.",x+8,y+h-51,w-16,0xFFD0CCDD);
        g.fill(x+6,y+h-23,x+w/2-3,y+h-6,0xFF403A4C);line(g,"Cancel",x+12,y+h-19,w/2-18,0xFFE8DFC9);
        g.fill(x+w/2+3,y+h-23,x+w-6,y+h-6,confirmable()?0xFF234937:0xFF403A4C);line(g,choicePending?"Submitting...":"Confirm choice",x+w/2+9,y+h-19,w/2-18,confirmable()?0xFF78CA93:0xFFB8B3C6);
    }
    private boolean clickChoice(double mx,double my){
        int x=modalX(),y=modalY(),w=modalWidth(),h=modalHeight();
        if(mx<x||mx>=x+w||my<y||my>=y+h)return true;
        if(my>=y+h-23&&my<y+h-6){
            if(mx<x+w/2){closeChoice();return true;}
            if(confirmable()){choicePending=true;PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"choose",choiceCandidate,choiceCurrency));}return true;
        }
        if(choicePending)return true;
        if(my>=y+h-40&&my<y+h-28){var sources=purchaseSources(nodes.get(choiceCandidate));if(sources.size()>1){for(int i=0;i<sources.size();i++)if(sources.get(i).get("system").getAsString().equals(choiceCurrency)){choiceCurrency=sources.get((i+1)%sources.size()).get("system").getAsString();break;}}return true;}
        if(my>=y+21&&my<y+21+modalRows()*18){int i=(int)(my-y-21)/18+choiceScroll;var ids=options(choiceGroup);if(i<ids.size())selectChoice(ids.get(i));}return true;
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(inspectorOpen){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)closeInspector();return true;}
        if(!choiceGroup.isEmpty()){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)closeChoice();return true;}
        if(!captureSkill.isEmpty()){
            if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){
                capturePath="";captureSkill="";bindingNotice="Binding cancelled";return true;
            }
            if(SkillKeybindings.modifierKey(key))return true;
            boolean clear=key==org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE||key==org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
            String error=SkillKeybindings.bind(capturePath,captureSkill,clear?-1:key,modifiers);
            if(error!=null){bindingNotice=error;return true;}
            bindingNotice=clear?"Key cleared":"Bound: "+SkillKeybindings.label(capturePath,captureSkill);
            capturePath="";captureSkill="";return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(inspectorOpen){if(button==0&&my>=modalY()+modalHeight()-20&&my<modalY()+modalHeight()&&mx>=modalX()&&mx<modalX()+modalWidth())closeInspector();return true;}
        if(!choiceGroup.isEmpty())return button==0?clickChoice(mx,my):true;
        if(!captureSkill.isEmpty()){
            // Do not accidentally change the selected skill while capturing a key.
            if(bindKey!=null&&bindKey.isMouseOver(mx,my)){capturePath="";captureSkill="";bindingNotice="Binding cancelled";}
            return true;
        }
        if(super.mouseClicked(mx,my,button))return true;
        if(button==0&&(clickRail("left",mx,my)||clickRail("right",mx,my)))return true;
        if(railsOnly()||button!=0||graph==null||!inside(mx,my))return false;
        double gx=(mx-originX())/zoom(),gy=(my-originY())/zoom();int ox=0,oy=0;
        for(var row:nodes.entrySet()){
            var pos=graph.layout().positions().get(row.getKey());if(pos==null)continue;int x=ox+pos.x(),y=oy+pos.y();
            if(gx>=x&&gx<x+NODE_W&&gy>=y&&gy<y+NODE_H){
                challengeSelection="";
                if(choiceNodes.containsKey(row.getKey())){selection="";currencyChoice="";openChoice(group(row.getValue()));return true;}
                selection=row.getKey();currencyChoice=selectedCurrency(nodes.get(selection));bindingNotice="";
                var n=row.getValue();
                if(toggle(n)&&gx>=x+NODE_W-24&&gy>=y+20&&gy<y+30&&n.get("activation_ready").getAsBoolean())
                    PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"activate",selection,""));
                break;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){
        if(inspectorOpen||!choiceGroup.isEmpty())return true;
        if(!railsOnly()&&button==0&&graph!=null&&inside(mx,my)){panX-=(int)dx;panY-=(int)dy;clampPan();return true;}
        return super.mouseDragged(mx,my,button,dx,dy);
    }
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
        if(inspectorOpen){inspectorScroll=Math.max(0,inspectorScroll-(int)Math.signum(sy)*3);return true;}
        if(!choiceGroup.isEmpty()){choiceScroll-=(int)Math.signum(sy);clampChoice();return true;}
        for(String side:List.of("left","right"))if(overRail(side,mx,my)){setRailScroll(side,railScroll(side)-(int)(sy*28));return true;}
        if(!railsOnly()&&graph!=null&&inside(mx,my)){panY-=(int)(sy*32);panX-=(int)(sx*32);clampPan();return true;}
        return super.mouseScrolled(mx,my,sx,sy);
    }
    @Override public boolean isPauseScreen(){return false;}
}
