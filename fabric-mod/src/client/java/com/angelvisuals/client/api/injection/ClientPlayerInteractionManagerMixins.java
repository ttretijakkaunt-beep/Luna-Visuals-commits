package com.angelvisuals.client.api.injection;

import com.angelvisuals.client.modules.core.combat.KillAura;
import com.angelvisuals.client.modules.core.player.NoInteract;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixins {

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void onInteractBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
        NoInteract noInteract = NoInteract.INSTANCE;
        if (noInteract == null) return;
        Block block = MinecraftClient.getInstance().world.getBlockState(hitResult.getBlockPos()).getBlock();
        if (noInteract.isEnabled() && (noInteract.mode.isSelected("Все блоки") || (noInteract.mode.isSelected("Кастом") && noInteract.filter.isSelected(NoInteract.getBlockName(block)))) && ((KillAura.INSTANCE != null && KillAura.INSTANCE.isEnabled()) || !noInteract.onlyKillAura.getEnabled())) {
            cir.setReturnValue(ActionResult.PASS);
        }

        if (noInteract.isEnabled() && noInteract.noPlaceBall.getEnabled() && MinecraftClient.getInstance().player != null && ((MinecraftClient.getInstance().player.getOffHandStack().getItem() == Items.PLAYER_HEAD && hand == Hand.OFF_HAND) || (MinecraftClient.getInstance().player.getMainHandStack().getItem() == Items.PLAYER_HEAD && hand == Hand.MAIN_HAND)))
            cir.setReturnValue(ActionResult.PASS);
    }
}
