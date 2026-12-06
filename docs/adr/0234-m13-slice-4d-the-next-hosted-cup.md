# ADR 0234 — M13 slice 4d: the next hosted Cup

Status: Accepted (2026-12-06). Amends [ADR 0231](0231-m13-slice-4b-the-run-rule-set.md). Amends [ADR 0232](0232-m13-slice-4c-pause-save-and-load.md).

## Decision

- The owner uses `Start` after a hosted Modern `run` finishes. The lobby keeps its setup, person identities and order, and its selected Characters. Once everybody is present and ready, the lobby enters the existing Deck phase. The ended Cup's results remain available on the host.
- Deck submissions use the person’s final Collection and allowance after the last Cup’s payout. A new Pot payment is optional and must come from their current Unbound cards. The host validates submissions before replacing the old Lineups. During deck building, a reconnect receives the person’s own carried Holding and their previous Lineup.
- On the deck timer, a non-submitter keeps their last legal Lineup or gets decks rebuilt from their Collection. They skip the new Pot payment. If the builder cannot produce a legal Lineup, the Deck phase stays open for a manual submission.
- Each Cup starts a fresh bracket and Pot. The final Holdings, including the transfer ledger, carry forward. The new Cup seed is derived from the completed Cup’s seed, which is already saved. Characters pay into the new Pot and build from their carried cards under the same rules as in the first Cup.
- `LobbyServer.cup(int)` exposes results from Cup 0 onward within a live lobby. `cup()` remains the result of its first Cup. A lobby reopened from a save numbers the resumed Cup 0. Protocol 9 and the save format already carry the messages and state this flow needs.
- The client clears the finished Cup’s public match state when the new Deck phase opens. Its private Holding stays available for deck building. A pause attempt completes for the Cup it started in, so an attempt that failed when the previous Cup ended leaves the next Cup available to pause.

## Verification

- The network test plays two Cups. A pause attempted during the final Match of the first Cup fails after that Cup finishes. The test reconnects a participant by identity, verifies the owner and readiness gates, then pauses and reopens the second Cup from disk. Its payout and final allowances reconcile against the carried Holdings.
