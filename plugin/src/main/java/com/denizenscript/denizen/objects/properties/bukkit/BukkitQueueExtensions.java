package com.denizenscript.denizen.objects.properties.bukkit;

import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizen.objects.NPCTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizencore.objects.core.QueueTag;

public class BukkitQueueExtensions {

    public static void register() {

        // <--[tag]
        // @attribute <QueueTag.npc>
        // @returns NPCTag
        // @mechanism QueueTag.linked_npc
        // @description
        // Returns the NPCTag linked to a queue.
        //
        // @example
        // # Checks whether the current queue is linked to the active NPC and narrates its name.
        // - if <queue.npc> == <npc>:
        //     - narrate "Queue is linked to <queue.npc.name>."
        // -->
        QueueTag.tagProcessor.registerTag(NPCTag.class, "npc", (attribute, object) -> {
            NPCTag npc = null;
            if (object.queue.getLastEntryExecuted() != null) {
                npc = ((BukkitScriptEntryData) object.queue.getLastEntryExecuted().entryData).getNPC();
            }
            else if (object.queue.peekPending() != null) {
                npc = ((BukkitScriptEntryData) object.queue.peekPending().entryData).getNPC();
            }
            else if (!attribute.hasAlternative()) {
                attribute.echoError("Can't determine a linked NPC.");
            }
            return npc;
        });

        // <--[tag]
        // @attribute <QueueTag.player>
        // @returns PlayerTag
        // @mechanism QueueTag.linked_player
        // @description
        // Returns the PlayerTag linked to a queue.
        //
        // @example
        // # Checks whether the current queue is linked to the active player and narrates their name.
        // - if <queue.player> == <player>:
        //     - narrate "Queue is linked to <queue.player.name>."
        // -->
        QueueTag.tagProcessor.registerTag(PlayerTag.class, "player", (attribute, object) -> {
            PlayerTag player = null;
            if (object.queue.getLastEntryExecuted() != null) {
                player = ((BukkitScriptEntryData) object.queue.getLastEntryExecuted().entryData).getPlayer();
            }
            else if (object.queue.peekPending() != null) {
                player = ((BukkitScriptEntryData) object.queue.peekPending().entryData).getPlayer();
            }
            else {
                attribute.echoError("Can't determine a linked player.");
            }
            return player;
        });

        // <--[mechanism]
        // @object QueueTag
        // @name linked_player
        // @input PlayerTag
        // @description
        // Sets the linked player for the remainder of the queue.
        // @tags
        // <QueueTag.player>
        //
        // @example
        // # Links the first online player to the remainder of the current queue.
        // - adjust <queue> linked_player:<server.online_players.first>
        // -->
        QueueTag.tagProcessor.registerMechanism("linked_player", false, PlayerTag.class, (queue, mechanism, player) -> {
            queue.queue.forEachPendingEntry(entry -> ((BukkitScriptEntryData) entry.entryData).setPlayer(player));
        });

        // <--[mechanism]
        // @object QueueTag
        // @name linked_npc
        // @input NPCTag
        // @description
        // Sets the linked NPC for the remainder of the queue.
        // @tags
        // <QueueTag.npc>
        //
        // @example
        // # Links the first registered NPC to the remainder of the current queue.
        // - adjust <queue> linked_npc:<server.npcs.first>
        // -->
        QueueTag.tagProcessor.registerMechanism("linked_npc", false, NPCTag.class, (queue, mechanism, npc) -> {
            queue.queue.forEachPendingEntry(entry -> ((BukkitScriptEntryData) entry.entryData).setNPC(npc));
        });
    }
}
