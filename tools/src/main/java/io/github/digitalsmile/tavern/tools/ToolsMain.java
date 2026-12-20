package io.github.digitalsmile.tavern.tools;

import io.github.digitalsmile.tavern.tools.atlas.AtlasBake;
import io.github.digitalsmile.tavern.tools.atlas.AtlasConfig;
import io.github.digitalsmile.tavern.tools.cardimport.CardImport;
import io.github.digitalsmile.tavern.tools.cardimport.CardImportConfig;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import io.github.digitalsmile.tavern.tools.cues.CuesConfig;
import io.github.digitalsmile.tavern.tools.cues.CuesRun;
import io.github.digitalsmile.tavern.tools.grabber.Grabber;
import io.github.digitalsmile.tavern.tools.grabber.GrabberConfig;
import io.github.digitalsmile.tavern.tools.menu.MenuBake;
import io.github.digitalsmile.tavern.tools.menu.MenuConfig;
import io.github.digitalsmile.tavern.tools.palette.PaletteConfig;
import io.github.digitalsmile.tavern.tools.palette.PaletteRun;
import io.github.digitalsmile.tavern.tools.premium.PremiumBake;
import io.github.digitalsmile.tavern.tools.premium.PremiumConfig;
import io.github.digitalsmile.tavern.tools.premium.coverage.CoverageConfig;
import io.github.digitalsmile.tavern.tools.premium.coverage.CoverageRun;
import io.github.digitalsmile.tavern.tools.vfx.VfxConfig;
import io.github.digitalsmile.tavern.tools.vfx.VfxRun;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/// Entry point of `tavern-tools`: `grab` (asset grabber), `card-import` (a report on what a dump holds
/// and how much of it is scripted; the game reads the dump itself, ADR 0017), `premium` (bakes the
/// premium videos into the game's streams), `premium-coverage` (how the bake covers a pool, ADR 0146),
/// `atlas` (bakes the frame set into atlases), `cues`
/// (checks the cue map against the game and an audio pack), `palette` (measures colour tokens on
/// reference pictures), `vfx` (the cards' effect entries' coverage, ADR 0070) and `menu` (the menus'
/// backdrops and their masks, ADR 0129).
public final class ToolsMain {

    private static final String USAGE = """
            Usage: tavern-tools <command> [options]

            Commands:
              grab          collect card art, premium videos, voice lines, frame assets and
                            current attributes from the card database for the cards in the dump
              card-import   report what the dump holds and how much of it is scripted
              premium       bake the premium videos into the game's board and inspect streams
              premium-coverage
                            report how the premium bake covers a pool of cards
              atlas         bake the grabbed frame set (card-face layers, numbers, card backs,
                            icons) into atlases with a layout manifest
              cues          check the cue map against the game's cues and an audio pack,
                            report voice line coverage
              palette       measure colour tokens on reference pictures (palette sampler)
              vfx           report how the cards' effect entries cover a pool, check budgets
              menu          prepare the menus' painted backdrops and their masks of what moves

            Run `tavern-tools <command> --help` for the options of a command.
            """;

    private static final Set<String> COMMANDS =
            Set.of("grab", "card-import", "premium", "premium-coverage", "atlas", "cues", "palette",
                    "vfx", "menu");

    private ToolsMain() {
    }

    static void main(String[] argv) {
        System.exit(run(List.of(argv)));
    }

    static int run(List<String> argv) {
        if (argv.isEmpty() || argv.getFirst().equals("--help") || argv.getFirst().equals("help")) {
            IO.print(USAGE);
            return argv.isEmpty() ? 1 : 0;
        }
        var command = argv.getFirst();
        var rest = argv.subList(1, argv.size());
        var help = rest.contains("--help");
        if (help && COMMANDS.contains(command)) {
            IO.print(usage(command));
            return 0;
        }
        try {
            return switch (command) {
                case "grab" -> new Grabber(GrabberConfig.fromArgs(rest), System.out).run().exitCode();
                case "card-import" -> new CardImport(CardImportConfig.fromArgs(rest), System.out).run();
                case "premium" -> PremiumBake.withGoldberry(PremiumConfig.fromArgs(rest), System.out).run();
                case "premium-coverage" -> new CoverageRun(CoverageConfig.fromArgs(rest), System.out).run();
                case "atlas" -> new AtlasBake(AtlasConfig.fromArgs(rest), System.out).run();
                case "cues" -> new CuesRun(CuesConfig.fromArgs(rest), System.out).run();
                case "palette" -> new PaletteRun(PaletteConfig.fromArgs(rest), System.out).run();
                case "vfx" -> new VfxRun(VfxConfig.fromArgs(rest), System.out).run();
                case "menu" -> new MenuBake(MenuConfig.fromArgs(rest), System.out).run();
                default -> throw new UsageException("unknown command '" + command + "'");
            };
        } catch (UsageException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println();
            System.err.print(usage(command));
            return 64;
        } catch (IOException e) {
            System.err.println("error: " + e.getMessage());
            return 74;
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            System.err.println("interrupted");
            return 130;
        }
    }

    /// Options of `command`, or the command list for an unknown one.
    private static String usage(String command) {
        return switch (command) {
            case "grab" -> GrabberConfig.usage();
            case "card-import" -> CardImportConfig.usage();
            case "premium" -> PremiumConfig.usage();
            case "premium-coverage" -> CoverageConfig.usage();
            case "atlas" -> AtlasConfig.usage();
            case "cues" -> CuesConfig.usage();
            case "palette" -> PaletteConfig.usage();
            case "vfx" -> VfxConfig.usage();
            case "menu" -> MenuConfig.usage();
            default -> USAGE;
        };
    }
}
