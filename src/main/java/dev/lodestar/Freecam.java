package dev.lodestar;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Freecam {
    public static boolean active;
    public static Vec3 pos = Vec3.ZERO;
    public static Vec3 prevPos = Vec3.ZERO;
    public static float yaw;
    public static float pitch;

    private static Level world;
    private static boolean oldSmartCull;

    public static void toggle(Minecraft mc) {
        if (active) {
            stop(mc);
            return;
        }
        if (mc.player == null) return;
        pos = prevPos = mc.player.getEyePosition();
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        world = mc.level;
        oldSmartCull = mc.smartCull;
        mc.smartCull = false; // keeps caves visible while the camera is inside blocks
        active = true;
    }

    private static void stop(Minecraft mc) {
        active = false;
        mc.smartCull = oldSmartCull;
    }

    public static void tick(Minecraft mc) {
        if (!active) return;
        // Turn off on death, disconnect or dimension change.
        if (mc.player == null || mc.level != world || !mc.player.isAlive()) {
            stop(mc);
            return;
        }
        prevPos = pos;
        if (mc.screen != null) return;

        double forward = axis(mc.options.keyUp.isDown(), mc.options.keyDown.isDown());
        double left = axis(mc.options.keyLeft.isDown(), mc.options.keyRight.isDown());
        double up = axis(mc.options.keyJump.isDown(), mc.options.keyShift.isDown());
        double speed = Config.get().flySpeed * 0.4 * (mc.options.keySprint.isDown() ? 3 : 1); // blocks per tick

        double rad = Math.toRadians(yaw);
        double x = -Math.sin(rad) * forward + Math.cos(rad) * left;
        double z = Math.cos(rad) * forward + Math.sin(rad) * left;
        Vec3 move = new Vec3(x, up, z);
        if (move.lengthSqr() > 0) pos = pos.add(move.normalize().scale(speed));
    }

    private static double axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }
}
