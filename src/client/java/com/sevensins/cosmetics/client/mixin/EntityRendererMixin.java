package com.sevensins.cosmetics.client.mixin;

import com.sevensins.cosmetics.client.fx.ClientFx;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While a kill/death animation plays, the vanilla corpse of the victim is hidden;
 * a ghost copy (see GhostPlayerEntity) is animated in its place.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 1)
    private void sevensins$hideCorpse(Entity entity, Frustum frustum, double x, double y, double z,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (ClientFx.isCorpseHidden(entity)) cir.setReturnValue(false);
    }
}
