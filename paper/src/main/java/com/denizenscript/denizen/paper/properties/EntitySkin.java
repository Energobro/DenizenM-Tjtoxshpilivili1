package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.entity.Mannequin;

public class EntitySkin extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name skin
    // @input ElementTag
    // @plugin Paper
    // @description
    // The name of the player whose skin a mannequin uses, if any.
    // The skin is looked up by that name, so it may take a moment to appear, and it can change when that player changes their skin.
    // To set an exact skin instead, use <@link property EntityTag.skin_blob>. The two replace each other.
    // For the mechanism: provide no input to go back to the default skin.
    //
    // @example
    // # Spawns a mannequin with the skin of the linked player.
    // - spawn mannequin[skin=<player.name>] <player.location>
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public ElementTag getPropertyValue() {
        String name = as(Mannequin.class).getProfile().name();
        return name == null ? null : new ElementTag(name, true);
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        ResolvableProfile.Builder profile = ResolvableProfile.resolvableProfile().skinPatch(as(Mannequin.class).getProfile().skinPatch());
        if (value != null && !value.asString().isEmpty()) {
            String name = value.asString();
            if (name.length() > 16 || !name.chars().allMatch(c -> c > ' ' && c < 127)) {
                mechanism.echoError("Invalid player name '" + name + "': must be no more than 16 characters, without spaces or special symbols.");
                return;
            }
            profile.name(name);
        }
        as(Mannequin.class).setProfile(profile.build());
    }

    @Override
    public String getPropertyId() {
        return "skin";
    }

    public static void register() {
        autoRegisterNullable("skin", EntitySkin.class, ElementTag.class, false);
    }
}
