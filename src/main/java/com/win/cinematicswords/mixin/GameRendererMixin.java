package com.win.cinematicswords.mixin;

import com.win.cinematicswords.client.CinematicClientState;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void cinematicswords$modifyFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (changingFov && CinematicClientState.isActive()) {
            double fov = cir.getReturnValueD() * CinematicClientState.getFovMultiplier();
            cir.setReturnValue(Math.max(25.0, Math.min(145.0, fov)));
        }
    }

    @Inject(method = "bobView", at = @At("TAIL"))
    private void cinematicswords$applyShake(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        float shake = CinematicClientState.getShakeIntensity();
        if (shake > 0.01F) {
            double t = (System.nanoTime() / 1_000_000.0) * 0.065;
            float roll = (float) Math.sin(t * 2.1) * shake * 3.2F;
            float tx = (float) Math.cos(t * 3.3) * shake * 0.045F;
            float ty = (float) Math.sin(t * 2.7) * shake * 0.045F;
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
            matrices.translate(tx, ty, 0.0F);
        }
    }
}
