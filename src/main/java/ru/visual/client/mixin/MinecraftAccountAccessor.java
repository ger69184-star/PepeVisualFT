package ru.visual.client.mixin;

import com.mojang.authlib.yggdrasil.ProfileResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.CompletableFuture;

/** Mapped fields, not reflection by future contents; an unfinished old profile must also be replaced. */
@Mixin(Minecraft.class)
public interface MinecraftAccountAccessor {
    @Mutable
    @Accessor("user")
    void pepevisual$setUser(User user);

    @Mutable
    @Accessor("profileFuture")
    void pepevisual$setProfileFuture(CompletableFuture<ProfileResult> future);
}
