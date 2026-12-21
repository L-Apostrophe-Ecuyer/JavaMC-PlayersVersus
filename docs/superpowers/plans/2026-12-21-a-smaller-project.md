# A smaller project: the plan, and why half is out of reach

Asked (2026-12-21): "plan an update that reduces the complexity and size of this project by at least 50% while
maintaining all features and having at least as good performance. You should be able to prove that it can't be reduced
further."

Measured on `claude/warm-transitions-lemons` at `2e68e2d9` (the base `26.4---Winter-Drop` has two newer commits, 19
lines and three textures, merged first in Task 0). The measuring scripts are rebuilt as `tools/size-report.py` in Task 0.

## The answer first

**Half cannot be reached with every feature and the tests kept, on any measure of size or complexity.** The most that
can go:

| Measure | Now | After this plan | Change | Ceiling with all features and tests kept |
|---|---|---|---|---|
| Text information (xz -9 of all text) | 898 KB | ~645 KB | **-28%** | -36% |
| Text lines | 187,320 | ~147,500 | **-21%** | -24% (as the files are written) |
| Files | 4,064 | ~3,395 | **-16%** | |
| Repository bytes | 34.8 MB | ~21.5 MB | **-38%** | -39% |
| Shipped jar | 20.8 MB | ~17.6 MB | **-15%** | -31% |
| Cyclomatic complexity: the excess over 15 | 950 | ≤250 (target) | **-74%** | |

**Why not half, measure by measure.** These are proofs given two facts each, both measured: the files named are used
by a feature, and they are kept losslessly.

- **Repository bytes.**
  - The music the game plays is 14.8 MB, 43% of the repository, in Ogg Vorbis. No lossless tool shrinks it: it
    compresses 1.0 : 1 under xz -9.
  - Add the used textures at their losslessly optimised size (258 KB, lever O), the structures (915 KB regzipped) and
    the source text the features need (5.3 MB). 21.2 MB, 61%, must remain.
  - That makes 39% the ceiling. Getting past half means re-encoding the music lossily (audible) or dropping used
    assets.
- **Shipped jar.** The used music alone is 14.4 MB of 20.8 MB, 69%. No change to code or data reaches half.
- **Information (the complexity measure this plan uses).** The core the game needs is 577 KB, 64% of the 898 KB:
  production Java 367 KB (41%), tests 149 KB (17%), and one copy of each data and asset file the game reads. So 36% is
  the ceiling unless the Java itself can be written in half the information. The evidence says it can't: 1.9% of
  production Java is duplicated (850 lines of 44,422, jscpd at 70 tokens), 169 lines are dead (one class and four mixins
  that are never registered), the mean function is 8.3 lines with a cyclomatic complexity of 3.6, and the Java
  compresses 6.5 : 1, ordinary for Java with no hidden repetition. That is evidence, not proof (see the last section).
- **Lines.** The core is 142,219 lines, 76%. 76,935 of them are hand-made JSON, which holds only 56 KB of information
  (it compresses 32 : 1). Re-expressing it in a compact generator language could halve the lines, but the information
  would not shrink: complexity would move into generator code, not leave. Lines are a poor measure for that reason;
  this plan reports them but optimises information.

**What reaching half would cost** (one way per measure; none is recommended):

- Information: delete the whole test suite as well (about -53%), losing every automated check of every feature.
- Repository bytes and the jar: re-encode the music lossily to about half its bitrate (now ~90-110 kbps stereo; the two
  long menu tracks are already 32 kbps mono), with audible artefacts.
- Lines: rewrite the hand-made JSON in a generator language. Lines fall; information and complexity do not.

## Where the size is

| Category | Files | Lines | Bytes | Information (xz) |
|---|---|---|---|---|
| Music and sounds (.ogg) | 44 | | 17.0 MB | 16.5 MB |
| Textures and screenshots (.png) | 563 | | 9.3 MB | 7.8 MB |
| Production Java (main + client) | 485 | 45,565 | 2.3 MB | 364 KB |
| Data JSON | 1,512 | 72,008 | 1.7 MB | 56 KB |
| Tests (unit + game) | 99 | 19,800 | 1.1 MB | 149 KB |
| Structures (.nbt) | 211 | | 0.95 MB | 0.57 MB |
| Docs, notes, the AI skill | 49 | 8,294 | 0.75 MB | 230 KB |
| Asset JSON (models, blockstates, items) | 969 | 20,453 | 0.5 MB | 17 KB |
| Language files | 16 | 7,797 | 0.47 MB | 8 KB |
| Tools | 48 | 8,170 | 0.41 MB | 91 KB |
| Build, CI, other | ~70 | ~4,000 | 0.23 MB | 80 KB |

The Java is not where the waste is. The waste is in copies (language files, generator output kept beside its generator),
unused files, finished one-off material, and documentation of how the work was done rather than of what the mod is.

## The reductions

Each lever names what goes, what it costs, and the proof that nothing a player sees changes.

| Lever | What goes | Files | Lines | Bytes | Information |
|---|---|---|---|---|---|
| A | Regional language files, built at build time from en_us and fr_fr | 12 | 5,978 | 369 KB | ~0 |
| B | Generator output, built at build time by the 10 data generators | 322 | 16,848 | 417 KB | 9 KB |
| C | `assets/unused` (the mod's own "unused" folder) | 133 | 1,494 | 130 KB | 1 KB |
| D | Other unreferenced assets (128 candidates, checked one by one) | ≤128 | ≤615 | ≤2.5 MB | ~0 |
| E | `tools/port-26.3` (the finished 26.3 port's toolkit) | 18 | 4,834 | 256 KB | 45 KB |
| F | `docs/` (34 process files) replaced by one `ARCHITECTURE.md` | 34 → 1 | 5,810 → ~400 | 540 KB | 131 → ~10 KB |
| G | CI's hand-kept class lists (derived from the sources in CI), the finished mappings migration | 3 | 1,376 | 76 KB | 5 KB |
| H | The `.claude` skill (stale: it describes 1.21.10 with Yarn) replaced by a short current one | 14 → 2 | 2,484 → ~250 | 221 KB | 65 → ~8 KB |
| I | The two root screenshots (7.5 MB, not linked from the README), to the releases page | 2 | | 7.4 MB | |
| J | A tracked `logs/latest.log`, the notes file in `src/main/java`, the Blockbench Java export | 3 | 156 | 11 KB | |
| K | Dead Java: `CreeperIgniteThroughBlocksGoal`, four mixins never registered | 5 | 169 | 6 KB | |
| L | 34 `@Overwrite`s (699 lines of copied vanilla) to targeted injections where the change is a slice | | ~-350 | | |
| M | The 90 code clones (850 lines) merged | | ~-400 | | |
| N | The 81 functions over complexity 15 split (inventory sorting holds the worst: 87, 87, 85) | | ~0 | | |
| O | Every used PNG losslessly optimised (`oxipng -o max`, safe chunks stripped): 1,728 KB to 258 KB, measured | | | -1.4 MB (jar -0.7 MB) | |

**A. Language files.** For the mod's own keys, en_au, en_ca, en_gb, en_za and en_ud are exact copies of en_us, and
fr_ca of fr_fr. They can't simply be deleted: the game falls back from fr_ca to en_us (not fr_fr), and the `minecraft`
namespace copies override vanilla's own regional names. A Gradle step writes the 12 copies into the build from the 4
source files. *Proof of no change:* the built jar's entries are byte-identical to before (Task 7's jar diff).

**B. Generator output.** Ten generators (`transition-biomes`, `wetlands`, `refine-biomes`, `rocks`, `terrain`,
`tree-blocks`, `lemons`, `cypress`, `tagfiles`, `post-effects`) reproduce the committed files byte for byte; deleted and
rerun from scratch, 322 files come back identical (measured). 42 more files they edit in place stay in the sources.
A Gradle task extracts vanilla's data from Loom's Minecraft jar, runs the generators in order into
`build/generated-resources`, and adds that to the resources. The generators get an output root (an environment
variable) instead of writing into `src`. *Cost:* Python 3 is needed to build (CI has it). *Proof:* the jar diff.
*Saves* 16,848 lines but only 9 KB of information: this is the lever for lines and files, not for complexity.

**C, D. Unused assets.** C is the mod's own `assets/unused` namespace, referenced by nothing. D is 128 candidates from a
reference index (every asset path searched for across code and data, with vanilla overrides, sprite ids, dynamic names
like `blight_N` and implicit block and item files accounted for): the unused 2.2 MB track `c418_flakes`, unused whistle
and blocking sounds, unused block and pattern textures, leftover wall inventory models. Each candidate is checked before
it goes, because some textures are named by string building in renderers. *Proof:*
- the client loads with no missing-model or missing-texture warnings;
- the game tests pass;
- the gallery's screenshots of every mob and block the candidates could belong to match before and after.

*Gain:* a smaller block atlas, so equal or better performance.

**O. Textures.** The mod's PNGs are stored loosely: optimised losslessly they are 85% smaller, the same pixels
(measured on all 520 used ones). *Proof:* every texture's decoded RGBA is compared before and after (a script over the
pairs), and the gallery's screenshots match. *Gain:* smaller downloads and atlas uploads; equal or better performance.

**E-K. Finished or redundant material.** History stays in git. F keeps what the docs say about the mod as it is,
in one `ARCHITECTURE.md`: the systems, the generators, the test and gallery tools, the porting checklist. H replaces a
skill that now misleads (wrong version, wrong mappings) with a short accurate one. G derives `api-probe.txt` and
`api-calls.txt` in the workflow from the sources' imports and `@Mixin` targets: about 20 lines of shell instead of
1,315 lines of hand-kept lists.

**L, M, N. Complexity in the Java.**
- L: each `@Overwrite` silently drops vanilla's changes on a version bump. A targeted injection is shorter and safer.
- M: clones merged where they are the same logic, not coincidentally similar code.
- N: functions split until none outside the worldgen benchmark exceeds 25.

All three are behaviour-preserving refactors, proven by the existing tests (inventory sorting, combat, mobs, worldgen)
and the benchmarks.

## Tasks

- **Task 0, the baseline.** Merge the base's two newer commits. Add `tools/size-report.py` (the measurements above:
  lines, bytes, xz information, clones, cyclomatic complexity, unreferenced files). Record:
  - the jar's entries with their SHA-256;
  - `./gradlew runWorldgenSmoke -Dpv.worldgen.bench=12`: per-status chunk timings, 3 runs;
  - the game test suite's wall time, 3 runs;
  - the dedicated server's time to "Done";
  - the client's resource reload time and atlas sizes, from the log.
- **Task 1: A.** Then the jar diff is empty.
- **Task 2: B.** Then the jar diff is empty, and `git status` shows the outputs gone from `src`.
- **Task 3: C, then D,** candidate by candidate, with the client load check, the game tests and the gallery comparison.
  Then O, with the pixel comparison.
- **Task 4: E, G, I, J, K, H, F.** Delete or replace; CI green.
- **Task 5: L, M, N,** one class at a time. After each: the game tests, then the benchmarks against Task 0's numbers.
- **Task 6, the certificate** (below), into CI.
- **Task 7, the proof of parity:**
  - the jar diff: only D's deletions and O's re-encoded PNGs differ (the PNGs pixel-identical);
  - every unit and game test passes (the base's three known failures aside: two blight tests and the enderman shulker
    carrier);
  - the benchmarks: each median within 3% of Task 0's, or better.

Performance can only stay level or improve. Levers A and B leave the jar byte-identical. C and D remove only unused
entries, giving a smaller atlas and fewer files to load. O keeps every pixel and makes the files smaller. K removes code that never ran. L, M and N are the only changes to
code that runs, and Task 7 measures them.

## "Prove that it can't be reduced further"

That can't be proven for a real program, and anyone who claims it is wrong. The shortest program with a given behaviour
is not computable (it is the program's Kolmogorov complexity), and "all features" has no formal definition to compare
programs against. What can be proven, and what this plan delivers:

1. **Ceilings** (above). Any reduction past them must remove a used asset, lose audio fidelity, or delete tests. For
   repository bytes and the jar that is a proof; for information it rests on the Java's measured leanness.
2. **A fixed point under named reductions.** After Task 7, none of these applies, and CI fails if one ever does:
   - no file whose path or id nothing refers to (the reference index, with an allow-list for ids built at run time);
   - no two files with the same parsed contents, and no mod file equal to vanilla's file at the same path;
   - no committed file a generator reproduces (CI runs the generators and fails on any committed output);
   - no regional language file in the sources;
   - no class nothing references and no mixin left out of the configurations;
   - no clone of 70 tokens or more (jscpd);
   - no function over complexity 25 outside the benchmark;
   - no PNG that `oxipng -o max` can make smaller, and no OGG over the music's agreed bitrate;
   - no `@Overwrite` without a comment saying why an injection can't do it.

   "Can't be reduced further" then means: no operation on this list applies. That is checkable, re-checked on every
   commit, and honest about its scope.

## A note on the music

Of the jar's 20.8 MB, 16.7 MB is music. Most of it is third-party commercial tracks: C418 album tracks (*Flakes*, *Dog*,
*Chris*, *Ki*, *Battle Mode*), Kevin Penkin, Johan Johnson, and a YouTube channel's piece. Worth checking their licences
before the mod is published. If any must go, the bytes and the jar shrink past half on their own.
