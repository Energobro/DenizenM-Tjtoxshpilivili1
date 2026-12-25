The Denizen Scripting Language - Paper Impl (Unofficial version!)
--------------------------------------------

An implementation of the Denizen Scripting Language for Paper servers, with strong Citizens interlinks to emphasize the power of using Denizen with NPCs!

**Version 1.3.5M**: Compatible with Paper 1.21.11, 26.1.2, 26.2, 26.3 and 26.4!

> [!IMPORTANT]
> Support for versions below **1.21.11** has been officially dropped.
> This build is for **Paper** and Paper forks (such as Purpur) only. Spigot is not supported.

> ⚡ **Full Compatibility:** Works flawlessly with **[Denizen Utilities](https://modrinth.com/plugin/denizen-utilities)** and **[Denizen Reflect](https://modrinth.com/plugin/denizen-reflect)** right after installation.

## 💎 Extension Highlights
* **Next-Gen Support:** Fully updated extension for VS Code by `Humususus`.
* **All-in-One:** Includes all the latest changes and community-requested tweaks.
* **Source & Guide:** Check it out on 🔗 **[GitHub: refined-denizenScript](https://github.com/Humususus/refined-denizenScript)**

## ✨ New Features
* **Internal Migration:** Fully migrated to **Paper Components** for improved performance and modern API compatibility.
* **Events:**
    * Added support for the Paper-specific event `on player changes unchecked sign`.
    * Migrated `on player equips|unequips ...` to a generalized `on <entity> equips|unequips <item> or armor|helmet|chestplate|leggings|boots|body` syntax, extending support to all entities and adding the new body slot.
        * `<context.entity>` – The **EntityTag** involved.
        * `<context.slot>` – The name of the equipment slot.
        * `<context.new_item>` / `<context.old_item>` – The current and previous **ItemTag** in the slot.
        * `<context.is_swap>` – Whether one item was swapped for another (both old and new items are not air).
    * Added the Paper event `on player custom click`, fired when a player clicks text with a `CUSTOM` click action (see Text & Formatting).
        * `id:<matcher>` switch – Only process clicks whose namespaced id matches, like `shop:buy` or `shop:*`.
        * `<context.id>` – The namespaced id of the click.
        * `<context.payload>` – The text payload of the click, if it has one.
        * A modified client can send any id and payload, so check the payload in the script like you would check command input.
    * Added nine more Paper events:
        * `player loads world` – The player's loading screen is gone after joining or respawning (since 26.4 also after switching worlds). `<context.timeout>` tells whether the client never reported being done.
        * `player picks <block>` and `player picks <entity>` – The player used the "pick block" key (middle mouse button).
        * `player harvests <block>` – Something was picked without breaking the block, like sweet berries. Has `<context.items>`, `<context.material>` and `<context.hand>`.
        * `player inserts <item> into lectern` – The player puts a book on a lectern.
        * `player selects trade` – The player clicks a trade in a merchant's menu. Has `<context.trade>`, `<context.index>` and `<context.merchant>`.
        * `player item cooldown starts` – An item goes on cooldown. Determine `COOLDOWN:<duration>` to change how long it is.
        * `player fails to move` – The server refused a movement and put the player back. Has `<context.from>`, `<context.to>` and `<context.reason>`.
        * `worldborder finishes moving` – A slowly changing world border reached its new size.
    * Added `<context.damage_type>` to the entity damaged, killed and dies events. It is more exact than `<context.cause>` and includes damage types from datapacks.
* **BiomeTag (by `isnsest`):**
    * Added `BiomeTag.attribute` mechanism and tag to get or set vanilla environment attributes of a biome, accepts a `MapTag`.
    * Note: Specify only the attribute name directly (e.g. `SKY_COLOR`, not `visuals/SKY_COLOR`).
    * More details you can find [here](https://minecraft.wiki/w/Environment_attribute).
    * Usage examples:
       * Gives the plains biome a red sky and nether music.
         * `adjust <biome[plains]> attribute:[SKY_COLOR=<ColorTag or valid HEX>;CLOUD_HEIGHT=600]`
       * Gives the plains biome cave ambience, with its mood sound coming around far more often than usual.
         * `adjust <biome[plains]> attribute:<map[ambient_sounds=<map[loop=AMBIENT_CAVE;mood=<map[sound=AMBIENT_CAVE;tick_delay=1200]>]>]>`
       * Stops players sleeping in deserts, and tells them why.
         * `adjust <biome[desert]> attribute:<map[bed_rule=<map[can_sleep=NEVER;error_message=<&c>It is far too hot to sleep here.]>]>`
       * Fills the plains biome with drifting white ash.
         * `adjust <biome[plains]> attribute:<map[ambient_particles=<map[WHITE_ASH=0.12]>]>` 
* **Text & Formatting:**
    * New tags: `<&sprite>`, `<&shadow_color>`, `<&shadow_gradient>`, `<&dual_gradient>` and `<&head>`.
      * Sprite usage example - `<&sprite[minecraft:items:item/porkchop]>`
      * Shadow Color usage examples:
         * Simple variant - `<&shadow_color[#51a2ff]>`
         * With adjustable transparency - `<&shadow_color[<color[#51a2ff].with_alpha[255]>]>`
      * Shadow gradient usage examples:
         * Simple variant - `<&shadow_gradient[from=#51a2ff;to=#FFF085]>`
         * With adjustable transparency - `<&shadow_gradient[from=<color[#51a2ff].with_alpha[0]>;to=<color[#FFF085].with_alpha[255]>]>`
      * Dual gradient including Shadow color and Simple color gradients, usage examples:
         * Simple variant - `<&dual_gradient[from=#51a2ff;to=#FFF085;s_from=#FFF085;s_to=#51a2ff]>`
         * Tags `from` and `to` for simple color gradient adjusting.
         * Tags `s_from` and `s_to` for shadow color gradient adjusting.
      * Head usage examples:
         * Full Face Texture - `<&head[Tjtoxshpilivili1]>`
         * Only Face Texture (without surface pixels) - `<&head[!Tjtoxshpilivili1]>`
         * Head tag also accepts `<PlayerTag.skin_blob>`, `UUID` and `base64` skin textures.
    * Added `.shadow_color`, `.shadow_gradient` and `.dual_gradient` tags to `ElementTag`.
    * Added the `CUSTOM` click type to `<ElementTag.on_click[...]>` and `<&click[...]>`. The input is a namespaced id, optionally followed by a space and a text payload. Nothing has to be registered, so these clicks keep working after restarts (books, item lore, old chat lines).
      * Usage example - `<element[Buy a sword].on_click[shop:buy iron_sword].type[CUSTOM]>`, handled by `on player custom click id:shop:buy:`
* **Mannequins:**
    * New `EntityTag` properties for the `mannequin` entity: `skin`, `skin_blob`, `skin_textures`, `description`, `immovable` and `main_hand`.
    * Usage examples:
      * With a player's skin - `spawn mannequin[skin=<player.name>] <player.location>`
      * Stays in place, with its own text below the name - `spawn mannequin[immovable=true;description=Shopkeeper] <player.location>`
      * With a texture from a resource pack - `adjust <[mannequin]> skin_textures:[body=my_pack:entity/guard;model=slim]`
* **Locator Bar:**
    * New `EntityTag` properties `waypoint_color` and `waypoint_style` change the icon of a player or mob on the locator bar.
    * Usage examples:
      * Mark a player in gold - `adjust <player> waypoint_color:#ffaa00`
      * A villager that players can find from up to 500 blocks away - `spawn villager[attribute_base_values=[waypoint_transmit_range=500];waypoint_color=lime] <player.location>`
* **Clickables:**
    * Clickable text from the `clickable` command no longer shows the client's "Confirm Command Execution" screen on 1.21.6+. Clicks are sent as custom click actions, scripts need no changes.
    * Clickables work for every player by default: the `denizen.clickable` permission now defaults to `true`. Deny it with a permissions plugin to block them.
* **New Tags & Utilities:**
  * **List Operations:**
    * `<ListTag.activation[<type>]>` – Applies activation functions (e.g., RELU, SIGMOID, TANH) directly to list elements.
    * `<ListTag.matrix_mul[<list>]>` – Performs matrix multiplication.
    * `<ListTag.dot_product[<list>]>` – Calculates the dot product of two numerical lists.
    * `<ListTag.standard_deviation>` – Returns how far the numbers in a list usually are from their average.
  * **Players:**
    * `<PlayerTag.input>` – The movement keys the player is holding right now, as a map of `forward`, `backward`, `left`, `right`, `jump`, `sneak` and `sprint`.
    * `<PlayerTag.tablist_order>` (tag and mechanism) – The player's position in the tab list, higher values are shown first.
    * `<PlayerTag.is_transferred>` – Whether the player was sent here from another server by a transfer.
  * **Entities:**
    * `<EntityTag.active_item>` and `<EntityTag.active_item_duration>` – The item the entity is using right now in either hand (food, bow, shield...), and for how long.
    * `<EntityTag.last_damage.type>` – The damage type of the last damage taken, including types from datapacks.
    * `<EntityTag.tracked_by>` – All players whose client knows that the entity exists.
    * `<EntityTag.goals>` and the `remove_goals` mechanism – List and remove a mob's AI goals.
      * Usage example - `adjust <[zombie]> remove_goals:zombie_attack|nearest_attackable`
  * **Locations:**
    * `<LocationTag.break_speed[<player>]>` – How much of the block that player breaks per tick with their tool and effects. `1` or more means instantly, `0` means not at all.
    * `<LocationTag.structures>` – All structures the location is inside of.
    * `<LocationTag.ray_trace[...]>` and `<LocationTag.ray_trace_target[...]>` accept `ignore_blocks=<matcher>|...`, blocks the trace passes through as if they were air.
      * Usage example - `<player.eye_location.ray_trace[ignore_blocks=*glass*|*_pane|*leaves]>`
  * **Queue & Thread Diagnostics:**
    * `<QueueTag.is_async>` – Checks if a queue is running asynchronously.
    * `<QueueTag.async_stats>` – Returns performance statistics for async queues.
    * `<util.is_main_thread>` – Checks if the current thread is the main server thread.
    * `<util.current_thread>` – Returns details about the active thread.
    * `<util.current_time_nanos>` – Returns precise time in nanoseconds.

## ⚡ Async Scripting Engine
* **Off-Thread Execution:**
  * Script queues can now run off the main thread. Internal logic (tags, math, text, lists, maps) no longer consumes main thread CPU time, preventing slow scripts from lagging the server.
* **Automatic Main Thread Syncing:**
  * Non-thread-safe actions automatically sync to the main thread with zero risk of corruption.
  * The first thread-crossing operation may take up to a tick, while subsequent sequential calls take only microseconds.
  * Fire-and-forget commands (`narrate`, `playsound`, `playeffect`, `runlater`, etc.) hand over without waiting at all.
* **New Script Commands & Switches:**
  * Added the `async` argument to `run` and `runlater`, and the new `async` block command.
  * `define`, `definemap` and `yaml` can run off-thread when written with `~`.
  * Usage examples:
    * Run async - `run my_task async`
    * Schedule async task - `runlater nightly_report delay:1h async`
    * Async definition - `~define result <[huge_list].parse_tag[<[parse_value].to_uppercase>]>`
    * Background block that the script does not wait for - `async detached copy_defs:data:` (only the listed definitions are copied in)
    * Async block:
      ```
      - async:
        - define sorted <server.flag[scores].sort_by_value>
      - narrate "Top: <[sorted].keys.last>"
      ```
* **More Async-Safe Tags:**
  * About 180 more tags can be read inside `async` blocks without a trip to the main thread: around 100 entity property tags, player `client_options` and `view_distance`, world `gamerule`, `gamerule_map` and `spawn_location`, server `plugins` and `worlds`, chunk height map tags, most cuboid tags, and location `biome`, `highest`, `switched`, `skull_type` and `is_liquid`.
* **New Configuration Settings:**
  * Added `Scripts.Async` section: `Allow`, `Main thread wait timeout`, `Shutdown timeout`, `Main thread task budget ms`, `Main thread wait linger us`, `Warn at queue count`, and `Max queue count`.
* **Documentation:**
  * Full write-up on thread safety is available in the [Core README](https://github.com/Energobro/DenizenM-Core#async-scripts) and the **Async Queues / Async Tag Safety** language meta pages.

## 👾 Commands
* **Teleport:**
  * An `async` option has been added that teleports the player to unloaded chunks without causing server lag; sometimes there is a slight delay in execution. Details: https://docs.papermc.io/paper/dev/entity-teleport/
  * Added `~waitable` tag support for teleports utilizing the async parameter. This allows scripts to precisely track and wait until the asynchronous teleportation process is fully completed.
  * Usage examples:
    * Async teleport - `teleport <object> <location> async`
    * Waitable async teleport - `~teleport <object> <location> async`
* **Look / Teleport and vehicles:**
  * By default `look` and `teleport` change only the target: turning a text display that rides a player no longer turns the player, and a teleported passenger is dismounted and moves alone.
  * New `with_vehicle` argument turns or moves the vehicle together with the target and puts the target back on it (the newer upstream behaviour, here opt-in). Works with `duration:` and `async`.
  * Usage examples:
    * Turn the vehicle too - `look <entity> yaw:90 with_vehicle`
    * Move the vehicle too - `teleport <entity> <location> with_vehicle`
* **Showfake:**
  * `showfake cancel` and fake block expiry no longer freeze the server with many blocks (16,000 blocks took 1.2 seconds, now almost instant).
* **Playeffect:**
  * Migrated to Paper's modern `ParticleBuilder` API, fixing a vanilla limitation where particles wouldn't render beyond 32 blocks from the player.
  * Added automatic handling for the `forced` parameter. Previously, even if you specified a high visibility radius (e.g., visibility:100) for a particle spawned 50 blocks away, it wouldn't display. Forcing the particle now ensures it correctly renders at extended distances.
  * Usage example - `playeffect effect:END_ROD quantity:100 <location> visibility:100 forced`
* **Resourcepack:**
    * Added a new `add` argument to the `resourcepack` command to send additional resource packs to a player.
    * Added `PlayerTag.remove_resource_pack` mechanism to remove a specific resource pack by ID from a player.
    * Added `PlayerTag.remove_resource_packs` mechanism to remove all resource packs from a player.
* **Adjustblock:**
    * Added support for passing a **MapTag**, matching the behavior of `adjust`.
    * Usage example - `adjustblock <location> <map[direction=north;half=top]>`
* **Playsound:**
  * Added `source:<entity>` parameter to play sound directly from an entity, causing the audio to follow its movement and automatically stop if the entity dies.
  * Added `targets:<player>|...` parameter to specify which players hear the sound, which also offloads execution from the main server thread.
  * Usage examples:
    * Sound following an entity - `playsound <location> sound:<sound> source:<entity>`
    * Targeted off-thread play - `playsound <location> sound:<sound> targets:<player>`
* **Run / Runlater:**
  * Added `async` argument to run the scheduled script in its own asynchronous queue when executed.
  * Usage examples:
    * `runlater <script> delay:5s async`
    * `run <script> async`
* **Posteffect (Minecraft 26.3 and newer):**
  * New `posteffect` command to add, remove, set or clear post effects (screen shaders) for players.
  * New `<PlayerTag.post_effects>` tag, returns the list of post effects a player has right now.
  * Syntax - `posteffect [add/remove/set/clear] (effects:<effect>|...) (targets:<player>|...)`
  * Effects are namespaced keys, so effects from resource packs work too (`my_pack:scary`). Without `targets:` the linked player is used.
  * Usage examples:
    * Blur the screen - `posteffect add effects:minecraft:blur`
    * Replace all effects - `posteffect set effects:minecraft:creeper targets:<server.online_players>`
    * Remove everything - `posteffect clear`
  * Based on upstream Denizen PR #2847.
* **Cookie and server transfers:**
  * New `PlayerTag.transfer` mechanism sends a player to another server without a proxy. That server needs `accepts-transfers=true` in its `server.properties`.
  * New `cookie` command stores a small text (up to 5120 bytes) on the player's client, where the next server can read it. Players can change their cookies with a modified client, so never use them for money, ranks or permissions.
  * Usage examples:
    * Send the player away - `adjust <player> transfer:play.example.com:25566`
    * Leave a note for the other server - `cookie set key:my_server:arena value:desert`
    * Read it there - `~cookie get key:my_server:arena save:arena`, then `<entry[arena].value>`
* **Hurt:**
  * New `type:<type>` argument deals damage of any damage type, including types from datapacks.
  * Usage example - `hurt 5 <player> type:magic`
* **Equip:**
  * All slots given in one command are applied. Before, `body:` made every other slot do nothing, and on horses, pigs and striders only their own slots like `saddle:` worked.

## 🧪 Items & Mechanics
* **Attributes:**
    * Added new `.rarity_color` tag for items, returns ColorTag.
       * Usage example - `<player.item_in_hand.rarity_color>`
* **Custom Model Data:**
  * Updated `custom_model_data` mechanism and property, returns a MapTag of `floats`, `strings`, `flags` (booleans), and `colors`.
  * Now accepts a `MapTag` containing `Lists` of `floats`, `strings`, `flags` (booleans), and `colors` (RGB) for advanced item model selection, while fully retaining backward compatibility for single-number inputs.
  * Usage examples:
    * Backward compatibility - `custom_model_data: 1000`
    * New format - `custom_model_data: <map[floats=<list[1000]>;flags=<list[...]>;strings=<list[foo:bar]>;colors=<list[<color[127,0,0]>]>]>`
    * Simple usage - `custom_model_data: [floats=1000;flags=...;strings=foo:bar;colors=<color[127,0,0]>]`

## 🧱 Mechanisms & Tags
* **MaterialTag:**
  * Added `MaterialTag.chain_part` tag and mechanism to set or get the shelf connection state (`LEFT`, `CENTER`, `RIGHT`, `UNCONNECTED`).
  * Usage examples:
    * Tag - `<material.chain_part>`
    * Mechanism - `adjust <material> chain_part:CENTER`

## 🧹 Optimization & Cleanup
* **Core Optimization:** Implementation of custom optimizations across several internal classes.
* **Tags Modification:**
    * Added new sub-tag `.unsorted` to tag `.find_entities[<#.#>].within[<#.#>]` to bypass distance-based sorting. Use this for better performance when the order of entities in the list is not required.
    * Optimized the `.distance` tag by replacing `Math.pow` with direct multiplication. This reduces computational overhead and results in faster distance calculations across the script.
* **Flags:** Entity and chunk flags are parsed once and cached. `<entity.flag[...]>` is about 40% faster, deep `has_flag` about 78% faster, and flags inside big maps up to 94% faster.
* **Map inputs:** Tags with a constant map input parse it once instead of on every call, `ray_trace[...]` is about 40% faster.
* **Define math:** `define x:++`, `define x:+:<[y]>` and the other math actions no longer go through text. They are up to 3 times faster than before, and faster than the same math written with tags.
* **Memory:** Reloading scripts no longer keeps old scripts and compiled tags in memory.
* **Removals:**
    * The `.scriptname` tag has been removed from all objects.
    * `Denizen ASAP Strong Warning` has been fully removed.
    * Some very old, deprecated Denizen tags.
    * All version checks for Minecraft versions older than 1.21.11 have been removed from the code.

## 🐛 Bug Fixes
* **showfake:** Fixed an issue where the command would trigger an error message despite functioning correctly. Block entities (signs, chests) work with fake blocks again.
* **fakeinternaldata:** Fixed a critical bug where the command was non-functional and threw an error.
* **execute:** `as_server` returns the command output again (`<entry[name].output>`), from vanilla commands, plugin commands and command scripts.
* **fakeequip:** Using it on the player's own equipment no longer copies or loses hotbar items while scrolling.
* **Entity properties:** `<EntityTag.color>` of villagers and zombie villagers returns the type name again, and `describe` no longer throws errors on mooshrooms.
* **Cookies:** Plugins that read client cookies no longer get the player kicked while Denizen's packet interception is on.
* **Hover text:** a hover with an air item no longer removes the text it is attached to.
* **Minecraft 26.2/26.3:** entity data names, item cooldowns, game time, connection handling and fake block chunk data fixed.
* **Math:** `div` and long math chains are fast and exact again.
* **Minecraft 26.4:** legacy particle names no longer crash (`ITEM_SNOWBALL` was removed by Paper), and `reload` no longer fails with `Recipe cannot have an empty result` when another plugin has a recipe that 26.4 rejects.
* Hundreds of smaller fixes in commands, tags, mechanisms and events. See the release notes of each version for the full list.

**Learn about Denizen from the Beginner's guide:** https://guide.denizenscript.com/guides/background/index.html

#### Need help using Denizen? Try one of these places:

- **Meta Documentation**: - based on DenizenM, modern, strong: https://denizenm-meta.vercel.app/
- **My Telegram Channel** - spoilers, works with Denizen, new features: https://t.me/energ0bro
- **Denizen Home Page** - a link directory: https://denizenscript.com/
- **Meta Documentation (!! WITHOUT NEW CHANGES !!)** - command/tag/event/etc. search: https://meta.denizenscript.com/
- **Beginner's Guide** - text form: https://guide.denizenscript.com/

#### Also check out:

- **Citizens2 (NPC support)**: https://github.com/CitizensDev/Citizens2/
- **Depenizen (Other plugin support)**: https://github.com/DenizenScript/Depenizen
- **dDiscordBot (Adds a Discord bot to Denizen)**: https://github.com/DenizenScript/dDiscordBot
- **DenizenM-Core (This fork's core, needed for building)**: https://github.com/Energobro/DenizenM-Core
- **DenizenCore (Upstream core)**: https://github.com/DenizenScript/Denizen-Core

### Building

- Built with JDK 25, using maven `pom.xml` as project file.
- First build and install **DenizenM-Core** with `mvn install`. The plugin takes the core from your local maven repository, not from the upstream DenizenCore.
- The `v1_21`, `v26_1` and `v26_2` modules need the remapped Spigot jars of those versions, built with Spigot BuildTools: https://www.spigotmc.org/wiki/buildtools/
- The `v26_3` and `v26_4` modules build against the Paper server jars (`io.papermc.paper:paper-server` 26.3 and 26.4). Install them into your local maven repository from the patched Paper server jar.
- The plugin itself builds against `paper-api` from https://repo.papermc.io/repository/maven-public/

### Licensing pre-note:

This is an open source project, provided entirely freely, for everyone to use and contribute to.

If you make any changes that could benefit the community as a whole, please contribute upstream.

### The long version of the license follows:

The MIT License (MIT)

Copyright (c) 2026 Tjtoxshpilivili1

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
