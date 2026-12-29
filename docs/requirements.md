# Requirements — EnthusiaVotes

## Functional

### REQ-001 — Vote event handling
**Event-driven.** WHEN the NuVotifier plugin fires a VotifierEvent, THE SYSTEM SHALL resolve the player's UUID from the provided username, record the vote in persistent storage, calculate and deliver a randomized RAW_GOLD reward, and broadcast a formatted announcement to all online players.

### REQ-002 — Random gold rewards
**Event-driven.** WHEN a vote is processed, THE SYSTEM SHALL randomly select a gold amount between the configured minimum and maximum and create a RAW_GOLD item stack with Unbreaking 1 and HIDE_ENCHANTS.

### REQ-003 — Vote streak tracking
**State-driven.** WHILE a player votes within a 24-hour window of their previous vote, THE SYSTEM SHALL increment their vote streak and apply the corresponding gold multiplier based on streak length.

### REQ-004 — Vote Party activation
**Event-driven.** WHEN the total server vote count reaches the configured threshold, THE SYSTEM SHALL activate a Vote Party that doubles all gold rewards and auto-deactivates after the configured duration.

### REQ-005 — Vote Party broadcasts
**Event-driven.** WHEN a Vote Party activates, THE SYSTEM SHALL broadcast an announcement to all players using MiniMessage gradient formatting with shadow text.

### REQ-006 — /vote command
**Event-driven.** WHEN a player executes `/vote`, THE SYSTEM SHALL display their vote statistics and a list of voting sites with clickable links using Adventure MiniMessage shadow text.

### REQ-007 — /votesites command
**Event-driven.** WHEN a player executes `/votesites`, THE SYSTEM SHALL display a menu of clickable voting site links formatted with Adventure MiniMessage shadow text.

### REQ-008 — /evadmin command
**Ubiquitous.** THE SYSTEM SHALL provide an admin command `/evadmin` for vote management including force party, stats, and reload subcommands.

### REQ-009 — Persistent storage
**Ubiquitous.** THE SYSTEM SHALL store all vote records and player statistics in a SQLite database accessible via Exposed ORM with automatic schema migration on first access.

### REQ-010 — Command registration
**Ubiquitous.** THE SYSTEM SHALL register all commands via the server's CommandMap rather than YAML-based declarations to maintain Paper 1.21+ compatibility.

## Non-functional

### REQ-011 — Layer separation
**Ubiquitous.** THE SYSTEM SHALL use a domain-app-infrastructure layer architecture where domain must not import infrastructure or platform types.

### REQ-012 — Manual dependency injection
**Ubiquitous.** THE SYSTEM SHALL wire all components manually via a central ServiceModule without framework-based reflection or annotation scanning.

### REQ-013 — MiniMessage shadow text
**Ubiquitous.** THE SYSTEM SHALL use Adventure MiniMessage serialization with shadow wrapper for all user-facing messages matching the EnthusiaMarket presentation style.

### REQ-014 — Vote broadcast lifetime total
**Event-driven.** WHEN a vote is recorded, THE SYSTEM SHALL broadcast one Enthusia-themed message containing the voter, voting service, updated server-wide lifetime vote total, and the player's current streak; WHEN a mining multiplier is active, THE MESSAGE SHALL include its multiplier and duration. The server total includes votes cast by all players and includes the newly recorded vote.

### REQ-015 — NameMC supporter reward
WHEN a player runs `/namemc claim` THE SYSTEM SHALL verify the NameMC like for the player's authenticated in-game UUID off the server thread and persist eligibility once. IF verification fails or NameMC is unavailable THE SYSTEM SHALL leave eligibility unchanged and allow a retry. EnthusiaTags consumes `%enthusiavotes_namemc_verified%` for its Trailmark advancement.

### REQ-016 — NameMC Raw Gold
WHEN a verified player claims the NameMC reward THE SYSTEM SHALL reserve a configurable Raw Gold payout once per client IP and once per player UUID. IF a payout cannot be reserved THE SYSTEM SHALL preserve eligibility for the Trailmark tag. NameMC claims SHALL leave vote totals, streaks, and party progress unchanged.

THE SYSTEM SHALL credit NameMC Raw Gold to the player's EnthusiaCurrency virtual bank and retain the reservation if the bank declines it. THE SYSTEM SHALL announce a newly unlocked Trailmark or a confirmed Raw Gold payment in public chat and include the amount credited. Repeated checks SHALL NOT repeat announcements for an existing unlock or payment.

### REQ-017 — Lifetime voter names
WHEN a player views the lifetime leaderboard THE SYSTEM SHALL display the latest name recorded in vote history for each ranked UUID. Missing names SHALL display as Unknown player. Lifetime counts, streaks, and monthly ranking behavior SHALL be preserved.

### REQ-018 — Vote broadcast preference
WHEN a player runs `/vote broadcasts [on|off]` THE SYSTEM SHALL change that player's saved vote broadcast preference. With no argument after `broadcasts`, the command SHALL toggle it. The default SHALL be on. The preference SHALL apply to public vote, reminder, party, monthly standings, and NameMC chat announcements while preserving private messages and reward processing.

### REQ-019 — All-sites bonus
WHEN a player has voted on every site with a configured Votifier service name on the same server day THE SYSTEM SHALL award `all-sites-bonus-gold` once for that day, queuing it for the next login if the player is offline. THE SYSTEM SHALL add `all-sites-bonus-multiplier` to the player's mining multiplier for 20 minutes from the completing vote, whatever the player's streak, and SHALL keep that window across restarts.

### REQ-020 — Website vote standings
WHEN MaceGuard's website export asks for the monthly standings THE SYSTEM SHALL return the top ten names and vote counts for the current UTC month and each earlier month with votes, ranked like `/votetop month`. Names with characters the website refuses SHALL read `Unknown player`. Player UUIDs, voting sites, and vote times SHALL NOT be returned. Only a finished month MAY be cached.
