package com.sevensins.cosmetics.client.mixin;

import com.sevensins.cosmetics.client.render.RenderStateExt;
import com.sevensins.cosmetics.data.Hat;
import net.minecraft.client.render.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements RenderStateExt {
    @Unique
    private Hat sevensins$hat;

    @Override
    public Hat sevensins$getHat() {
        return sevensins$hat;
    }

    @Override
    public void sevensins$setHat(Hat hat) {
        this.sevensins$hat = hat;
    }
}
