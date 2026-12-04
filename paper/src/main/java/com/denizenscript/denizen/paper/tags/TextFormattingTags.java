package com.denizenscript.denizen.paper.tags;

import com.denizenscript.denizen.paper.properties.PaperElementExtensions;
import com.denizenscript.denizen.paper.utilities.FormattedTextHelper;
import com.denizenscript.denizen.paper.utilities.FormattedTextHelper.LegacyColor;
import com.denizenscript.denizen.paper.utilities.HoverFormatHelper;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ColorTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.tags.Attribute;
import com.denizenscript.denizencore.tags.TagManager;
import com.denizenscript.denizencore.tags.core.EscapeTagUtil;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.SpriteObjectContents;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public class TextFormattingTags {

    public TextFormattingTags() {

        // <--[tag]
        // @attribute <&hover[<hover_text>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that makes the following text display the input hover text when the mouse is left over it.
        // This tag must be followed by an <&end_hover> tag.
        // For example: - narrate "There is a <&hover[you found it!]>secret<&end_hover> in this message!"
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates a message with hover text over a specific phrase.
        // - narrate "Hover over <&hover[You found the secret!]>this text<&end_hover> to read more."
        // -->
        TagManager.registerTagHandler(ElementTag.class, ObjectTag.class, "&hover", (attribute, hover) -> { // Cannot be static due to hacked sub-tag

            // <--[tag]
            // @attribute <&hover[<hover_text>].type[<type>]>
            // @returns ElementTag
            // @Plugin Paper
            // @description
            // Returns a special chat code that makes the following text display the input hover text when the mouse is left over it.
            // This tag must be followed by an <&end_hover> tag.
            // Available hover types: SHOW_TEXT, SHOW_ITEM, or SHOW_ENTITY.
            // For example: - narrate "There is a <&hover[you found it!].type[SHOW_TEXT]>secret<&end_hover> in this message!"
            // Note: for "SHOW_ITEM", replace the text with a valid ItemTag. For "SHOW_ENTITY", replace the text with a valid spawned EntityTag (requires F3+H to see entities).
            // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
            //
            // @example
            // # Narrates a message that shows a diamond sword tooltip when hovered.
            // - narrate "Inspect the <&hover[<item[diamond_sword]>].type[SHOW_ITEM]>reward item<&end_hover>."
            // -->
            HoverEvent.Action<?> type = HoverEvent.Action.SHOW_TEXT;
            if (attribute.startsWith("type", 2)) {
                attribute.fulfill(1);
                if (!attribute.hasParam()) {
                    attribute.echoError("Must specify an hover type.");
                    return null;
                }
                type = HoverEvent.Action.NAMES.value(CoreUtilities.toLowerCase(attribute.getParam()));
                if (type == null) {
                    attribute.echoError("Invalid hover type specified.");
                    return null;
                }
            }
            String hoverData = HoverFormatHelper.parseObjectToHover(hover, type, attribute);
            if (hoverData == null) {
                return null;
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[hover=" + type + ';' + FormattedTextHelper.escape(hoverData) + ']', true);
        });

        // <--[tag]
        // @attribute <&click[<click_command>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that makes the following text execute the input command line value when clicked.
        // To execute a command "/" should be used at the start. Otherwise, it will display as chat.
        // This tag must be followed by an <&end_click> tag.
        // For example: - narrate "You can <&click[wow]>click here<&end_click> to say wow!"
        // For example: - narrate "You can <&click[/help]>click here<&end_click> for help!"
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates a clickable message that runs a command when clicked.
        // - narrate "Click <&click[/help]>here<&end_click> to open help."
        // -->
        TagManager.registerTagHandler(ElementTag.class, "&click", (attribute) -> { // Cannot be static due to hacked sub-tag
            if (!attribute.hasParam()) {
                return null;
            }
            String clickText = attribute.getParam();

            // <--[tag]
            // @attribute <&click[<click_command>].type[<type>]>
            // @returns ElementTag
            // @Plugin Paper
            // @description
            // Returns a special chat code that makes the following text execute the input command when clicked.
            // This tag must be followed by an <&end_click> tag.
            // Available command types: OPEN_URL, OPEN_FILE, RUN_COMMAND, SUGGEST_COMMAND, COPY_TO_CLIPBOARD, or CHANGE_PAGE.
            // For example: - narrate "You can <&click[https://denizenscript.com].type[OPEN_URL]>click here<&end_click> to learn about Denizen!"
            // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
            //
            // @example
            // # Narrates a clickable link that opens a URL when clicked.
            // - narrate "Visit <&click[https://denizenscript.com].type[OPEN_URL]>our website<&end_click> for documentation."
            // -->
            String type = "RUN_COMMAND";
            if (attribute.startsWith("type", 2)) {
                type = attribute.getContext(2);
                attribute.fulfill(1);
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[click=" + type + ";" + FormattedTextHelper.escape(clickText) + "]", true);
        });

        // <--[tag]
        // @attribute <&insertion[<message>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that makes the following text insert the input message to chat when shift-clicked.
        // This tag must be followed by an <&end_insertion> tag.
        // For example: - narrate "You can <&insertion[wow]>click here<&end_insertion> to add 'wow' to your chat!"
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates text that inserts a command into chat when shift-clicked.
        // - narrate "Shift-click <&insertion[/spawn]>here<&end_insertion> to paste the command into chat."
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&insertion", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            String insertText = attribute.getParam();
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[insertion=" + FormattedTextHelper.escape(insertText) + "]", true);
        });

        // <--[tag]
        // @attribute <&end_click>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that ends a '&click' tag.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Ends a clickable text section so subsequent text is not clickable.
        // - narrate "Click <&click[/spawn]>here<&end_click> to return to spawn."
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&end_click", (attribute) -> {
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[/click]", true);
        });

        // <--[tag]
        // @attribute <&end_hover>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that ends a '&hover' tag.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Ends a hover text section so subsequent text has no hover tooltip.
        // - narrate "Hover <&hover[Hidden hint!]>here<&end_hover> for a hint."
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&end_hover", (attribute) -> {
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[/hover]", true);
        });

        // <--[tag]
        // @attribute <&end_insertion>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that ends an '&insertion' tag.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Ends an insertion section so subsequent text does not insert on shift-click.
        // - narrate "Shift-click <&insertion[Hello!]>here<&end_insertion> to insert a greeting."
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&end_insertion", (attribute) -> {
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[/insertion]", true);
        });

        // <--[tag]
        // @attribute <&keybind[<key>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that displays a keybind.
        // For example: - narrate "Press your <&keybind[key.jump]> key!"
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates the player's currently bound jump key.
        // - narrate "Press your <&keybind[key.jump]> key to jump!"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&keybind", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            String keybindText = attribute.getParam();
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[keybind=" + FormattedTextHelper.escape(keybindText) + "]", true);
        });

        // <--[tag]
        // @attribute <&selector[<key>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that displays a vanilla selector.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates the result of a vanilla entity selector.
        // - narrate "Nearest player: <&selector[@p]>"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&selector", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            String selectorText = attribute.getParam();
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[selector=" + FormattedTextHelper.escape(selectorText) + "]", true);
        });

        // <--[tag]
        // @attribute <&translate[key=<key>;(fallback=<fallback>);(with=<text>|...)]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that is read by the client to display an auto-translated message.
        // "key" is the translation key.
        // Optionally specify "fallback" as text to display when the client can't find a translation for the key.
        // Optionally specify "with" as a list of input data for the translatable message (parts of the message that are dynamic).
        // Be warned that language keys can change between Minecraft versions.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // You can use <@link tag ElementTag.strip_color> to convert the translated output to plain text (pre-translated).
        // @example
        // # Narrates a translatable of a diamond sword's name.
        // - narrate "Reward: <&translate[key=item.minecraft.diamond_sword]>"
        // @example
        // # Narrates a translatable with some input data.
        // - narrate <&translate[key=commands.give.success.single;with=32|<&translate[key=item.minecraft.diamond_sword]>|<player.name>]>
        // @example
        // # Narrates a custom translatable (from something like a resource pack), with a fallback in case it can't be translated.
        // - narrate <&translate[key=my.custom.translation;fallback=Please use the resource pack!]>
        // -->
        TagManager.registerTagHandler(ElementTag.class, ObjectTag.class, "&translate", (attribute, param) -> { // Cannot be static due to hacked sub-tag
            MapTag translateMap = param.asType(MapTag.class, CoreUtilities.noDebugContext);
            if (translateMap == null) {
                BukkitImplDeprecations.translateLegacySyntax.warn(attribute.context);
                translateMap = new MapTag();
                translateMap.putObject("key", param);

                // <--[tag]
                // @attribute <&translate[<key>].with[<text>|...]>
                // @returns ElementTag
                // @Plugin Paper
                // @deprecated Use '<&translate[key=<key>;with=<text>|...]>'.
                // @description
                // Deprecated in favor of <@link tag &translate>.
                // -->
                if (attribute.startsWith("with", 2)) {
                    translateMap.putObject("with", new ListTag(attribute.contextAsType(2, ListTag.class), with -> new ElementTag(EscapeTagUtil.unEscape(with), true)));
                    attribute.fulfill(1);
                }
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[translate=" + FormattedTextHelper.escape(translateMap.savable()) + ']', true);
        });

        // <--[tag]
        // @attribute <&score[<name>|<objective>(|<value>)]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a special chat code that displays a scoreboard entry. Input is an escaped list of:
        // Name of the relevant entity, name of the objective, then optionally a value (if unspecified, will use current scoreboard value).
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates a player's scoreboard objective value using a score formatting tag.
        // - narrate "Your kills score: <&score[<player.name>|kills]>"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&score", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            ListTag scoreList = attribute.paramAsType(ListTag.class);
            if (scoreList.size() < 2) {
                return null;
            }
            String name = FormattedTextHelper.escape(EscapeTagUtil.unEscape(scoreList.get(0)));
            String objective = FormattedTextHelper.escape(EscapeTagUtil.unEscape(scoreList.get(1)));
            String value = scoreList.size() >= 3 ? FormattedTextHelper.escape(EscapeTagUtil.unEscape(scoreList.get(2))) : "";
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[score=" + name + ";" + objective + ";" + value + "]", true);
        });

        // <--[tag]
        // @attribute <&color[<color>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that makes the following text be the specified color.
        // Color can be a color name, color code, hex, or ColorTag... that is: "&color[gold]", "&color[6]", and "&color[#AABB00]" are all valid.
        // The ColorTag input option can be used for dynamic color effects, such as automatic rainbows.
        //
        // @example
        // # Narrates a message using a custom hex color code.
        // - narrate "<&color[#FF5500]>Custom orange text!"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&color", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            String colorName = attribute.getParam();
            String colorOut = null;
            if (colorName.length() == 1) {
                LegacyColor color = LegacyColor.legacyFromChar(colorName.charAt(0));
                if (color != null) {
                    colorOut = color.toString();
                }
            }
            else if (colorName.length() == 7 && colorName.startsWith("#")) {
                colorOut = FormattedTextHelper.stringifyRGBSpigot(colorName.substring(1));
            }
            else if (colorName.startsWith("co@") || colorName.lastIndexOf(',') > colorName.indexOf(',')) {
                ColorTag color = ColorTag.valueOf(colorName, attribute.context);
                if (color == null) {
                    if (TagManager.isStaticParsing) {
                        return null;
                    }
                }
                else {
                    String hex = Integer.toHexString(color.asRGB());
                    colorOut = FormattedTextHelper.stringifyRGBSpigot(hex);
                }
            }
            if (colorOut == null) {
                NamedTextColor color = NamedTextColor.NAMES.value(CoreUtilities.toLowerCase(colorName));
                if (color == null) {
                    attribute.echoError("Color '" + colorName + "' doesn't exist (for tag &color[...]).");
                    return null;
                }
                colorOut = LegacyColor.fromModern(color).toString();
            }
            return new ElementTag(colorOut, true);
        });

        // <--[tag]
        // @attribute <&shadow_color[<color>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that applies a shadow color to the following text.
        // Color can be a color name, hex code (with optional alpha), or ColorTag... that is: "&shadow_color[red]", "&shadow_color[#AABB00]", "&shadow_color[#AABB00FF]", and "&shadow_color[<color[255,128,0,100]>]" are all valid.
        // When the input doesn't give an alpha, it defaults to 0x64 (~39% opacity).
        // Like a color code, this applies to everything that follows it. Use <@link tag ElementTag.shadow_color> to shadow just one piece of text.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Apply a solid red shadow to the following text.
        // - narrate "<&shadow_color[#FF0000]>This text has a red shadow"
        // @example
        // # Apply a semi-transparent green shadow to the following text.
        // - narrate "<&shadow_color[#00FF0080]>This text has a semi-transparent green shadow"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, ColorTag.class, "&shadow_color", (attribute, color) -> {
            return new ElementTag(FormattedTextHelper.shadowColorCode(color), true);
        });

        // <--[tag]
        // @attribute <&head[<head>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that displays a player head in text, as the vanilla 'player_head' object component (requires Minecraft 1.21.9+).
        // The input can be any of:
        // - A player's name, eg "Notch" - the client looks the skin up itself.
        // - A player's UUID, or a PlayerTag directly (the "p@" prefix is accepted and stripped).
        // - A texture path, eg "entity/player/wide/steve" - recognized by containing a "/".
        // - A skin blob as "<value>;<signature>", or just the base64 value on its own.
        // Defaults to "entity/player/wide/steve" when given no input, or input it can't make sense of - a name must be at most 16 characters, and a skin blob must be valid base64 skin data.
        // Prefix the input with "!" to drop the outer (hat) layer.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Display the current player's head inline in chat.
        // - narrate "<&head[<player>]>that's you"
        // @example
        // # Display a named player's head inline in chat.
        // - narrate "<&head[Notch]>Notch's head"
        // @example
        // # Display a head from a resource pack texture path.
        // - narrate "<&head[entity/player/wide/steve]>Steve's head"
        // @example
        // # Display a head without the outer hat layer.
        // - narrate "<&head[!entity/player/wide/alex]>Alex's head without the outer layer"
        // @example
        // # Display a head from a stored skin value and signature.
        // - define skin_value <player.skin_blob.before[;]>
        // - define skin_signature <player.skin_blob.after[;]>
        // - narrate "<&head[<[skin_value]>;<[skin_signature]>]>a head from a stored skin"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&head", (attribute) -> {
            String input = attribute.hasParam() ? attribute.getParam() : DEFAULT_HEAD;
            boolean outerLayer = !input.startsWith("!");
            if (!outerLayer) {
                input = input.substring(1);
            }

            if (input.startsWith("p@")) {
                input = input.substring(2);
            }

            if (input.isEmpty()) {
                input = DEFAULT_HEAD;
            }

            String type;
            try {
                UUID.fromString(input);
                type = "uuid";
            }
            catch (IllegalArgumentException ex) {
                if (input.indexOf(';') >= 0) {
                    String[] blob = input.split(";", 2);
                    boolean valid = blob.length == 2 && baseEncoder(blob[0]) && !blob[1].isEmpty() && !blob[1].equalsIgnoreCase("null") && blob[1].length() <= MAX_HEAD_PART;
                    if (valid) {
                        type = "skin_blob";
                        input = blob[0] + '' + blob[1];
                    }
                    else {
                        input = rejectHeadInput(attribute, input);
                        type = "texture";
                    }
                }
                else if (baseEncoder(input) && input.length() <= MAX_HEAD_PART) {
                    type = "skin_blob";
                    input = input + '';
                }
                else if (input.indexOf('/') >= 0) {
                    if (parseableAsTexture(input)) {
                        type = "texture";
                    }
                    else {
                        input = rejectHeadInput(attribute, input);
                        type = "texture";
                    }
                }
                else if (looksLikePlayerName(input)) {
                    type = "name";
                }
                else {
                    input = rejectHeadInput(attribute, input);
                    type = "texture";
                }
            }

            String innard = type + "," + input + "," + outerLayer;
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[head=" + FormattedTextHelper.escape(innard) + "]", true);
        });

        // <--[tag]
        // @attribute <&sprite[(<atlas>:)<sprite>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that displays a texture atlas sprite in text, as the vanilla 'atlas_sprite' object component (requires Minecraft 1.21.9+).
        // Give just a sprite key to use the default "minecraft:blocks" atlas, or "<atlas>:<sprite>" to name the atlas as well.
        // The atlas is always written with its namespace ("minecraft:items"), and the sprite may carry its own namespace after it,
        // so "minecraft:items:mypack:item/ruby" is the sprite "mypack:item/ruby" in the "minecraft:items" atlas.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Display a block sprite from the default blocks atlas.
        // - narrate "<&sprite[block/stone]>that's stone"
        // @example
        // # Display an item sprite by specifying the items atlas.
        // - narrate "<&sprite[minecraft:items:item/apple]>that's an apple"
        // @example
        // # Display a custom resource pack sprite from the items atlas.
        // - narrate "<&sprite[minecraft:items:mypack:item/ruby]>that's a ruby from a resource pack"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, ElementTag.class, "&sprite", (attribute, spriteElement) -> {
            String input = spriteElement.asString();
            String atlas = SpriteObjectContents.DEFAULT_ATLAS.asString();
            String sprite = input;
            int firstColon = input.indexOf(':');
            int secondColon = firstColon == -1 ? -1 : input.indexOf(':', firstColon + 1);
            if (secondColon != -1) {
                int split = input.indexOf(':', secondColon + 1) == -1 ? input.lastIndexOf(':') : secondColon;
                atlas = input.substring(0, split);
                sprite = input.substring(split + 1);
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[sprite=" + FormattedTextHelper.escape(atlas) + "|" + FormattedTextHelper.escape(sprite) + "]", true);
        });

        // <--[tag]
        // @attribute <&gradient[from=<color>;to=<color>;(style={RGB}/HSB)]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that makes the following text be the specified color.
        // Input works equivalently to <@link tag ElementTag.color_gradient>, return to that tag for more documentation detail and input examples.
        // The gradient runs from whatever text is after this gradient, until the next color tag (0-9, a-f, 'r' reset, or an RGB code. Does not get stop at formatting codes, they will be included in the gradient).
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Apply a black-to-white color gradient until the next color code.
        // - narrate "<&gradient[from=black;to=white]>these are the shades of gray <white>that solidifies to pure white"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, MapTag.class, "&gradient", (attribute, inputMap) -> {
            ColorTag fromColor = inputMap.getRequiredObjectAs("from", ColorTag.class, attribute);
            ColorTag toColor = inputMap.getRequiredObjectAs("to", ColorTag.class, attribute);
            ElementTag style = inputMap.getElement("style", "RGB");
            if (fromColor == null || toColor == null) {
                return null;
            }
            if (!style.matchesEnum(PaperElementExtensions.GradientStyle.class)) {
                attribute.echoError("Invalid gradient style '" + style + "'");
                return null;
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[gradient=" + fromColor + ";" + toColor + ";" + style + "]", true);
        });

        // <--[tag]
        // @attribute <&shadow_gradient[from=<color>;to=<color>;(style={RGB}/HSB)]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that applies a gradient shadow effect to the following text.
        // Works similarly to <@link tag &gradient> but applies the gradient to the text shadow instead of the text color.
        // The gradient runs from whatever text is after this tag, until the next color tag (0-9, a-f, 'r' reset, or an RGB code).
        // Supports RGB (default) or HSB color interpolation styles.
        // The ColorTag input supports full RGBA for transparency control throughout the gradient.
        // A color that doesn't give an alpha gets 0x64 (~39% opacity), matching <@link tag &shadow_color>.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Apply a black-to-white shadow gradient to the following text.
        // - narrate "<&shadow_gradient[from=black;to=white]>gradient shadow from black to white"
        // @example
        // # Apply a red-to-blue HSB shadow gradient with varying transparency.
        // - narrate "<&shadow_gradient[from=<color[255,0,0,100]>;to=<color[0,0,255,200]>;style=HSB]>red to blue shadow with varying transparency"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, MapTag.class, "&shadow_gradient", (attribute, inputMap) -> {
            ColorTag fromColor = inputMap.getRequiredObjectAs("from", ColorTag.class, attribute);
            ColorTag toColor = inputMap.getRequiredObjectAs("to", ColorTag.class, attribute);
            ElementTag style = inputMap.getElement("style", "RGB");
            if (fromColor == null || toColor == null) {
                return null;
            }
            if (!style.matchesEnum(PaperElementExtensions.GradientStyle.class)) {
                attribute.echoError("Invalid gradient style '" + style + "'");
                return null;
            }
            fromColor = FormattedTextHelper.withShadowAlpha(fromColor);
            toColor = FormattedTextHelper.withShadowAlpha(toColor);
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[sdw_gradient=" + fromColor + ";" + toColor + ";" + style + "]", true);
        });

        // <--[tag]
        // @attribute <&dual_gradient[from=<color>;to=<color>;s_from=<color>;s_to=<color>;(style={RGB}/HSB)]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that applies both a text color gradient and a shadow color gradient simultaneously.
        // Combines <@link tag &gradient> and <@link tag &shadow_gradient> effects in one tag.
        // "from" and "to" define the text color gradient, "s_from" and "s_to" define the shadow color gradient.
        // The gradient runs from whatever text is after this tag, until the next color tag (0-9, a-f, 'r' reset, or an RGB code).
        // Supports RGB (default) or HSB color interpolation styles.
        // All ColorTag inputs support full RGBA for transparency control.
        // A shadow color that doesn't give an alpha gets 0x64 (~39% opacity), matching <@link tag &shadow_color>.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        // @example
        // # Apply a red-to-blue text gradient and black-to-white shadow gradient simultaneously.
        // - narrate "<&dual_gradient[from=red;to=blue;s_from=black;s_to=white]>dual gradient text with shadow"
        // @example
        // # Apply an HSB dual gradient with semi-transparent shadow colors.
        // - narrate "<&dual_gradient[from=<color[255,0,0]>;to=<color[0,0,255]>;s_from=<color[0,0,0,100]>;s_to=<color[255,255,255,200]>;style=HSB]>complex dual gradient with transparency"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, MapTag.class, "&dual_gradient", (attribute, inputMap) -> {
            ColorTag fromColor = inputMap.getRequiredObjectAs("from", ColorTag.class, attribute);
            ColorTag toColor = inputMap.getRequiredObjectAs("to", ColorTag.class, attribute);
            ColorTag sFrom = inputMap.getRequiredObjectAs("s_from", ColorTag.class, attribute);
            ColorTag sTo = inputMap.getRequiredObjectAs("s_to", ColorTag.class, attribute);
            ElementTag style = inputMap.getElement("style", "RGB");

            if (fromColor == null || toColor == null || sFrom == null || sTo == null) {
                return null;
            }
            if (!style.matchesEnum(PaperElementExtensions.GradientStyle.class)) {
                attribute.echoError("Invalid gradient style '" + style + "'");
                return null;
            }
            sFrom = FormattedTextHelper.withShadowAlpha(sFrom);
            sTo = FormattedTextHelper.withShadowAlpha(sTo);
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[dual_gradient=" + fromColor + ";" + toColor + ";" + sFrom + ";" + sTo + ";" + style + "]", true);
        });

        // <--[tag]
        // @attribute <&font[<font>]>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that makes the following text display with the specified font.
        // The default font is "minecraft:default".
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates text using the Minecraft enchanting table font.
        // - narrate "<&font[minecraft:alt]>Enchanted runes"
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&font", (attribute) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[font=" + attribute.getParam() + "]", true);
        });

        // <--[tag]
        // @attribute <&optimize>
        // @returns ElementTag
        // @Plugin Paper
        // @description
        // Returns a chat code that tells the formatted text parser to try to produce mininalist JSON text.
        // This is useful in particular for very long text or where text is being sent rapidly/repeatedly.
        // It is not needed in most normal messages.
        // It will produce incompatibility issues if used in items or other locations where raw JSON matching is required.
        // Note that this is a magic Denizen tool - refer to <@link language Denizen Text Formatting>.
        //
        // @example
        // # Narrates a message using the optimize formatting tag for minimalist JSON.
        // - narrate "<&optimize>This message uses minimalist JSON formatting."
        // -->
        TagManager.registerStaticTagBaseHandler(ElementTag.class, "&optimize", (attribute) -> {
            return new ElementTag(FormattedTextHelper.LEGACY_SECTION + "[optimize=true]", true);
        });
    }

    public static final String DEFAULT_HEAD = "entity/player/wide/steve";

    public static final int MAX_HEAD_PART = 32767;

    private static boolean looksLikePlayerName(String input) {
        if (input.length() > 16) {
            return false;
        }
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < ' ' || c == FormattedTextHelper.LEGACY_SECTION || c == '[' || c == ']' || c == '@') {
                return false;
            }
        }
        return true;
    }

    private static boolean parseableAsTexture(String input) {
        if (input.length() > MAX_HEAD_PART) {
            return false;
        }
        try {
            Key.key(input);
            return true;
        }
        catch (RuntimeException ex) {
            return false;
        }
    }

    private static String rejectHeadInput(Attribute attribute, String input) {
        String shown = input.length() > 48 ? input.substring(0, 48) + "..." : input;
        attribute.echoError("Input '" + shown + "' (length " + input.length() + ") isn't a player name, UUID, texture path, or skin blob (for tag &head[...]), so the default head is used instead."
                + " Note that a head built from oversized input cannot be sent to a client, which would disconnect anyone who saw it.");
        return DEFAULT_HEAD;
    }

    private static boolean baseEncoder(String input) {
        try {
            byte[] decoded = Base64.getDecoder().decode(input);
            String decodedStr = new String(decoded, StandardCharsets.UTF_8);
            return decodedStr.contains("\"textures\"");
        }
        catch (IllegalArgumentException ex) {
            return false;
        }
    }
}