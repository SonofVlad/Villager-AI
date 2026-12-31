package com.sonofvlad.villagerlullaby.mixin;

import com.mojang.brigadier.CommandDispatcher;
import com.sonofvlad.villagerlullaby.VillagerLullabyCommands;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Commands.class)
public abstract class CommandManagerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void villagerLullaby$registerCommands(CallbackInfo ci) {
        VillagerLullabyCommands.register(((Commands)(Object)this).getDispatcher());
    }
}
