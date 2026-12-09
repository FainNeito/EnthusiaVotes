# Enthusia vote-site configuration

## Requirements

- `/vote` and `/votesites` should link players directly to the current Enthusia listings.
- A site should show an “Already Voted” state and count toward the all-sites bonus only when its exact Votifier service name is known.
- Link-only sites remain visible, but must not be presented as tracked votes.

## Configured listings

The IDs and slugs below match the listings registered for Enthusia:

| Site | Vote URL | Votifier tracking |
|---|---|---|
| Minecraft-servers.gg | `https://minecraft-servers.gg/server/7920-play-enthusia-info/vote` | `minecraft-servers.gg` |
| Minecraft.buzz | `https://minecraft.buzz/vote/enthusia` | `Minecraft.Buzz` |
| Minecraft-ServerList.com | `https://minecraft-serverlist.com/server/5770/vote` | `minecraft-serverlist-com` |
| MinecraftServers.org | `https://minecraftservers.org/vote/690289` | `MinecraftServers.org` |
| Minecraft-server-list.com | `https://minecraft-server-list.com/server/521793/vote/` | `MCSL` |
| Minecraft-MP | `https://minecraft-mp.com/server/366134/vote/` | `Minecraft-MP.com` |
| MCServer-List.com | `https://mcserver-list.com/vote/67` | `mcserver-list.com` |
| MinecraftServers.me | `https://minecraftservers.me/server/enthusia.smp.42542/vote` | `MinecraftServers.me` |
| BestMCServerList | `https://bestmcserverlist.net/server/enthusia-net/vote` | `BestMCServerList` |
| CraftVote | `https://craftvote.com/server/enthusia-smp/vote` | `CraftVote` |
| MineList.net | `https://minelist.net/vote/5462` | Link only pending confirmation of its service name |

Link-only entries are intentionally excluded from the all-sites reward requirement because this plugin cannot reliably identify those incoming votes. The site directory `minecraftserverslist.co` is currently parked with an expired domain and has no working vote page, so it is not configured.

## Verification and release state

- On December 9, 2026, Top Minecraft Servers listing 44909 returned HTTP 410, its vote link redirected to the homepage, and a directory search for `enthusia.net` returned no results. The broken link was removed from the production SMP configuration without a restart and from the bundled defaults in this change.

- Listing pages and IDs were checked against public Enthusia pages or the owner-provided listing IDs on December 8, 2026.
- Official setup guides confirm MCServer-List.com uses `mcserver-list.com` ([guide](https://mcserver-list.com/guides/how-to-set-up-votifier)), MinecraftServers.me uses `MinecraftServers.me` ([guide](https://minecraftservers.me/guides/votifier-setup)), BestMCServerList uses `BestMCServerList` ([guide](https://bestmcserverlist.net/guides/minecraft-vote-rewards-votingplugin)), and CraftVote uses `CraftVote` ([guide](https://craftvote.com/blog/votingplugin-setup)).
- The production vote database confirmed `minecraft-serverlist-com` for Minecraft-ServerList.com and lowercase `minecraft-servers.gg` for listing 7920. Preserve that listing and keep its service mapping explicit. Delivery for the newer listing 8228 is unverified.
- The snapshot contained no Minecraft.Buzz votes. Verify delivery in the site dashboard and the production vote records before treating the reward report as resolved.
- The production config and locale were saved in Bloom without a restart. Verification in the running game remains pending.

## NameMC supporter reward

Players like [Enthusia on NameMC](https://namemc.com/server/enthusia.net) with their linked Java profile and run `/namemc claim`. EnthusiaVotes checks the UUID from their server session, stores a permanent eligibility record, and exposes it through PlaceholderAPI. EnthusiaTags uses that record for the Trailmark advancement and handles the cosmetic claim. Existing likes qualify. A Bedrock-only profile without a matching Java UUID cannot be verified through this flow.

The command also awards 2,000 Raw Gold by default, once per client IP and per player UUID. Profiles that share an IP can each earn the tag, with one gold payout for that IP. The gold claim does not affect vote totals, streaks, or party progress. `namemc.raw-gold` sets the number of Raw Gold items, with 0 disabling gold. The payout is split into stacks of up to 64, and overflow drops near the player. The database stores keyed address digests and the shared verification key. Keep both with the vote database when migrating it. Behind Velocity, Paper must receive the actual client address through trusted forwarding. Use the same vote database for all backends accepting this claim. If the player disconnects before delivery, pending gold is delivered at their next login. Inventory delivery and the database are separate, so a server crash between marking the payout delivered and adding it to inventory can lose the payout.

Both plugin changes and PlaceholderAPI are needed for the full flow. On existing servers, merge the Trailmark tag and reward entries into the active Tags catalog, and merge the `namemc` locale block if the Votes locale has a server override. Verify a liked and an unliked Java profile and a repeated claim before releasing this to players.
