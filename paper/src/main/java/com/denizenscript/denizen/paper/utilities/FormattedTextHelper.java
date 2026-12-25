package com.denizenscript.denizen.paper.utilities;

import com.denizenscript.denizen.paper.properties.PaperElementExtensions;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.core.ColorTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.utilities.AsciiMatcher;
import com.denizenscript.denizencore.utilities.CoreConfiguration;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.*;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.*;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import net.kyori.adventure.text.object.SpriteObjectContents;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class FormattedTextHelper {

    // <--[language]
    // @name Denizen Text Formatting
    // @group Denizen Magic
    // @description
    // Denizen provides a variety of special chat format options like "on_hover" and "on_click".
    // These options exist within Denizen and do not appear in the historical Minecraft legacy chat format that most plugins and systems read.
    // That legacy system has 16 colors (0-9, A-F) and a few toggleable formats (bold, italic, etc). It does not contain anything that needs more than just an on/off.
    //
    // Modern Minecraft, however, supports a JSON based "raw" message format that can do click events, hover events, full RGB colors, etc.
    //
    // Denizen therefore has its own internal system that works like the legacy format system, but also supports the new options normally only available as 'raw JSON'.
    //
    // Because it is entirely processed within Denizen, these options only work within Denizen, when performing actions that support raw JSON input.
    // This magic tool exists to let you write messages without having to write the messy JSON.
    //
    // Be aware that many inputs do not support raw JSON, and as such are limited only the historical Minecraft legacy format.
    // Also be aware that click events, hover events, etc. are exclusively limited to the chat bar and the pages of books, as you cannot mouse over anything else.
    //
    // Also note that RGB colors use a legacy hex format that works in places supporting Denizen's or Paper's legacy parser, but not vanilla legacy formatting.
    //
    // Paper's Adventure component APIs allow Denizen to support advanced text formatting across most text inputs.
    // -->

    public static AsciiMatcher needsEscapeMatcher = new AsciiMatcher("&;[]");
    public static final char LEGACY_SECTION = LegacyComponentSerializer.SECTION_CHAR;

    private static final Key CLICKABLE_KEY = Key.key("denizen", "clickable");
    private static final String CLICKABLE_COMMAND_PREFIX = "/denizenclickable ";
    private static final int CLICKABLE_MAX_LENGTH = 256;

    private static ClickEvent runCommandClick(String command) {
        if (command.length() > CLICKABLE_COMMAND_PREFIX.length() && command.regionMatches(true, 0, CLICKABLE_COMMAND_PREFIX, 0, CLICKABLE_COMMAND_PREFIX.length())) {
            byte[] args = command.substring(CLICKABLE_COMMAND_PREFIX.length()).getBytes(StandardCharsets.UTF_8);
            return ClickEvent.custom(CLICKABLE_KEY, BinaryTagHolder.binaryTagHolder('"' + HexFormat.of().formatHex(args) + '"'));
        }
        return ClickEvent.runCommand(command);
    }

    private static ClickEvent customClick(String value) {
        int space = value.indexOf(' ');
        String id = CoreUtilities.toLowerCase(space == -1 ? value : value.substring(0, space));
        if (!Key.parseable(id)) {
            Debug.echoError("Invalid CUSTOM click id: '" + id + "'.");
            return null;
        }
        return ClickEvent.custom(Key.key(id), BinaryTagHolder.binaryTagHolder(snbtString(space == -1 ? "" : value.substring(space + 1))));
    }

    private static String snbtString(String text) {
        StringBuilder builder = new StringBuilder(text.length() + 2).append('"');
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '\\' -> builder.append("\\\\");
                case '"' -> builder.append("\\\"");
                case '\b' -> builder.append("\\b");
                case '\t' -> builder.append("\\t");
                case '\n' -> builder.append("\\n");
                case '\f' -> builder.append("\\f");
                case '\r' -> builder.append("\\r");
                default -> {
                    if (c < ' ') {
                        builder.append("\\x").append(HEX_LOWER[c >> 4]).append(HEX_LOWER[c & 15]);
                    }
                    else {
                        builder.append(c);
                    }
                }
            }
        }
        return builder.append('"').toString();
    }

    public static String snbtStringValue(String snbt) {
        int last = snbt.length() - 1;
        if (last < 1 || (snbt.charAt(0) != '"' && snbt.charAt(0) != '\'') || snbt.charAt(last) != snbt.charAt(0)) {
            return null;
        }
        StringBuilder builder = new StringBuilder(last);
        for (int i = 1; i < last; i++) {
            char c = snbt.charAt(i);
            if (c != '\\' || i + 1 >= last) {
                builder.append(c);
                continue;
            }
            char escape = snbt.charAt(++i);
            int digits = switch (escape) {
                case 'x' -> 2;
                case 'u' -> 4;
                case 'U' -> 8;
                default -> 0;
            };
            if (digits > 0) {
                if (i + digits >= last) {
                    return null;
                }
                try {
                    builder.appendCodePoint(Integer.parseInt(snbt, i + 1, i + 1 + digits, 16));
                }
                catch (IllegalArgumentException ex) {
                    return null;
                }
                i += digits;
                continue;
            }
            builder.append(switch (escape) {
                case 'b' -> '\b';
                case 's' -> ' ';
                case 't' -> '\t';
                case 'n' -> '\n';
                case 'f' -> '\f';
                case 'r' -> '\r';
                default -> escape;
            });
        }
        return builder.toString();
    }

    public static String clickableArgs(Key key, BinaryTagHolder payload) {
        if (payload == null || !CLICKABLE_KEY.namespace().equals(key.namespace()) || !CLICKABLE_KEY.value().equals(key.value())) {
            return null;
        }
        String snbt = payload.string();
        StringBuilder hex = new StringBuilder(snbt.length());
        for (int i = 0; i < snbt.length(); i++) {
            char c = snbt.charAt(i);
            if (c != '"' && c != '\'' && c != '\\') {
                hex.append(c);
            }
        }
        String args;
        try {
            args = new String(HexFormat.of().parseHex(hex), StandardCharsets.UTF_8);
        }
        catch (IllegalArgumentException ex) {
            return null;
        }
        if (args.isEmpty() || args.length() > CLICKABLE_MAX_LENGTH) {
            return null;
        }
        for (int i = 0; i < args.length(); i++) {
            char c = args.charAt(i);
            if (c < ' ' || c == 127 || c == LEGACY_SECTION) {
                return null;
            }
        }
        return args;
    }

    public enum LegacyColor {
        BLACK('0', NamedTextColor.BLACK),
        DARK_BLUE('1', NamedTextColor.DARK_BLUE),
        DARK_GREEN('2', NamedTextColor.DARK_GREEN),
        DARK_AQUA('3', NamedTextColor.DARK_AQUA),
        DARK_RED('4', NamedTextColor.DARK_RED),
        DARK_PURPLE('5', NamedTextColor.DARK_PURPLE),
        GOLD('6', NamedTextColor.GOLD),
        GRAY('7', NamedTextColor.GRAY),
        DARK_GRAY('8', NamedTextColor.DARK_GRAY),
        BLUE('9', NamedTextColor.BLUE),
        GREEN('a', NamedTextColor.GREEN),
        AQUA('b', NamedTextColor.AQUA),
        RED('c', NamedTextColor.RED),
        LIGHT_PURPLE('d', NamedTextColor.LIGHT_PURPLE),
        YELLOW('e', NamedTextColor.YELLOW),
        WHITE('f', NamedTextColor.WHITE);

        public final char colorChar;
        public final String colorString;
        public final NamedTextColor color;

        LegacyColor(char colorChar, NamedTextColor color) {
            this.colorChar = colorChar;
            this.colorString = new String(new char[]{LEGACY_SECTION, colorChar});
            this.color = color;
        }

        @Override
        public String toString() {
            return colorString;
        }

        private static int calculateIndex(char colorChar) {
            if (colorChar >= '0' && colorChar <= '9') {
                return colorChar - '0';
            }
            else if (colorChar >= 'a' && colorChar <= 'f') {
                return colorChar - 'a' + 10;
            }
            else {
                return -1;
            }
        }

        public static NamedTextColor fromChar(char colorChar) {
            int index = calculateIndex(colorChar);
            return index != -1 ? FROM_LEGACY[index].color : null;
        }

        public static LegacyColor legacyFromChar(char colorChar) {
            int index = calculateIndex(colorChar);
            return index != -1 ? FROM_LEGACY[index] : null;
        }

        public static LegacyColor fromModern(NamedTextColor textColor) {
            return TO_LEGACY.get(textColor);
        }

        private static final Map<NamedTextColor, LegacyColor> TO_LEGACY = new IdentityHashMap<>(16);
        private static final LegacyColor[] FROM_LEGACY = new LegacyColor[16];

        static {
            for (LegacyColor legacyColor : values()) {
                TO_LEGACY.put(legacyColor.color, legacyColor);
                FROM_LEGACY[calculateIndex(legacyColor.colorChar)] = legacyColor;
            }
        }
    }

    public enum LegacyFormatting {
        BOLD('l'),
        ITALIC('o'),
        STRIKETHROUGH('m'),
        UNDERLINE('n'),
        OBFUSCATED('k'),
        RESET('r');

        public final String formatString;

        LegacyFormatting(char formatChar) {
            this.formatString = new String(new char[]{LEGACY_SECTION, formatChar});
        }

        @Override
        public String toString() {
            return formatString;
        }
    }

    public static String escape(String input) {
        if (needsEscapeMatcher.containsAnyMatch(input)) {
            input = input.replace("&", "&amp").replace(";", "&sc").replace("[", "&lb").replace("]", "&rb").replace("\n", "&nl");
        }
        return input.replace(String.valueOf(LEGACY_SECTION), "&ss");
    }


    public static String unescape(String input) {
        if (input.indexOf('&') != -1) {
            return input.replace("&sc", ";").replace("&lb", "[").replace("&rb", "]").replace("&nl", "\n").replace("&ss", String.valueOf(LEGACY_SECTION)).replace("&amp", "&");
        }
        return input;
    }

    private static String clickEventValue(ClickEvent click) {
        ClickEvent.Payload payload = click.payload();
        if (payload instanceof ClickEvent.Payload.Text textPayload) {
            return textPayload.value();
        }
        else if (click.action() == ClickEvent.Action.CHANGE_PAGE && payload instanceof ClickEvent.Payload.Int intPayload) {
            return String.valueOf(intPayload.integer());
        }
        else {
            return String.valueOf(payload);
        }
    }

    public static boolean hasRootFormat(Component component) {
        if (component == null) {
            return false;
        }
        if (component.hasStyling()) {
            return true;
        }
        if (!(component instanceof TextComponent textComponent)) {
            return false;
        }
        if (!textComponent.content().isEmpty()) {
            return false;
        }
        List<Component> children = component.children();
        if (children.isEmpty()) {
            return false;
        }
        return hasRootFormat(children.get(0));
    }

    public static String stringify(Component component) {
        if (component == null) {
            return null;
        }
        String output = stringifySub(component);
        if (hasRootFormat(component)) {
            output = RESET + output;
        }
        while (output.endsWith(RESET)) {
            output = output.substring(0, output.length() - RESET.length());
        }
        while (output.startsWith(POSSIBLE_RESET_PREFIX) && output.length() > 4 && colorCodeInvalidator.isMatch(output.charAt(3))) {
            output = output.substring(2);
        }
        return cleanRedundantCodes(output);
    }

    public static void appendRGBSpigot(StringBuilder builder, int rgb) {
        builder.append(LEGACY_SECTION).append('x');
        for (int shift = 20; shift >= 0; shift -= 4) {
            builder.append(LEGACY_SECTION).append(HEX_LOWER[(rgb >> shift) & 0xF]);
        }
    }

    public static String stringifyRGBSpigot(String hex) {
        StringBuilder hexBuilder = new StringBuilder(7);
        hexBuilder.append('x');
        for (int i = hex.length(); i < 6; i++) {
            hexBuilder.append('0');
        }
        hexBuilder.append(hex);
        hex = hexBuilder.toString();
        StringBuilder outColor = new StringBuilder();
        for (char c : hex.toCharArray()) {
            outColor.append(LEGACY_SECTION).append(c);
        }
        return outColor.toString();
    }

    public static String stringifySub(Component component) {
        return stringifySub(component, null);
    }

    public static String stringifyHead(PlayerHeadObjectContents head) {
        String type, value;
        if (head.id() != null) {
            type = "uuid";
            value = head.id().toString();
        }
        else if (head.texture() != null) {
            type = "texture";
            value = head.texture().asString();
        }
        else if (!head.profileProperties().isEmpty()) {
            PlayerHeadObjectContents.ProfileProperty property = head.profileProperties().get(0);
            for (PlayerHeadObjectContents.ProfileProperty other : head.profileProperties()) {
                if (other.name().equals("textures")) {
                    property = other;
                    break;
                }
            }
            type = "skin_blob";
            value = property.value() + '\u0001' + (property.signature() == null ? "" : property.signature());
        }
        else {
            type = "name";
            value = head.name() == null ? "" : head.name();
        }
        return type + "," + value + "," + head.hat();
    }

    public static String stringifySub(Component component, TextColor parentColor) {
        if (component == null) {
            return null;
        }

        StringBuilder builder = new StringBuilder(128);
        TextColor color = component.color();
        if (color == null) {
            color = parentColor;
        }
        if (color != null) {
            if (color instanceof NamedTextColor namedTextColor) {
                builder.append(LegacyColor.fromModern(namedTextColor));
            }
            else {
                builder.append(stringifyRGBSpigot(color.asHexString().substring(1)));
            }
        }
        ShadowColor shadow = component.shadowColor();
        if (shadow != null) {
            int argb = shadow.value();
            builder.append(LEGACY_SECTION).append("[shadow=#");
            appendHexByte(builder, argb >> 16);
            appendHexByte(builder, argb >> 8);
            appendHexByte(builder, argb);
            appendHexByte(builder, argb >> 24);
            builder.append(']');
        }
        if (component.hasDecoration(TextDecoration.BOLD)) {
            builder.append(LegacyFormatting.BOLD);
        }
        if (component.hasDecoration(TextDecoration.ITALIC)) {
            builder.append(LegacyFormatting.ITALIC);
        }
        if (component.hasDecoration(TextDecoration.STRIKETHROUGH)) {
            builder.append(LegacyFormatting.STRIKETHROUGH);
        }
        if (component.hasDecoration(TextDecoration.UNDERLINED)) {
            builder.append(LegacyFormatting.UNDERLINE);
        }
        if (component.hasDecoration(TextDecoration.OBFUSCATED)) {
            builder.append(LegacyFormatting.OBFUSCATED);
        }
        boolean hasFont = component.font() != null;
        if (hasFont) {
            builder.append(LEGACY_SECTION).append("[font=").append(component.font()).append("]");
        }
        boolean hasInsertion = component.insertion() != null;
        if (hasInsertion) {
            builder.append(LEGACY_SECTION).append("[insertion=").append(escape(component.insertion())).append("]");
        }
        boolean hasHover = component.hoverEvent() != null;
        if (hasHover) {
            HoverEvent<?> hover = component.hoverEvent();
            String hoverString = HoverFormatHelper.stringForHover(hover);
            if (hoverString != null) {
                builder.append(LEGACY_SECTION).append("[hover=").append(hover.action()).append(";").append(escape(hoverString)).append("]");
            }
            else {
                hasHover = false;
            }
        }
        boolean hasClick = component.clickEvent() != null;
        if (hasClick) {
            ClickEvent click = component.clickEvent();
            String clickableArgs = click.payload() instanceof ClickEvent.Payload.Custom custom ? clickableArgs(custom.key(), custom.nbt()) : null;
            if (clickableArgs != null) {
                builder.append(LEGACY_SECTION).append("[click=RUN_COMMAND;").append(escape(CLICKABLE_COMMAND_PREFIX + clickableArgs)).append("]");
            }
            else if (click.payload() instanceof ClickEvent.Payload.Custom custom) {
                String value = custom.key().asString();
                BinaryTagHolder nbt = custom.nbt();
                String text = nbt == null ? null : snbtStringValue(nbt.string());
                if (nbt != null && (text == null || !text.isEmpty())) {
                    value += " " + (text == null ? nbt.string() : text);
                }
                builder.append(LEGACY_SECTION).append("[click=CUSTOM;").append(escape(value)).append("]");
            }
            else {
                // TODO modern click events
                builder.append(LEGACY_SECTION).append("[click=").append(click.action().name()).append(";").append(escape(clickEventValue(click))).append("]");
            }
        }
        if (component instanceof TextComponent textComponent) {
            builder.append(textComponent.content());
        }
        else if (component instanceof TranslatableComponent translatableComponent) {
            MapTag map = new MapTag();
            map.putObject("key", new ElementTag(translatableComponent.key(), true));
            if (translatableComponent.fallback() != null) {
                map.putObject("fallback", new ElementTag(translatableComponent.fallback(), true));
            }
            if (!translatableComponent.arguments().isEmpty()) {
                map.putObject("with", new ListTag(translatableComponent.arguments(), argument -> new ElementTag(stringifySub(argument.asComponent()), true)));
            }
            builder.append(LEGACY_SECTION).append("[translate=").append(escape(map.savable())).append(']');
        }
        else if (component instanceof SelectorComponent) {
            // TODO separator
            builder.append(LEGACY_SECTION).append("[selector=").append(escape(((SelectorComponent) component).pattern())).append("]");
        }
        else if (component instanceof KeybindComponent) {
            builder.append(LEGACY_SECTION).append("[keybind=").append(escape(((KeybindComponent) component).keybind())).append("]");
        }
        else if (component instanceof ScoreComponent) {
            // TODO value is deprecated
            builder.append(LEGACY_SECTION).append("[score=").append(escape(((ScoreComponent) component).name()))
                    .append(";").append(escape(((ScoreComponent) component).objective()))
                    .append(";").append(escape(((ScoreComponent) component).value())).append("]");
        }
        else if (component instanceof ObjectComponent objectComponent) {
            ObjectContents contents = objectComponent.contents();
            if (contents instanceof PlayerHeadObjectContents head) {
                builder.append(LEGACY_SECTION).append("[head=").append(escape(stringifyHead(head))).append(']');
            }
            else if (contents instanceof SpriteObjectContents sprite) {
                builder.append(LEGACY_SECTION).append("[sprite=").append(escape(sprite.atlas().asString())).append('|').append(escape(sprite.sprite().asString())).append(']');
            }
        }
        for (Component afterComponent : component.children()) {
            builder.append(stringifySub(afterComponent, color));
        }
        if (hasClick) {
            builder.append(LEGACY_SECTION + "[/click]");
        }
        if (hasHover) {
            builder.append(LEGACY_SECTION + "[/hover]");
        }
        if (hasInsertion) {
            builder.append(LEGACY_SECTION + "[/insertion]");
        }
        if (hasFont) {
            builder.append(LEGACY_SECTION + "[reset=font]");
        }
        builder.append(RESET);
        String output = builder.toString();
        return cleanRedundantCodes(output);
    }

    public static final String RESET = LegacyFormatting.RESET.toString(), POSSIBLE_RESET_PREFIX = RESET + LEGACY_SECTION;

    private static void copyDecoration(TextDecoration decoration, StyleGetter origin, StyleSetter<?> destination, boolean optimize) {
        TextDecoration.State state = origin.decoration(decoration);
        if (state == TextDecoration.State.NOT_SET) {
            return;
        }
        if (optimize && state == TextDecoration.State.FALSE) {
            return;
        }
        destination.decoration(decoration, state);
    }

    public static TextComponent.Builder copyFormatToNewText(TextComponent.Builder last, boolean minimize) {
        TextComponent.Builder toRet = Component.text();
        Component lastBuilt = last.build();
        copyDecoration(TextDecoration.OBFUSCATED, lastBuilt, toRet, minimize);
        copyDecoration(TextDecoration.BOLD, lastBuilt, toRet, minimize);
        copyDecoration(TextDecoration.STRIKETHROUGH, lastBuilt, toRet, minimize);
        copyDecoration(TextDecoration.UNDERLINED, lastBuilt, toRet, minimize);
        copyDecoration(TextDecoration.ITALIC, lastBuilt, toRet, minimize);
        toRet.color(lastBuilt.color());
        toRet.shadowColor(lastBuilt.shadowColor());
        return toRet;
    }

    public static Component parse(String str, TextColor baseColor) {
        if (str == null) {
            return null;
        }
        return parse(str, baseColor, true);
    }

    public static int findNextNormalColorSymbol(String base, int startAt) {
        while (true) {
            int next = base.indexOf(LEGACY_SECTION, startAt);
            if (next == -1 || next + 1 >= base.length()) {
                return -1;
            }
            char after = base.charAt(next + 1);
            if (colorCodeInvalidator.isMatch(after)) {
                return next;
            }
            startAt = next + 1;
        }
    }

    public static int findEndIndexFor(String base, String startSymbol, String endSymbol, int startAt) {
        int layers = 1;
        while (true) {
            int next = base.indexOf(LEGACY_SECTION, startAt);
            if (next == -1) {
                return -1;
            }
            if (next + endSymbol.length() >= base.length()) {
                return -1;
            }
            if (base.startsWith(startSymbol, next + 1)) {
                layers++;
            }
            else if (base.startsWith(endSymbol, next + 1)) {
                layers--;
                if (layers == 0) {
                    return next;
                }
            }
            startAt = next + 1;
        }
    }

    public static int findEndIndexFor(String base, String type, int startAt) {
        return findEndIndexFor(base, "[" + type + "=", "[/" + type + "]", startAt);
    }

    public static String HEX = "0123456789abcdefABCDEF";

    public static AsciiMatcher allowedCharCodes = new AsciiMatcher(HEX + "klmnorxKLMNORX[");

    public static AsciiMatcher hexMatcher = new AsciiMatcher(HEX);

    public static AsciiMatcher colorCodesOrReset = new AsciiMatcher(HEX + "rR"); // Any color code that can be invalidated

    public static AsciiMatcher colorCodeInvalidator = new AsciiMatcher(HEX + "rRxX"); // Any code that can invalidate the colors above

    public static final Set<String> CONTENT_CODES = Set.of("head", "sprite", "translate", "score", "keybind", "selector");

    public static boolean isContentCode(String block) {
        int equals = block.indexOf('=');
        if (equals <= 2) {
            return false;
        }
        return CONTENT_CODES.contains(CoreUtilities.toLowerCase(block.substring(2, equals)));
    }

    public static final char[] HEX_LOWER = "0123456789abcdef".toCharArray();

    public static final String SHADOW_RESET = "[reset=shadow]";

    public static final int DEFAULT_SHADOW_ALPHA = 0x64;

    public static void appendHexByte(StringBuilder builder, int value) {
        builder.append(HEX_LOWER[(value >> 4) & 0xF]).append(HEX_LOWER[value & 0xF]);
    }

    public static String shadowColorCode(ColorTag color) {
        StringBuilder result = new StringBuilder(20);
        result.append(LEGACY_SECTION).append("[shadow=#");
        appendHexByte(result, color.red);
        appendHexByte(result, color.green);
        appendHexByte(result, color.blue);
        appendHexByte(result, color.alphaSpecified ? color.alpha : DEFAULT_SHADOW_ALPHA);
        result.append(']');
        return result.toString();
    }

    public static ColorTag withShadowAlpha(ColorTag color) {
        if (color.alphaSpecified) {
            return color;
        }
        ColorTag result = new ColorTag(color);
        result.alpha = DEFAULT_SHADOW_ALPHA;
        result.alphaSpecified = true;
        return result;
    }

    public static String cleanRedundantCodes(String str) {
        int index = str.indexOf(LEGACY_SECTION);
        if (index == -1) {
            return str;
        }
        int start = 0;
        StringBuilder output = new StringBuilder(str.length());
        while (index != -1) {
            output.append(str, start, index);
            start = index;
            if (index + 1 >= str.length()) {
                break;
            }
            char symbol = str.charAt(index + 1);
            if (allowedCharCodes.isMatch(symbol)) {
                if (symbol == 'x' || symbol == 'X') { // Skip entire hex block
                    index = str.indexOf(LEGACY_SECTION, index + 14);
                    continue;
                }
                int nextIndex = str.indexOf(LEGACY_SECTION, index + 1);
                if (colorCodesOrReset.isMatch(symbol) && nextIndex == index + 2 && nextIndex + 1 < str.length()) {
                    char nextSymbol = str.charAt(nextIndex + 1);
                    if (colorCodeInvalidator.isMatch(nextSymbol)) {
                        start = index + 2; // Exclude from output the initial (redundant) color code
                        index = nextIndex;
                        continue;
                    }
                }
            }
            index = str.indexOf(LEGACY_SECTION, index + 1);
        }
        output.append(str, start, str.length());
        return output.toString();
    }

    public static final Style CLEAN_BASE_STYLE = Style.style()
            .decoration(TextDecoration.BOLD, false)
            .decoration(TextDecoration.ITALIC, false)
            .decoration(TextDecoration.STRIKETHROUGH, false)
            .decoration(TextDecoration.UNDERLINED, false)
            .decoration(TextDecoration.OBFUSCATED, false)
            .build();

    public static TextComponent.Builder getCleanRef() {
        return Component.text().style(CLEAN_BASE_STYLE);
    }

    public static String stripSimpleColors(String str) {
        str = CoreUtilities.clearNBSPs(str);
        if (str.contains("://")) {
            return null;
        }
        if (str.indexOf(LEGACY_SECTION) == -1) {
            return str;
        }
        str = cleanRedundantCodes(str);
        if (str.length() >= 512 || str.contains(LEGACY_SECTION + "[")) {
            return null;
        }
        StringBuilder output = new StringBuilder(str.length());
        int start = 0;
        int code = str.indexOf(LEGACY_SECTION);
        while (code != -1 && code + 1 < str.length()) {
            char c = str.charAt(code + 1);
            if ((c == 'x' || c == 'X') && code + 13 < str.length()) {
                if (isHexColorCode(str, code)) {
                    output.append(str, start, code);
                    code += 12;
                    start = code + 2;
                }
            }
            else if (allowedCharCodes.isMatch(c)) {
                output.append(str, start, code);
                start = code + 2;
            }
            code = str.indexOf(LEGACY_SECTION, code + 1);
        }
        return output.append(str, Math.min(start, str.length()), str.length()).toString();
    }

    private static boolean isHexColorCode(String str, int start) {
        for (int i = 1; i <= 6; i++) {
            if (str.charAt(start + i * 2) != LEGACY_SECTION || !hexMatcher.isMatch(str.charAt(start + 1 + i * 2))) {
                return false;
            }
        }
        return true;
    }

    public static Component parseSimpleColorsOnly(String str) {
        TextComponent.Builder root = Component.text();
        int firstChar = str.indexOf(LEGACY_SECTION);
        int lastStart = 0;
        if (firstChar > 0) {
            root.append(Component.text(str.substring(0, firstChar)));
            lastStart = firstChar;
        }
        TextComponent.Builder nextText = Component.text();
        while (firstChar != -1 && firstChar + 1 < str.length()) {
            char c = str.charAt(firstChar + 1);
            if (allowedCharCodes.isMatch(c)) {
                if (c == 'r' || c == 'R') {
                    nextText.content(str.substring(lastStart, firstChar));
                    if (!nextText.content().isEmpty()) {
                        root.append(nextText);
                    }
                    nextText = getCleanRef();
                    lastStart = firstChar + 2;
                }
                else if ((c == 'X' || c == 'x') && firstChar + 13 < str.length()) {
                    StringBuilder color = new StringBuilder(12);
                    color.append("#");
                    for (int i = 1; i <= 6; i++) {
                        if (str.charAt(firstChar + i * 2) != LEGACY_SECTION) {
                            color = null;
                            break;
                        }
                        char hexChar = str.charAt(firstChar + 1 + i * 2);
                        if (!hexMatcher.isMatch(hexChar)) {
                            color = null;
                            break;
                        }
                        color.append(hexChar);
                    }
                    if (color != null) {
                        nextText.content(str.substring(lastStart, firstChar));
                        if (!nextText.content().isEmpty()) {
                            root.append(nextText);
                        }
                        nextText = getCleanRef();
                        nextText.color(TextColor.fromHexString(CoreUtilities.toUpperCase(color.toString())));
                        firstChar += 12;
                        lastStart = firstChar + 2;
                    }
                }
                else if (colorCodesOrReset.isMatch(c)) {
                    nextText.content(str.substring(lastStart, firstChar));
                    if (!nextText.content().isEmpty()) {
                        root.append(nextText);
                    }
                    nextText = getCleanRef();
                    nextText.color(LegacyColor.fromChar(c));
                    lastStart = firstChar + 2;
                }
                else { // format code
                    nextText.content(str.substring(lastStart, firstChar));
                    if (!nextText.content().isEmpty()) {
                        root.append(nextText);
                    }
                    nextText = copyFormatToNewText(nextText, false);
                    switch (Character.toLowerCase(c)) {
                        case 'k' -> nextText.decoration(TextDecoration.OBFUSCATED, true);
                        case 'l' -> nextText.decoration(TextDecoration.BOLD, true);
                        case 'm' -> nextText.decoration(TextDecoration.STRIKETHROUGH, true);
                        case 'n' -> nextText.decoration(TextDecoration.UNDERLINED, true);
                        case 'o' -> nextText.decoration(TextDecoration.ITALIC, true);
                    }
                    lastStart = firstChar + 2;
                }
            }
            firstChar = str.indexOf(LEGACY_SECTION, firstChar + 1);
        }
        if (lastStart < str.length()) {
            nextText.content(str.substring(lastStart));
            root.append(nextText);
        }
        return root.build();
    }

    public static Component parse(String str, TextColor baseColor, boolean cleanBase) {
        if (str == null) {
            return null;
        }
        try {
            return parseInternal(str, baseColor, cleanBase, false);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
        return Component.text(str);
    }

    // TODO cleanup handling here?
    private static Component parseTranslatable(String str, TextColor baseColor, boolean optimize) {
        if (!str.startsWith("map@")) {
            List<String> innardParts = CoreUtilities.split(str, ';');
            String translation = unescape(innardParts.get(0));
            if (innardParts.size() == 1) {
                return Component.translatable(translation);
            }
            List<Component> args = new ArrayList<>(innardParts.size() - 1);
            for (int i = 1; i < innardParts.size(); i++) {
                args.add(parseInternal(unescape(innardParts.get(i)), baseColor, false, optimize));
            }
            return Component.translatable(translation, args);
        }
        MapTag map = MapTag.valueOf(unescape(str), CoreUtilities.noDebugContext);
        if (map == null) {
            return Component.text(str);
        }
        ElementTag translationKey = map.getElement("key");
        if (translationKey == null) {
            return Component.text(str);
        }
        ListTag withList = map.getObjectAs("with", ListTag.class, CoreUtilities.noDebugContext);
        List<Component> args;
        if (withList != null) {
            args = new ArrayList<>(withList.size());
            for (String with : withList) {
                args.add(parseInternal(with, baseColor, false, optimize));
            }
        }
        else {
            args = List.of();
        }
        ElementTag fallback = map.getElement("fallback");
        return Component.translatable(translationKey.asString(), fallback != null ? fallback.asString() : null, args, List.of());
    }

    public static Component parseInternal(String str, TextColor baseColor, boolean cleanBase, boolean optimize) {
        str = CoreUtilities.clearNBSPs(str);
        int firstChar = str.indexOf(LEGACY_SECTION);
        if (firstChar == -1) {
            if (str.contains("://")) {
                firstChar = 0;
            }
            else {
                // This is for compact with how Spigot does parsing of plaintext.
                return Component.textOfChildren(Component.text(str));
            }
        }
        str = cleanRedundantCodes(str);
        if (cleanBase && str.length() < 512) {
            if (!str.contains(LEGACY_SECTION + "[") && !str.contains("://")) {
                return parseSimpleColorsOnly(str);
            }
            // Ensure compact with certain weird vanilla translate strings.
            if (str.startsWith(LEGACY_SECTION + "[translate=") && str.indexOf(']') == str.length() - 1) {
                return parseTranslatable(str.substring("&[translate=".length(), str.length() - 1), baseColor, optimize);
            }
            if (str.length() > 3 && str.startsWith(LEGACY_SECTION + "") && hexMatcher.isMatch(str.charAt(1))
                    && str.startsWith(LEGACY_SECTION + "[translate=", 2) && str.indexOf(']') == str.length() - 1) { // eg "&6&[translate=block.minecraft.ominous_banner]"
                Component component = parseTranslatable(str.substring("&[translate=".length() + 2, str.length() - 1), baseColor, optimize);
                return component.color(LegacyColor.fromChar(str.charAt(1)));
            }
        }
        if (!optimize) {
            optimize = str.contains(LEGACY_SECTION + "[optimize=true]");
        }
        TextComponent.Builder root = Component.text();
        TextComponent.Builder base;
        if (cleanBase && !optimize) {
            base = getCleanRef();
            base.color(baseColor);
            if (firstChar > 0) {
                root.append(Component.text(str.substring(0, firstChar)));
            }
        }
        else {
            base = Component.text();
            base.content(str.substring(0, firstChar));
        }
        str = str.substring(firstChar);
        char[] chars = str.toCharArray();
        int started = 0;
        TextComponent.Builder nextText = Component.text();
        TextComponent.Builder lastText;
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] == LEGACY_SECTION && i + 1 < chars.length) {
                char code = chars[i + 1];
                if (!allowedCharCodes.isMatch(code)) {
                    continue;
                }
                if (code == '[') {
                    int endBracket = str.indexOf(']', i + 2);
                    if (endBracket == -1) {
                        continue;
                    }
                    String innards = str.substring(i + 2, endBracket);
                    List<String> innardParts = CoreUtilities.split(innards, ';');
                    List<String> innardBase = CoreUtilities.split(innardParts.get(0), '=', 2);
                    innardParts.remove(0);
                    String innardType = CoreUtilities.toLowerCase(innardBase.get(0));
                    if (innardBase.size() == 2) {
                        nextText.content(nextText.content() + str.substring(started, i));
                        lastText = nextText;
                        nextText = copyFormatToNewText(lastText, optimize);
                        nextText.content("");
                        if (innardType.equals("score") && innardParts.size() == 2) {
                            // TODO value is no longer a thing?
                            ScoreComponent component = Component.score(unescape(innardBase.get(1)), unescape(innardParts.get(0)), unescape(innardParts.get(1)));
                            lastText.append(component);
                        }
                        else if (innardType.equals("keybind") && Utilities.matchesNamespacedKeyButCaseInsensitive(innardBase.get(1))) {
                            KeybindComponent component = Component.keybind(unescape(innardBase.get(1)));
                            lastText.append(component);
                        }
                        else if (innardType.equals("selector")) {
                            SelectorComponent component = Component.selector(unescape(innardBase.get(1)));
                            lastText.append(component);
                        }
                        else if (innardType.equals("shadow")) {
                            String hex = innardBase.get(1);
                            if (hex.startsWith("#")) {
                                hex = hex.substring(1);
                            }

                            try {
                                int finalColor;
                                if (hex.length() == 8) {
                                    finalColor = Integer.rotateRight(Integer.parseUnsignedInt(hex, 16), 8);
                                }
                                else {
                                    finalColor = (DEFAULT_SHADOW_ALPHA << 24) | (Integer.parseUnsignedInt(hex, 16) & 0xFFFFFF);
                                }
                                int endIndex = findEndIndexFor(str, "[shadow=", SHADOW_RESET, endBracket);
                                if (endIndex == -1) {
                                    nextText.shadowColor(ShadowColor.shadowColor(finalColor));
                                }
                                else {
                                    TextComponent.Builder shadowText = Component.text();
                                    shadowText.shadowColor(ShadowColor.shadowColor(finalColor));
                                    shadowText.append(parseInternal(str.substring(endBracket + 1, endIndex), baseColor, false, optimize));
                                    lastText.append(shadowText);
                                    endBracket = endIndex + "&[reset=shadow".length();
                                }
                            }
                            catch (NumberFormatException ex) {
                                Debug.echoError("Invalid shadow color hex format '" + hex + "'. Expected format: #RRGGBB or #RRGGBBAA.");
                            }
                        }
                        else if (innardType.equals("sdw_gradient") && innardParts.size() == 2) {
                            String from = innardBase.get(1), to = innardParts.get(0), style = innardParts.get(1);
                            ColorTag fromColor = ColorTag.valueOf(from, CoreUtilities.noDebugContext);
                            ColorTag toColor = ColorTag.valueOf(to, CoreUtilities.noDebugContext);
                            PaperElementExtensions.GradientStyle styleEnum = new ElementTag(style).asEnum(PaperElementExtensions.GradientStyle.class);

                            if (fromColor == null || toColor == null || styleEnum == null) {
                                if (CoreConfiguration.debugVerbose) {
                                    Debug.echoError("Invalid shadow gradient parameters in '" + innards + "'. Expected format: shadow_gradient[from=<color>;to=<color>;style=RGB/HSB].");
                                }
                            }
                            else {
                                int endIndex = findNextNormalColorSymbol(str, i + 1);
                                if (endIndex == -1) {
                                    endIndex = str.length();
                                }

                                String gradientText = doSdwGradient(str.substring(endBracket + 1, endIndex), fromColor, toColor, styleEnum);
                                lastText.append(parseInternal(gradientText, baseColor, false, optimize));
                                endBracket = endIndex - 1;
                            }
                        }
                        else if (innardType.equals("dual_gradient") && innardParts.size() == 4) {
                            String from = innardBase.get(1), to = innardParts.get(0), sFrom = innardParts.get(1), sTo = innardParts.get(2), style = innardParts.get(3);
                            ColorTag fromColor = ColorTag.valueOf(from, CoreUtilities.noDebugContext);
                            ColorTag toColor = ColorTag.valueOf(to, CoreUtilities.noDebugContext);
                            ColorTag shadowFrom = ColorTag.valueOf(sFrom, CoreUtilities.noDebugContext);
                            ColorTag shadowTo = ColorTag.valueOf(sTo, CoreUtilities.noDebugContext);
                            PaperElementExtensions.GradientStyle styleEnum = new ElementTag(style).asEnum(PaperElementExtensions.GradientStyle.class);
                            if (fromColor == null || toColor == null || shadowFrom == null || shadowTo == null || styleEnum == null) {
                                if (CoreConfiguration.debugVerbose) {
                                    Debug.echoError("Invalid dual gradient parameters in '" + innards + "'. Expected format: dual_gradient[from=<color>;to=<color>;s_from=<color>;s_to=<color>;style=RGB/HSB].");
                                }
                            }
                            else {
                                int endIndex = findNextNormalColorSymbol(str, i + 1);
                                if (endIndex == -1) {
                                    endIndex = str.length();
                                }

                                String gradientText = doDualGradient(str.substring(endBracket + 1, endIndex), fromColor, toColor, shadowFrom, shadowTo, styleEnum);

                                lastText.append(parseInternal(gradientText, baseColor, false, optimize));
                                endBracket = endIndex - 1;
                            }
                        }
                        else if (innardType.equals("head")) {
                            String[] parts = innardBase.get(1).split(",", 3);
                            try {
                                String value = unescape(parts[1]);
                                PlayerHeadObjectContents.Builder builder = ObjectContents.playerHead();
                                switch (parts[0]) {
                                    case "uuid" -> builder.id(UUID.fromString(value));
                                    case "texture" -> builder.texture(Key.key(value));
                                    case "skin_blob" -> {
                                        String[] blob = value.contains("\u0001") ? value.split("\u0001", 2) : value.split(" ", 2);
                                        String signature = (blob.length > 1 && !blob[1].isEmpty()) ? blob[1] : null;
                                        builder.profileProperty(PlayerHeadObjectContents.property("textures", blob[0], signature));
                                    }
                                    default -> builder.name(value);
                                }
                                builder.hat(Boolean.parseBoolean(parts[2]));
                                Component headComp = Component.object(objBuilder -> objBuilder.contents(builder.build()));
                                lastText.append(headComp);
                            }
                            catch (Exception ex) {
                                Debug.echoError("Failed to parse head tag: " + innardBase.get(1));
                            }
                        }
                        else if (innardType.equals("sprite")) {
                            String data = innardBase.get(1);
                            String atlasKey = null;
                            String spriteKey = data;
                            int pipe = data.indexOf('|');
                            if (pipe != -1) {
                                atlasKey = data.substring(0, pipe);
                                spriteKey = data.substring(pipe + 1);
                            }
                            try {
                                Key atlas = atlasKey == null ? SpriteObjectContents.DEFAULT_ATLAS : Key.key(CoreUtilities.toLowerCase(unescape(atlasKey)));
                                Component spriteComp = Component.object()
                                        .contents(ObjectContents.sprite(atlas, Key.key(CoreUtilities.toLowerCase(unescape(spriteKey)))))
                                        .build();
                                lastText.append(spriteComp);
                            }
                            catch (Exception ex) {
                                Debug.echoError("Error creating sprite: " + data);
                            }
                        }
                        else if (innardType.equals("translate")) {
                            lastText.append(parseTranslatable(innards.substring("translate=".length()), baseColor, optimize));
                        }
                        else if (innardType.equals("click") && innardParts.size() == 1) {
                            int endIndex = findEndIndexFor(str, "click", endBracket);
                            if (endIndex == -1) {
                                continue;
                            }

                            TextComponent.Builder clickableText = Component.text();
                            String actionStr = innardBase.size() > 1 ? innardBase.get(1) : "SUGGEST_COMMAND";
                            String clickValue = unescape(innardParts.get(0));
                            ClickEvent clickEvent = switch (actionStr.toUpperCase()) {
                                case "RUN_COMMAND" -> runCommandClick(clickValue);
                                case "OPEN_URL" -> ClickEvent.openUrl(clickValue);
                                case "OPEN_FILE" -> ClickEvent.openFile(clickValue);
                                case "COPY_TO_CLIPBOARD" -> ClickEvent.copyToClipboard(clickValue);
                                case "CUSTOM" -> customClick(clickValue);
                                case "CHANGE_PAGE" -> {
                                    try {
                                        yield ClickEvent.changePage(Integer.parseInt(clickValue));
                                    }
                                    catch (NumberFormatException ex) {
                                        Debug.echoError("Invalid CHANGE_PAGE number: '" + clickValue + "'.");
                                        yield null;
                                    }
                                }
                                default -> ClickEvent.suggestCommand(clickValue);
                            };

                            if (clickEvent != null) {
                                clickableText.clickEvent(clickEvent);
                            }
                            clickableText.append(parseInternal(str.substring(endBracket + 1, endIndex), baseColor, false, optimize));
                            lastText.append(clickableText);
                            endBracket = endIndex + "&[/click".length();
                        }
                        else if (innardType.equals("hover")) {
                            int endIndex = findEndIndexFor(str, "hover", endBracket);
                            if (endIndex == -1) {
                                continue;
                            }
                            TextComponent.Builder hoverableText = Component.text();
                            HoverEvent.Action<?> action = ElementTag.asEnum(HoverEvent.Action.class, innardBase.get(1));
                            HoverFormatHelper.processHoverInput(action == null ? HoverEvent.Action.SHOW_TEXT : action, hoverableText, innardParts.get(0));
                            hoverableText.append(parseInternal(str.substring(endBracket + 1, endIndex), baseColor, false, optimize));
                            lastText.append(hoverableText);
                            endBracket = endIndex + "&[/hover".length();
                        }
                        else if (innardType.equals("insertion")) {
                            int endIndex = str.indexOf(LEGACY_SECTION + "[/insertion]", i);
                            int backupEndIndex = str.indexOf(LEGACY_SECTION + "[insertion=", i + 5);
                            if (backupEndIndex > 0 && backupEndIndex < endIndex) {
                                endIndex = backupEndIndex;
                            }
                            if (endIndex == -1) {
                                continue;
                            }
                            TextComponent.Builder insertableText = Component.text();
                            insertableText.insertion(unescape(innardBase.get(1)));
                            insertableText.append(parseInternal(str.substring(endBracket + 1, endIndex), baseColor, false, optimize));
                            lastText.append(insertableText);
                            endBracket = endIndex + "&[/insertion".length();
                        }
                        else if (innardType.equals("reset")) {
                            if (innardBase.get(1).length() == 1) {
                                char subCode = innardBase.get(1).charAt(0);
                                switch (Character.toLowerCase(subCode)) {
                                    case 'k' -> nextText.decoration(TextDecoration.OBFUSCATED, false);
                                    case 'l' -> nextText.decoration(TextDecoration.BOLD, false);
                                    case 'm' -> nextText.decoration(TextDecoration.STRIKETHROUGH, false);
                                    case 'n' -> nextText.decoration(TextDecoration.UNDERLINED, false);
                                    case 'o' -> nextText.decoration(TextDecoration.ITALIC, false);
                                }
                            }
                            else if (innardBase.get(1).equals("font")) {
                                // TODO builder
                                nextText.font(base.build().font());
                            }
                            else if (innardBase.get(1).equals("shadow")) {
                                nextText.shadowColor(base.build().shadowColor());
                            }
                            else {
                                // TODO builder
                                nextText.color(base.build().color());
                            }
                        }
                        else if (innardType.equals("color")) {
                            String colorChar = innardBase.get(1);
                            TextColor color = null;
                            if (colorChar.length() == 1) {
                                color = LegacyColor.fromChar(colorChar.charAt(0));
                            }
                            else if (colorChar.length() == 7) {
                                color = TextColor.fromHexString(CoreUtilities.toUpperCase(colorChar));
                            }
                            else if (CoreConfiguration.debugVerbose) {
                                Debug.echoError("Text parse issue: cannot interpret color '" + innardBase.get(1) + "'.");
                            }
                            if (color != null) {
                                int endIndex = findEndIndexFor(str, "[color=", "[reset=color]", endBracket);
                                if (endIndex == -1) {
                                    nextText.color(color);
                                }
                                else {
                                    TextComponent.Builder colorText = Component.text();
                                    colorText.color(color);
                                    colorText.append(parseInternal(str.substring(endBracket + 1, endIndex), color, false, optimize));
                                    lastText.append(colorText);
                                    endBracket = endIndex + "&[reset=color".length();
                                }
                            }
                        }
                        else if (innardType.equals("gradient") && innardParts.size() == 2) {
                            String from = innardBase.get(1), to = innardParts.get(0), style = innardParts.get(1);
                            ColorTag fromColor = ColorTag.valueOf(from, CoreUtilities.noDebugContext);
                            ColorTag toColor = ColorTag.valueOf(to, CoreUtilities.noDebugContext);
                            PaperElementExtensions.GradientStyle styleEnum = new ElementTag(style).asEnum(PaperElementExtensions.GradientStyle.class);
                            if (fromColor == null || toColor == null || styleEnum == null) {
                                if (CoreConfiguration.debugVerbose) {
                                    Debug.echoError("Text parse issue: cannot interpret gradient input '" + innards + "'.");
                                }
                            }
                            else {
                                int endIndex = findNextNormalColorSymbol(str, i + 1);
                                if (endIndex == -1) {
                                    endIndex = str.length();
                                }
                                String gradientText = PaperElementExtensions.doGradient(str.substring(endBracket + 1, endIndex), fromColor, toColor, styleEnum);
                                lastText.append(parseInternal(gradientText, baseColor, false, optimize));
                                endBracket = endIndex - 1;
                            }
                        }
                        else if (innardType.equals("font") && Utilities.matchesNamespacedKey(innardBase.get(1))) {
                            int endIndex = findEndIndexFor(str, "[font=", "[reset=font]", endBracket);
                            if (endIndex == -1) {
                                nextText.font(Key.key(innardBase.get(1)));
                            }
                            else {
                                TextComponent.Builder fontText = Component.text();
                                fontText.font(Key.key(innardBase.get(1)));
                                fontText.append(parseInternal(str.substring(endBracket + 1, endIndex), baseColor, false, optimize));
                                lastText.append(fontText);
                                endBracket = endIndex + "&[reset=font".length();
                            }
                        }
                        else if (innardType.equals("optimize")) {
                            // Ignore
                        }
                        else {
                            if (CoreConfiguration.debugVerbose) {
                                Debug.echoError("Text parse issue: cannot interpret type '" + innardType + "' with " + innardParts.size() + " parts.");
                            }
                        }
                        base.append(lastText);
                    }
                    i = endBracket;
                    started = endBracket + 1;
                    continue;
                }
                else if (code == 'r' || code == 'R') {
                    nextText.content(nextText.content() + str.substring(started, i));
                    if (!nextText.content().isEmpty()) {
                        base.append(nextText);
                    }
                    nextText = Component.text();
                    nextText.color(baseColor);
                }
                else if (colorCodesOrReset.isMatch(code)) {
                    nextText.content(nextText.content() + str.substring(started, i));
                    if (!nextText.content().isEmpty()) {
                        base.append(nextText);
                    }
                    nextText = Component.text();
                    nextText.color(LegacyColor.fromChar(code));
                }
                else if (code == 'x') {
                    if (i + 13 >= chars.length) {
                        continue;
                    }
                    StringBuilder color = new StringBuilder(12);
                    color.append("#");
                    for (int c = 1; c <= 6; c++) {
                        if (chars[i + c * 2] != LEGACY_SECTION) {
                            color = null;
                            break;
                        }
                        char hexPart = chars[i + 1 + c * 2];
                        if (!hexMatcher.isMatch(hexPart)) {
                            color = null;
                            break;
                        }
                        color.append(hexPart);
                    }
                    if (color == null) {
                        continue;
                    }
                    nextText.content(nextText.content() + str.substring(started, i));
                    if (!nextText.content().isEmpty()) {
                        base.append(nextText);
                    }
                    nextText = Component.text();
                    nextText.color(TextColor.fromHexString(CoreUtilities.toUpperCase(color.toString())));
                    i += 13;
                    started = i + 1;
                    continue;
                }
                else {
                    nextText.content(nextText.content() + str.substring(started, i));
                    if (!nextText.content().isEmpty()) {
                        base.append(nextText);
                    }
                    nextText = copyFormatToNewText(nextText, optimize);
                    switch (Character.toLowerCase(code)) {
                        case 'k' -> nextText.decoration(TextDecoration.OBFUSCATED, true);
                        case 'l' -> nextText.decoration(TextDecoration.BOLD, true);
                        case 'm' -> nextText.decoration(TextDecoration.STRIKETHROUGH, true);
                        case 'n' -> nextText.decoration(TextDecoration.UNDERLINED, true);
                        case 'o' -> nextText.decoration(TextDecoration.ITALIC, true);
                    }
                }
                i++;
                started = i + 1;
            }
            else if (i + "https://a.".length() < chars.length && chars[i] == 'h' && chars[i + 1] == 't' && chars[i + 2] == 't' && chars[i  + 3] == 'p') {
                if (str.startsWith("https://", i) || str.startsWith("http://", i)) {
                    int urlEnd = indexOfUrlEnd(chars, i);
                    if (urlEnd - i < "https://a.".length()) {
                        continue;
                    }
                    String url = str.substring(i, urlEnd);
                    try {
                        new URI(url);
                    }
                    catch (URISyntaxException ignored) {
                        continue;
                    }
                    nextText.content(nextText.content() + str.substring(started, i));
                    lastText = nextText;
                    // TODO builder copying
                    nextText = lastText.build().toBuilder();
                    nextText.content("");
                    TextComponent.Builder clickableText = Component.text().content(url);
                    clickableText.clickEvent(ClickEvent.openUrl(url));
                    lastText.append(clickableText);
                    base.append(lastText);
                    i = urlEnd - 1;
                    started = urlEnd;
                    continue;
                }
            }
        }
        nextText.content(nextText.content() + str.substring(started));
        if (!nextText.content().isEmpty()) {
            base.append(nextText);
        }
        Component result = cleanBase && !optimize ? root.append(base).build() : base.build();
        return optimize ? compactStyleRuns(result) : result;
    }

    public static final AsciiMatcher URL_VALID = new AsciiMatcher(AsciiMatcher.LETTERS_LOWER + AsciiMatcher.LETTERS_UPPER + AsciiMatcher.DIGITS + "-._~:/?#@!$&'()*+,;=%");

    public static int indexOfUrlEnd(char[] chars, int start) {
        for (int i = start; i < chars.length; i++) {
            if (!URL_VALID.isMatch(chars[i])) {
                return i;
            }
        }
        return chars.length;
    }

    public static int indexOfLastColorBlockStart(String text) {
        int result = text.lastIndexOf(LEGACY_SECTION + "[");
        if (result == -1 || text.indexOf(']', result + 2) != -1) {
            return -1;
        }
        return result;
    }

    public static String doDualGradient(String text, ColorTag fromC, ColorTag toC, ColorTag fromS, ColorTag toS, PaperElementExtensions.GradientStyle style) {
        int length = text.length();
        if (length == 0) return "";
        StringBuilder result = new StringBuilder(length * 32);

        float rC, gC, bC, xC = 0, rCMove, gCMove, bCMove, xCMove = 0, toCR, toCG, toCB;
        int[] hsbHelperC = null;
        if (style == PaperElementExtensions.GradientStyle.RGB) {
            rC = ColorTag.fromSRGB(fromC.red);
            gC = ColorTag.fromSRGB(fromC.green);
            bC = ColorTag.fromSRGB(fromC.blue);
            xC = (float) Math.pow(rC + gC + bC, 0.43);
            toCR = ColorTag.fromSRGB(toC.red);
            toCG = ColorTag.fromSRGB(toC.green);
            toCB = ColorTag.fromSRGB(toC.blue);
            float toBrightnessC = (float) Math.pow(toCR + toCG + toCB, 0.43);
            xCMove = (toBrightnessC - xC) / length;
        }
        else {
            hsbHelperC = fromC.toHSB();
            int[] toHSBC = toC.toHSB();
            rC = hsbHelperC[0];
            gC = hsbHelperC[1];
            bC = hsbHelperC[2];
            toCR = toHSBC[0];
            toCG = toHSBC[1];
            toCB = toHSBC[2];
        }

        rCMove = (toCR - rC) / length;
        gCMove = (toCG - gC) / length;
        bCMove = (toCB - bC) / length;
        float rS, gS, bS, xS = 0, rSMove, gSMove, bSMove, xSMove = 0, toSR, toSG, toSB;
        float fromSA = fromS.alpha;
        float toSA = toS.alpha;
        float aSMove = (toSA - fromSA) / length;
        int[] hsbHelperS = null;

        if (style == PaperElementExtensions.GradientStyle.RGB) {
            rS = ColorTag.fromSRGB(fromS.red);
            gS = ColorTag.fromSRGB(fromS.green);
            bS = ColorTag.fromSRGB(fromS.blue);
            xS = (float) Math.pow(rS + gS + bS, 0.43);
            toSR = ColorTag.fromSRGB(toS.red);
            toSG = ColorTag.fromSRGB(toS.green);
            toSB = ColorTag.fromSRGB(toS.blue);
            float toBrightnessS = (float) Math.pow(toSR + toSG + toSB, 0.43);
            xSMove = (toBrightnessS - xS) / length;
        }
        else {
            hsbHelperS = fromS.toHSB();
            int[] toHSBS = toS.toHSB();
            rS = hsbHelperS[0];
            gS = hsbHelperS[1];
            bS = hsbHelperS[2];
            toSR = toHSBS[0];
            toSG = toHSBS[1];
            toSB = toHSBS[2];
        }

        rSMove = (toSR - rS) / length;
        gSMove = (toSG - gS) / length;
        bSMove = (toSB - bS) / length;
        String addedFormat = "";
        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            if (c == LEGACY_SECTION && i + 1 < text.length()) {
                char c2 = text.charAt(i + 1);
                if (PaperElementExtensions.FORMAT_CODES_MATCHER.isMatch(c2)) {
                    addedFormat += String.valueOf(LEGACY_SECTION) + c2;
                }
                else if (c2 == '[') {
                    int endBracket = text.indexOf(']', i);
                    if (endBracket != -1) {
                        String block = text.substring(i, endBracket + 1);
                        if (FormattedTextHelper.isContentCode(block)) {
                            result.append(block);
                        }
                        else {
                            addedFormat += block;
                        }
                        i = endBracket - 1;
                    }
                }
                else {
                    addedFormat = "";
                }
                i++;
                continue;
            }

            int redC, greenC, blueC;
            if (style == PaperElementExtensions.GradientStyle.RGB) {
                float newRed = rC, newGreen = gC, newBlue = bC;
                float sum = newRed + newGreen + newBlue;
                if (sum > 0) {
                    float multiplier = (float) Math.pow(xC, 1f / 0.43f) / sum;
                    newRed *= multiplier;
                    newGreen *= multiplier;
                    newBlue *= multiplier;
                }
                redC = (int) ColorTag.toSRGB(newRed);
                greenC = (int) ColorTag.toSRGB(newGreen);
                blueC = (int) ColorTag.toSRGB(newBlue);
                xC += xCMove;
            }
            else {
                hsbHelperC[0] = (int) rC;
                hsbHelperC[1] = (int) gC;
                hsbHelperC[2] = (int) bC;
                ColorTag currentColorC = ColorTag.fromHSB(hsbHelperC);
                redC = currentColorC.red;
                greenC = currentColorC.green;
                blueC = currentColorC.blue;
            }

            int redS, greenS, blueS;
            if (style == PaperElementExtensions.GradientStyle.RGB) {
                float newRed = rS, newGreen = gS, newBlue = bS;
                float sum = newRed + newGreen + newBlue;
                if (sum > 0) {
                    float multiplier = (float) Math.pow(xS, 1f / 0.43f) / sum;
                    newRed *= multiplier;
                    newGreen *= multiplier;
                    newBlue *= multiplier;
                }
                redS = (int) ColorTag.toSRGB(newRed);
                greenS = (int) ColorTag.toSRGB(newGreen);
                blueS = (int) ColorTag.toSRGB(newBlue);
                xS += xSMove;
            }
            else {
                hsbHelperS[0] = (int) rS;
                hsbHelperS[1] = (int) gS;
                hsbHelperS[2] = (int) bS;
                ColorTag currentColorS = ColorTag.fromHSB(hsbHelperS);
                redS = currentColorS.red;
                greenS = currentColorS.green;
                blueS = currentColorS.blue;
            }

            result.append(LEGACY_SECTION).append("[color=#");
            appendHexByte(result, redC);
            appendHexByte(result, greenC);
            appendHexByte(result, blueC);
            result.append(']').append(LEGACY_SECTION).append("[shadow=#");
            appendHexByte(result, redS);
            appendHexByte(result, greenS);
            appendHexByte(result, blueS);
            appendHexByte(result, (int) fromSA);
            result.append(']').append(addedFormat).append(c);

            rC += rCMove;
            gC += gCMove;
            bC += bCMove;
            rS += rSMove;
            gS += gSMove;
            bS += bSMove;
            fromSA += aSMove;
        }
        return result.toString();
    }

    public static String doSdwGradient(String text, ColorTag from, ColorTag to, PaperElementExtensions.GradientStyle style) {
        int length = text.length();
        if (length == 0) return "";
        StringBuilder result = new StringBuilder(length * 24);

        float r, g, b, x = 0, rMove, gMove, bMove, xMove = 0, toR, toG, toB;
        float fromA = from.alpha;
        float toA = to.alpha;
        float aMove = (toA - fromA) / length;
        int[] hsbHelper = null;
        if (style == PaperElementExtensions.GradientStyle.RGB) {
            r = ColorTag.fromSRGB(from.red);
            g = ColorTag.fromSRGB(from.green);
            b = ColorTag.fromSRGB(from.blue);
            x = (float) Math.pow(r + g + b, 0.43);
            toR = ColorTag.fromSRGB(to.red);
            toG = ColorTag.fromSRGB(to.green);
            toB = ColorTag.fromSRGB(to.blue);
            float toBrightness = (float) Math.pow(toR + toG + toB, 0.43);
            xMove = (toBrightness - x) / length;
        }
        else {
            hsbHelper = from.toHSB();
            int[] toHSB = to.toHSB();
            r = hsbHelper[0];
            g = hsbHelper[1];
            b = hsbHelper[2];
            toR = toHSB[0];
            toG = toHSB[1];
            toB = toHSB[2];
        }

        rMove = (toR - r) / length;
        gMove = (toG - g) / length;
        bMove = (toB - b) / length;
        String addedFormat = "";
        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            if (c == LEGACY_SECTION && i + 1 < text.length()) {
                char c2 = text.charAt(i + 1);
                if (PaperElementExtensions.FORMAT_CODES_MATCHER.isMatch(c2)) {
                    addedFormat += String.valueOf(LEGACY_SECTION) + c2;
                }
                else if (c2 == '[') {
                    int endBracket = text.indexOf(']', i);
                    if (endBracket != -1) {
                        String block = text.substring(i, endBracket + 1);
                        if (FormattedTextHelper.isContentCode(block)) {
                            result.append(block);
                        }
                        else {
                            addedFormat += block;
                        }
                        i = endBracket - 1;
                    }
                }
                else {
                    addedFormat = "";
                }
                i++;
                continue;
            }

            int red, green, blue;
            if (style == PaperElementExtensions.GradientStyle.RGB) {
                float newRed = r, newGreen = g, newBlue = b;
                float sum = newRed + newGreen + newBlue;
                if (sum > 0) {
                    float multiplier = (float) Math.pow(x, 1f / 0.43f) / sum;
                    newRed *= multiplier;
                    newGreen *= multiplier;
                    newBlue *= multiplier;
                }
                red = (int) ColorTag.toSRGB(newRed);
                green = (int) ColorTag.toSRGB(newGreen);
                blue = (int) ColorTag.toSRGB(newBlue);
                x += xMove;
            }
            else {
                hsbHelper[0] = (int) r;
                hsbHelper[1] = (int) g;
                hsbHelper[2] = (int) b;
                ColorTag currentColor = ColorTag.fromHSB(hsbHelper);
                red = currentColor.red;
                green = currentColor.green;
                blue = currentColor.blue;
            }

            result.append(LEGACY_SECTION).append("[shadow=#");
            appendHexByte(result, red);
            appendHexByte(result, green);
            appendHexByte(result, blue);
            appendHexByte(result, (int) fromA);
            result.append(']').append(addedFormat).append(c);

            r += rMove;
            g += gMove;
            b += bMove;
            fromA += aMove;
        }
        return result.toString();
    }

    /**
     * Equivalent to DebugInternals.trimMessage, with a special check:
     * If a message is cut in the middle of a format block like "&[font=x:y]", cut that block entirely out.
     * (This is needed because a snip in the middle of this will explode with parsing errors).
     */
    public static String bukkitSafeDebugTrimming(String message) {
        int trimSize = CoreConfiguration.debugTrimLength;
        if (message.length() > trimSize) {
            int firstCut = (trimSize / 2) - 10, secondCut = message.length() - ((trimSize / 2) - 10);
            String prePart = message.substring(0, firstCut);
            String cutPart = message.substring(firstCut, secondCut);
            String postPart = message.substring(secondCut);
            int preEarlyCut = indexOfLastColorBlockStart(prePart);
            if (preEarlyCut != -1) {
                prePart = message.substring(0, preEarlyCut);
            }
            if (indexOfLastColorBlockStart(cutPart) != -1 || (preEarlyCut != -1 && cutPart.indexOf(']') == -1)) {
                int lateCut = postPart.indexOf(']');
                if (lateCut != -1) {
                    postPart = postPart.substring(lateCut + 1);
                }
            }
            message = prePart + "... *snip!*..." + postPart;
        }
        return message;
    }

    private static boolean isEmptyOwnContent(Component component) {
        return component instanceof TextComponent textComponent && textComponent.content().isEmpty();
    }

    public static Component compactStyleRuns(Component component) {
        if (component == null) {
            return null;
        }
        List<Component> children = component.children();
        if (children.isEmpty()) {
            return component;
        }
        List<Component> compactedChildren = null;
        for (int idx = 0; idx < children.size(); idx++) {
            Component originalChild = children.get(idx);
            Component compactedChild = compactStyleRuns(originalChild);
            if (compactedChild != originalChild) {
                if (compactedChildren == null) {
                    compactedChildren = new ArrayList<>(children);
                }
                compactedChildren.set(idx, compactedChild);
            }
        }
        List<Component> workingList = compactedChildren != null ? compactedChildren : children;
        List<Component> merged = null;
        int i = 0;
        while (i < workingList.size()) {
            Component current = workingList.get(i);
            if (isEmptyOwnContent(current)) {
                int j = i + 1;
                while (j < workingList.size()
                        && isEmptyOwnContent(workingList.get(j))
                        && current.style().equals(workingList.get(j).style())) {
                    j++;
                }
                if (j - i > 1) {
                    if (merged == null) {
                        merged = new ArrayList<>(workingList.subList(0, i));
                    }
                    TextComponent.Builder mergedParent = Component.text().style(current.style());
                    for (int k = i; k < j; k++) {
                        for (Component grandchild : workingList.get(k).children()) {
                            mergedParent.append(grandchild);
                        }
                    }
                    merged.add(mergedParent.build());
                    i = j;
                    continue;
                }
            }
            if (merged != null) {
                merged.add(current);
            }
            i++;
        }

        if (merged == null) {
            return compactedChildren != null ? component.children(compactedChildren) : component;
        }
        return component.children(merged);
    }
}