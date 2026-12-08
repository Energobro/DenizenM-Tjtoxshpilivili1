package com.denizenscript.denizen.nms.v26_4.commands;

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
