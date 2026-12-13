package io.github.heatwaveqc.tyr.progression.network;

import io.github.heatwaveqc.tyr.progression.client.ClientAppearance;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tracking clients receive appearance bits only; no client grant or geometry input. */
public final class AppearanceNetwork {
    private AppearanceNetwork(){}
    public record State(String uuid,String dimension,int flags) implements CustomPacketPayload{
        public static final Type<State> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("tyr_progression","appearance_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.composite(
            ByteBufCodecs.stringUtf8(36),State::uuid,ByteBufCodecs.stringUtf8(128),State::dimension,
            ByteBufCodecs.VAR_INT,State::flags,State::new);
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(State.TYPE,State.CODEC,(payload,context)->
            context.enqueueWork(()->ClientAppearance.accept(payload.uuid(),payload.dimension(),payload.flags())));
    }
    private static State state(ServerPlayer target,int flags){
        return new State(target.getUUID().toString(),target.level().dimension().location().toString(),flags);
    }
    public static void send(ServerPlayer observer,ServerPlayer target,int flags){
        PacketDistributor.sendToPlayer(observer,state(target,flags));
    }
    public static void broadcast(ServerPlayer target,int flags){
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,state(target,flags));
    }
}
