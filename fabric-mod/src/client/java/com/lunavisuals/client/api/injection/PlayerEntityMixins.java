package com.lunavisuals.client.api.injection;

import com.lunavisuals.client.api.nullcry.events.EventManager;
import com.lunavisuals.client.api.nullcry.events.core.player.PlayerAttackEvent;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixins extends LivingEntity {

    protected PlayerEntityMixins(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void attackAHook2(Entity target, CallbackInfo ci) {
        PlayerAttackEvent event = new PlayerAttackEvent(target);
        EventManager.call(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

}
