package io.github.heatwaveqc.tyr.progression.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.EntityArgument;
import io.github.heatwaveqc.tyr.progression.core.ProgressionApi;
import io.github.heatwaveqc.tyr.progression.runtime.Enrollment;
import io.github.heatwaveqc.tyr.progression.runtime.ActiveActions;
import io.github.heatwaveqc.tyr.progression.runtime.ModeRuntime;
import io.github.heatwaveqc.tyr.progression.runtime.HunterExperience;
import io.github.heatwaveqc.tyr.progression.runtime.HunterMutations;
import io.github.heatwaveqc.tyr.progression.data.PathRegistry;
import io.github.heatwaveqc.tyr.progression.state.Track;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Minimal command UI for integration testing; graphical skill UI is separate work. */
public final class ProgressionCommands {
    private ProgressionCommands() {}

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> powerCommands(){
        var root=Commands.literal("power");
        for(String key:ActiveActions.keys()){
            var spec=ActiveActions.spec(key);
            root.then(Commands.literal(key).executes(ctx->{
                ServerPlayer player=ctx.getSource().getPlayerOrException();
                boolean ok=ActiveActions.invoke(player,key);
                player.displayClientMessage(Component.literal(ok?spec.success():spec.unavailable()),true);
                return ok?1:0;
            }));
        }
        for(String key:ModeRuntime.keys()){
            var spec=ModeRuntime.spec(key);
            root.then(Commands.literal(key).executes(ctx->{
                ServerPlayer player=ctx.getSource().getPlayerOrException();
                boolean ok=ModeRuntime.toggle(player,key);
                player.displayClientMessage(Component.literal(ok?spec.label()+": "+ModeRuntime.value(player,key):spec.unavailable()),true);
                return ok?1:0;
            }));
        }
        return root;
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tyrprogress")
            .then(Commands.literal("list")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "Paths: " + String.join(", ",PathRegistry.all().keySet())),false);
                    return 1;
                }))
            .then(Commands.literal("enroll")
                .then(Commands.argument("path",ResourceLocationArgument.id())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String id = ResourceLocationArgument.getId(ctx,"path").toString();
                        boolean ok = Enrollment.enrollManual(player,id);
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            ok ? "Joined " + id : "Enrollment unavailable or requirements unmet"),false);
                        return ok ? 1 : 0;
                    })))
            .then(Commands.literal("status")
                .then(Commands.argument("path",ResourceLocationArgument.id())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String path = ResourceLocationArgument.getId(ctx,"path").toString();
                        Track t = ProgressionApi.track(player,path);
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            path + ": joined=" + t.joined() + ", XP=" + t.xp() +
                            ", rank=" + t.rank() + ", points=" + t.points() +
                            ", skills=" + t.skills() + ", milestones=" + t.milestones()),false);
                        return 1;
                    })))
            .then(Commands.literal("buy")
                .then(Commands.argument("path",ResourceLocationArgument.id())
                    .then(Commands.argument("skill",ResourceLocationArgument.id())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            boolean success = ProgressionApi.buy(player,
                                ResourceLocationArgument.getId(ctx,"path").toString(),
                                ResourceLocationArgument.getId(ctx,"skill").toString());
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                success ? "Skill rank purchased" : "Skill purchase blocked"),false);
                            return success ? 1 : 0;
                        }))))
            .then(Commands.literal("astral")
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player=ctx.getSource().getPlayerOrException();
                    String id="tyr_progression:astral_perk_point";
                    int count=io.github.heatwaveqc.tyr.progression.runtime.external.ExternalRewardService.owned(player,id);
                    int price=io.github.heatwaveqc.tyr.progression.runtime.external.ExternalRewardService.nextPrice(player,id);
                    var nativeState=io.github.heatwaveqc.tyr.progression.runtime.external.AstralPerkTokens.snapshot(player);
                    boolean ready=nativeState.mastered();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                        "Astral MXP perk tokens: "+count+" purchased | "+
                        (price>0?"next price "+price+" MXP points":"price unset or purchase capped")+
                        " | native mastery "+(ready?"reached": "locked/unavailable")+
                        (nativeState.configuredCap()>0 ? " ("+nativeState.nativeLevel()+"/"+nativeState.configuredCap()+")" : "")),false);
                    return 1;
                }))
                .then(Commands.literal("buy").executes(ctx -> {
                    ServerPlayer player=ctx.getSource().getPlayerOrException();
                    boolean ok=io.github.heatwaveqc.tyr.progression.runtime.external.ExternalRewardService.purchase(
                        player,"tyr_progression:astral_perk_point");
                    ctx.getSource().sendSuccess(() -> Component.literal(ok
                        ? "Purchased one permanent native Astral perk allocation token"
                        : "Astral purchase blocked: reach native Astral level cap; check available points and offer limits"),false);
                    return ok?1:0;
                })))
            .then(Commands.literal("mutations")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ctx.getSource().sendSuccess(() -> Component.literal(HunterMutations.summary(player)),false);
                    return 1;
                }))
            .then(Commands.literal("specialty")
                .then(Commands.literal("list")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            "Hunter specialty: " + HunterExperience.selectedSpecialty(player)
                                + " | choices: " + String.join(", ",HunterExperience.availableSpecialties())),false);
                        return 1;
                    }))
                .then(Commands.argument("family",StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        String family = StringArgumentType.getString(ctx,"family");
                        boolean ok = HunterExperience.availableSpecialties().contains(family)
                            && ProgressionApi.buy(player,HunterExperience.HUNTER,
                                "tyr_progression:specialty_" + family);
                        ctx.getSource().sendSuccess(() -> Component.literal(ok ?
                            "Hunter specialty selected: " + family :
                            "Selection blocked: join Hunter first, or your specialty is already set"),false);
                        return ok ? 1 : 0;
                    })))
            .then(Commands.literal("leave")
                .then(Commands.argument("path",ResourceLocationArgument.id())
                    .executes(ctx -> {
                        ServerPlayer player=ctx.getSource().getPlayerOrException();
                        String path=ResourceLocationArgument.getId(ctx,"path").toString();
                        boolean ok=ProgressionApi.leave(player,path);
                        ctx.getSource().sendSuccess(() -> Component.literal(ok ?
                            "Left "+path+": paid Path ranks and unallocated MXP permanently forfeited" :
                            "Cannot leave: missing, inactive, or automatic baseline Path"),false);
                        return ok?1:0;
                    })))
            .then(Commands.literal("respec")
                .then(Commands.argument("path",ResourceLocationArgument.id())
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        boolean success = ProgressionApi.respec(player,ResourceLocationArgument.getId(ctx,"path").toString());
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            success ? "Purchased skills refunded; free milestones retained" :
                                      "Respec unavailable"),false);
                        return success ? 1 : 0;
                    })))
            .then(powerCommands())
            .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(DebugCommands.currency())
                .then(DebugCommands.skill())
                .then(DebugCommands.inspect())
                .then(CapabilityCommands.root())
                .then(DiagnosisCommands.diagnose())
                .then(DiagnosisCommands.repair())
                .then(Commands.literal("harvestcensus")
                    .executes(ctx -> io.github.heatwaveqc.tyr.progression.data.HarvestRegistryCensus.export(
                        ctx.getSource(),"#minecraft:pickaxes","#minecraft:mineable/pickaxe"))
                    .then(Commands.argument("items",StringArgumentType.string())
                        .then(Commands.argument("blocks",StringArgumentType.string())
                            .executes(ctx -> io.github.heatwaveqc.tyr.progression.data.HarvestRegistryCensus.export(
                                ctx.getSource(),StringArgumentType.getString(ctx,"items"),StringArgumentType.getString(ctx,"blocks"))))))
                .then(Commands.literal("foodcensus")
                    .executes(ctx -> io.github.heatwaveqc.tyr.progression.data.FoodRegistryCensus
                        .export(ctx.getSource())))
                .then(Commands.literal("join")
                    .then(Commands.argument("path",ResourceLocationArgument.id())
                        .executes(ctx -> {
                            boolean ok = ProgressionApi.join(ctx.getSource().getPlayerOrException(),
                                ResourceLocationArgument.getId(ctx,"path").toString());
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                ok ? "Joined progression path" : "Path missing or exclusive"),false);
                            return ok ? 1 : 0;
                        })))
                .then(Commands.literal("remove")
                    .then(Commands.argument("player",EntityArgument.player())
                        .then(Commands.argument("path",ResourceLocationArgument.id())
                            .executes(ctx -> {
                                ServerPlayer target=EntityArgument.getPlayer(ctx,"player");
                                String path=ResourceLocationArgument.getId(ctx,"path").toString();
                                boolean ok=ProgressionApi.leave(target,path);
                                ctx.getSource().sendSuccess(() -> Component.literal(ok ?
                                    "Removed "+path+"; purchased ranks and unallocated MXP forfeited" :
                                    "Path removal blocked or already inactive"),false);
                                return ok?1:0;
                            }))))
                .then(Commands.literal("xp")
                    .then(Commands.argument("path",ResourceLocationArgument.id())
                        .then(Commands.argument("amount",LongArgumentType.longArg(1L,1_000_000L))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String path = ResourceLocationArgument.getId(ctx,"path").toString();
                                long amount = LongArgumentType.getLong(ctx,"amount");
                                boolean ok = ProgressionApi.awardServerXp(player,path,amount);
                                ctx.getSource().sendSuccess(() -> Component.literal(ok ?
                                    "Granted " + amount + " progression XP to " + path :
                                    "XP grant blocked: join that path first, or invalid context"),false);
                                return ok ? 1 : 0;
                            }))))
                .then(Commands.literal("event")
                    .then(Commands.argument("event_id",ResourceLocationArgument.id())
                        .executes(ctx -> {
                            ProgressionApi.recordExternal(ctx.getSource().getPlayerOrException(),
                                ResourceLocationArgument.getId(ctx,"event_id").toString());
                            ctx.getSource().sendSuccess(() -> Component.literal("Event recorded"),false);
                            return 1;
                        })))));
    }
}
