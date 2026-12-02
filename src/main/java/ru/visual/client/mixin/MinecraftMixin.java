package ru.visual.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** TargetHighlight: контур вокруг видимой цели только на нашем экране (по линии обзода, не сквозь стены). */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void pepevisual$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ru.visual.client.module.impl.TargetHighlight.shouldGlow(entity)) cir.setReturnValue(true);
    }
}
