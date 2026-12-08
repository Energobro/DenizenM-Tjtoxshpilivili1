package com.denizenscript.denizen.objects.properties.bukkit;

import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizencore.objects.core.ColorTag;
import org.bukkit.Color;
import org.bukkit.DyeColor;

public class BukkitColorExtensions {

    public static ColorTag fromColor(Color color) {
        return new ColorTag(color.getRed(), color.getGreen(), color.getBlue(), NMSHandler.getVersion().isAtLeast(NMSVersion.v1_19) ? color.getAlpha() : 255);
    }

    public ColorTag fromDyeColor(DyeColor dyeColor) {
        return fromColor(dyeColor.getColor());
    }

    public static Color getColor(ColorTag tag) {
        if (!NMSHandler.getVersion().isAtLeast(NMSVersion.v1_19)) {
            return Color.fromRGB(tag.red, tag.green, tag.blue);
        }
        return Color.fromARGB(tag.alpha, tag.red, tag.green, tag.blue);
    }

    public static void register() {

        // <--[tag]
        // @attribute <ColorTag.to_particle_offset>
        // @returns LocationTag
        // @description
        // Returns the color as a normalized RGB LocationTag vector (each channel divided by 255), originally used for legacy particle offset coloring.
        // For modern colored particles in <@link command playeffect> (such as ENTITY_EFFECT or DUST), pass the ColorTag directly via 'special_data:[color=<color>]' instead.
        // @example
        // # Gets the normalized RGB vector for fuchsia (1,0,1).
        // - narrate <color[fuchsia].to_particle_offset>
        // -->
        ColorTag.tagProcessor.registerStaticTag(LocationTag.class, "to_particle_offset", (attribute, object) -> {
            if (object.red + object.green + object.blue == 0) {
                return new LocationTag(null, 1 / 255f, 0, 0);
            }
            return new LocationTag(null, object.red / 255F, object.green / 255F, object.blue / 255F);
        });
    }
}
