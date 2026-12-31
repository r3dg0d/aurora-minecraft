package dev.vincentchambers.aurora.world;

import dev.vincentchambers.aurora.Aurora;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** One small thing in the air or on the water. Client-side only: it is never sent anywhere and touches no game state. */
final class AmbientParticle extends SingleQuadParticle {
    enum Kind { RIPPLE, LEAF, FIREFLY, EMBER, MOTE, FLURRY, MIST }

    private static final int BRIGHT = 0xF000F0;
    /** Particles that ticked since the last spawn pass. */
    static int alive;

    private final Kind kind;
    private final float size;
    private final float peak;
    private final float phase;

    AmbientParticle(ClientLevel level, Kind kind, double x, double y, double z, float size, float peak, int color, int life) {
        super(level, x, y, z, sprite(kind, level.getRandom().nextInt(3)));
        this.kind = kind;
        this.size = size;
        this.peak = peak;
        this.phase = level.getRandom().nextFloat() * 6.28F;
        this.lifetime = life;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.hasPhysics = kind == Kind.LEAF;
        this.quadSize = size;
        this.alpha = 0.0F;
        this.setSize(0.1F, 0.1F);
        this.setColor((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        if (kind == Kind.LEAF || kind == Kind.MIST) {
            this.roll = this.phase;
            this.oRoll = this.phase;
        }
    }

    private static TextureAtlasSprite sprite(Kind kind, int variant) {
        String name = switch (kind) {
            case RIPPLE -> "ripple";
            case LEAF -> "leaf_" + variant;
            case FIREFLY -> "glow";
            case EMBER, MOTE, FLURRY -> "mote";
            case MIST -> "mist";
        };
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES).getSprite(Identifier.fromNamespaceAndPath(Aurora.MOD_ID, name));
    }

    AmbientParticle moving(double dx, double dy, double dz) {
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        return this;
    }

    @Override
    public void tick() {
        alive++;
        this.oRoll = this.roll;
        super.tick();
        float t = this.age / (float) this.lifetime;
        float fade = Math.min(1.0F, Math.min(t * 6.0F, (1.0F - t) * 3.0F));
        double wx = Ambience.windX(), wz = Ambience.windZ();
        switch (this.kind) {
            case RIPPLE -> this.alpha = this.peak * (1.0F - t) * (1.0F - t);
            case LEAF -> {
                this.alpha = this.peak * Math.min(1.0F, (1.0F - t) * 5.0F);
                if (!this.onGround) {
                    float sway = Mth.sin(this.age * 0.16F + this.phase);
                    this.xd += (wx * 0.9 + sway * 0.045 - this.xd) * 0.08;
                    this.zd += (wz * 0.9 + Mth.cos(this.age * 0.13F + this.phase) * 0.04 - this.zd) * 0.08;
                    this.yd += (-0.045 - 0.025 * Math.abs(sway) - this.yd) * 0.12;
                    this.roll += 0.05F + 0.07F * sway;
                } else {
                    this.xd *= 0.6;
                    this.zd *= 0.6;
                }
            }
            case FIREFLY -> {
                float blink = Mth.sin(this.age * 0.085F + this.phase);
                this.alpha = this.peak * fade * Math.clamp(blink * 1.6F, 0.03F, 1.0F);
                this.xd = this.xd * 0.94 + (this.random.nextFloat() - 0.5) * 0.007;
                this.yd = this.yd * 0.94 + (this.random.nextFloat() - 0.5) * 0.005;
                this.zd = this.zd * 0.94 + (this.random.nextFloat() - 0.5) * 0.007;
            }
            case EMBER -> {
                this.alpha = this.peak * fade * (0.75F + 0.25F * Mth.sin(this.age * 0.9F + this.phase));
                this.xd += Mth.sin(this.age * 0.11F + this.phase) * 0.0012;
                this.zd += Mth.cos(this.age * 0.09F + this.phase) * 0.0012;
            }
            case MOTE -> {
                this.alpha = this.peak * fade * (0.6F + 0.4F * Mth.sin(this.age * 0.06F + this.phase));
                this.xd = this.xd * 0.97 + (this.random.nextFloat() - 0.5) * 0.0011;
                this.yd = this.yd * 0.97 + (this.random.nextFloat() - 0.5) * 0.0008;
                this.zd = this.zd * 0.97 + (this.random.nextFloat() - 0.5) * 0.0011;
            }
            case FLURRY -> {
                this.alpha = this.peak * fade;
                this.xd += (wx * 2.2 + Mth.sin(this.age * 0.21F + this.phase) * 0.05 - this.xd) * 0.1;
                this.zd += (wz * 2.2 + Mth.cos(this.age * 0.17F + this.phase) * 0.05 - this.zd) * 0.1;
            }
            case MIST -> {
                this.alpha = this.peak * Math.min(1.0F, Math.min(t * 3.0F, (1.0F - t) * 3.0F));
                this.roll += 0.0012F;
                this.xd = wx * 0.35;
                this.zd = wz * 0.35;
            }
        }
    }

    @Override
    public float getQuadSize(float partial) {
        float t = (this.age + partial) / this.lifetime;
        return this.kind == Kind.RIPPLE ? this.size * (0.15F + 0.85F * (float) Math.sqrt(Math.min(1.0F, t))) : this.kind == Kind.MIST ? this.size * (0.8F + 0.35F * t) : this.size;
    }

    /** Ripples lie flat; leaves tumble on their own axis; the rest face the viewer. */
    @Override
    public FacingCameraMode getFacingCameraMode() {
        if (this.kind == Kind.RIPPLE) {
            return (rotation, camera, partial) -> rotation.rotationX(-Mth.HALF_PI);
        }
        return FacingCameraMode.LOOKAT_XYZ;
    }

    @Override
    protected int getLightCoords(float partial) {
        return this.kind == Kind.FIREFLY || this.kind == Kind.EMBER ? BRIGHT : super.getLightCoords(partial);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
