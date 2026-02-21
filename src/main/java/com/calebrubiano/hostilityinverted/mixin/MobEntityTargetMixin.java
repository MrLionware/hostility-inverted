package com.calebrubiano.hostilityinverted.mixin;

import com.calebrubiano.hostilityinverted.HostilityInvertedMod;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MobEntity.class)
public abstract class MobEntityTargetMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void illagerUprising$denyPlayerTarget(LivingEntity target, CallbackInfo ci) {
        if (!(target instanceof PlayerEntity)) {
            return;
        }

        MobEntity mob = (MobEntity) (Object) this;
        if (!HostilityInvertedMod.isInvertedHostileMob(mob)) {
            return;
        }

        LivingEntity villageDefenderTarget = HostilityInvertedMod.findClosestVillageDefenderTarget(mob);
        ci.cancel();

        if (mob.getAttacker() instanceof PlayerEntity) {
            mob.setAttacker(null);
        }
        if (villageDefenderTarget != null) {
            mob.setTarget(villageDefenderTarget);
            return;
        }

        mob.setAttacking(false);

        if (mob instanceof CreeperEntity creeper) {
            creeper.setFuseSpeed(-1);
        }
        if (mob instanceof PathAwareEntity pathAwareEntity) {
            pathAwareEntity.getNavigation().stop();
        }
    }

    @Inject(method = "setAttacking", at = @At("HEAD"), cancellable = true, require = 0)
    private void illagerUprising$denyPlayerAttackPosture(boolean attacking, CallbackInfo ci) {
        if (!attacking) {
            return;
        }

        MobEntity mob = (MobEntity) (Object) this;
        if (!HostilityInvertedMod.isInvertedHostileMob(mob)) {
            return;
        }

        if (mob.getTarget() instanceof PlayerEntity || mob.getAttacker() instanceof PlayerEntity) {
            ci.cancel();
        }
    }

}
