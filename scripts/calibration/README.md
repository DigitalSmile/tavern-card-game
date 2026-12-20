# Tavern Card Game calibration bundle

The headless calibration of game-flow 2.5 (ADR 0107), packed to run on another machine. It needs no build
tools: `runtime` is a Java 25 runtime for Windows x64 when the bundle was made with one; otherwise the
scripts use `JAVA_HOME` or the `java` on the `PATH`, which must be a JDK 25.

| Path | What it is |
|---|---|
| `calibrate.cmd`, `calibrate.ps1` | the runner on Windows |
| `calibrate.sh` | the runner on Linux and macOS |
| `lib` | the game's jars |
| `runtime` | a Java runtime (optional) |
| `roster` | the deck pool, the Characters and `calibration.json`: the game reads these here, not from its jars, so decks can be edited and Budgets written without building anything |
| `data.json` | the card database dump the cards are read from (keep it private; `TAVERN_DATA` points elsewhere) |
| `run` | made by the runner: each step's output and `calibrate.log` |

## What it needs

Nothing but this folder: the jars, the roster, `data.json` and (in the Windows zip) the runtime are all here. Unzip it anywhere with a few hundred MB free and run it; nothing is installed. Without `runtime` it needs a JDK 25 in `JAVA_HOME` or on the `PATH`.

If it stops at once with "Cannot use JVMCI compiler: No JVMCI compiler found", the `runtime` is broken (a bundle of 2026-10-09 had one): take a new bundle, or delete the `runtime` folder and run it on a JDK 25 in `JAVA_HOME` or on the `PATH`. If `JAVA_TOOL_OPTIONS` or `JDK_JAVA_OPTIONS` (shown as "Picked up …") switch on `-XX:+UseJVMCICompiler` or `-XX:+EnableJVMCIProduct`, clear them for this window.

## Run it

Double-click `calibrate.cmd`, or from a terminal:

```bat
calibrate.cmd
```

No options are needed: the defaults run every step. The window shows, and `run\calibrate.log` keeps, what each step plays and with which parameters (games per pair, pairs, seeds, inputs and outputs), the machine and Java it runs on, the progress of every round-robin (games done, time so far, time to go) and each step's results (the decks' ratings, every tuning round's table). Stopping it (Ctrl+C, closing the window) loses at most the step or the tuning round under way; run it again to go on.

Steps, each skipped when its output is already in `run`:

1. **decks**: a neutral Profile on every deck, 40 games a pair (`run\decks.json`: each deck's strength, its cards' ratings, and what it was played on). Played once: the final takes the decks from here.
2. **tune**: the Characters moved along the Ladder into their Tiers' bands, 12 games a pair, at most 10 rounds, starting from the decks' strengths (`run\tune.json` and its checkpoint after every round). It aims 40 points inside each band (ADR 0206): its table marks a Character `in`, `edge` (in the band, within 40 of an edge, still moved) or `OUT`. A stopped tuning resumes from its checkpoint.
3. **final**: the Characters' round-robin at the tuned Budgets, 40 games a pair, on the next seed, with the decks of step 1 (`run\calibration.json`).
4. **install**: the tuned Budgets written into `roster\character\*.json`, `calibration.json` copied into `roster`.

The decks don't depend on the Characters, so they are played once (ADR 0175). `run\decks.json` records what it was played on: the dump, the deck pool's files, the game's code and the neutral Profile's Budget. Before it is used, the runner checks them. A `decks.json` played on other cards, decks or code is renamed `decks.json.stale` and played again, and the steps after it are dropped too. To skip the deck round-robin (2½ hours in 2026-10-12) on a new calibration, put back only the earlier run's `run\decks.json`: it is reused when nothing it depends on has changed.

Options: `-Out DIR`, `-From decks|tune|final` (start that step again and drop the later ones), `-From more` (go on with a finished tuning from its checkpoint for `-Rounds` more rounds, then the final and the install again), `-Decks N` (the decks' games per pair, 40), `-Tune N`, `-Rounds N`, `-Final N` (the final Characters' games per pair, 40), `-Seed N`, `-NoInstall` (on Linux `--out`, `--from`, … `--no-install`). Every round-robin uses every core.

When the final leaves Characters outside their bands, put back the `run` folder of that calibration (its `tune.json.checkpoint` above all) and go on tuning:

```bat
calibrate.cmd -From more -Rounds 6
```

The tuning keeps the games of every pair whose Budgets did not change, and each Character's rungs stay between the ones the rounds found too weak and too strong. A broken game (an error in the game's code, or no end within 10,000 actions) is left out of the results and gets a `broken:` line in the log, with both seats, the seed and the cause; send those lines back.

One calibration command at a time, with the same roster (logged to `run\commands.log`):

```bat
calibrate.cmd -Run decks 20 1 run\decks.json
calibrate.cmd -Run check-decks run\decks.json
calibrate.cmd -Run bench 16 7 run\decks.json roster\deck\nr-control.json
calibrate.cmd -Run probe i1500,d3 i1500,d2 64
calibrate.cmd -Run ladder 16 1 0 25
```

`bench` plays a deck file against the pool and rates it against a `decks` run's ratings. To rebalance a
deck, edit its file in `roster\deck` (or try a copy with `bench` first), then run the steps again with
`-From decks`.

## Bring back

Zip the `roster` and `run` folders. `roster` holds the tuned Character files, any decks you changed and
`calibration.json`; `run` holds the logs and each step's output: `decks.json` (each deck's strength, its
cards' ratings, every pair's score), `tune.json` and its checkpoint (the last round's rungs, Budgets,
ratings and every pair's score; the games themselves), `calibration.json` (the final ratings, Budgets and
pair scores of the Characters and the decks) and `calibrate.log`.

## How this bundle is made

In the repository, with JDK 25 as `JAVA_HOME` and the dump at `data.json` (or `TAVERN_DATA`):

```bash
./gradlew :sim:calibrationZip -Ptavern.windowsJdk=$HOME/.jdks/windows/jdk25.0.4_8
```

It writes `sim/build/distributions/tavern-calibration.zip` (the folder itself is `sim/build/calibration/tavern-calibration`,
`./gradlew :sim:calibrationBundle`). `-Ptavern.windowsJdk` names an unpacked Windows x64 JDK of exactly the build's Java version
(jlink links the `runtime` from its jmods; today Corretto 25.0.4.8.1,
`https://corretto.aws/downloads/resources/25.0.4.8.1/amazon-corretto-25.0.4.8.1-windows-x64-jdk.zip`); without it the
bundle has no `runtime`. jlink is Corretto's (the toolchain asks for vendor Amazon), whatever JDK runs Gradle: GraalVM's jlink
links in the JVMCI compiler switch, and the build checks that the runtime holds only the modules `jdeps` listed. `version.txt` says which commit it was made from.
