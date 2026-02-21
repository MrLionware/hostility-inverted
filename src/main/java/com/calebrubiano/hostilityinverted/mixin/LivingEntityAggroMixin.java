package com.calebrubiano.hostilityinverted.mixin;

import com.calebrubiano.hostilityinverted.HostilityInvertedMod;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAggroMixin {
    @Inject(
        method = "canTarget(Lnet/minecraft/entity/LivingEntity;)Z",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void illagerUprising$denyCanTargetPlayer(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (!(target instanceof PlayerEntity)) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof MobEntity mob)) {
            return;
        }

        if (HostilityInvertedMod.isInvertedHostileMob(mob)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setAttacker", at = @At("HEAD"), cancellable = true, require = 0)
    private void illagerUprising$denyPlayerAttacker(LivingEntity attacker, CallbackInfo ci) {
        if (!(attacker instanceof PlayerEntity)) {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof MobEntity mob)) {
            return;
        }

        if (!HostilityInvertedMod.isInvertedHostileMob(mob)) {
            return;
        }

        ci.cancel();
        mob.setAttacking(false);

        if (mob instanceof CreeperEntity creeper) {
            creeper.setFuseSpeed(-1);
        }
    }
}
