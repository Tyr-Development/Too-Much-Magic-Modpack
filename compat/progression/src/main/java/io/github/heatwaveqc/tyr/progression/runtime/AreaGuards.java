package io.github.heatwaveqc.tyr.progression.runtime;

import io.github.heatwaveqc.tyr.progression.foundation.ProtectionGuards;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import java.util.function.BiPredicate;

/** Shared provider veto boundary; separate entity and item claim hooks. */
public final class AreaGuards {
    private AreaGuards(){}
    private static final ProtectionGuards<ServerPlayer,LivingEntity> AREA=new ProtectionGuards<>();
    private static final ProtectionGuards<ServerPlayer,ItemEntity> MAGNET=new ProtectionGuards<>();
    public static void registerAreaGuard(BiPredicate<ServerPlayer,LivingEntity> guard){AREA.register(guard);}
    public static void registerMagnetGuard(BiPredicate<ServerPlayer,ItemEntity> guard){MAGNET.register(guard);}
    public static boolean areaAllowed(ServerPlayer p,LivingEntity target){return AREA.allowed(p,target);}
    public static boolean magnetAllowed(ServerPlayer p,ItemEntity item){return MAGNET.allowed(p,item);}
}
