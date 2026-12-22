package io.github.heatwaveqc.tmm.worldgen.mixin;

import net.neoforged.fml.ModList;

import com.google.common.base.Suppliers;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Tectonic 3.0.28's constructor-return hook matches path "overworld", even for
 * infinity_cave:overworld, and overwrites its -123 global fluid picker.
 * Restore the native createFluidPicker (already patched by Infinity Cave)
 * only for the exact affected settings. Do not change the density router.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class RestoreInfinityFluidPickerMixin {
    @Shadow @Final @Mutable
    private Supplier<Aquifer.FluidPicker> globalFluidPicker;

    @Shadow
    private static Aquifer.FluidPicker createFluidPicker(NoiseGeneratorSettings settings) {
        throw new AssertionError("Mixin shadow was not transformed");
    }

    @Inject(method="<init>(Lnet/minecraft/world/level/biome/BiomeSource;Lnet/minecraft/core/Holder;)V",
            at=@At("RETURN"), order=2000, require=1)
    private void tmm$restoreInfinityPicker(BiomeSource source, Holder<NoiseGeneratorSettings> settings, CallbackInfo ci) {
        if (!settings.unwrapKey().map(key -> key.location().equals(
                ResourceLocation.fromNamespaceAndPath("infinity_cave","overworld"))).orElse(false)) return;
        if (settings.value().noiseSettings().minY()!=-128) return;
        if (!tmm$exactVersion("infinity_cave","0.7") || !tmm$exactVersion("tectonic","3.0.28")
                || !tmm$exactVersion("lithostitched","1.8.1")) {
            org.slf4j.LoggerFactory.getLogger("TMM/CavePicker")
                    .warn("TMM_CAVE_PICKER_SKIPPED: unverified provider versions");
            return;
        }
        this.globalFluidPicker=Suppliers.memoize(() -> createFluidPicker(settings.value()));
        org.slf4j.LoggerFactory.getLogger("TMM/CavePicker")
                .info("TMM_CAVE_PICKER_RESTORED infinity_cave:overworld");
    }
    @org.spongepowered.asm.mixin.Unique
    private static boolean tmm$exactVersion(String id, String version) {
        return ModList.get().getModContainerById(id)
                .map(mod -> version.equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }
}
