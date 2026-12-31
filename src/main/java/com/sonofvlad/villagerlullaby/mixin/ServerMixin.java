package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Adaptive;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class ServerMixin {
    @Inject(method="tickServer", at=@At("HEAD"))
    private void villagerLullaby$tick(CallbackInfo ci) {
        Adaptive.tick((MinecraftServer)(Object)this);
    }
}
