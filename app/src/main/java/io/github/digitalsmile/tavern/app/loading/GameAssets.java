package io.github.digitalsmile.tavern.app.loading;

import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.match.table.MatchBoards;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.menu.BackdropLoader;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/// Everything the game reads before the main menu (ADR 0134), as the loading screen's [Preload]
/// parts, so that nothing appears piece by piece later:
///
/// - the card faces and portraits of [PreloadPlan] (ADR 0092), when the cards are drawn with art;
/// - every menu backdrop, picture and mask (ADR 0130), not only the first;
/// - the table objects' pictures (ADR 0119) and the boards of the first match's decks (ADR 0117);
/// - every picture of the UI kit (ADR 0127), into the toolkit's cache the stylesheet reads;
/// - every Character's avatar (ADR 0136), into the toolkit's cache the image views read.
///
/// @param faces     the cards' faces
/// @param plan      what the menu's first decks need; its faces and portraits only when drawn with art
/// @param backdrops the menus' backdrops, when the art set has them
/// @param boards    the boards' pictures
/// @param kit       the UI kit's picture files
/// @param picture   reads a kit picture into the toolkit's cache
/// @param avatars   the Characters' avatars' picture files
/// @param avatar    reads an avatar into the toolkit's cache
public record GameAssets(CardFaces faces, PreloadPlan plan, Optional<BackdropLoader> backdrops,
                         BoardArtProvider boards, List<Path> kit, Function<Path, CompletableFuture<?>> picture,
                         List<Path> avatars, Function<Path, CompletableFuture<?>> avatar) {

    public GameAssets {
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(backdrops, "backdrops");
        Objects.requireNonNull(boards, "boards");
        kit = List.copyOf(kit);
        Objects.requireNonNull(picture, "picture");
        avatars = List.copyOf(avatars);
        Objects.requireNonNull(avatar, "avatar");
    }

    /// The assets without the Characters' avatars.
    public GameAssets(CardFaces faces, PreloadPlan plan, Optional<BackdropLoader> backdrops, BoardArtProvider boards,
                      List<Path> kit, Function<Path, CompletableFuture<?>> picture) {
        this(faces, plan, backdrops, boards, kit, picture, List.of(), _ -> CompletableFuture.completedFuture(null));
    }

    /// The parts, each started when the preload starts: faces and portraits first, then the
    /// backdrops, the table, the boards, the kit and the avatars.
    public List<Preload.Part> parts() {
        var parts = new ArrayList<>(Preload.parts(faces, plan));
        backdrops.ifPresent(loader -> {
            for (int i = 0; i < loader.count(); i++) {
                int index = i;
                parts.add(new Preload.Part("backdrop", () -> loader.loads().get(index)));
            }
        });
        if (!boards.equals(BoardArtProvider.NONE)) {
            parts.add(new Preload.Part("table", boards::fetchTable));
            plan.factions().stream().map(MatchBoards::board).distinct().filter(boards::has)
                    .forEach(board -> parts.add(new Preload.Part("board", () -> boards.fetch(board))));
        }
        kit.forEach(file -> parts.add(new Preload.Part("kit", () -> picture.apply(file))));
        avatars.forEach(file -> parts.add(new Preload.Part("avatar", () -> avatar.apply(file))));
        return List.copyOf(parts);
    }
}
