package com.calebrubiano.hostilityinverted.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerSprintMixin {
    @Redirect(
        method = "canSprint",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasBlindnessEffect()Z"
        ),
        require = 0
    )
    private boolean hostilityInverted$ignoreInversionBlindnessForSprint(ClientPlayerEntity player) {
        if (!player.hasBlindnessEffect()) {
            return false;
        }

        StatusEffectInstance blindness = player.getStatusEffect(StatusEffects.BLINDNESS);
        if (blindness == null) {
            return true;
        }

        boolean looksLikeInversionBlindness =
            blindness.isAmbient()
                && !blindness.shouldShowParticles()
                && !blindness.shouldShowIcon();

        if (looksLikeInversionBlindness) {
            return false;
        }

        return true;
    }
}
