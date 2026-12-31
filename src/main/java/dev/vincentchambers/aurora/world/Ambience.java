package dev.vincentchambers.aurora.world;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.world.AmbientParticle.Kind;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Small life around the player: ripples where rain meets water, leaves from the trees, fireflies on warm nights, embers
 * over lava, dust in deserts and caves, snow on the wind and mist on the water at dawn. Everything follows the weather's
 * own fade, stays within a short distance and shares one budget.
 */
public final class Ambience {
    private static final int BUDGET = 420;
    private static double windX;
    private static double windZ;
    private static long ticks;

    private Ambience() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            int alive = AmbientParticle.alive;
            AmbientParticle.alive = 0;
            AuroraConfig.World cfg = AuroraConfig.get().world;
            if (mc.level == null || mc.player == null || mc.isPaused() || !mc.level.tickRateManager().runsNormally()) {
                AmbientParticle.alive = alive;
                return;
            }
            if (!Aurora.enabled() || !cfg.ambience || !Motion.enabled() || mc.options.particles().get() == ParticleStatus.MINIMAL) {
                return;
            }
            float density = cfg.ambienceDensity * (mc.options.particles().get() == ParticleStatus.DECREASED ? 0.5F : 1.0F);
            ticks++;
            wind(mc.level);
            if (alive < BUDGET * density) {
                spawn(mc, mc.level, density);
            }
        });
    }

    static double windX() {
        return windX;
    }

    static double windZ() {
        return windZ;
    }

    /** Slowly wandering breeze that rises with rain and again with thunder. */
    private static void wind(ClientLevel level) {
        double angle = 0.9 + Math.sin(ticks * 0.00061) * 1.3 + Math.sin(ticks * 0.0023) * 0.35;
        double gust = 0.55 + 0.45 * Math.sin(ticks * 0.017) * Math.sin(ticks * 0.0071);
        double speed = (0.028 + 0.05 * level.getRainLevel(1.0F) + 0.07 * level.getThunderLevel(1.0F)) * (0.5 + gust);
        windX = Math.cos(angle) * speed;
        windZ = Math.sin(angle) * speed;
    }

    private static int count(RandomSource random, float expected) {
        int whole = (int) expected;
        return whole + (random.nextFloat() < expected - whole ? 1 : 0);
    }

    private static void add(Minecraft mc, AmbientParticle p) {
        mc.particleEngine.add(p);
    }

    private static void spawn(Minecraft mc, ClientLevel level, float density) {
        RandomSource random = level.getRandom();
        BlockPos at = mc.player.blockPosition();
        if (level.dimension() == Level.NETHER) {
            embers(mc, level, random, at, density);
            return;
        }
        if (level.dimension() == Level.END) {
            for (int i = count(random, 0.9F * density); i > 0; i--) {
                add(mc, new AmbientParticle(level, Kind.MOTE, x(random, at, 16), at.getY() + random.nextFloat() * 14 - 4, z(random, at, 16), 0.10F, 0.65F,
                    random.nextBoolean() ? 0xC79BFF : 0x8FE3D6, 160 + random.nextInt(120)).moving(0, 0.004, 0));
            }
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        Biome biome = level.getBiome(at).value();
        float rain = level.getRainLevel(1.0F), thunder = level.getThunderLevel(1.0F);
        long time = Math.floorMod(level.getDefaultClockTime(), 24000L);
        boolean below = at.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) - 6;
        if (below) {
            caves(mc, level, random, at, density);
            return;
        }
        if (rain > 0.05F && biome.hasPrecipitation()) {
            rainfall(mc, level, random, at, biome, rain, thunder, density);
        }
        leaves(mc, level, random, at, rain, density);
        float temperature = biome.getBaseTemperature();
        if (time > 12800 && time < 23000 && rain < 0.2F && temperature > 0.45F && temperature < 1.3F) {
            fireflies(mc, level, random, at, density);
        }
        if (!biome.hasPrecipitation() && temperature >= 1.5F) {
            for (int i = count(random, 0.8F * density); i > 0; i--) {
                double x = x(random, at, 18), z = z(random, at, 18);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
                if (Math.abs(y - at.getY()) < 9) {
                    add(mc, new AmbientParticle(level, Kind.FLURRY, x, y + 0.2 + random.nextFloat() * 1.6, z, 0.07F, 0.5F, 0xE2C489, 50 + random.nextInt(50)).moving(windX, 0, windZ));
                }
            }
        }
        boolean dawn = time > 22600 || time < 1400;
        if (dawn && rain < 0.3F && temperature < 1.5F) {
            mist(mc, level, random, at, density);
        }
    }

    private static double x(RandomSource random, BlockPos at, int reach) {
        return at.getX() + 0.5 + (random.nextFloat() * 2 - 1) * reach;
    }

    private static double z(RandomSource random, BlockPos at, int reach) {
        return at.getZ() + 0.5 + (random.nextFloat() * 2 - 1) * reach;
    }

    private static void rainfall(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, Biome biome, float rain, float thunder, float density) {
        for (int i = count(random, (9.0F + 5.0F * thunder) * rain * density); i > 0; i--) {
            // Closer spots are likelier: that is where a ripple can be seen at all.
            double near = 3 + 13 * Math.sqrt(random.nextFloat());
            double x = at.getX() + 0.5 + (random.nextFloat() * 2 - 1) * near, z = at.getZ() + 0.5 + (random.nextFloat() * 2 - 1) * near;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            BlockPos under = BlockPos.containing(x, y - 1, z);
            if (Math.abs(y - at.getY()) > 10) {
                continue;
            }
            if (biome.getPrecipitationAt(under, level.getSeaLevel()) == Biome.Precipitation.SNOW) {
                add(mc, new AmbientParticle(level, Kind.FLURRY, x, y + random.nextFloat() * 5, z, 0.075F, 0.85F, 0xF4F8FF, 40 + random.nextInt(50))
                    .moving(windX * 2, -0.03 - 0.03 * random.nextFloat(), windZ * 2));
            } else if (level.getFluidState(under).is(FluidTags.WATER)) {
                double surface = under.getY() + level.getFluidState(under).getHeight(level, under) + 0.012;
                add(mc, new AmbientParticle(level, Kind.RIPPLE, x, surface, z, 0.22F + 0.22F * random.nextFloat(), 0.55F, 0xE6F2FF, 12 + random.nextInt(8)));
            } else {
                BlockState state = level.getBlockState(under);
                double top = state.getCollisionShape(level, under).max(net.minecraft.core.Direction.Axis.Y);
                if (top > 0.9 && random.nextFloat() < 0.6F) {
                    add(mc, new AmbientParticle(level, Kind.RIPPLE, x, under.getY() + top + 0.012, z, 0.09F + 0.07F * random.nextFloat(), 0.34F, 0xDCEBFA, 7 + random.nextInt(4)));
                }
            }
        }
        if (random.nextFloat() < (0.05F + 0.20F * thunder) * rain * density) {
            veil(mc, level, random, at, 0.055F, 0xC6D2DE, 7);
        }
    }

    private static void leaves(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float rain, float density) {
        double breeze = Math.sqrt(windX * windX + windZ * windZ);
        for (int i = count(random, 3.0F * density); i > 0; i--) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX() + random.nextInt(37) - 18, 0, at.getZ() + random.nextInt(37) - 18);
            p.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) - 1);
            BlockState state = level.getBlockState(p);
            if (!state.is(BlockTags.LEAVES) || Math.abs(p.getY() - at.getY()) > 26 || random.nextFloat() > 0.10F + breeze * 5.0F) {
                continue;
            }
            for (int down = 0; down < 9 && !level.getBlockState(p).isAir(); down++) {
                p.move(0, -1, 0);
            }
            if (!level.getBlockState(p).isAir()) {
                continue;
            }
            int color = state.is(Blocks.CHERRY_LEAVES) ? 0xF2B6D2 : state.is(Blocks.SPRUCE_LEAVES) ? 0x5F8560 : state.is(Blocks.BIRCH_LEAVES) ? 0x9DBB63
                : state.is(Blocks.AZALEA_LEAVES) || state.is(Blocks.FLOWERING_AZALEA_LEAVES) ? 0x7C9A3C : state.is(Blocks.PALE_OAK_LEAVES) ? 0xA9B0A6
                : BiomeColors.getAverageFoliageColor(level, p);
            add(mc, new AmbientParticle(level, Kind.LEAF, p.getX() + random.nextFloat(), p.getY() + 0.9, p.getZ() + random.nextFloat(), 0.085F + 0.05F * random.nextFloat(), 1.0F,
                color, 180 + random.nextInt(120)).moving(windX, -0.02, windZ));
        }
    }

    private static void fireflies(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float density) {
        for (int i = count(random, 1.2F * density); i > 0; i--) {
            int x = at.getX() + random.nextInt(41) - 20, z = at.getZ() + random.nextInt(41) - 20;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - at.getY()) < 10 && level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.GRASS_BLOCK) && random.nextFloat() < 0.35F) {
                add(mc, new AmbientParticle(level, Kind.FIREFLY, x + random.nextFloat(), y + 0.4 + random.nextFloat() * 1.8, z + random.nextFloat(), 0.10F, 0.95F, 0xDFFF7A, 160 + random.nextInt(160)));
            }
        }
    }

    private static void caves(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float density) {
        for (int i = count(random, 1.0F * density); i > 0; i--) {
            BlockPos p = at.offset(random.nextInt(19) - 9, random.nextInt(9) - 3, random.nextInt(19) - 9);
            if (level.getBlockState(p).isAir() && level.getMaxLocalRawBrightness(p) > 3) {
                add(mc, new AmbientParticle(level, Kind.MOTE, p.getX() + random.nextFloat(), p.getY() + random.nextFloat(), p.getZ() + random.nextFloat(), 0.05F, 0.5F, 0xE9E2D0, 140 + random.nextInt(120)));
            }
        }
    }

    private static void embers(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float density) {
        for (int i = count(random, 5.0F * density); i > 0; i--) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX() + random.nextInt(41) - 20, at.getY() + random.nextInt(9) - 3, at.getZ() + random.nextInt(41) - 20);
            if (!level.getBlockState(p).isAir()) {
                continue;
            }
            int down = 0;
            while (down < 14 && level.getBlockState(p).isAir()) {
                p.move(0, -1, 0);
                down++;
            }
            if (level.getFluidState(p).is(FluidTags.LAVA)) {
                add(mc, new AmbientParticle(level, Kind.EMBER, p.getX() + random.nextFloat(), p.getY() + 1.1, p.getZ() + random.nextFloat(), 0.09F + 0.05F * random.nextFloat(), 1.0F,
                    random.nextFloat() < 0.5F ? 0xFF9A3C : 0xFFC46B, 90 + random.nextInt(90)).moving(0, 0.03 + 0.05 * random.nextFloat(), 0));
            }
        }
    }

    private static void mist(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float density) {
        for (int i = count(random, 0.7F * density); i > 0; i--) {
            veil(mc, level, random, at, 0.10F, 0xDDE6F0, 9);
        }
    }

    /** A soft patch of vapour; over land only when {@code ground} asks for it through a lower opacity. */
    private static void veil(Minecraft mc, ClientLevel level, RandomSource random, BlockPos at, float opacity, int color, int least) {
        double angle = random.nextFloat() * Math.PI * 2, far = least + random.nextFloat() * 22;
        double x = at.getX() + Math.cos(angle) * far, z = at.getZ() + Math.sin(angle) * far;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        boolean water = level.getFluidState(BlockPos.containing(x, y - 1, z)).is(FluidTags.WATER);
        if (Math.abs(y - at.getY()) < 12 && (water || opacity < 0.08F)) {
            add(mc, new AmbientParticle(level, Kind.MIST, x, y + 0.5, z, 2.0F + 1.6F * random.nextFloat(), opacity, color, 160 + random.nextInt(120)));
        }
    }
}
