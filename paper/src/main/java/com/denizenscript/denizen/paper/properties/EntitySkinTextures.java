package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.key.Key;
import org.bukkit.entity.Mannequin;
import org.bukkit.profile.PlayerTextures;

public class EntitySkinTextures extends EntityProperty<MapTag> {

    // <--[property]
    // @object EntityTag
    // @name skin_textures
    // @input MapTag
    // @plugin Paper
    // @description
    // Resource pack textures that replace parts of a mannequin's skin, as a map with any of these keys:
    // - 'body': the skin itself.
    // - 'cape': the cape.
    // - 'elytra': the elytra.
    // - 'model': the shape of the arms, either CLASSIC or SLIM.
    // Textures are paths inside the 'textures' folder of a resource pack, without the ".png" at the end.
    // Parts that aren't in the map are taken from <@link property EntityTag.skin> or <@link property EntityTag.skin_blob> as usual.
    // For the mechanism: the given map replaces the previous one. Provide no input to remove all of the textures.
    //
    // @example
    // # Uses the texture at "assets/my_pack/textures/entity/guard.png".
    // - adjust <[mannequin]> skin_textures:[body=my_pack:entity/guard;model=slim]
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public MapTag getPropertyValue() {
        ResolvableProfile.SkinPatch textures = as(Mannequin.class).getProfile().skinPatch();
        MapTag result = new MapTag();
        addTexture(result, "body", textures.body());
        addTexture(result, "cape", textures.cape());
        addTexture(result, "elytra", textures.elytra());
        if (textures.model() != null) {
            result.putObject("model", new ElementTag(textures.model()));
        }
        return result;
    }

    @Override
    public boolean isDefaultValue(MapTag value) {
        return value.isEmpty();
    }

    @Override
    public void setPropertyValue(MapTag value, Mechanism mechanism) {
        ResolvableProfile.SkinPatchBuilder textures = ResolvableProfile.SkinPatch.skinPatch();
        if (value != null) {
            ElementTag model = value.getElement("model");
            if (model != null && !model.matchesEnum(PlayerTextures.SkinModel.class)) {
                mechanism.echoError("Invalid skin model '" + model + "': must be CLASSIC or SLIM.");
                return;
            }
            textures.body(getTexture(value, "body")).cape(getTexture(value, "cape")).elytra(getTexture(value, "elytra"));
            textures.model(model == null ? null : model.asEnum(PlayerTextures.SkinModel.class));
        }
        ResolvableProfile current = as(Mannequin.class).getProfile();
        as(Mannequin.class).setProfile(ResolvableProfile.resolvableProfile().name(current.name()).uuid(current.uuid())
                .addProperties(current.properties()).skinPatch(textures.build()).build());
    }

    @Override
    public String getPropertyId() {
        return "skin_textures";
    }

    private static void addTexture(MapTag map, String name, Key texture) {
        if (texture != null) {
            map.putObject(name, new ElementTag(texture.asMinimalString(), true));
        }
    }

    private static Key getTexture(MapTag map, String name) {
        ElementTag texture = map.getElement(name);
        return texture == null ? null : Utilities.parseNamespacedKey(texture.asString());
    }

    public static void register() {
        autoRegisterNullable("skin_textures", EntitySkinTextures.class, MapTag.class, false);
    }
}
