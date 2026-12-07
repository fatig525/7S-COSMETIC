package com.sevensins.cosmetics.client.render;

import com.sevensins.cosmetics.data.Hat;

/** Duck interface injected into EntityRenderState so a render state carries the hat to draw. */
public interface RenderStateExt {
    Hat sevensins$getHat();

    void sevensins$setHat(Hat hat);
}
