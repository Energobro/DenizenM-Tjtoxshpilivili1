package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizen.paper.utilities.FormattedTextHelper;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Mannequin;

public class EntityDescription extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name description
    // @input ElementTag
    // @plugin Paper
    // @description
    // The text shown below a mannequin's name. Defaults to "NPC", translated to the language of the player looking at it.
    // Empty if the text is hidden.
    // For the mechanism: provide no input to hide the text.
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public ElementTag getPropertyValue() {
        Component description = as(Mannequin.class).getDescription();
        return new ElementTag(description == null ? "" : FormattedTextHelper.stringify(description), true);
    }

    @Override
    public boolean isDefaultValue(ElementTag value) {
        return Mannequin.defaultDescription().equals(as(Mannequin.class).getDescription());
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        as(Mannequin.class).setDescription(value == null || value.asString().isEmpty() ? null : FormattedTextHelper.parse(value.asString(), NamedTextColor.WHITE));
    }

    @Override
    public String getPropertyId() {
        return "description";
    }

    public static void register() {
        autoRegisterNullable("description", EntityDescription.class, ElementTag.class, false);
    }
}
