# ADR 0048 — English and Russian, switched from the match's menu

Status: Accepted (M3, 2026-10-06). Owner's request of 2026-10-06: "Add ru/en toggle". Amended by [ADR 0218](0218-refactoring-phase-5f-the-apps-ui-pieces-and-the-msg-split.md): `Msg` is a sealed interface over one enum per area.

## Context

The plan (section 5) ships English and Russian. The dump has both languages for every card's name, ability, category, keyword explanations and flavour (`CardData.LOCALES`, ADR 0017). The game itself spoke only English, and its texts were written inline in a dozen classes:

- the prompt, buttons, choice panel and hovered-card panel (`MatchStatusBuilder`);
- the log (`EventLines`);
- why a click did nothing (`BoardInput`, `MatchController`);
- the banners and the "PASSED" plaque (`Banner`, `SignLayout`);
- the result screen (`MatchHud`, `MatchResult`).

The log is a record of the match. Its lines were strings made when the events happened, so a language switch in mid-match would have left the earlier lines in the old language.

There was no menu, and no settings kept between runs.

## Decision

1. **`app.i18n`**, the game's language layer.
   - `Language` has two values, `ENGLISH` and `RUSSIAN`. Each has a dump code (`en`, `ru`), an endonym (the menu names each language in itself) and a `Locale`.
   - `Msg` is one constant per text, about 150 in all.
   - `Texts` holds one language's patterns, read once from `texts_<code>.properties` (UTF-8) beside the class. A bundle must have every `Msg` and no other key. Patterns are `String.format` patterns with numbered arguments (`%1$s`), so a translation can reorder them. `MessageFormat` was not used, because it makes every apostrophe an escape (`Opponent's turn`).
   - Enum names come from `Texts.status/type/zone/cause`, exhaustive switches over the rules' enums.
2. **`Phrase`: a text kept to be said later.** It holds a key and arguments: numbers, strings, `CardName(cardId)` and nested phrases. `EventLines` now returns phrases, and `MatchController` keeps the log and the last message as phrases. `MatchStatus` is built from them in the current language every time it is asked for, so after a switch the whole log reads in the new language.
3. **`Lexicon`** (texts and `CardNames`) is what the controller and the status builder speak. `CardNames` moved to `app.i18n`. `CardNames.of(data, language)` reads the language's string table and falls back per card to English, then to `#id`.
4. **`CardView.Known.statuses` is a `List<Status>`**, no longer lower-case strings. The panel names the statuses in the current language.
5. **Settings and the menu.**
   - `app.settings.Settings` holds the language for now. A `SettingsStore` loads and saves it. `PreferencesStore` keeps it in the user's Java preferences node, and a stored value that no longer parses falls back to the default. `inMemory` serves the tests. `overriding` lays a run's options over what was stored without saving them.
   - `app.match.menu.MatchMenu` adds a **Menu** button in the top left corner (the round and prompt moved down below it). The button opens a settings panel on a scrim that stops the pointer. The panel has the languages, with the current one pressed, plus New match and Close.
   - The screen switches at once: `MatchController.lexicon(…)` rebuilds the table's views (card names) and the status. Banners fired afterwards are in the new language.
6. **`--lang=en|ru`** sets the language of one run, over the stored setting, without changing it.

## Rejected

- **`ResourceBundle`.** Its locale fallback chain would hide a missing Russian key behind the English one. Here a missing key fails loading, and `TextsTest` fails with it.
- **Strings in the log, translated on a switch.** You cannot translate a finished sentence back to its parts. A phrase keeps the parts.
- **Translating the rules' refusal reasons** (`IllegalActionException.reason`). They are developer text, and a legal-actions UI should never show them. `NOT_ALLOWED` wraps them as they are.

## Consequences

- Russian texts use the client's vocabulary where it is known (Пас, Раунд, Лидер, Размещение from the dump). The rest are my translations. Russian sentences quote card names in «…» and put "Карта" first, so a card's grammatical gender never has to agree with a verb.
- New UI text must be a `Msg` with both translations. `TextsTest` checks that every key exists in both bundles, with the same arguments, and that only argument-only patterns read the same in both.
- Tests: `TextsTest`, `LanguageTest` (parsing, `CardNames` from the dump in Russian), `SettingsStoreTest` (memory, overrides, preferences round trip, unreadable value), `GameOptionsTest` (`--lang`), `BannerTest` and `EventLinesTest` (Russian), `MatchStatusBuilderTest` (Russian status and panel), `MatchScreenTest` (the menu switches the language, keeps it, and the log follows).
- Checked on the GPU: `--lang=ru --autoplay` capture.
