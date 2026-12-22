#!/usr/bin/env python3
"""The certificate: the reductions that no longer apply. Run from the repository root after `./gradlew build`.

    python3 tools/certificate.py [check ...]

Each check lists what it finds; the script fails if any finds something not in tools/certificate-allow.txt, or if an
entry there no longer matches anything (an allow-list only shrinks). With no arguments it runs every check; a check
whose tool is missing (lizard, jscpd, oxipng) fails rather than passing unchecked.

The checks (docs/superpowers/plans/2026-12-21-a-smaller-project.md, "The certificate"):
  unreferenced  a resource nothing names (Java, data, assets, sounds.json), that isn't a vanilla path it overrides
  duplicates    two resources with the same parsed contents
  vanilla       a resource equal to vanilla's at the same path (an override that changes nothing)
  generated     a committed resource the data generator also writes, or a regional language file in the sources
  classes       a class nothing references, or a mixin left out of the configurations
  accessors     an accessor or invoker mixin (the access widener does it)
  events        a mixin on a method a Fabric API event replaces (the table EVENT_HOOKS below)
  overwrites    an @Overwrite without a line saying why an injection can't do it, or a mixin method that replaces its
                target's method without @Overwrite (an implicit overwrite)
  clones        a clone of 70 tokens or more (jscpd), import lists left out
  complexity    a function over cyclomatic complexity 25 (lizard), the worldgen benchmark's own code left out
  pngs          a PNG that `oxipng -o max` makes smaller
"""
import collections
import fnmatch
import glob
import gzip
import hashlib
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ALLOW = os.path.join(ROOT, "tools", "certificate-allow.txt")
RESOURCES = ("src/main/resources", "src/client/resources")
JAVA = ("src/main/java", "src/client/java", "src/datagen/java")
GENERATED = "build/generated/datagen"
BASE_LANGUAGES = {"en_us.json", "fr_fr.json"}  # the others are written at build time (build.gradle)
COMPLEXITY = 25
CLONE_TOKENS = 70

# Fabric API events and the vanilla methods they hook: a mixin into one of these does by hand what the event does.
# Updated with each Fabric API version.
EVENT_HOOKS = {
    "net/minecraft/client/MouseHandler.onScroll": "ClientHotbarScrollEvents.ALLOW",
    "net/minecraft/world/item/Item.overrideStackedOnOther": "ItemClickBehaviorCallback",
    "net/minecraft/world/item/Item.overrideOtherStackedOnMe": "ItemClickBehaviorCallback",
    "net/minecraft/world/item/ItemStack.getTooltipLines": "ItemTooltipCallback",
    "net/minecraft/client/gui/screens/Screen.init": "ScreenEvents.AFTER_INIT",
    "net/minecraft/client/gui/screens/Screen.mouseClicked": "ScreenMouseEvents",
    "net/minecraft/server/level/ServerPlayer.die": "ServerPlayerEvents.ALLOW_DEATH",
    "net/minecraft/world/entity/LivingEntity.die": "ServerLivingEntityEvents.AFTER_DEATH",
    "net/minecraft/world/entity/LivingEntity.actuallyHurt": "ServerLivingEntityEvents.AFTER_DAMAGE",
    "net/minecraft/world/level/pathfinder/WalkNodeEvaluator.getPathTypeFromState": "LandPathTypeRegistry",
    "net/minecraft/world/entity/ai/attributes/DefaultAttributes.getSupplier": "FabricDefaultAttributeRegistry",
    "net/minecraft/server/MinecraftServer.tickServer": "ServerTickEvents",
    "net/minecraft/client/Minecraft.tick": "ClientTickEvents",
    "net/minecraft/server/players/PlayerList.placeNewPlayer": "ServerPlayConnectionEvents.JOIN",
    "net/minecraft/world/level/block/state/BlockBehaviour.useWithoutItem": "UseBlockCallback",
    "net/minecraft/server/level/ServerPlayerGameMode.useItemOn": "UseBlockCallback",
    "net/minecraft/server/level/ServerPlayerGameMode.useItem": "UseItemCallback",
    "net/minecraft/server/level/ServerPlayerGameMode.destroyBlock": "PlayerBlockBreakEvents",
    "net/minecraft/world/entity/player/Player.attack": "AttackEntityCallback",
    "net/minecraft/world/level/storage/loot/LootTable.getRandomItems": "LootTableEvents.MODIFY_DROPS",
    "net/minecraft/world/level/biome/Biome.<init>": "BiomeModifications",
    "net/minecraft/client/gui/Gui.extractRenderState": "HudElementRegistry",
}


def run(*command, **kwargs):
    return subprocess.run(command, capture_output=True, text=True, cwd=ROOT, **kwargs)


def tracked(*prefixes):
    files = run("git", "ls-files", *prefixes).stdout.splitlines()
    return [f for f in files if os.path.isfile(os.path.join(ROOT, f))]


def resource_path(path):
    """src/main/resources/assets/x/y.json -> assets/x/y.json; None for a file outside the resources."""
    for base in RESOURCES:
        if path.startswith(base + "/"):
            return path[len(base) + 1:]
    return None


def parsed(path):
    """A resource's contents for comparing: parsed JSON (key order and formatting don't count), else the bytes."""
    data = open(os.path.join(ROOT, path), "rb").read() if not isinstance(path, bytes) else path
    return parse_bytes(data, path.endswith((".json", ".mcmeta")) if isinstance(path, str) else False)


def parse_bytes(data, is_json):
    if is_json:
        try:
            return json.dumps(json.loads(data), sort_keys=True)
        except ValueError:
            pass
    return hashlib.sha256(data).hexdigest()


def minecraft_jar():
    version = re.search(r"^minecraft_version=(.+)$", open(os.path.join(ROOT, "gradle.properties")).read(), re.M).group(1).strip()
    jar = os.path.expanduser(f"~/.gradle/caches/fabric-loom/{version}/minecraft-client.jar")
    if not os.path.exists(jar):
        sys.exit(f"no {jar}: run ./gradlew build first")
    return jar


# The checks: each returns what it finds, one line per finding

def check_generated():
    found = []
    resources = {resource_path(f): f for f in tracked(*RESOURCES)}
    for directory, _, names in os.walk(os.path.join(ROOT, GENERATED)):
        for name in names:
            rel = os.path.relpath(os.path.join(directory, name), os.path.join(ROOT, GENERATED))
            if rel in resources:
                found.append(f"{resources[rel]} is also written by the data generator")
    if not os.path.isdir(os.path.join(ROOT, GENERATED)):
        found.append(f"no {GENERATED}: run ./gradlew build first")
    for f in resources.values():
        if "/lang/" in f and os.path.basename(f) not in BASE_LANGUAGES:
            found.append(f"{f} is a regional language file (build.gradle writes them)")
    return found


def check_accessors():
    found = []
    for f in tracked(*JAVA):
        if "/mixin/" in f and f.endswith(".java"):
            text = open(os.path.join(ROOT, f), encoding="utf-8").read()
            if re.search(r"^\s*@(Accessor|Invoker)\b", text, re.M):
                found.append(f"{f} has an accessor or invoker")
    return found


def check_complexity():
    if not shutil.which("lizard"):
        return ["lizard is not installed (pip install lizard)"]
    out = run("lizard", "-l", "java", "--csv", *JAVA).stdout
    found = []
    for line in out.splitlines():
        fields = next(__import__("csv").reader([line]))
        if len(fields) < 7 or not fields[1].isdigit():
            continue
        ccn, path, name = int(fields[1]), os.path.relpath(fields[6], ROOT) if os.path.isabs(fields[6]) else fields[6], fields[7]
        if ccn > COMPLEXITY:
            found.append(f"{path} {name} has complexity {ccn}")
    return found


def check_duplicates():
    """Files with the same parsed contents where one could stand for the other: a file other files name (a texture a
    model names, a structure a pool names...) could be named in its twin's place. Files the game finds by their own
    path (a tag, a loot table, an item's model definition, an override of vanilla's) are needed at each path. Noises
    are seeded by their id, and placed features by their place in the sorted feature list, so two equal ones
    still generate differently."""
    with zipfile.ZipFile(minecraft_jar()) as jar:
        vanilla = set(jar.namelist())
    files = set(tracked(*RESOURCES))
    groups = collections.defaultdict(list)
    for f in files:
        # A texture is its pixels with its animation: the game reads the .mcmeta from the PNG's own pack
        groups[(parsed(f), parsed(f + ".mcmeta") if f + ".mcmeta" in files else None)].append(f)
    found = []
    for fs in groups.values():
        shareable = [f for f in fs if resource_keys(f, vanilla) is not None and not re.search(r"/worldgen/(noise|placed_feature)/", f)
                     and not re.search(r"/textures/(mob_effect|painting)/|/(blockstates|items|equipment|particles|atlases)/", f)]
        if len(fs) > 1 and shareable:
            found.append(" = ".join(sorted(fs)))
    return sorted(found)


def check_vanilla():
    found = []
    with zipfile.ZipFile(minecraft_jar()) as jar:
        names = set(jar.namelist())
        files = set(tracked(*RESOURCES))
        for f in sorted(files):
            rel = resource_path(f)
            if rel.startswith(("assets/minecraft/", "data/minecraft/")) and rel in names and not f.endswith(".mcmeta"):
                # A texture with its animation: the game reads the .mcmeta from the PNG's own pack
                ours = (parsed(f), parsed(f + ".mcmeta") if f + ".mcmeta" in files else None)
                theirs = (parse_bytes(jar.read(rel), rel.endswith(".json")),
                          parse_bytes(jar.read(rel + ".mcmeta"), True) if rel + ".mcmeta" in names else None)
                if ours == theirs:
                    found.append(f"{f} is the same as vanilla's")
    return found


def class_names(path):
    """The names (a/b/C) a class file mentions anywhere in its constant pool: classes, descriptors, annotation strings."""
    data = open(path, "rb").read()
    count, i, names = struct.unpack(">H", data[8:10])[0], 10, set()
    index = 1
    while index < count:
        tag = data[i]
        if tag == 1:
            length = struct.unpack(">H", data[i + 1:i + 3])[0]
            text = data[i + 3:i + 3 + length].decode("utf-8", "replace")
            names.update(re.findall(r"frootloops/versus/[\w/$]+", text))
            names.update(n.replace(".", "/") for n in re.findall(r"frootloops\.versus\.[\w.$]+", text))
            i += 3 + length
        else:
            i += {3: 5, 4: 5, 5: 9, 6: 9, 7: 3, 8: 3, 9: 5, 10: 5, 11: 5, 12: 5, 15: 4, 16: 3, 17: 5, 18: 5, 19: 3, 20: 3}[tag]
            index += 1 if tag in (5, 6) else 0
        index += 1
    return names


def compiled(*sets):
    out = {}
    for name in sets:
        base = os.path.join(ROOT, "build/classes/java", name)
        for path in glob.glob(base + "/**/*.class", recursive=True):
            out[os.path.relpath(path, base)[:-len(".class")]] = path
    return out


def top_level(name):
    return name.split("$")[0]


def mixin_configs():
    """Each mixin configuration's classes, as a/b/C names."""
    listed = set()
    for config in glob.glob(os.path.join(ROOT, "src/*/resources/*.mixins.json")):
        data = json.load(open(config))
        for key in ("mixins", "client", "server"):
            listed.update((data["package"] + "." + m).replace(".", "/") for m in data.get(key, []))
    return listed


def check_classes():
    if not os.path.isdir(os.path.join(ROOT, "build/classes/java/main")):
        return ["no build/classes: run ./gradlew build first"]
    classes = compiled("main", "client", "datagen")
    referenced = set()
    for name, path in classes.items():
        referenced.update(top_level(n) for n in class_names(path) if top_level(n) != top_level(name))
    roots = set(mixin_configs())
    for config in glob.glob(os.path.join(ROOT, "src/*/resources/fabric.mod.json")):
        roots.update(n.replace(".", "/") for n in re.findall(r'"(frootloops\.versus\.[\w.$]+)"', open(config).read()))
    found = []
    for name in sorted({top_level(n) for n in classes}):
        if name not in referenced and name not in roots and "/mixin/" not in name:
            found.append(f"{name} is referenced by no other class")
    sources = {f[:-len(".java")].split("/java/", 1)[1] for f in tracked(*JAVA) if f.endswith(".java") and "/mixin/" in f}
    listed = mixin_configs()
    for name in sorted(n for n in sources if n.split("/")[-1] != "package-info"):
        mixin = name in listed or any(n.startswith(name + "$") for n in listed)
        is_mixin = "@Mixin" in open(os.path.join(ROOT, next(f for f in tracked(*JAVA) if f.endswith(name + ".java"))), encoding="utf-8").read()
        if is_mixin and not mixin:
            found.append(f"{name} is a mixin no configuration lists")
    for name in sorted(listed - sources):
        found.append(f"{name} is listed in a mixin configuration but has no source")
    return found


# Mixins, read from the compiled classes with javap

INJECTORS = ("Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyConstant", "WrapOperation",
             "WrapWithCondition", "ModifyReturnValue", "ModifyExpressionValue", "ModifyReceiver", "WrapMethod")
MEMBERS = INJECTORS + ("Shadow", "Unique", "Overwrite", "Accessor", "Invoker")


def javap(*arguments, classpath=None):
    """javap's output for many classes, in batches (one JVM per 200 classes)."""
    env = {k: v for k, v in os.environ.items() if k not in ("JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS")}
    tool = os.path.join(os.environ["JAVA_HOME"], "bin", "javap") if "JAVA_HOME" in os.environ else "javap"
    flags = [a for a in arguments if a.startswith("-")] + (["-cp", classpath] if classpath else [])
    names = [a for a in arguments if not a.startswith("-")]
    return "".join(subprocess.run([tool, *flags, *names[start:start + 200]], capture_output=True, text=True, env=env).stdout
                   for start in range(0, len(names), 200))


def read_mixins(output):
    """javap -v -p output -> {class: (targets, [(method, descriptor, {annotation: [target method names]})])}."""
    mixins = {}
    for block in re.split(r"\n(?=Classfile )", output):
        name = re.search(r"\n(?:public |abstract |final |interface |class )*(?:class|interface) ([\w.$]+)", block)
        mixin = block.rfind("org.spongepowered.asm.mixin.Mixin(")
        if not name or mixin < 0:
            continue
        header = block[mixin:block.find("\n    )", mixin) if block.find("\n    )", mixin) > 0 else mixin + 3000]
        targets = re.findall(r"class L([\w/$]+);", header)
        targets += [t.replace(".", "/") for group in re.findall(r"targets=\[([^\]]*)\]", header) for t in re.findall(r'"([^"]+)"', group)]
        methods = []
        for m in re.finditer(r"\n  (?:[\w<>\[\],.$? ]+ )?([\w$<>]+)\([^)]*\)[^;\n]*;\n    descriptor: (\S+)\n(.*?)(?=\n  \S|\n\S|\Z)", block, re.S):
            method, descriptor, body = m.groups()
            if method in ("<init>", "<clinit>") or re.search(r"flags: \(0x\w+\) .*ACC_SYNTHETIC", body):
                continue
            annotations = {}
            for a in re.finditer(r"(?:org\.spongepowered\.asm\.mixin|com\.llamalad7\.mixinextras)[\w.]*\.(\w+)\(\n(.*?)\n\s+\)", body, re.S):
                annotations[a.group(1)] = [re.sub(r"^L[\w/$]+;", "", s).split("(")[0] for group in re.findall(r"method=\[([^\]]*)\]", a.group(2)) for s in re.findall(r'"([^"]+)"', group)]
            for a in re.findall(r"(?:org\.spongepowered\.asm\.mixin|com\.llamalad7\.mixinextras)[\w.]*\.(\w+)\s*$", body, re.M):
                annotations.setdefault(a, [])
            methods.append((method, descriptor, annotations))
        mixins[name.group(1).replace(".", "/")] = (targets, methods)
    return mixins


def mod_mixins():
    classes = compiled("main", "client")
    return read_mixins(javap("-v", "-p", *[p for n, p in classes.items() if "/mixin/" in n]))


def fabric_hooks():
    """(target class, method name) -> the Fabric API modules whose mixins hook it."""
    version = re.search(r"^fabric_version=(.+)$", open(os.path.join(ROOT, "gradle.properties")).read(), re.M).group(1).strip()
    jars = glob.glob(os.path.expanduser(f"~/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/{version}/*/fabric-api-{version}.jar"))
    if not jars:
        sys.exit(f"no fabric-api {version} jar in the Gradle cache: run ./gradlew build first")
    hooks = collections.defaultdict(set)
    with tempfile.TemporaryDirectory() as tmp, zipfile.ZipFile(jars[0]) as api:
        for nested in (n for n in api.namelist() if n.startswith("META-INF/jars/") and n.endswith(".jar")):
            module = os.path.join(tmp, os.path.basename(nested))
            open(module, "wb").write(api.read(nested))
            with zipfile.ZipFile(module) as jar:
                names = []
                for config in (n for n in jar.namelist() if n.endswith(".mixins.json")):
                    data = json.loads(jar.read(config))
                    names += [data["package"] + "." + m for key in ("mixins", "client", "server") for m in data.get(key, [])]
            if not names:
                continue
            label = re.sub(r"-\d.*$", "", os.path.basename(nested)[:-len(".jar")])
            for mixin, (targets, methods) in read_mixins(javap("-v", "-p", *names, classpath=module)).items():
                for _, _, annotations in methods:
                    for kind, hooked in annotations.items():
                        if kind in INJECTORS:
                            for target in targets:
                                for method in hooked:
                                    hooks[(target, method)].add(label)
    return hooks


def check_events():
    hooks = fabric_hooks()
    found = set()
    for name, (targets, methods) in mod_mixins().items():
        for method, _, annotations in methods:
            hooked = [m for kind, ms in annotations.items() if kind in INJECTORS for m in ms]
            if "Overwrite" in annotations:
                hooked.append(method)
            for target in targets:
                for m in hooked:
                    if (target, m) in hooks:
                        found.add(f"{name} hooks {target.split('/')[-1]}.{m}, as Fabric API's {', '.join(sorted(hooks[(target, m)]))} does")
    return sorted(found)


def check_overwrites():
    found = []
    for f in tracked(*JAVA):
        if "/mixin/" in f and f.endswith(".java"):
            lines = open(os.path.join(ROOT, f), encoding="utf-8").read().splitlines()
            for i, line in enumerate(lines):
                if line.strip().startswith("@Overwrite"):
                    above = "\n".join(lines[max(0, i - 12):i])
                    if "Overwrite, not an injection:" not in above:
                        found.append(f"{f}:{i + 1} has an @Overwrite with no line saying why (// Overwrite, not an injection: ...)")
    # Implicit overwrites: a mixin method with the name and descriptor of a method its target declares, without @Overwrite
    mixins = mod_mixins()
    targets = sorted({t for ts, _ in mixins.values() for t in ts})
    declared = collections.defaultdict(set)
    current = member = None
    for line in javap("-p", "-s", *[t.replace("/", ".") for t in targets], classpath=minecraft_jar()).splitlines():
        header = re.match(r"(?:.* )?(?:class|interface|enum|record) ([\w.$]+)", line)
        if header and not line.startswith(" "):
            current = header.group(1).replace(".", "/")
        elif re.match(r"  \S.*;$", line):
            m = re.match(r"\s+.*?([\w$<>]+)\(.*\).*;$", line)
            member = m.group(1) if m else None
        elif member and current and (d := re.match(r"\s+descriptor: (\S+)", line)):
            declared[current].add((member, d.group(1)))
    for mixin, (ts, methods) in sorted(mixins.items()):
        for method, descriptor, annotations in methods:
            if set(annotations) & set(MEMBERS):
                continue
            for t in ts:
                if (method, descriptor) in declared[t]:
                    found.append(f"{mixin}.{method}{descriptor} replaces {t.split('/')[-1]}.{method} without @Overwrite")
    return found


def check_clones():
    """jscpd over the Java with import and package lines blanked: no Java construct merges two import lists."""
    jscpd = shutil.which("jscpd")
    command = [jscpd] if jscpd else (["npx", "--yes", "jscpd@4.3.0"] if shutil.which("npx") else None)
    if not command:
        return ["jscpd is not installed (npm install -g jscpd@4.3.0)"]
    with tempfile.TemporaryDirectory() as tmp:
        for f in tracked(*JAVA):
            if f.endswith(".java"):
                target = os.path.join(tmp, "src", f)
                os.makedirs(os.path.dirname(target), exist_ok=True)
                lines = open(os.path.join(ROOT, f), encoding="utf-8").read().split("\n")
                open(target, "w", encoding="utf-8").write("\n".join("" if re.match(r"\s*(import|package)\s", line) else line for line in lines))
        result = subprocess.run([*command, "--min-tokens", str(CLONE_TOKENS), "--format", "java", "--reporters", "json",
                                 "--output", os.path.join(tmp, "report"), "--silent", os.path.join(tmp, "src")],
                                capture_output=True, text=True, cwd=tmp)
        report = os.path.join(tmp, "report", "jscpd-report.json")
        if not os.path.exists(report):
            return ["jscpd failed: " + (result.stderr or result.stdout)[-500:]]
        clones = json.load(open(report))["duplicates"]

    def where(fragment):
        return f"{os.path.relpath(fragment['name'], 'src') if not os.path.isabs(fragment['name']) else fragment['name'].split('/src/', 1)[1]}:{fragment['start']}-{fragment['end']}"
    return sorted({" = ".join(sorted([re.sub(r":\d+-\d+$", "", where(c["firstFile"])), re.sub(r":\d+-\d+$", "", where(c["secondFile"]))])) + f" ({c['lines']} lines)" for c in clones})


def check_pngs():
    try:
        import oxipng
    except ImportError:
        return ["pyoxipng is not installed (pip install pyoxipng)"]
    found = []
    for f in tracked(*RESOURCES):
        if f.endswith(".png"):
            data = open(os.path.join(ROOT, f), "rb").read()
            smaller = len(data) - len(oxipng.optimize_from_memory(data, level=6, strip=oxipng.StripChunks.safe()))
            if smaller > 0:
                found.append(f"{f} is {smaller} bytes smaller after oxipng -o max")
    return found


# Which kinds of data are loaded by being there (a registry's folder), rather than by another file naming them
NAMED_DATA = ("worldgen/feature/", "worldgen/configured_feature/", "worldgen/placed_feature/", "worldgen/carver/", "worldgen/material_rule/", "worldgen/template_pool/", "worldgen/processor_list/",
              "worldgen/density_function/", "worldgen/noise/", "worldgen/noise_settings/", "worldgen/structure/",
              "worldgen/multi_noise_biome_source_parameter_list/", "structure/", "enchantment_provider/")


def check_unreferenced():
    files = tracked(*RESOURCES)
    corpus_files = [f for f in tracked("src/main", "src/client", "src/datagen") if f.endswith((".java", ".json", ".mcmeta", ".accesswidener"))]
    corpus = {f: open(os.path.join(ROOT, f), encoding="utf-8", errors="ignore").read() for f in corpus_files}
    for directory, _, names in os.walk(os.path.join(ROOT, GENERATED)):
        for name in names:
            path = os.path.join(directory, name)
            corpus[os.path.relpath(path, ROOT)] = open(path, encoding="utf-8", errors="ignore").read()
    for f in files:
        if f.endswith(".nbt"):  # structures name their jigsaw pools inside the gzipped NBT
            corpus[f] = gzip.decompress(open(os.path.join(ROOT, f), "rb").read()).decode("latin-1")
    with zipfile.ZipFile(minecraft_jar()) as jar:
        vanilla = set(jar.namelist())
    keys = {f: resource_keys(f, vanilla) for f in files}
    orphans = set()
    while True:  # a file named only by orphans is an orphan too
        text = "\n".join(t for f, t in corpus.items() if f not in orphans)
        new = {f for f, k in keys.items() if k is not None and f not in orphans
               and not any(key in text and text.count(key) > corpus.get(f, "").count(key) for key in k)}
        if not new:
            return sorted(f"{f} is named nowhere" for f in orphans)
        orphans |= new


def resource_keys(f, vanilla):
    """The strings that name a resource where the game or the mod refers to it; None if it needs no name."""
    rel = resource_path(f)
    parts = rel.split("/", 2)
    if len(parts) < 3 or parts[0] not in ("assets", "data"):
        return None
    side, ns, rest = parts
    if ns == "minecraft" and rel in vanilla:
        return None  # an override: vanilla names it
    if side == "data" and not rest.startswith(NAMED_DATA):
        return None  # loaded by being in its registry's folder
    if rest.startswith("lang/") or rest in ("sounds.json", "icon.png") or rest.endswith(".mcmeta"):
        return None
    top, _, sub = rest.partition("/")
    base = re.sub(r"\.(json|png|ogg|nbt|fsh|vsh|glsl)$", "", sub)
    if side == "data":
        base = re.sub(r"\.(json|nbt)$", "", rest.split("/", 2)[-1] if rest.startswith("worldgen/") else sub)
    keys = {f"{ns}:{base}", f'"{base}"'} | ({f'"minecraft:{base}"'} if ns == "minecraft" else set())
    if top in ("blockstates", "items", "equipment", "particles"):
        keys |= {base.upper()}
    if top == "textures":
        name = base.split("/")[-1]
        if base.startswith("gui/sprites/"):
            keys |= {f"{ns}:{base[len('gui/sprites/'):]}", f'"{base[len("gui/sprites/"):]}"'}
        if base.startswith(("mob_effect/", "painting/", "particle/")):
            keys |= {f'"{name}"', name.upper()}
        if base.startswith(("particle/", "entity/equipment/")):
            keys |= {f"{ns}:{name}"}  # particles/*.json and equipment/*.json name them by their last part
        keys |= {f'textures/{base}.png"'}
    if top in ("shaders", "post_effect"):
        keys |= {base.split("/")[-1]}
    return keys


CHECKS = {
    "unreferenced": check_unreferenced,
    "duplicates": check_duplicates,
    "vanilla": check_vanilla,
    "generated": check_generated,
    "classes": check_classes,
    "accessors": check_accessors,
    "events": check_events,
    "overwrites": check_overwrites,
    "clones": check_clones,
    "complexity": check_complexity,
    "pngs": check_pngs,
}


def allowed():
    """The allow-list: `check: finding` lines (* and ? match any text), each under a comment saying why."""
    entries = collections.defaultdict(set)
    if os.path.exists(ALLOW):
        for line in open(ALLOW, encoding="utf-8"):
            line = line.strip()
            if line and not line.startswith("#"):
                check, _, finding = line.partition(": ")
                entries[check].add(finding)
    return entries


def main(names):
    allow = allowed()
    failed = False
    for name in names or CHECKS:
        found = CHECKS[name]()
        new = [f for f in found if not any(fnmatch.fnmatchcase(f, entry) for entry in allow[name])]
        stale = sorted(entry for entry in allow[name] if not any(fnmatch.fnmatchcase(f, entry) for f in found))
        status = "ok" if not new and not stale else "FAIL"
        print(f"{name}: {status} ({len(found)} found, {len(found) - len(new)} allowed)")
        for f in new:
            print(f"  {f}")
        for f in stale:
            print(f"  allowed but no longer found (remove it from the allow-list): {f}")
        failed |= status != "ok"
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main(sys.argv[1:])
