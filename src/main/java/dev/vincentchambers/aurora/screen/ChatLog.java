package dev.vincentchambers.aurora.screen;

import com.google.common.collect.MapMaker;
import com.mojang.authlib.GameProfile;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

/**
 * What AURORA remembers about messages on screen: when they arrived and which player the game said they came from. Kept
 * in memory only and forgotten with the message. Message text, signatures and trust markers are never altered.
 */
public final class ChatLog {
    private record Note(LocalTime time, @Nullable GameProfile sender) {
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final Map<GuiMessage, Note> NOTES = new MapMaker().weakKeys().makeMap();
    private static @Nullable GameProfile speaking;
    private static @Nullable GuiMessage drawn;

    private ChatLog() {
    }

    public static AuroraConfig.Chat config() {
        return AuroraConfig.get().chat;
    }

    public static void speaking(@Nullable GameProfile profile) {
        speaking = profile;
    }

    public static void added(GuiMessage message) {
        NOTES.put(message, new Note(LocalTime.now(), speaking));
    }

    /** Room left of the text, in chat units. */
    public static int gutter() {
        return (config().timestamps ? 24 : 0) + (config().avatars ? 12 : 0);
    }

    public static void beginPass() {
        drawn = null;
    }

    /** Called for every visible line, oldest first. */
    public static void line(GuiGraphicsExtractor g, List<GuiMessage.Line> lines, int index, int x0, int y0, int x1, int y1, float alpha, float backing, boolean open) {
        GuiMessage message = lines.get(index).parent();
        boolean first = message != drawn;
        drawn = message;
        Theme t = Draw.theme();
        String style = config().style;
        Note note = NOTES.get(message);
        boolean own = note != null && note.sender != null && Minecraft.getInstance().player != null && note.sender.id().equals(Minecraft.getInstance().player.getUUID());
        int left = x0 - gutter();
        switch (style) {
            case "classic" -> Draw.fill(g, left, y0, x1 - left, y1 - y0, 0, Colors.alpha(0xFF000000, open ? 0.5F * alpha : backing));
            case "terminal" -> {
                if (!open) {
                    Draw.fill(g, left, y0, x1 - left, y1 - y0, 0, Colors.alpha(0xFF05080A, Math.min(1.0F, backing * 1.5F)));
                }
                if (first) {
                    Draw.fill(g, left, y0 + 1, 1.5F, y1 - y0 - 2, 0, Colors.alpha(own ? t.accentText() : t.success(), alpha));
                }
            }
            case "messaging" -> {
                if (first) {
                    float w = 0;
                    int n = 0;
                    while (index - n >= 0 && lines.get(index - n).parent() == message) {
                        w = Math.max(w, Minecraft.getInstance().font.width(lines.get(index - n).content()));
                        n++;
                    }
                    int fill = own ? Colors.mix(t.surfaceHighest(), t.primary(), 0.45F) : t.surfaceHighest();
                    Draw.fill(g, x0 + 1, y0 + 0.5F, w + 9, (y1 - y0) * n - 1, 5, Colors.alpha(fill, (own ? 0.88F : 0.80F) * alpha));
                }
            }
            default -> {
                if (!open || style.equals("minimal")) {
                    float strength = open ? 0.62F * alpha : backing;
                    Draw.gradientH(g, left, y0, x1 - left, y1 - y0, 0, Colors.alpha(t.base(), strength * 1.1F), Colors.alpha(t.base(), strength * 0.2F));
                }
            }
        }
        if (first && note != null) {
            Draw.withAlpha(alpha, () -> {
                if (config().timestamps) {
                    Draw.text(g, Draw.styled(TIME.format(note.time), Draw.Type.CAPTION), left + 3, y0 + 1.0F, t.textDim());
                }
                PlayerInfo info = config().avatars && note.sender != null && Minecraft.getInstance().getConnection() != null
                    ? Minecraft.getInstance().getConnection().getPlayerInfo(note.sender.id()) : null;
                if (info != null) {
                    PlayerFaceExtractor.extractRenderState(g, info.getSkin(), x0 - 9, y0, 8);
                }
            });
        }
    }
}
