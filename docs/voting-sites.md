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
| Top Minecraft Servers | `https://topminecraftservers.org/vote/44909` | `TopMinecraftServers` |
| MinecraftServers.me | `https://minecraftservers.me/server/enthusia.smp.42542/vote` | `MinecraftServers.me` |
| BestMCServerList | `https://bestmcserverlist.net/server/enthusia-net/vote` | `BestMCServerList` |
| CraftVote | `https://craftvote.com/server/enthusia-smp/vote` | `CraftVote` |
| MineList.net | `https://minelist.net/vote/5462` | Link only pending confirmation of its service name |

Link-only entries are intentionally excluded from the all-sites reward requirement because this plugin cannot reliably identify those incoming votes. The site directory `minecraftserverslist.co` is currently parked with an expired domain and has no working vote page, so it is not configured.

## Verification and release state

- Listing pages and IDs were checked against public Enthusia pages or the owner-provided listing IDs on December 8, 2026.
- Official setup guides confirm MCServer-List.com uses `mcserver-list.com` ([guide](https://mcserver-list.com/guides/how-to-set-up-votifier)), MinecraftServers.me uses `MinecraftServers.me` ([guide](https://minecraftservers.me/guides/votifier-setup)), BestMCServerList uses `BestMCServerList` ([guide](https://bestmcserverlist.net/guides/minecraft-vote-rewards-votingplugin)), and CraftVote uses `CraftVote` ([guide](https://craftvote.com/blog/votingplugin-setup)).
- The production vote database confirmed `minecraft-serverlist-com` for Minecraft-ServerList.com and lowercase `minecraft-servers.gg` for listing 7920. Preserve that listing and keep its service mapping explicit. Delivery for the newer listing 8228 is unverified.
- The snapshot contained no Minecraft.Buzz votes. Verify delivery in the site dashboard and the production vote records before treating the reward report as resolved.
- The production config and locale were saved in Bloom without a restart. Verification in the running game remains pending.

## NameMC supporter reward

Players like [Enthusia on NameMC](https://namemc.com/server/enthusia.net) with their linked Java profile and run `/namemc claim`. EnthusiaVotes checks the UUID from their server session, stores a permanent eligibility record, and exposes it through PlaceholderAPI. EnthusiaTags uses that record for the Trailmark advancement and handles the cosmetic claim. This does not add a vote, gold, a streak, or party progress. Existing likes qualify. A Bedrock-only profile without a matching Java UUID cannot be verified through this flow.

Both plugin changes and PlaceholderAPI are needed for the full flow. On existing servers, merge the Trailmark tag and reward entries into the active Tags catalog, and merge the `namemc` locale block if the Votes locale has a server override. Verify a liked and an unliked Java profile and a repeated claim before releasing this to players.
