package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractVillager.class)
public abstract class MerchantEntityMixin {
    /**
     * A villager notifyTrade still grants items, XP, statistics, and advancement
     * progress; only the persistent increaseUses-counter increment is suppressed.
     */
    @Redirect(
        method = "notifyTrade",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/trading/MerchantOffer;increaseUses()V")
    )
    private void villagerLullaby$keepVillagerOfferAvailable(MerchantOffer offer) {
        if (!Config.infiniteVillagerTrades || !((Object)this instanceof Villager)) {
            offer.increaseUses();
        }
    }
}
