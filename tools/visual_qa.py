#!/usr/bin/env python3
"""Photographs the same places with different looks, for comparing versions and settings by eye.

    visual_qa.py prepare                      create the disposable test world once
    visual_qa.py shoot LOOK [SCENE ...]       photograph every scene (or the named ones) with one look
    visual_qa.py sheet                        one contact sheet per scene, looks side by side (needs ImageMagick)
    visual_qa.py compare DIR                  report how far today's pictures differ from an older set

Looks: vanilla, ui, and shader profiles in lower case (performance, balanced, high, ultra, cinematic, experimental, rtx4090).
Runs off-screen in run-qa-LOOK with a world made from a fixed seed. No other world or game folder is touched.
Different looks may run at the same time. Pictures land in build/qa/LOOK.
"""
import fcntl
import os
import pathlib
import re
import shutil
import subprocess
import sys
import time

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "build/qa"
SEED = "11"
WORLD = "AuroraQA"
MASTER = ROOT / "build/qa-world"
DAY, EVENING, NIGHT = 5000, 12300, 17500

# name: dimension, x, z, yaw, pitch, time, weather, height above the ground (None: exact y from the fifth element of `extra`), commands
SCENES = {
    "forest": ("overworld", -206, 240, 150, 6, DAY, "clear", 3, []),
    "snowy_mountains": ("overworld", 1560, 2240, 200, 6, DAY, "clear", 10, []),
    "desert": ("overworld", 110, 140, 35, 8, EVENING, "clear", 4, []),
    "plains_rain": ("overworld", -480, 480, 200, 14, DAY, "rain", 2, []),
    "ocean": ("overworld", 0, 0, 100, 10, EVENING, "clear", 3, []),
    "underwater": ("overworld", 0, 0, 100, 15, DAY, "clear", -4, []),
    "village": ("overworld", -688, -352, 140, 10, DAY, "clear", 6, []),
    "village_night": ("overworld", -688, -352, 140, -4, NIGHT, "clear", 6, []),
    "aurora": ("overworld", -1984, 1920, 20, -14, NIGHT, "clear", 4, []),
    "lit_house": ("overworld", -480, 440, 0, 4, NIGHT, "clear", 1, [
        "fill ~-5 ~-1 ~3 ~5 ~5 ~12 stone_bricks hollow", "fill ~-5 ~-1 ~3 ~5 ~-1 ~12 dark_oak_planks", "fill ~-3 ~ ~3 ~3 ~3 ~3 air",
        "setblock ~ ~3 ~7 lantern[hanging=true]", "setblock ~-4 ~ ~11 soul_lantern", "setblock ~4 ~ ~11 redstone_lamp[lit=true]",
        "fill ~-1 ~ ~11 ~1 ~ ~11 bookshelf", "setblock ~4 ~ ~5 water_cauldron[level=3]", "setblock ~-4 ~ ~5 gold_block"]),
    "cave": ("overworld", 400, 400, 0, 6, DAY, "clear", "y=-30", [
        "fill ~-7 ~-1 ~-3 ~7 ~6 ~24 deepslate", "fill ~-6 ~ ~-2 ~6 ~5 ~23 air", "fill ~-5 ~-1 ~10 ~5 ~-1 ~20 water",
        "setblock ~-5 ~ ~6 torch", "setblock ~5 ~ ~22 lantern", "fill ~3 ~ ~14 ~4 ~4 ~15 amethyst_block"]),
    "nether": ("the_nether", 0, 0, 30, 12, DAY, "clear", "y=70", [
        "fill ~-3 ~-1 ~-3 ~3 ~4 ~3 air", "fill ~-3 ~-2 ~-3 ~3 ~-2 ~3 blackstone", "fill ~-16 ~-10 ~5 ~16 ~6 ~30 air", "fill ~-16 ~-12 ~5 ~16 ~-10 ~30 lava"]),
    "end": ("the_end", 60, 0, 90, -4, DAY, "clear", "y=72", ["fill ~-3 ~-1 ~-3 ~3 ~4 ~3 air"]),
}


def gradle():
    return shutil.which("gradle") or os.environ.get("GRADLE") or str(ROOT / "gradlew")


def options(profile, pack):
    """Iris keeps a pack's chosen options in PACK.txt; a profile is written out as its individual options."""
    text = (ROOT / "shaderpack/shaders/shaders.properties").read_text()
    line = re.search(rf"^profile\.{profile.upper()}=(.*)$", text, re.M).group(1)
    values = [(o[1:], "false") if o.startswith("!") else tuple(o.split("=")) if "=" in o else (o, "true") for o in line.split()]
    pathlib.Path(f"{pack}.txt").write_text("".join(f"{k}={v}\n" for k, v in values))


def play(look, commands, mods, limit):
    """Runs one game with the given driver commands and returns its log."""
    run = ROOT / f"run-qa-{look}"
    env = dict(os.environ, SDL_VIDEODRIVER="offscreen", SDL_VIDEO_DRIVER="offscreen")
    for name in ("driver.in", "driver.out"):
        (run / name).unlink(missing_ok=True)
    (run / "driver.in").write_text("\n".join(commands) + "\nquit\n")
    log = run / "qa.log"
    turn = (ROOT / "build/.qa-lock").open("w")
    fcntl.flock(turn, fcntl.LOCK_EX)   # Gradle writes shared build files until the game itself starts
    with log.open("w") as out:
        game = subprocess.Popen([gradle(), "runClient", f"-PrunDir={run.name}", f"-PwithMods={mods}", "--project-cache-dir", str(run / ".gradle"), "--console=plain",
                                 "--args=--graphicsBackend opengl --width 1920 --height 1080"], cwd=ROOT, env=env, stdout=out, stderr=subprocess.STDOUT)
        while game.poll() is None and ":runClient" not in log.read_text():
            time.sleep(0.2)
        turn.close()
        try:
            game.wait(limit)
        except subprocess.TimeoutExpired:
            (run / "driver.in").write_text("quit\n")
            time.sleep(5)
            game.terminate()
            sys.exit(f"{look}: not finished after {limit} s, see {log.relative_to(ROOT)}")
    return log.read_text()


def folder(look):
    run = ROOT / f"run-qa-{look}"
    run.mkdir(exist_ok=True)
    lines = ["tutorialStep:none", "skipMultiplayerWarning:true", "onboardAccessibility:false", "renderDistance:16", "guiScale:3", "soundCategory_master:0.0", "maxFps:120", "enableVsync:false",
             "pauseOnLostFocus:false", "fov:0.0", "bobView:false"]
    (run / "options.txt").write_text("\n".join(lines) + "\n")
    return run


def prepare():
    run = folder("world")
    shutil.rmtree(run / "saves", ignore_errors=True)
    places = [c for name in SCENES for c in visit(name, 2500, shot=False)]
    play("world", ["wait 6000", f"world {WORLD} {SEED}", "waitworld", "wait 1500", "cmd gamemode spectator", *rules(), *places, "title", "wait 1500"], "sodium", 170)
    shutil.rmtree(MASTER, ignore_errors=True)
    shutil.copytree(run / "saves" / WORLD, MASTER)
    print("world ready")


def rules():
    return [f"cmd gamerule {r} false" for r in ("advance_time", "advance_weather", "spawn_mobs", "send_command_feedback")]


def visit(name, settle, shot=True):
    dim, x, z, yaw, pitch, clock, weather, up, extra = SCENES[name]
    exact = isinstance(up, str)
    out = [f"cmd execute in {dim} run time set {clock}", f"cmd weather {weather}"]
    if exact:
        out += [f"cmd execute in {dim} run tp @s {x} {up[2:]} {z} {yaw} {pitch}"]
    else:   # the ground's height is known only once the area is loaded
        out += [f"cmd execute in {dim} run tp @s {x} 150 {z} {yaw} {pitch}", f"wait {settle // 5 * 2}",
                f"cmd execute in {dim} positioned {x} 0 {z} positioned over motion_blocking run tp @s ~ ~{up} ~ {yaw} {pitch}"]
    out += [f"wait {settle // 5 * 2}"]
    out += [f"cmd execute at @s run {c}" for c in extra] if not shot else []
    out += [f"look {yaw} {pitch}", f"wait {settle // 5}"]
    return out + ([f"shot {name}", "wait 250"] if shot else [])


def shoot(look, names):
    if not MASTER.exists():
        sys.exit("run 'visual_qa.py prepare' first")
    run = folder(look)
    shutil.rmtree(run / "saves", ignore_errors=True)
    shutil.copytree(MASTER, run / "saves" / WORLD)
    shutil.rmtree(run / "screenshots", ignore_errors=True)
    shaders = look not in ("vanilla", "ui")
    (run / "config").mkdir(exist_ok=True)
    packs = run / "shaderpacks"
    packs.mkdir(exist_ok=True)
    if shaders:
        subprocess.run([sys.executable, "tools/build_shaderpack.py", "qa", str(packs)], cwd=ROOT, check=True, stdout=subprocess.DEVNULL)
        pack = next(packs.glob("*.zip"))
        options(look, pack)
        (run / "config/iris.properties").write_text(f"enableShaders=true\nshaderPack={pack.name}\n")
    else:
        (run / "config/iris.properties").write_text("enableShaders=false\n")
    names = names or list(SCENES)
    commands = ["wait 6000", f"cfg general.enabled {str(look != 'vanilla').lower()}", f"cfg world.auroras {'cinematic' if look != 'vanilla' else 'off'}",
                f"load {WORLD}", "waitworld", "wait 2500", "cmd gamemode spectator", *rules(), "wait 1000", "key f1", "wait 300"]
    for name in names:
        commands += visit(name, 4000)
    begun = time.time()
    log = play(look, commands, "sodium,iris", 90 + 9 * len(names))
    target = OUT / look
    target.mkdir(parents=True, exist_ok=True)
    made = [p for p in (run / "screenshots").glob("*.png")]
    for p in made:
        shutil.copy(p, target / p.name)
    problems = sorted(set(re.findall(r".*(?:InvalidInjection|ShaderCompileException|Failed to create shader).*", log)))
    print(f"{look}: {len(made)} of {len(names)} pictures in {time.time() - begun:.0f} s" + "".join(f"\n  {p[:200]}" for p in problems))
    if len(made) != len(names) or problems:
        sys.exit(1)


def sheet():
    order = ["vanilla", "ui", "performance", "balanced", "high", "ultra", "cinematic", "experimental", "rtx4090"]
    looks = [look for look in order if (OUT / look).is_dir()]
    (OUT / "sheets").mkdir(exist_ok=True)
    for name in SCENES:
        have = [look for look in looks if (OUT / look / f"{name}.png").exists()]
        if have:
            args = [a for look in have for a in ("-label", look, str(OUT / look / f"{name}.png"))]
            subprocess.run(["magick", "montage", *args, "-tile", "3x", "-geometry", "800x+6+6", "-background", "#10141c", "-fill", "#dfe7f2", str(OUT / "sheets" / f"{name}.jpg")], check=True)
    print(f"{len(list((OUT / 'sheets').glob('*.jpg')))} sheets")


def compare(old):
    for p in sorted(OUT.glob("*/*.png")):
        before = pathlib.Path(old) / p.relative_to(OUT)
        if before.exists():
            r = subprocess.run(["magick", "compare", "-metric", "RMSE", str(before), str(p), "null:"], capture_output=True, text=True)
            print(f"{p.relative_to(OUT)}: {float(re.search(r'\(([\d.e-]+)\)', r.stderr).group(1)) * 100:.1f} % different")


if __name__ == "__main__":
    match sys.argv[1:]:
        case ["prepare"]: prepare()
        case ["shoot", look, *names]: shoot(look, names)
        case ["sheet"]: sheet()
        case ["compare", old]: compare(old)
        case _: sys.exit(__doc__)
