package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.entity.Mannequin;

import java.util.List;

public class EntitySkinBlob extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name skin_blob
    // @input ElementTag
    // @plugin Paper
    // @description
    // The exact skin a mannequin uses, if one is set.
    // In the format: "texture;signature" (two values separated by a semicolon).
    // This is the same format as <@link tag PlayerTag.skin_blob> and <@link tag NPCTag.skin_blob>.
    // See also <@link language Player Entity Skins (Skin Blobs)>.
    // To use the skin of a player by name instead, use <@link property EntityTag.skin>. The two replace each other.
    // For the mechanism: provide no input to go back to the default skin.
    // -->

    public static final int MAX_TEXTURE_LENGTH = 32767, MAX_SIGNATURE_LENGTH = 1024;

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public ElementTag getPropertyValue() {
        for (ProfileProperty property : as(Mannequin.class).getProfile().properties()) {
            if (property.getName().equals("textures")) {
                return new ElementTag(property.isSigned() ? property.getValue() + ";" + property.getSignature() : property.getValue(), true);
            }
        }
        return null;
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        ResolvableProfile.Builder profile = ResolvableProfile.resolvableProfile().skinPatch(as(Mannequin.class).getProfile().skinPatch());
        if (value != null && !value.asString().isEmpty()) {
            List<String> blob = CoreUtilities.split(value.asString(), ';');
            String texture = blob.get(0);
            String signature = blob.size() > 1 && !blob.get(1).isEmpty() ? blob.get(1) : null;
            if (texture.isEmpty() || texture.length() > MAX_TEXTURE_LENGTH || (signature != null && signature.length() > MAX_SIGNATURE_LENGTH)) {
                mechanism.echoError("Invalid skin blob: must be in the format 'texture;signature'.");
                return;
            }
            profile.addProperty(new ProfileProperty("textures", texture, signature));
        }
        as(Mannequin.class).setProfile(profile.build());
    }

    @Override
    public String getPropertyId() {
        return "skin_blob";
    }

    public static void register() {
        autoRegisterNullable("skin_blob", EntitySkinBlob.class, ElementTag.class, false);
    }
}
