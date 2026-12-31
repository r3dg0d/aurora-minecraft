package dev.vincentchambers.aurora.api;

/**
 * Entry point for extensions. Declare an implementation under the {@code "aurora"} entrypoint in {@code fabric.mod.json};
 * it is called once, after AURORA has loaded its configuration.
 */
@FunctionalInterface
public interface AuroraPlugin {
    void register(AuroraApi api);
}
