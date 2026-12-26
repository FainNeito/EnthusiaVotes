# Implementation — EnthusiaVotes

## Layer Dependency Rules

```
domain ← application ← infrastructure
```

- **domain** — Pure Kotlin data classes and interfaces. No platform imports.
- **application** — Use cases, services, repository interfaces. Depends on domain only.
- **infrastructure** — Bukkit adapters, persistence, config, DI, messaging. Depends on domain + application.

## Forbidden Domain Annotations

```yaml
forbidden: []
```

## Module map

| Layer | Package | Contents |
|---|---|---|
| domain | `net.badgersmc.votes.domain` | `VoteRecord`, `PlayerStats`, `VoteParty`, `VotePartyState` |
| application | `net.badgersmc.votes.application` | `VoteService`, `RewardService`, `VotePartyService`, `VoteCommand`, `VoteSitesCommand`, `EVAdminCommand`, `VoteTopCommand`, `VoteRepository`, `VoteBroadcaster`, `GoldDelivery`, `VotePartySpeaker`, `VoteSettings`, `VoteSite` |
| infrastructure | `net.badgersmc.votes.infrastructure.bukkit` | `EnthusiaVotesPlugin`, `VotifierVoteListener`, `VoteBukkitCommand`, `VoteSitesBukkitCommand`, `EVAdminBukkitCommand`, `VoteTopBukkitCommand`, `VoteItemFactory`, `BukkitGoldDelivery`, `ProxiedDeliveryService`, `OfflineVoteLoginListener`, `VoteReminder` |
| infrastructure | `net.badgersmc.votes.infrastructure.config` | `VoteConfig`, `StorageConfig`, `MariaDbConfig` |
| infrastructure | `net.badgersmc.votes.infrastructure.di` | `ServiceModule`, `VoteScheduler` |
| infrastructure | `net.badgersmc.votes.infrastructure.persistence` | `DatabaseFactory`, `LocalDatabaseFactory`, `RemoteDatabaseFactory`, `VoteTable`, `PlayerStatsTable`, `OfflineVoteTable`, `VotePartyTable`, `SqliteVoteRepository`, `Migrations` |
| infrastructure | `net.badgersmc.votes.infrastructure.messaging` | `BukkitVoteBroadcaster` |
| infrastructure | `net.badgersmc.votes.infrastructure.form` | `BedrockVoteForm` |
| infrastructure | `net.badgersmc.votes.infrastructure.papi` | `EnthusiaVotesExpansion` |
| infrastructure | `net.badgersmc.votes.infrastructure.i18n` | `EnthusiaVotesLang` |
| resources | `src/main/resources/lang` | `en_US.yml` — all user-facing messages |
| loader | `net.badgersmc.votes.loader` | `EnthusiaVotesLoader` |

## Command registration

All commands use `server.commandMap.register(name, command)` — never `getCommand()` or `paper-plugin.yml` command stanzas. This avoids the `UnsupportedOperationException` on Paper 1.21+.

| Command | Permission | Notes |
|---|---|---|
| `vote` | `enthusiavotes.vote` (default) | Stats + vote links; routes Bedrock to Cumulus form |
| `votesites` | `enthusiavotes.vote` (default) | Vote site menu |
| `votetop` | `enthusiavotes.vote` (default) | Top 10 leaderboard; async DB query |
| `evadmin` | `enthusiavotes.admin` | forceparty, stats, party, reload. Reload re-reads message templates from lang/en_US.yml. |

## Database

Supported backends: **SQLite** (local) and **MariaDB** (networked). Backend selected via `config.yml → storage.backend`.

Tables (auto-migrated on startup via `Migrations.run()`):
- `votes` — vote history (id, player_uuid, player_name, service_name, timestamp, gold_awarded)
- `player_stats` — per-player aggregates (player_uuid PK, total_votes, current_streak, best_streak, last_vote_at)
- `offline_votes` — queued gold for offline players (player_uuid PK, gold, created_at)
- `vote_party` — persisted party state (active, current_votes, threshold, started_at)

## Velocity plugin messaging

Channels registered via `ProxiedDeliveryService`:
- `enthusiavotes:deliver` — gold delivery to players on other servers
- `enthusiavotes:voteparty` — party_start/party_end broadcasts

Payload format: JSON (`{"type":"gold","playerUuid":"...","gold":5}`). No-op when no proxy present.

## DI pattern

Manual constructor injection via `ServiceModule`. Lazy initialization with `by lazy` to avoid circular references. Every component receives its dependencies as constructor parameters.

Key services:
- `LangService` — Nexus i18n, resolves `en_US.yml` via `@LangFile` marker
- `ProxiedDeliveryService` — wraps `BukkitGoldDelivery`, implements `GoldDelivery` + `VotePartySpeaker` + `PluginMessageListener`
- `VoteReminder` — `Runnable`, 6000-tick interval via `runTaskTimer`
- `VotePartyService` — `AtomicInteger` counter, persists state on every change

## NameMC delivery and verification

EnthusiaVotes installs its PlaceholderAPI expansion immediately if PlaceholderAPI is enabled, or on its enable event. SMP's December 9 boot enabled EnthusiaVotes at 00:01:16 and PlaceholderAPI at 00:01:20. Both the lifetime vote and NameMC placeholders stayed unexpanded with the previous registration code.

NameMC uses the existing saved verification and one-time gold reservation. The EnthusiaCurrency Vault provider credits the player's virtual balance. A definite bank rejection restores the pending amount, while an uncertain outcome is logged for reconciliation to prevent double credit. Ordinary vote payouts keep their existing delivery.

The regression suite covers shared-address claims, a rejected bank payment followed by a successful retry, and preventing duplicate credit after an uncertain response. Production rollout and live redemption verification are pending.

## Vote leaderboard and broadcast preference

`/votetop` uses names from existing vote history. Legacy locale overrides using `<uuid>` receive the name as well. `/vote broadcasts` toggles public voting chat for the player, and `on` and `off` set it explicitly. The database adds a table of opted-out UUIDs. There is no extra database read for broadcast recipients. On the existing SMP deployment, merge `vote.broadcasts_*` and the themed `votetop` lifetime entries into the host locale override when installing the build. No new root command is needed in CommandWhitelist. Verify normal-player command access, delivery to an opted-in player, and suppression for an opted-out player in-game.

## All-sites bonus

The `all_sites_bonus` table holds each player's latest completion time. It gates the gold to once per server day and drives the 20-minute mining bonus. It is added on startup; no manual migration is needed. The bonus is added after the streak and Vote Party multipliers. Verification: `AllSitesBonusTest`. Not deployed, and not verified in game.
