package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jspecify.annotations.Nullable;

/** Item tooltips: rarity on the glass, a quieter hierarchy for enchantments, condition in percent, and box previews. */
public final class Tooltips {
    private static ItemStack described = ItemStack.EMPTY;
    private static double describedAt = -1.0;
    private static double lastDrawn = -1.0;
    private static final Tween IN = new Tween(1.0F);

    private Tooltips() {
    }

    private static boolean on() {
        return Aurora.enabled() && AuroraConfig.get().inventory.custom && AuroraConfig.get().inventory.tooltips;
    }

    public static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (on()) {
                described = stack;
                describedAt = Clock.now();
                refine(stack, lines, flag.isAdvanced());
            }
        });
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof Contents c ? new Preview(c) : null);
    }

    private static @Nullable String key(Component line) {
        if (line.getContents() instanceof TranslatableContents t) {
            return t.getKey();
        }
        // Enchantment names arrive wrapped: an empty or literal parent with the translatable part first.
        return line.getSiblings().isEmpty() ? null : key(line.getSiblings().getFirst());
    }

    private static void refine(ItemStack stack, List<Component> lines, boolean advanced) {
        Theme t = Draw.theme();
        for (int i = 1; i < lines.size(); i++) {
            Component line = lines.get(i);
            String key = key(line);
            if (key != null && key.startsWith("enchantment.") && !key.contains("curse")) {
                lines.set(i, line.copy().withColor(Colors.mix(t.accentText(), t.text(), 0.15F) & 0xFFFFFF));
            } else if (key != null && key.startsWith("attribute.modifier.")) {
                lines.set(i, line.copy().withColor((key.contains(".take.") ? t.error() : t.success()) & 0xFFFFFF));
            }
        }
        if (preview(stack) != null) {
            lines.removeIf(l -> {
                String key = key(l);
                return key != null && key.startsWith("item.container.");
            });
        }
        if (stack.isDamageableItem() && !advanced) {
            float left = 1.0F - stack.getDamageValue() / (float) Math.max(1, stack.getMaxDamage());
            int color = left > 0.5F ? Colors.mix(t.warning(), t.success(), (left - 0.5F) * 2.0F) : Colors.mix(t.error(), t.warning(), left * 2.0F);
            lines.add(Component.translatable("aurora.tooltip.condition", Math.round(left * 100.0F)).withColor(color & 0xFFFFFF));
        }
    }

    /** Opacity of the tooltip about to be drawn; it eases in when none was showing. */
    public static float presence() {
        if (Clock.now() - lastDrawn > 0.1) {
            IN.snap(0.0F);
        }
        lastDrawn = Clock.now();
        return on() && Motion.enabled() ? IN.to(1.0F, 90.0F, Easing.EFFECTS).value() : 1.0F;
    }

    public static void surface(GuiGraphicsExtractor g, float x, float y, float w, float h) {
        Theme t = Draw.theme();
        Draw.shadow(g, x, y + 1, w, h, 7, 8, 0.45F);
        Draw.glass(g, x, y, w, h, 7, t.surface(), t.glassTooltip());
        Draw.outline(g, x, y, w, h, 7);
        if (on() && describedAt == Clock.now() && !described.isEmpty()) {
            int c = SlotFx.color(described.getRarity());
            if (c != 0) {
                Draw.light(g, x, y, w, h, 7, x + 14, y, 70, Colors.alpha(c, 0.22F));
                Draw.stroke(g, x, y, w, h, 7, 0.5F, Colors.alpha(c, 0.45F));
            }
            if (h > 26) {
                Draw.gradientH(g, x + 5, y + 14.5F, w - 10, 0.5F, 0, Colors.alpha(c != 0 ? c : t.text(), 0.38F), Colors.alpha(t.text(), 0.0F));
            }
        }
    }

    // ---- box previews ----

    public record Contents(NonNullList<ItemStack> items) implements TooltipComponent {
    }

    public static @Nullable Contents preview(ItemStack stack) {
        if (!on()) {
            return null;
        }
        ItemContainerContents held = stack.get(DataComponents.CONTAINER);
        if (held == null || !held.nonEmptyItems().iterator().hasNext()) {
            return null;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        held.copyInto(items);
        return new Contents(items);
    }

    private record Preview(Contents data) implements ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return 3 * 18 + 5;
        }

        @Override
        public int getWidth(Font font) {
            return 9 * 18;
        }

        @Override
        public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
            for (int i = 0; i < this.data.items().size(); i++) {
                int sx = x + i % 9 * 18, sy = y + 1 + i / 9 * 18;
                Widgets.slot(g, sx, sy, 18);
                ItemStack stack = this.data.items().get(i);
                if (!stack.isEmpty()) {
                    g.fakeItem(stack, sx + 1, sy + 1);
                    g.itemDecorations(font, stack, sx + 1, sy + 1);
                }
            }
        }
    }
}
