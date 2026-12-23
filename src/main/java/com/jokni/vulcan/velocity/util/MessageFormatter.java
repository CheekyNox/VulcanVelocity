package com.jokni.vulcan.velocity.util;

import com.jokni.vulcan.velocity.config.Config;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.Map;
import java.util.Set;

public final class MessageFormatter {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private static final Set<String> KNOWN_PLACEHOLDERS = Set.of(
            "prefix",
            "check",
            "type",
            "vl",
            "player",
            "max-vl",
            "client-version",
            "tps",
            "ping",
            "info",
            "description",
            "server",
            "dev",
            "severity"
    );

    private static final Map<Character, String> LEGACY_TAGS = Map.ofEntries(
            Map.entry('0', "<black>"),
            Map.entry('1', "<dark_blue>"),
            Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"),
            Map.entry('4', "<dark_red>"),
            Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"),
            Map.entry('7', "<gray>"),
            Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"),
            Map.entry('a', "<green>"),
            Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"),
            Map.entry('d', "<light_purple>"),
            Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"),
            Map.entry('k', "<obfuscated>"),
            Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"),
            Map.entry('n', "<underlined>"),
            Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

    private MessageFormatter() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static Component format(String template, TagResolver... resolvers) {
        if (template == null || template.isEmpty()) {
            return Component.empty();
        }

        String normalized = normalizeToMiniMessage(template);
        TagResolver.Builder builder = TagResolver.builder()
                .resolver(Placeholder.component("prefix", formatPrefix()));
        for (TagResolver resolver : resolvers) {
            builder.resolver(resolver);
        }

        return MINI_MESSAGE.deserialize(normalized, builder.build());
    }

    public static Component formatPrefix() {
        String prefix = Config.PREFIX;
        if (prefix == null || prefix.isEmpty()) {
            return Component.empty();
        }
        return MINI_MESSAGE.deserialize(normalizeToMiniMessage(prefix));
    }

    public static String normalizeToMiniMessage(String input) {
        StringBuilder out = new StringBuilder(input.length() + 16);
        int len = input.length();
        boolean inTag = false;

        for (int i = 0; i < len; i++) {
            char c = input.charAt(i);

            if (c == '\\' && i + 1 < len) {
                out.append(c).append(input.charAt(i + 1));
                i++;
                continue;
            }

            if (c == '<' && !inTag && input.indexOf('>', i + 1) != -1) {
                inTag = true;
                out.append(c);
                continue;
            }

            if (c == '>' && inTag) {
                inTag = false;
                out.append(c);
                continue;
            }

            if (inTag) {
                out.append(c);
                continue;
            }

            // Convert known %placeholder% tokens to MiniMessage <placeholder> tags
            if (c == '%') {
                int end = input.indexOf('%', i + 1);
                if (end > i + 1) {
                    String token = input.substring(i + 1, end);
                    if (KNOWN_PLACEHOLDERS.contains(token)) {
                        out.append('<').append(token).append('>');
                        i = end;
                        continue;
                    }
                }
            }

            // Convert legacy hex format &#RRGGBB or §#RRGGBB
            if ((c == '&' || c == '\u00A7') && i + 7 < len && input.charAt(i + 1) == '#'
                    && isHex(input, i + 2, 6) && !isFollowingHex(input, i + 8)) {
                out.append("<#").append(input, i + 2, i + 8).append('>');
                i += 7;
                continue;
            }

            // Convert bare hex format #RRGGBB
            if (c == '#' && i + 6 < len && isHex(input, i + 1, 6) && !isFollowingHex(input, i + 7)) {
                out.append("<#").append(input, i + 1, i + 7).append('>');
                i += 6;
                continue;
            }

            // Convert legacy Bungee hex format &x&R&R&G&G&B&B
            if ((c == '&' || c == '\u00A7') && i + 13 < len
                    && (input.charAt(i + 1) == 'x' || input.charAt(i + 1) == 'X')
                    && isBungeeHex(input, i + 2)) {
                out.append("<#")
                        .append(input.charAt(i + 3))
                        .append(input.charAt(i + 5))
                        .append(input.charAt(i + 7))
                        .append(input.charAt(i + 9))
                        .append(input.charAt(i + 11))
                        .append(input.charAt(i + 13))
                        .append('>');
                i += 13;
                continue;
            }

            // Convert legacy color/format codes &l, &r, &a, etc.
            if ((c == '&' || c == '\u00A7') && i + 1 < len) {
                char code = Character.toLowerCase(input.charAt(i + 1));
                String tag = LEGACY_TAGS.get(code);
                if (tag != null) {
                    out.append(tag);
                    i++;
                    continue;
                }
            }

            out.append(c);
        }

        return out.toString();
    }

    private static boolean isHex(String s, int start, int length) {
        for (int i = start; i < start + length; i++) {
            if (!isHexChar(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFollowingHex(String s, int index) {
        return index < s.length() && isHexChar(s.charAt(index));
    }

    private static boolean isHexChar(char c) {
        return (c >= '0' && c <= '9')
                || (c >= 'a' && c <= 'f')
                || (c >= 'A' && c <= 'F');
    }

    private static boolean isBungeeHex(String s, int start) {
        for (int i = 0; i < 6; i++) {
            char prefix = s.charAt(start + i * 2);
            char digit = s.charAt(start + i * 2 + 1);
            if ((prefix != '&' && prefix != '\u00A7') || !isHexChar(digit)) {
                return false;
            }
        }
        return true;
    }
}
