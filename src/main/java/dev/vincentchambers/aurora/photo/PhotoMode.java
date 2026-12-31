package dev.vincentchambers.aurora.photo;

import dev.vincentchambers.aurora.core.Motion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * State of Photo Mode. Everything here only changes how the picture is drawn: the player, the world and the game's
 * settings stay as they are, nothing is sent to a server, and closing drops it all.
 */
public final class PhotoMode {
    /** How far the camera may drift from the player's eyes. */
    static final float LEASH = 16.0F;
    static final float MIN_FOV = 10.0F;
    /** On servers the lens stays within what the game's own option allows. */
    static final float MIN_FOV_SERVER = 30.0F;
    static final float MAX_FOV = 110.0F;
    private static final float SPEED = 5.0F;

    private static final PhotoLook LOOK = new PhotoLook();
    private static boolean active;
    private static boolean hudWasHidden;
    private static boolean comparing;
    static boolean smooth = true;
    static float fov;
    static float roll;
    private static float shownFov;
    private static float shownRoll;
    private static float yaw;
    private static float pitch;
    private static float shownYaw;
    private static float shownPitch;
    private static final Vector3f OFFSET = new Vector3f();
    private static final Vector3f VELOCITY = new Vector3f();
    private static Vec3 cameraPos = Vec3.ZERO;
    private static final Quaternionf CAMERA_ROTATION = new Quaternionf();

    private PhotoMode() {
    }

    public static boolean active() {
        return active;
    }

    public static PhotoLook look() {
        return LOOK;
    }

    /** While held, the picture is shown as the game drew it. */
    public static boolean comparing() {
        return comparing;
    }

    static void compare(boolean on) {
        comparing = on;
    }

    static void begin(Minecraft mc) {
        if (active) {
            return;
        }
        active = true;
        comparing = false;
        fov = Math.clamp(mc.options.fov().get(), MIN_FOV_SERVER, MAX_FOV);
        shownFov = fov;
        resetCamera();
        shownYaw = shownPitch = shownRoll = 0.0F;
        OFFSET.zero();
        hudWasHidden = hidden(mc);
        hide(mc, true);
    }

    static void end(Minecraft mc) {
        if (active) {
            active = false;
            comparing = false;
            hide(mc, hudWasHidden);
        }
    }

    /** Whatever took the screen away (death, a kick, another mod), nothing may stay behind. */
    public static void check(Minecraft mc) {
        if (active && !(mc.gui.screen() instanceof PhotoScreen)) {
            end(mc);
        }
    }

    private static boolean hidden(Minecraft mc) {
        //#if MC >= 26.2
        return mc.gui.hud.isHidden();
        //#else
        //$$ return mc.options.hideGui;
        //#endif
    }

    private static void hide(Minecraft mc, boolean hide) {
        //#if MC >= 26.2
        if (mc.gui.hud.isHidden() != hide) {
            mc.gui.hud.toggle();
        }
        //#else
        //$$ mc.options.hideGui = hide;
        //#endif
    }

    /** True when nobody else plays here: a world on this computer that is not open to others. */
    static boolean alone(Minecraft mc) {
        return mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }

    /** A free camera could reveal what the player cannot see, so with others around only spectators, who can look anywhere anyway, get one. */
    static boolean free(Minecraft mc) {
        return alone(mc) || mc.player != null && mc.player.isSpectator();
    }

    static float minFov(Minecraft mc) {
        return free(mc) ? MIN_FOV : MIN_FOV_SERVER;
    }

    static void turn(float dx, float dy) {
        float k = 0.18F * (float) (Math.tan(Math.toRadians(shownFov * 0.5F)) / Math.tan(Math.toRadians(35.0)));
        double r = Math.toRadians(shownRoll);
        yaw += (float) (dx * Math.cos(r) + dy * Math.sin(r)) * -k;
        pitch += (float) (dy * Math.cos(r) - dx * Math.sin(r)) * -k;
    }

    static void resetCamera() {
        yaw = pitch = roll = 0.0F;
        VELOCITY.zero();
        homing = true;
    }

    private static boolean homing;

    static boolean cameraMoved() {
        return OFFSET.lengthSquared() > 1.0E-4F || Math.abs(shownYaw) + Math.abs(shownPitch) + Math.abs(shownRoll) > 0.01F;
    }

    /** One rendered frame. {@code right, up, forward} are -1..1 from the keys being held. */
    static void frame(Minecraft mc, float dt, float right, float up, float forward, boolean fast) {
        if (mc.player == null) {
            return;
        }
        float k = smooth && Motion.enabled() ? 1.0F - (float) Math.exp(-dt * 9.0F) : 1.0F;
        float quick = 1.0F - (float) Math.exp(-dt * 24.0F);
        float base = mc.player.getXRot();
        pitch = Math.clamp(base + pitch, -90.0F, 90.0F) - base;
        shownYaw += (yaw - shownYaw) * k;
        shownPitch += (pitch - shownPitch) * k;
        shownRoll += (roll - shownRoll) * quick;
        fov = Math.max(fov, minFov(mc));
        shownFov += (fov - shownFov) * quick;
        if (!free(mc)) {
            OFFSET.zero();
            VELOCITY.zero();
            yaw = pitch = shownYaw = shownPitch = 0.0F;
            return;
        }
        Vector3f wanted = new Vector3f(right, 0.0F, -forward);
        if (wanted.lengthSquared() > 1.0F) {
            wanted.normalize();
        }
        wanted.rotate(CAMERA_ROTATION).add(0.0F, up, 0.0F).mul(SPEED * (fast ? 3.0F : 1.0F));
        VELOCITY.lerp(wanted, smooth ? 1.0F - (float) Math.exp(-dt * 7.0F) : 1.0F);
        if (homing && right == 0.0F && up == 0.0F && forward == 0.0F) {
            OFFSET.mul((float) Math.exp(-dt * 10.0F));
            homing = OFFSET.lengthSquared() > 1.0E-4F;
            return;
        }
        homing = false;
        Vec3 eye = cameraPos.subtract(OFFSET.x, OFFSET.y, OFFSET.z);
        step(mc, eye, VELOCITY.x * dt, 0.0F, 0.0F);
        step(mc, eye, 0.0F, VELOCITY.y * dt, 0.0F);
        step(mc, eye, 0.0F, 0.0F, VELOCITY.z * dt);
        float length = OFFSET.length();
        if (length > LEASH) {
            OFFSET.mul(LEASH / length);
        }
    }

    /** One axis at a time, so the camera slides along walls. Only spectators pass through blocks. */
    private static void step(Minecraft mc, Vec3 eye, float x, float y, float z) {
        if (mc.player.isSpectator()) {
            OFFSET.add(x, y, z);
            return;
        }
        Vec3 from = eye.add(OFFSET.x, OFFSET.y, OFFSET.z);
        Vec3 to = from.add(x, y, z);
        if (mc.level.noCollision(AABB.ofSize(to, 0.36, 0.36, 0.36)) || !mc.level.noCollision(AABB.ofSize(from, 0.36, 0.36, 0.36))) {
            OFFSET.add(x, y, z);
        }
    }

    // ---- hooks from the camera -----------------------------------------------------------------------------------

    public static float lens(float original) {
        return active ? shownFov : original;
    }

    public static float yaw(float original) {
        return original + shownYaw;
    }

    public static float pitch(float original) {
        return Math.clamp(original + shownPitch, -90.0F, 90.0F);
    }

    /** Radians. */
    public static float tilt() {
        return (float) Math.toRadians(shownRoll);
    }

    public static Vector3f offset() {
        return OFFSET;
    }

    /** The player's own body comes into view once the camera has left it. */
    public static boolean outside() {
        return OFFSET.lengthSquared() > 0.36F;
    }

    public static void placed(Vec3 position, Quaternionf rotation) {
        cameraPos = position;
        CAMERA_ROTATION.set(rotation);
    }

    // ---- focus --------------------------------------------------------------------------------------------------

    /** Distance along the lens axis to whatever is drawn at a point of the window, given as 0..1 from the top left. */
    static float distanceAt(Minecraft mc, float u, float v) {
        float t = (float) Math.tan(Math.toRadians(shownFov * 0.5F));
        float aspect = (float) mc.getWindow().getWidth() / mc.getWindow().getHeight();
        Vector3f ray = new Vector3f((u * 2.0F - 1.0F) * t * aspect, (1.0F - v * 2.0F) * t, -1.0F).normalize();
        float axis = -ray.z;
        ray.rotate(CAMERA_ROTATION);
        double reach = 256.0;
        Vec3 to = cameraPos.add(ray.x * reach, ray.y * reach, ray.z * reach);
        Entity self = mc.player;
        HitResult hit = mc.level.clip(new ClipContext(cameraPos, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, self));
        double best = hit.getType() == HitResult.Type.MISS ? reach : hit.getLocation().distanceTo(cameraPos);
        for (Entity e : mc.level.getEntities((@Nullable Entity) null, new AABB(cameraPos, to), e -> e != self || outside())) {
            var at = e.getBoundingBox().clip(cameraPos, to);
            if (at.isPresent()) {
                best = Math.min(best, at.get().distanceTo(cameraPos));
            }
        }
        return (float) best * axis;
    }
}
