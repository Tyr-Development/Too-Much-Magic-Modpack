package io.github.heatwaveqc.tyr.progression.network;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.client.MxpGainHud;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** One-way, read-only notification of actual committed MXP gain. */
public final class MxpGainNetwork {
    private MxpGainNetwork(){}
    public record Gain(long level,double fraction,String amount) implements CustomPacketPayload{
        public static final Type<Gain> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID,"mxp_gain"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Gain> CODEC=StreamCodec.composite(
            ByteBufCodecs.VAR_LONG,Gain::level,ByteBufCodecs.DOUBLE,Gain::fraction,ByteBufCodecs.stringUtf8(64),Gain::amount,Gain::new);
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(Gain.TYPE,Gain.CODEC,(payload,context)->context.enqueueWork(()->MxpGainHud.accept(payload)));
    }
    public static void send(ServerPlayer player,Gain gain){PacketDistributor.sendToPlayer(player,gain);}
}
