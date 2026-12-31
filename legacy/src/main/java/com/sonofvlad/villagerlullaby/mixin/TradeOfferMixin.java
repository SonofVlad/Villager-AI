package com.sonofvlad.villagerlullaby.mixin;

import com.sonofvlad.villagerlullaby.Config;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TradeOffer.class)
public abstract class TradeOfferMixin {
    @Shadow private int specialPrice;

    /**
     * Ignore demand without changing the saved demand or multiplier. Reputation
     * adjustments remain represented by specialPrice.
     */
    @Inject(method = "getFirstBuyItemCount", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$priceWithoutDemand(TradedItem firstBuyItem, CallbackInfoReturnable<Integer> cir) {
        if (Config.disableDemandInflation) {
            ItemStack original = firstBuyItem.itemStack();
            cir.setReturnValue(MathHelper.clamp(firstBuyItem.count() + this.specialPrice, 1, original.getMaxCount()));
        }
    }

    /**
     * Trade offers sent to unmodded clients advertise zero demand, keeping the
     * client display consistent with the server-side price calculation. The
     * actual saved field is untouched because the persistent codec reads it
     * directly rather than through this getter.
     */
    @Inject(method = "getDemandBonus", at = @At("HEAD"), cancellable = true)
    private void villagerLullaby$advertiseZeroDemand(CallbackInfoReturnable<Integer> cir) {
        if (Config.disableDemandInflation) {
            cir.setReturnValue(0);
        }
    }
}
