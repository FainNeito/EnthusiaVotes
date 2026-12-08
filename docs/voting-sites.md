# Enthusia vote-site configuration

## Requirements

- `/vote` and `/votesites` should link players directly to the current Enthusia listings.
- A site should show an “Already Voted” state and count toward the all-sites bonus only when its exact Votifier service name is known.
- Link-only sites remain visible, but must not be presented as tracked votes.

## Configured listings

The IDs and slugs below match the listings registered for Enthusia:

| Site | Vote URL | Votifier tracking |
|---|---|---|
| MinecraftServers.org | `https://minecraftservers.org/vote/690289` | `MinecraftServers.org` |
| Minecraft-MP | `https://minecraft-mp.com/server/366134/vote/` | `Minecraft-MP.com` |
| MCServer-List.com | `https://mcserver-list.com/vote/67` | `mcserver-list.com` |
| Top Minecraft Servers | `https://topminecraftservers.org/vote/44909` | `TopMinecraftServers` |
| MinecraftServers.me | `https://minecraftservers.me/server/enthusia.smp.42542/vote` | `MinecraftServers.me` |
| BestMCServerList | `https://bestmcserverlist.net/server/enthusia-net/vote` | `BestMCServerList` |
| CraftVote | `https://craftvote.com/server/enthusia-smp/vote` | `CraftVote` |
| Minecraft-Servers.gg | `https://minecraft-servers.gg/server/8228-enthusia-net/vote` | Link only; the site documents its own MCL-Votifier integration |
| MineList.net | `https://minelist.net/vote/5462` | Link only pending confirmation of this site's exact service name |

Link-only entries are intentionally excluded from the all-sites reward requirement because this plugin cannot reliably identify those incoming votes. The site directory `minecraftserverslist.co` is currently parked with an expired domain and has no working vote page, so it is not configured.

## Verification and release state

- Listing pages and IDs were checked against public Enthusia pages or the owner-provided listing IDs on December 8, 2026.
- Official setup guides confirm MCServer-List.com uses `mcserver-list.com` ([guide](https://mcserver-list.com/guides/how-to-set-up-votifier)), MinecraftServers.me uses `MinecraftServers.me` ([guide](https://minecraftservers.me/guides/votifier-setup)), BestMCServerList uses `BestMCServerList` ([guide](https://bestmcserverlist.net/guides/minecraft-vote-rewards-votingplugin)), and CraftVote uses `CraftVote` ([guide](https://craftvote.com/blog/votingplugin-setup)).
- TopMinecraftServers uses the project's existing `TopMinecraftServers` preset. Minecraft-Servers.gg documents its own MCL-Votifier plugin rather than NuVotifier delivery ([guide](https://minecraft-servers.gg/mcl-votifier-plugin)).
- With JDK 21, `compileKotlin` and `jar` completed as part of `test`. The `test` task stops during `compileTestKotlin` because the existing `architecture/LayerRulesTest.kt` cannot resolve Konsist methods `resideInPackage` and `hasImport`; this PR does not change that test or the test/build dependencies.
- Tests did not execute because test compilation failed. The production Kotlin sources compiled successfully.
- This is not deployed. No plugin restart or server restart was performed.
