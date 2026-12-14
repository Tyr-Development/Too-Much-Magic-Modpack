package io.github.heatwaveqc.tmm.cavepicker.mixin;

import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The private audit alias must keep vanilla temperature's original seed salt. */
@Mixin(Noises.class)
public abstract class PreserveInfinityTemperatureSeedMixin {
    @Inject(method="instantiate",at=@At("HEAD"),cancellable=true,require=1)
    private static void tmm$preserveTemperatureSeed(HolderGetter<NormalNoise.NoiseParameters> noises,
            PositionalRandomFactory random, ResourceKey<NormalNoise.NoiseParameters> key,
            CallbackInfoReturnable<NormalNoise> cir) {
        if (!key.location().equals(ResourceLocation.fromNamespaceAndPath("tmm_audit","infinity_temperature"))) return;
        cir.setReturnValue(NormalNoise.create(random.fromHashOf(Noises.TEMPERATURE.location()),
                noises.getOrThrow(key).value()));
    }
}
