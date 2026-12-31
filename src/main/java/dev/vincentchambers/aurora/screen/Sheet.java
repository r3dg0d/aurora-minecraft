package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.render.Draw;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.MenuTabBar;

/**
 * One glass sheet behind the controls of an ordinary menu. Bounds come from the widgets actually on screen, so it fits
 * vanilla and modded option screens alike.
 */
public final class Sheet {
    private static final int PAD = 12;

    private Sheet() {
    }

    public static void draw(GuiGraphicsExtractor g, List<? extends GuiEventListener> children, int width, int height) {
        int left = Integer.MAX_VALUE, right = 0, top = Integer.MAX_VALUE, bottom = 0, count = 0;
        int tabs = 0;
        for (GuiEventListener child : children) {
            if (child instanceof MenuTabBar bar) {
                tabs = Math.max(tabs, bar.getRectangle().bottom());
                int tabLeft = width, tabRight = 0;
                for (GuiEventListener tab : bar.children()) {
                    tabLeft = Math.min(tabLeft, tab.getRectangle().left());
                    tabRight = Math.max(tabRight, tab.getRectangle().right());
                }
                if (tabRight > tabLeft) {
                    Draw.panel(g, tabLeft - 3, 1, tabRight - tabLeft + 6, bar.getRectangle().bottom() - 2, 9);
                }
                continue;
            }
            if (!(child instanceof AbstractWidget w) || hidden(w) || w.getWidth() <= 0) {
                continue;
            }
            int x0 = w.getX(), x1 = w.getX() + w.getWidth();
            if (w instanceof AbstractSelectionList<?> list) {
                int row = Math.min(list.getRowWidth() + 24, w.getWidth());
                x0 = w.getX() + (w.getWidth() - row) / 2;
                x1 = x0 + row;
            } else if (w.getWidth() >= width - 8) {
                if (!(w instanceof AbstractScrollArea)) {
                    continue; // full-width bars and labels say nothing about the content column
                }
                x0 = Math.max(x0, width / 2 - 170);
                x1 = Math.min(x1, width / 2 + 170);
            }
            count++;
            left = Math.min(left, x0);
            right = Math.max(right, x1);
            if (!(w instanceof StringWidget)) {
                top = Math.min(top, w.getY());
                bottom = Math.max(bottom, w.getY() + w.getHeight());
            }
        }
        if (count < 2 || top == Integer.MAX_VALUE) {
            return;
        }
        // Titles sit in the header band above the first control.
        int y0 = Math.max(4, Math.min(top - PAD, top < 90 ? 4 : top - 30));
        if (tabs > 0) {
            y0 = tabs + 3;
        }
        int y1 = Math.min(height - 3, bottom + PAD - 4);
        int x0 = Math.max(4, left - PAD);
        int x1 = Math.min(width - 4, right + PAD);
        Draw.panel(g, x0, y0, x1 - x0, y1 - y0, 14);
    }

    private static boolean hidden(AbstractWidget w) {
        //#if MC >= 26.4
        return !w.isVisible();
        //#else
        //$$ return !w.visible;
        //#endif
    }
}
