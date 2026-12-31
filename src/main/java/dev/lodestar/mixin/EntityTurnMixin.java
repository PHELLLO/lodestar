package dev.lodestar.mixin;

import dev.lodestar.Freecam;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityTurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void lodestar$turnCamera(double yRot, double xRot, CallbackInfo ci) {
        if (Freecam.active && (Object) this == Minecraft.getInstance().player) {
            Freecam.yaw += (float) yRot * 0.15f;
            Freecam.pitch = Mth.clamp(Freecam.pitch + (float) xRot * 0.15f, -90f, 90f);
            ci.cancel();
        }
    }
}
