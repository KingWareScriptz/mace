package com.aoks.spearmace.mixin;

import com.aoks.spearmace.SpearMaceMod;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks into the moment the attack packet is dispatched so we know the
 * hit was actually sent to the server (not blocked by cooldown, reach, etc.).
 *
 * attackEntity() is called in ClientPlayerInteractionManager only when all
 * vanilla gate-checks pass, making it the most accurate "hit confirmed" point
 * available on the client side without server-side confirmation.
 */
@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {

    @Inject(
        method = "attackEntity",
        at = @At("TAIL") // inject AFTER the vanilla logic succeeds
    )
    private void spearmace$onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        // Only fire when player is holding a trident
        if (!player.getMainHandStack().isOf(Items.TRIDENT)) return;

        // Only fire for living entities (players + mobs)
        if (!(target instanceof net.minecraft.entity.LivingEntity)) return;

        // Delegate to the combo manager
        SpearMaceMod.getInstance().getComboManager().onSuccessfulSpearHit(target);
    }
}
