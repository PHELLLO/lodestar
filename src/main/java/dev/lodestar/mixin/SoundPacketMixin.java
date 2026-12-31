package dev.lodestar.mixin;

import dev.lodestar.SoundDetector;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class SoundPacketMixin {
    @Inject(method = "handleSoundEvent", at = @At("TAIL"))
    private void lodestar$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
        SoundDetector.onSound(packet.getSound().value().location().getPath(),
                packet.getX(), packet.getY(), packet.getZ());
    }

    @Inject(method = "handleBlockEvent", at = @At("TAIL"))
    private void lodestar$piston(ClientboundBlockEventPacket packet, CallbackInfo ci) {
        if (packet.getBlock() instanceof PistonBaseBlock) {
            SoundDetector.add(Vec3.atCenterOf(packet.getPos()), "piston");
        }
    }
}
