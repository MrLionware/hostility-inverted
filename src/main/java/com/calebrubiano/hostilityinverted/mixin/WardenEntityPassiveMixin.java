package com.calebrubiano.hostilityinverted.mixin;

import com.calebrubiano.hostilityinverted.HostilityInvertedMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WardenEntity.class)
public abstract class WardenEntityPassiveMixin {
    @Invoker("removeSuspect")
    protected abstract void illagerUprising$removeSuspect(Entity entity);

    @Inject(
        method = "isValidTarget(Lnet/minecraft/entity/Entity;)Z",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void illagerUprising$denyPlayerAsValidTarget(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!illagerUprising$shouldInvertWarden()) {
            return;
        }
        if (entity instanceof PlayerEntity) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
        method = "addDarknessToClosePlayers(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/entity/Entity;I)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private static void illagerUprising$disableWardenDarkness(ServerWorld world, Vec3d pos, Entity sourceEntity, int range, CallbackInfo ci) {
        if (!(sourceEntity instanceof MobEntity mob) || !HostilityInvertedMod.isInvertedHostileMob(mob)) {
            return;
        }
        ci.cancel();
    }

    @Inject(
        method = "increaseAngerAt(Lnet/minecraft/entity/Entity;)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void illagerUprising$denyPlayerAngerSimple(Entity entity, CallbackInfo ci) {
        if (!illagerUprising$shouldInvertWarden()) {
            return;
        }
        if (entity instanceof PlayerEntity player) {
            clearPlayerAggro(player);
            ci.cancel();
        }
    }

    @Inject(
        method = "increaseAngerAt(Lnet/minecraft/entity/Entity;IZ)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void illagerUprising$denyPlayerAngerDetailed(Entity entity, int amount, boolean listening, CallbackInfo ci) {
        if (!illagerUprising$shouldInvertWarden()) {
            return;
        }
        if (entity instanceof PlayerEntity player) {
            clearPlayerAggro(player);
            ci.cancel();
        }
    }

    @Inject(
        method = "updateAttackTarget(Lnet/minecraft/entity/LivingEntity;)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void illagerUprising$denyPlayerAttackTarget(LivingEntity target, CallbackInfo ci) {
        if (!illagerUprising$shouldInvertWarden()) {
            return;
        }
        if (target instanceof PlayerEntity player) {
            clearPlayerAggro(player);
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void illagerUprising$clearPlayerAggroEachTick(CallbackInfo ci) {
        if (!illagerUprising$shouldInvertWarden()) {
            return;
        }

        WardenEntity warden = (WardenEntity) (Object) this;

        if (warden.getTarget() instanceof PlayerEntity playerTarget) {
            clearPlayerAggro(playerTarget);
        }
        if (warden.getAttacker() instanceof PlayerEntity playerAttacker) {
            clearPlayerAggro(playerAttacker);
        }
    }

    private void clearPlayerAggro(PlayerEntity player) {
        WardenEntity warden = (WardenEntity) (Object) this;

        illagerUprising$removeSuspect(player);

        if (warden.getTarget() == player) {
            warden.setTarget(null);
        }
        if (warden.getAttacker() == player) {
            warden.setAttacker(null);
        }

        warden.setAttacking(false);
        warden.getBrain().forget(MemoryModuleType.ATTACK_TARGET);
        warden.getBrain().forget(MemoryModuleType.ANGRY_AT);
        warden.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
    }

    private boolean illagerUprising$shouldInvertWarden() {
        return HostilityInvertedMod.isInvertedHostileMob((WardenEntity) (Object) this);
    }
}
