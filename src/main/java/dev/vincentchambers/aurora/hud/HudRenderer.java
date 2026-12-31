package dev.vincentchambers.aurora.hud;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Spring;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.SlotFx;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Rarity;
import org.jspecify.annotations.Nullable;

/** Hotbar and vitals in AURORA's own idiom. Reads game state only; every value shown is the vanilla one. */
public final class HudRenderer {
    /** Gap between the hotbar and the bottom edge. */
    public static final int LIFT = 5;

    /** A level with a trailing ghost that shows how much was just lost. */
    private static final class Gauge {
        final Tween value = new Tween(1.0F);
        float ghost = 1.0F;
        double lossAt;

        void update(float v) {
            if (v < this.value.target() - 0.001F) {
                this.lossAt = Clock.now();
            }
            // Tween time scales with distance travelled; this keeps even small changes readable.
            this.value.to(v, 900.0F, Easing.EMPHASIZED_DECEL);
            float shown = this.value.value();
            if (this.ghost <= shown || !Motion.enabled()) {
                this.ghost = shown;
            } else if (Clock.now() - this.lossAt > 0.35) {
                this.ghost += (shown - this.ghost) * (1.0F - (float) Math.exp(-Clock.delta() * 7.0F));
            }
        }
    }

    private static final Spring SELECTION = new Spring(0.0F, 1250.0F, 1.0F);
    private static final Gauge HEALTH = new Gauge();
    private static final Gauge FOOD = new Gauge();
    private static final Gauge ARMOR = new Gauge();
    private static final Gauge MOUNT = new Gauge();
    private static final Gauge AIR = new Gauge();

    private HudRenderer() {
    }

    public static boolean active() {
        return Aurora.enabled() && AuroraConfig.get().hud.custom;
    }

    public static boolean bars() {
        return active() && !"classic".equals(AuroraConfig.get().hud.style) && !"original".equals(AuroraConfig.get().hud.gauges);
    }

    private static final Tween PRESENCE = new Tween(1.0F);
    private static int seenSlot = -1;
    private static float seenHealth = -1.0F;
    private static int seenFood = -1;
    private static double presentUntil;

    /** Opacity of the hotbar group. The immersive style rests out of sight and returns whenever something needs attention. */
    public static float presence(Player player, boolean busy) {
        if (player == null || !"immersive".equals(AuroraConfig.get().hud.style)) {
            return 1.0F;
        }
        int slot = player.getInventory().getSelectedSlot();
        float health = player.getHealth();
        int food = player.getFoodData().getFoodLevel();
        boolean low = health <= player.getMaxHealth() * 0.5F || food <= 8 || player.getAirSupply() < player.getMaxAirSupply();
        if (slot != seenSlot || health != seenHealth || food != seenFood || low || busy) {
            seenSlot = slot;
            seenHealth = health;
            seenFood = food;
            presentUntil = Clock.now() + 3.0;
        }
        boolean show = Clock.now() < presentUntil;
        PRESENCE.to(show ? 1.0F : 0.0F, show ? 140.0F : 450.0F, Easing.EFFECTS);
        return PRESENCE.value();
    }

    private static boolean minimal() {
        return "minimal".equals(AuroraConfig.get().hud.style);
    }

    /** Draws hotbar slot 0-8, or 9 for the other hand. */
    @FunctionalInterface
    public interface SlotDrawer {
        void draw(int slot);
    }

    public static void hotbar(GuiGraphicsExtractor g, int selected, boolean offhandLeft, boolean offhandRight, float attack, SlotDrawer slots, @Nullable Rarity[] rarities) {
        float x = g.guiWidth() / 2 - 91.0F;
        float y = g.guiHeight() - 22.0F;
        Theme t = Draw.theme();
        HudLayout.draw(g, "hotbar", x, y, 182, 22, () -> {
            if (!minimal()) {
                Draw.shadow(g, x, y + 1, 182, 22, 8, 7, 0.34F);
                Draw.glass(g, x, y, 182, 22, 8, t.base(), t.glassCard());
                if (offhandLeft) {
                    Draw.glass(g, x - 29, y, 22, 22, 8, t.base(), t.glassCard());
                }
                if (offhandRight) {
                    Draw.glass(g, x + 189, y, 22, 22, 8, t.base(), t.glassCard());
                }
            }
            float sx = x + 1 + (Motion.spatial() ? SELECTION.to(selected).value() : selected) * 20.0F;
            if (minimal()) {
                Draw.fill(g, sx + 5, y + 20.5F, 10, 1.5F, 0.75F, t.accentText());
            } else {
                Draw.fill(g, sx + 1, y + 2, 18, 18, 6, Colors.alpha(t.primary(), 0.42F));
                Draw.stroke(g, sx + 1, y + 2, 18, 18, 6, 0.75F, Colors.alpha(t.accentText(), 0.85F));
            }
            float at = SELECTION.value();
            for (int i = 0; i < 9; i++) {
                float ix = x + 3 + i * 20, iy = y + 3;
                if (rarities[i] != null) {
                    SlotFx.accent(g, rarities[i], ix, iy);
                }
                float near = AuroraConfig.get().hud.magnify && Motion.spatial() ? Math.max(0.0F, 1.0F - Math.abs(i - at)) : 0.0F;
                if (near > 0.001F) {
                    float s = 1.0F + 0.16F * near;
                    g.pose().pushMatrix();
                    g.pose().translate(ix + 8, iy + 8 - 1.25F * near).scale(s).translate(-ix - 8, -iy - 8);
                    slots.draw(i);
                    g.pose().popMatrix();
                } else {
                    slots.draw(i);
                }
            }
            slots.draw(9);
            if (attack < 1.0F) {
                float ax = offhandRight ? x - 20 : x + 188 + 4;
                Draw.ring(g, ax, y + 4, 14, 2, 1.0F, Widgets.veil(0.16F));
                Draw.ring(g, ax, y + 4, 14, 2, attack, t.accentText());
            }
        });
    }

    public static void health(GuiGraphicsExtractor g, Player player, int x, int y, int absorption, boolean blink) {
        Theme t = Draw.theme();
        float max = Math.max(1.0F, (float) player.getAttributeValue(Attributes.MAX_HEALTH));
        float health = Math.clamp(player.getHealth(), 0.0F, max);
        HEALTH.update(health / max);
        int color = player.hasEffect(MobEffects.WITHER) ? Colors.mix(t.text(), t.base(), 0.55F)
            : player.hasEffect(MobEffects.POISON) ? Colors.mix(t.success(), t.warning(), 0.35F)
            : player.isFullyFrozen() ? t.secondary() : t.error();
        boolean critical = health / max <= 0.2F;
        float pulse = critical && Motion.spatial() ? 0.5F + 0.5F * (float) Math.sin(Clock.now() * 5.0) : 0.0F;
        HudLayout.draw(g, "health", x, y, 88, 9, () -> {
            gauge(g, x, y, false, HEALTH, Icons.HEART, Colors.mix(color, 0xFFFFFFFF, Math.max(blink ? 0.35F : 0.0F, pulse * 0.25F)), format(health + absorption));
            if (absorption > 0) {
                float w = 77.0F * Math.min(1.0F, absorption / max);
                Draw.fill(g, x + 11, y + 0.5F, w, 1.25F, 0.6F, t.warning());
            }
            if (player.hasEffect(MobEffects.REGENERATION) && Motion.spatial()) {
                float p = (float) (Clock.now() * 0.8 % 1.0);
                float w = 77.0F * HEALTH.value.value();
                float gx = x + 11 + p * Math.max(0.0F, w - 10);
                Draw.fill(g, gx, y + 2, Math.min(10, w), 5, 2.5F, Colors.alpha(0xFFFFFFFF, 0.28F * (float) Math.sin(p * Math.PI)));
            }
        });
    }

    public static void food(GuiGraphicsExtractor g, Player player, int right, int y) {
        Theme t = Draw.theme();
        int food = player.getFoodData().getFoodLevel();
        FOOD.update(food / 20.0F);
        int color = player.hasEffect(MobEffects.HUNGER) ? Colors.mix(t.warning(), t.success(), 0.6F) : t.warning();
        HudLayout.draw(g, "food", right - 88, y, 88, 9, () -> {
            gauge(g, right - 88, y, true, FOOD, Icons.FOOD, color, Integer.toString(food));
            float saturation = Math.min(1.0F, player.getFoodData().getSaturationLevel() / 20.0F);
            if (saturation > 0.0F) {
                Draw.fill(g, right - 11 - 77 * saturation, y + 7.75F, 77 * saturation, 0.75F, 0.35F, Colors.alpha(t.warning(), 0.55F));
            }
        });
    }

    public static void armor(GuiGraphicsExtractor g, Player player, int x, int y) {
        int armor = player.getArmorValue();
        ARMOR.update(armor / 20.0F);
        if (armor > 0) {
            HudLayout.draw(g, "armor", x, y, 88, 9, () -> gauge(g, x, y, false, ARMOR, Icons.SHIELD, Draw.theme().accentText(), Integer.toString(armor)));
        }
    }

    public static void vehicle(GuiGraphicsExtractor g, LivingEntity vehicle, int right, int y) {
        MOUNT.update(vehicle.getHealth() / Math.max(1.0F, vehicle.getMaxHealth()));
        int color = Colors.mix(Draw.theme().warning(), Draw.theme().error(), 0.5F);
        HudLayout.draw(g, "food", right - 88, y, 88, 9, () -> gauge(g, right - 88, y, true, MOUNT, Icons.HEART, color, format(vehicle.getHealth())));
    }

    public static void air(GuiGraphicsExtractor g, Player player, int right, int y) {
        float air = Math.clamp(player.getAirSupply() / (float) player.getMaxAirSupply(), 0.0F, 1.0F);
        AIR.update(air);
        int color = air < 0.25F ? Draw.theme().error() : Draw.theme().primary();
        HudLayout.draw(g, "air", right - 88, y, 88, 9, () -> gauge(g, right - 88, y, true, AIR, Icons.AIR, color, Math.round(air * 100.0F) + "%"));
    }

    private static String format(float v) {
        return Integer.toString((int) Math.ceil(v));
    }

    private static void gauge(GuiGraphicsExtractor g, float x, float y, boolean mirrored, Gauge gauge, String icon, int color, String number) {
        Theme t = Draw.theme();
        String kind = AuroraConfig.get().hud.gauges;
        float iconX = mirrored ? x + 83.5F : x + 4.5F;
        if (kind.equals("numeric")) {
            Draw.icon(g, icon, Draw.Type.ICON_SMALL, iconX + 0.4F, y + 5.0F, 0x73000000);
            Draw.icon(g, icon, Draw.Type.ICON_SMALL, iconX, y + 4.5F, color);
            var value = Draw.styled(number, Draw.Type.LABEL);
            float tx = mirrored ? x + 76 - Draw.width(value) : x + 12;
            Draw.text(g, value, tx + 0.5F, y + 0.75F, 0xA0000000);
            Draw.text(g, value, tx, y + 0.25F, gauge.ghost > gauge.value.value() + 0.01F ? Colors.mix(color, 0xFFFFFFFF, 0.3F) : t.text());
            return;
        }
        boolean numbers = kind.equals("hybrid");
        float h = minimal() ? 2.0F : 5.0F;
        float by = y + 4.5F - h * 0.5F;
        float full = numbers ? 63.0F : 77.0F;
        float bx = mirrored ? x + 77.0F - full : x + 11.0F;
        Draw.shadow(g, bx, by, full, h, h * 0.5F, 3.0F, 0.35F);
        Draw.fill(g, bx, by, full, h, h * 0.5F, Colors.alpha(t.base(), 0.55F));
        float ghost = full * gauge.ghost;
        float value = full * gauge.value.value();
        if (ghost > value + 0.25F) {
            Draw.fill(g, mirrored ? bx + full - ghost : bx, by, ghost, h, h * 0.5F, Colors.alpha(t.text(), 0.55F));
        }
        if (kind.equals("segmented")) {
            // Ten cells, each worth what one heart is worth; the last one fills partly.
            float cell = full / 10.0F;
            for (int i = 0; i < 10; i++) {
                float part = Math.clamp(value / cell - i, 0.0F, 1.0F), w = cell - 1.25F;
                float cx = mirrored ? bx + full - i * cell - w : bx + i * cell;
                if (part > 0.02F) {
                    Draw.fill(g, mirrored ? cx + w * (1.0F - part) : cx, by, w * part, h, Math.min(1.5F, h * 0.5F), color);
                }
            }
        } else if (value > 0.2F) {
            float vx = mirrored ? bx + full - value : bx;
            Draw.gradientH(g, vx, by, value, h, h * 0.5F, mirrored ? Colors.mix(color, 0xFFFFFFFF, 0.18F) : color, mirrored ? color : Colors.mix(color, 0xFFFFFFFF, 0.18F));
        }
        float cx = mirrored ? x + 83.5F : x + 4.5F;
        Draw.icon(g, icon, Draw.Type.ICON_SMALL, cx + 0.4F, y + 5.0F, Colors.alpha(0xFF000000, 0.45F));
        Draw.icon(g, icon, Draw.Type.ICON_SMALL, cx, y + 4.5F, color);
        if (numbers) {
            var text = Draw.styled(number, Draw.Type.CAPTION);
            float tx = mirrored ? x + 6.5F : x + 81.5F;
            Draw.textCentered(g, text, tx + 0.4F, y + 0.9F, 0xA0000000);
            Draw.textCentered(g, text, tx, y + 0.5F, t.text());
        }
    }
}
