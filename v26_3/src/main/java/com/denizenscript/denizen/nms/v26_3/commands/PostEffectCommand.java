package com.denizenscript.denizen.nms.v26_3.commands;

import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.exceptions.InvalidArgumentsRuntimeException;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntry;
import com.denizenscript.denizencore.scripts.commands.AbstractCommand;
import com.denizenscript.denizencore.scripts.commands.generator.*;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import io.papermc.paper.entity.PlayerPostEffects;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;

import java.util.LinkedHashSet;
import java.util.List;

public class PostEffectCommand extends AbstractCommand {

    public PostEffectCommand() {
        setName("posteffect");
        setSyntax("posteffect [add/remove/set/clear] (effects:<effect>|...) (targets:<player>|...)");
        setRequiredArguments(1, 3);
        isProcedural = false;
        autoCompile();
    }

    // <--[command]
    // @Name PostEffect
    // @Syntax posteffect [add/remove/set/clear] (effects:<effect>|...) (targets:<player>|...)
    // @Required 1
    // @Maximum 3
    // @Short Controls the post-processing effects on a player's view.
    // @Group player
    //
    // @Description
    // Controls the post-processing effects (screen shaders) applied to a player's view.
    // These are not potion effects: they change how the client renders the screen, and several can be layered at once.
    //
    // A list of the default effects is available at <@link url https://minecraft.wiki/w/Shader#Post-processing_effects>.
    // Resource packs can add their own.
    //
    // Effects are given as namespaced keys. If no namespace is given, 'minecraft' is used.
    // 'add' adds effects, 'remove' removes them, 'set' replaces all current effects with the given ones, and 'clear' removes all effects.
    //
    // If no targets are specified, the linked player is used.
    // Offline players in the target list are skipped with an error.
    //
    // Only available on 26.3 and newer.
    //
    // @Tags
    // <PlayerTag.post_effects>
    //
    // @Usage
    // Use to add the blur effect to the linked player.
    // - posteffect add effects:blur
    //
    // @Usage
    // Use to replace a player's effects with an effect from a resource pack.
    // - posteffect set effects:my_pack:scary targets:<[player]>
    //
    // @Usage
    // Use to clear the effects of a list of players.
    // - posteffect clear targets:<[players]>
    // -->

    public enum Action { ADD, REMOVE, SET, CLEAR }

    public static void autoExecute(ScriptEntry scriptEntry,
                                   @ArgName("action") @ArgLinear Action action,
                                   @ArgName("effects") @ArgPrefixed @ArgDefaultNull @ArgSubType(ElementTag.class) List<ElementTag> effects,
                                   @ArgName("targets") @ArgPrefixed @ArgDefaultNull @ArgSubType(PlayerTag.class) List<PlayerTag> targets) {
        if (action != Action.CLEAR && effects == null) {
            throw new InvalidArgumentsRuntimeException("Missing 'effects' argument!");
        }
        LinkedHashSet<Key> keys = new LinkedHashSet<>();
        if (effects != null) {
            for (ElementTag effect : effects) {
                try {
                    keys.add(Key.key(CoreUtilities.toLowerCase(effect.asString())));
                }
                catch (InvalidKeyException ex) {
                    throw new InvalidArgumentsRuntimeException("Invalid post effect '" + effect.asString() + "': " + ex.getMessage());
                }
            }
        }
        if (targets == null) {
            if (!Utilities.entryHasPlayer(scriptEntry)) {
                throw new InvalidArgumentsRuntimeException("Must specify a valid player target!");
            }
            targets = List.of(Utilities.getEntryPlayer(scriptEntry));
        }
        for (PlayerTag target : targets) {
            if (!target.isOnline()) {
                Debug.echoError(scriptEntry, "Player '" + target.debuggable() + "' is not online, cannot change post effects.");
                continue;
            }
            PlayerPostEffects postEffects = target.getPlayerEntity().postEffects();
            switch (action) {
                case ADD -> keys.forEach(postEffects::add);
                case REMOVE -> keys.forEach(postEffects::remove);
                case SET -> postEffects.set(keys);
                case CLEAR -> postEffects.clear();
            }
        }
    }
}
