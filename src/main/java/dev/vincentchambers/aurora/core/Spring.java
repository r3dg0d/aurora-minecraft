package dev.vincentchambers.aurora.core;

/**
 * Damped spring integrated with the exact closed-form solution, so the path is identical at 30 and 180 fps.
 * Velocity carries across retargets.
 */
public final class Spring {
    private final float omega;
    private final float zeta;
    private float value;
    private float velocity;
    private float target;
    private double time = -1.0;

    /** @param stiffness as in Niri's config (unit mass); @param dampingRatio 1 is critically damped */
    public Spring(float initial, float stiffness, float dampingRatio) {
        this.value = initial;
        this.target = initial;
        this.omega = (float) Math.sqrt(stiffness);
        this.zeta = Math.clamp(dampingRatio, 0.1F, 1.0F);
    }

    public void snap(float v) {
        this.value = v;
        this.target = v;
        this.velocity = 0.0F;
    }

    public float target() {
        return this.target;
    }

    public Spring to(float newTarget) {
        this.advance();
        this.target = newTarget;
        if (!Motion.spatial()) {
            this.snap(newTarget);
        }
        return this;
    }

    public float value() {
        this.advance();
        return this.value;
    }

    private void advance() {
        double now = Clock.now();
        float dt = this.time < 0.0 ? 0.0F : (float) (now - this.time) * Motion.speed();
        this.time = now;
        if (dt <= 0.0F) {
            return;
        }
        float x = this.value - this.target;
        if (Math.abs(x) < 1.0E-4F && Math.abs(this.velocity) < 1.0E-3F) {
            this.value = this.target;
            this.velocity = 0.0F;
            return;
        }
        float w = this.omega;
        float decay = (float) Math.exp(-this.zeta * w * dt);
        if (this.zeta >= 0.999F) {
            float c = this.velocity + w * x;
            this.value = this.target + (x + c * dt) * decay;
            this.velocity = (this.velocity - w * c * dt) * decay;
        } else {
            float wd = w * (float) Math.sqrt(1.0F - this.zeta * this.zeta);
            float sin = (float) Math.sin(wd * dt);
            float cos = (float) Math.cos(wd * dt);
            float b = (this.velocity + this.zeta * w * x) / wd;
            this.value = this.target + decay * (x * cos + b * sin);
            this.velocity = decay * (this.velocity * cos - (this.zeta * w * b + wd * x) * sin);
        }
    }
}
