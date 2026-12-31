package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.vincentchambers.aurora.photo.PhotoMode;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class PhotoCameraMixin {
    @Shadow
    private Vec3 position;
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;
    @Shadow
    private boolean detached;

    @Shadow
    protected void setRotation(float yRot, float xRot) {
        throw new AssertionError();
    }

    @Shadow
    protected void setPosition(double x, double y, double z) {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float aurora$lens(float fov) {
        return PhotoMode.lens(fov);
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void aurora$photo(CallbackInfo ci) {
        if (!PhotoMode.active()) {
            return;
        }
        this.setRotation(PhotoMode.yaw(this.yRot), PhotoMode.pitch(this.xRot));
        this.rotation.rotateZ(PhotoMode.tilt());
        this.up.set(0.0F, 1.0F, 0.0F).rotate(this.rotation);
        this.left.set(-1.0F, 0.0F, 0.0F).rotate(this.rotation);
        Vector3f o = PhotoMode.offset();
        this.setPosition(this.position.x + o.x, this.position.y + o.y, this.position.z + o.z);
        this.detached |= PhotoMode.outside();
        PhotoMode.placed(this.position, this.rotation);
    }
}
