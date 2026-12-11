# ChessCraft 1.0 — Minecraft 1.20.1 / Fabric

## Build
Upload the contents of this folder to the root of a GitHub repository. Open Actions → Build ChessCraft → Run workflow. Download the `chesscraft-1.20.1-fabric` artifact, extract it, and put the JAR in the instance's `mods` folder.

Requires Minecraft 1.20.1, Fabric Loader, Fabric API, and Java 17.

## Current implementation
- Left-click a living creature to open a chess match.
- 8x8 board UI with selectable white pieces and legal move generation.
- Computer opponent moves automatically; difficulty is currently a simple one-ply material-evaluation bot (Elo labels are only rough creature tiers).
- Three-minute clock per side, no increment.
- Implements normal piece movement, check/checkmate, stalemate, promotion to queen, castling and en passant.
- Direct player-caused damage to living entities is blocked by a mixin.
- On a player win, a server packet requests the creature's defeat; the server applies generic damage to trigger its normal death processing.

## Known limitations
This is an initial playable implementation, not a fully balanced release. The AI is intentionally basic and Elo values are labels rather than calibrated ratings. The board currently uses a neutral wood palette in every dimension. Draws/timeouts do not grant loot. Multiplayer anti-cheat validation of chess moves is not yet implemented; the client currently reports the winning entity ID to the server. Test in a disposable world first and keep backups.
