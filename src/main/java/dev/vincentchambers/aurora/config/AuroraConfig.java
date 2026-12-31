package dev.vincentchambers.aurora.config;

import java.util.LinkedHashMap;
import java.util.Map;

/** Plain serialisable settings. Field defaults are the shipped defaults. */
public final class AuroraConfig {
    public static final int SCHEMA = 1;
    private static AuroraConfig instance = new AuroraConfig();

    public int schema = SCHEMA;
    public General general = new General();
    public ThemeSection theme = new ThemeSection();
    public Glass glass = new Glass();
    public MotionSection motion = new MotionSection();
    public Menu menu = new Menu();
    public Hud hud = new Hud();
    public Inventory inventory = new Inventory();
    public Chat chat = new Chat();
    public World world = new World();
    public Sound sound = new Sound();

    public static AuroraConfig get() {
        return instance;
    }

    static void set(AuroraConfig config) {
        instance = config;
    }

    public static final class General {
        public boolean enabled = true;
        public boolean font = true;
        /** Pick a smaller automatic GUI scale, closer to desktop proportions. */
        public boolean desktopDensity = true;
        public String preset = "high";
        /** Name of the profile these values belong to. */
        public String profile = "default";
        /** Drop costly world effects while the frame rate is under {@link #adaptiveTarget}. */
        public boolean adaptive = false;
        public int adaptiveTarget = 60;
    }

    public static final class ThemeSection {
        public String id = "aurora_dark";
        public String accent = "";
        public String desktopFile = "";
    }

    public static final class Glass {
        public boolean blur = true;
        public boolean transparency = true;
        public float strength = 1.0F;
        public float opacity = 1.0F;
        public float dim = 0.30F;
        public boolean highlight = true;
        /** Strength of the lit rim. */
        public float shine = 0.75F;
        /** How strongly the rim bends what is behind it. */
        public float refraction = 0.0F;
        /** 0 is fully frosted, 1 lets detail through. */
        public float clarity = 0.0F;
        public float border = 0.45F;
        /** Light that follows the pointer. */
        public boolean spotlight = true;
        public float grain = 0.35F;
        public float radius = 1.0F;
        public boolean shadows = true;
    }

    public static final class MotionSection {
        public boolean enabled = true;
        public boolean reduced = false;
        public float speed = 1.0F;
        public boolean parallax = true;
    }

    public static final class Menu {
        public boolean custom = true;
        /** A MenuScene name, aurora (flat painting), or panorama */
        public String background = "valley";
        /** scene (its best hour), clock (local time), day, sunset, night */
        public String time = "scene";
        /** auto (by date), winter, spring, summer, autumn */
        public String season = "auto";
        /** Resolution of the landscape relative to the window. */
        public float detail = 1.0F;
        public boolean depthOfField = true;
        /** aurora, minimal, cinematic, classic, desktop */
        public String layout = "aurora";
        public boolean recent = true;
        public boolean clock = true;
        public boolean customPause = true;
    }

    public static final class Hud {
        public boolean custom = true;
        /** aurora, classic, minimal, immersive */
        public String style = "aurora";
        /** continuous, segmented, numeric, hybrid, original */
        public String gauges = "continuous";
        /** The chosen hotbar item stands forward, like an icon in a dock. */
        public boolean magnify = true;
        public boolean rarity = true;
        public Map<String, Placement> layout = new LinkedHashMap<>();
    }

    /** Offset in GUI units from the element's default anchor, so layouts survive resolution changes. */
    public static final class Placement {
        public float x;
        public float y;
        public float scale = 1.0F;
        public float opacity = 1.0F;
        public boolean visible = true;

        public Placement copy() {
            Placement p = new Placement();
            p.x = this.x;
            p.y = this.y;
            p.scale = this.scale;
            p.opacity = this.opacity;
            p.visible = this.visible;
            return p;
        }
    }

    public static final class Inventory {
        public boolean custom = true;
        public boolean blurWorld = true;
        /** Lift, pop and travel of items. Visual only. */
        public boolean motion = true;
        public boolean rarity = true;
        public boolean tooltips = true;
    }

    public static final class Chat {
        public boolean custom = true;
        public boolean animateMessages = true;
        /** inir, minimal, terminal, messaging, classic */
        public String style = "inir";
        public float opacity = 1.0F;
        public boolean timestamps = false;
        public boolean avatars = true;
    }

    public static final class World {
        /** Ripples, leaves, fireflies, embers, dust, mist. */
        public boolean ambience = true;
        public float ambienceDensity = 1.0F;
        /** off, rare, natural, frequent, always, cinematic */
        public String auroras = "natural";
        public float auroraIntensity = 0.8F;
        /** natural, theme */
        public String auroraPalette = "natural";
        /** Off holds the curtains still, for people sensitive to moving light. */
        public boolean auroraMotion = true;
        /** Samples through the curtain. */
        public int auroraQuality = 32;
        /** Colour treatment of the finished world image, off with shader packs. */
        public boolean grade = true;
        public float bloom = 0.35F;
        public float contrast = 0.25F;
        public float vibrance = 0.20F;
        public float vignette = 0.0F;
    }

    public static final class Sound {
        /** aurora, vanilla, silent */
        public String mode = "vanilla";
        public float volume = 0.5F;
    }
}
