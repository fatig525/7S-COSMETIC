package com.sevensins.cosmetics.client.mixin;

import com.sevensins.cosmetics.client.ClientLoadouts;
import com.sevensins.cosmetics.client.fx.GhostPlayerEntity;
import com.sevensins.cosmetics.client.render.RenderStateExt;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/** Copies the entity's equipped hat into the render state, so the hat feature renderer can read it. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "updateRenderState", at = @At("TAIL"), require = 1)
    private void sevensins$copyHat(LivingEntity entity, LivingEntityRenderState state, float tickProgress, CallbackInfo ci) {
        UUID id = null;
        if (entity instanceof GhostPlayerEntity ghost) {
            id = ghost.ownerUuid();
        } else if (entity instanceof PlayerEntity player) {
            id = player.getUuid();
        }
        ((RenderStateExt) state).sevensins$setHat(id == null ? null : ClientLoadouts.hatOf(id));
    }
}
