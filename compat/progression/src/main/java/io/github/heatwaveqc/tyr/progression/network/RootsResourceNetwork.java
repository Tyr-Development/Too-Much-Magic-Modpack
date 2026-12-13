package io.github.heatwaveqc.tyr.progression.network;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.foundation.RootsResourceMath;
import io.github.heatwaveqc.tyr.progression.mxp.hooks.RootsResourceSkills;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** One-way owner snapshot to the native client attachment, never an independent meter. */
public final class RootsResourceNetwork {
    private RootsResourceNetwork(){}
    public record State(float current,float maximum) implements CustomPacketPayload {
        public static final Type<State> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID,"roots_resource"));
        public static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.composite(
            ByteBufCodecs.FLOAT,State::current,ByteBufCodecs.FLOAT,State::maximum,State::new);
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static boolean valid(float current,float maximum){
        return RootsResourceMath.validSnapshot(current,maximum);
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(State.TYPE,State.CODEC,(payload,context)->
            context.enqueueWork(()->RootsResourceSkills.accept(context.player(),payload.current(),payload.maximum())));
    }
    public static void send(ServerPlayer player,float current,float maximum){
        if(valid(current,maximum))PacketDistributor.sendToPlayer(player,new State(current,maximum));
    }
}
