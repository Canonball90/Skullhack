package com.canon.majik.api.mixin.impl;

import com.canon.majik.api.core.Initializer;
import com.canon.majik.api.event.events.Render3DEvent;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {
    @Inject(at = @At("RETURN"), method = "renderWorldPass")
    private void renderWorldPass(int p_renderWorldPass_1_, float p_renderWorldPass_2_, long p_renderWorldPass_3_, CallbackInfo info) {
        GlStateManager.pushMatrix();
        Render3DEvent render3DEvent = new Render3DEvent(p_renderWorldPass_2_);
        Initializer.eventBus.invoke(render3DEvent);
        GlStateManager.popMatrix();
    }
}
