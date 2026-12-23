"""Where the faces of Minecraft's own animals sit, read from the game itself and kept in build/ (never in the repository).

Needs one Gradle build first, for the game jar.
"""
import json
import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KEPT = ROOT / "build/vanilla_shapes.json"
GROUPS = ("com.google.code.gson", "com.google.guava", "com.mojang", "io.netty", "org.apache.commons", "org.apache.logging.log4j", "org.joml",
          "org.slf4j", "it.unimi.dsi", "net.neoforged", "net.neoforged.fancymodloader", "org.jspecify", "org.lwjgl", "net.fabricmc")


def load():
    if not KEPT.exists():
        write()
    return json.loads(KEPT.read_text(encoding="utf-8"))


def write():
    game = sorted((ROOT / "neoforge-26.3/build/moddev/artifacts").glob("minecraft-patched-*-merged.jar"))[-1]
    libraries = {}
    for group in GROUPS:
        for jar in sorted((Path.home() / ".gradle/caches/modules-2/files-2.1" / group).glob("*/*/*/*.jar")):
            if "sources" not in jar.name:
                libraries[jar.parts[-4], jar.stem.rsplit("-", 1)[-1][:3]] = jar.as_posix()
    with tempfile.TemporaryDirectory() as folder:
        args, raw = Path(folder) / "args.txt", Path(folder) / "shapes.json"
        args.write_text('-cp\n"' + ";".join([game.as_posix(), *libraries.values()]) + '"\n', encoding="utf-8")
        subprocess.run(["java", f"@{args}", str(ROOT / "art/tools/VanillaShapes.java"), str(raw)], check=True, stderr=subprocess.DEVNULL)
        faces = json.loads(raw.read_text(encoding="utf-8"))
    KEPT.parent.mkdir(exist_ok=True)
    KEPT.write_text(json.dumps({k: [[f["part"].strip("/"), f["cube"], f["n"], f["v"]] for f in v] for k, v in faces.items()}), encoding="utf-8")
