package ru.visual.client.mixin;

import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.WeatherRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.visual.client.module.ModuleManager;
import ru.visual.client.module.impl.NoRender;

/** Hide precipitation in the renderer, never overwrite the client world's weather state. */
@Mixin(WeatherEffectRenderer.class)
public class WeatherEffectRendererMixin {
    private static boolean hidden() {
        var nr = ModuleManager.noRender;
        return nr != null && NoRender.hides(nr.weather);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void pepevisual$hidePrecipitation(Level level, int ticks, float partialTicks, Vec3 cameraPos,
                                             WeatherRenderState state, CallbackInfo ci) {
        if (hidden()) {
            state.reset();
            ci.cancel();
        }
    }

    @Inject(method = "tickRainParticles", at = @At("HEAD"), cancellable = true)
    private void pepevisual$hideRainParticles(CallbackInfo ci) {
        if (hidden()) ci.cancel();
    }
}
