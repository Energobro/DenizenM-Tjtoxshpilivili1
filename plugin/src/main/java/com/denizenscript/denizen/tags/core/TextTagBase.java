package com.denizenscript.denizen.tags.core;

import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.tags.TagManager;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import org.bukkit.ChatColor;

public class TextTagBase {

    public TextTagBase() {
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&amp", (attribute) -> { BukkitImplDeprecations.pointlessTextTags.warn(attribute.context); return new ElementTag("&"); });
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&cm", (attribute) -> { BukkitImplDeprecations.pointlessTextTags.warn(attribute.context); return new ElementTag(","); });
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&sc", (attribute) -> { BukkitImplDeprecations.pointlessTextTags.warn(attribute.context); return new ElementTag(";"); });
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&pipe", (attribute) -> { BukkitImplDeprecations.pointlessTextTags.warn(attribute.context); return new ElementTag("|"); });
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&dot", (attribute) -> { BukkitImplDeprecations.pointlessTextTags.warn(attribute.context); return new ElementTag("."); });

        // <--[tag]
        // @attribute <p>
        // @returns ElementTag
        // @description
        // Returns a paragraph, for use in books.
        //
        // @example
        // # Give the player a written book with two paragraphs separated by a paragraph break.
        // - give "<item[written_book].with[book_pages=First paragraph.<p>Second paragraph.]>"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "p", (attribute) -> new ElementTag("\n " + ChatColor.RESET + " \n"));

        // <--[tag]
        // @attribute <&0>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Black.
        //
        // @example
        // # Narrates a message in black text.
        // - narrate "<&0>This text is black."
        // -->

        // <--[tag]
        // @attribute <&1>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Blue.
        //
        // @example
        // # Narrates a message in dark blue text.
        // - narrate "<&1>This text is dark blue."
        // -->

        // <--[tag]
        // @attribute <&2>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Green.
        //
        // @example
        // # Narrates a message in dark green text.
        // - narrate "<&2>This text is dark green."
        // -->

        // <--[tag]
        // @attribute <&3>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Cyan.
        //
        // @example
        // # Narrates a message in dark cyan text.
        // - narrate "<&3>This text is dark cyan."
        // -->

        // <--[tag]
        // @attribute <&4>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Red.
        //
        // @example
        // # Narrates a message in dark red text.
        // - narrate "<&4>This text is dark red."
        // -->

        // <--[tag]
        // @attribute <&5>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Magenta.
        //
        // @example
        // # Narrates a message in dark magenta text.
        // - narrate "<&5>This text is dark magenta."
        // -->

        // <--[tag]
        // @attribute <&6>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Gold.
        //
        // @example
        // # Narrates a message in gold text.
        // - narrate "<&6>This text is gold."
        // -->

        // <--[tag]
        // @attribute <&7>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Gray.
        //
        // @example
        // # Narrates a message in light gray text.
        // - narrate "<&7>This text is light gray."
        // -->

        // <--[tag]
        // @attribute <&8>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Gray.
        //
        // @example
        // # Narrates a message in dark gray text.
        // - narrate "<&8>This text is dark gray."
        // -->

        // <--[tag]
        // @attribute <&9>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Blue.
        //
        // @example
        // # Narrates a message in light blue text.
        // - narrate "<&9>This text is light blue."
        // -->

        // <--[tag]
        // @attribute <&a>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Green.
        //
        // @example
        // # Narrates a message in light green text.
        // - narrate "<&a>This text is light green."
        // -->

        // <--[tag]
        // @attribute <&b>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Cyan.
        //
        // @example
        // # Narrates a message in cyan text.
        // - narrate "<&b>This text is cyan."
        // -->

        // <--[tag]
        // @attribute <&c>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Red.
        //
        // @example
        // # Narrates a message in light red text.
        // - narrate "<&c>This text is light red."
        // -->

        // <--[tag]
        // @attribute <&d>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Magenta.
        //
        // @example
        // # Narrates a message in magenta text.
        // - narrate "<&d>This text is magenta."
        // -->

        // <--[tag]
        // @attribute <&e>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Yellow.
        //
        // @example
        // # Narrates a message in yellow text.
        // - narrate "<&e>This text is yellow."
        // -->

        // <--[tag]
        // @attribute <&f>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters White.
        //
        // @example
        // # Narrates a message in white text.
        // - narrate "<&f>This text is white."
        // -->

        // <--[tag]
        // @attribute <&k>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters obfuscated.
        //
        // @example
        // # Narrates obfuscated text.
        // - narrate "<&k>Secret text"
        // -->

        // <--[tag]
        // @attribute <&l>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters bold.
        //
        // @example
        // # Narrates bold text.
        // - narrate "<&l>Bold text"
        // -->

        // <--[tag]
        // @attribute <&m>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters have a strike-through.
        //
        // @example
        // # Narrates strikethrough text.
        // - narrate "<&m>Strikethrough text"
        // -->

        // <--[tag]
        // @attribute <&n>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters have an underline.
        //
        // @example
        // # Narrates underlined text.
        // - narrate "<&n>Underlined text"
        // -->

        // <--[tag]
        // @attribute <&o>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters italicized.
        //
        // @example
        // # Narrates italicized text.
        // - narrate "<&o>Italicized text"
        // -->

        // <--[tag]
        // @attribute <&r>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that resets the following characters to normal.
        //
        // @example
        // # Narrates bold text and then resets formatting to normal.
        // - narrate "<&l>Bold <&r>and normal text."
        // -->

        // <--[tag]
        // @attribute <black>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Black.
        //
        // @example
        // # Narrates a message in black text.
        // - narrate "<black>This text is black."
        // -->

        // <--[tag]
        // @attribute <dark_blue>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Blue.
        //
        // @example
        // # Narrates a message in dark blue text.
        // - narrate "<dark_blue>This text is dark blue."
        // -->

        // <--[tag]
        // @attribute <dark_green>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Green.
        //
        // @example
        // # Narrates a message in dark green text.
        // - narrate "<dark_green>This text is dark green."
        // -->

        // <--[tag]
        // @attribute <dark_aqua>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Cyan.
        //
        // @example
        // # Narrates a message in dark cyan text.
        // - narrate "<dark_aqua>This text is dark cyan."
        // -->

        // <--[tag]
        // @attribute <dark_red>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Red.
        //
        // @example
        // # Narrates a message in dark red text.
        // - narrate "<dark_red>This text is dark red."
        // -->

        // <--[tag]
        // @attribute <dark_purple>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Magenta.
        //
        // @example
        // # Narrates a message in dark magenta text.
        // - narrate "<dark_purple>This text is dark magenta."
        // -->

        // <--[tag]
        // @attribute <gold>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Gold.
        //
        // @example
        // # Narrates a message in gold text.
        // - narrate "<gold>This text is gold."
        // -->

        // <--[tag]
        // @attribute <gray>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Gray.
        //
        // @example
        // # Narrates a message in light gray text.
        // - narrate "<gray>This text is light gray."
        // -->

        // <--[tag]
        // @attribute <dark_gray>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Dark Gray.
        //
        // @example
        // # Narrates a message in dark gray text.
        // - narrate "<dark_gray>This text is dark gray."
        // -->

        // <--[tag]
        // @attribute <blue>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Blue.
        //
        // @example
        // # Narrates a message in light blue text.
        // - narrate "<blue>This text is light blue."
        // -->

        // <--[tag]
        // @attribute <green>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Green.
        //
        // @example
        // # Narrates a message in light green text.
        // - narrate "<green>This text is light green."
        // -->

        // <--[tag]
        // @attribute <aqua>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Cyan.
        //
        // @example
        // # Narrates a message in cyan text.
        // - narrate "<aqua>This text is cyan."
        // -->

        // <--[tag]
        // @attribute <red>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Light Red.
        //
        // @example
        // # Narrates a message in light red text.
        // - narrate "<red>This text is light red."
        // -->

        // <--[tag]
        // @attribute <light_purple>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Magenta.
        //
        // @example
        // # Narrates a message in magenta text.
        // - narrate "<light_purple>This text is magenta."
        // -->

        // <--[tag]
        // @attribute <yellow>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters Yellow.
        //
        // @example
        // # Narrates a message in yellow text.
        // - narrate "<yellow>This text is yellow."
        // -->

        // <--[tag]
        // @attribute <white>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters White.
        //
        // @example
        // # Narrates a message in white text.
        // - narrate "<white>This text is white."
        // -->

        // <--[tag]
        // @attribute <magic>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters obfuscated.
        //
        // @example
        // # Narrates obfuscated text.
        // - narrate "<magic>Secret text"
        // -->

        // <--[tag]
        // @attribute <bold>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters bold.
        //
        // @example
        // # Narrates bold text.
        // - narrate "<bold>Bold text"
        // -->

        // <--[tag]
        // @attribute <strikethrough>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters have a strike-through.
        //
        // @example
        // # Narrates strikethrough text.
        // - narrate "<strikethrough>Strikethrough text"
        // -->

        // <--[tag]
        // @attribute <underline>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters have an underline.
        //
        // @example
        // # Narrates underlined text.
        // - narrate "<underline>Underlined text"
        // -->

        // <--[tag]
        // @attribute <italic>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that makes the following characters italicized.
        //
        // @example
        // # Narrates italicized text.
        // - narrate "<italic>Italicized text"
        // -->

        // <--[tag]
        // @attribute <reset>
        // @returns ElementTag
        // @description
        // Returns the ChatColor that resets the following characters to normal.
        //
        // @example
        // # Narrates bold text and then resets formatting to normal.
        // - narrate "<bold>Bold <reset>and normal text."
        // -->

        for (ChatColor color : ChatColor.values()) {
            final String nameVal = CoreUtilities.toLowerCase(color.name());
            final String retVal = color.toString();
            TagManager.registerStaticTagBaseHandler(ElementTag.class, nameVal, (attribute) -> new ElementTag(retVal));
            TagManager.registerStaticTagBaseHandler(ElementTag.class, "&" + color.getChar(), (attribute) -> new ElementTag(retVal));
        }
    }
}