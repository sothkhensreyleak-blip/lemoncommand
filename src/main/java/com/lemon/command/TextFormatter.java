package com.lemon.command;

import net.md_5.bungee.api.ChatColor;

import java.awt.Color;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TextFormatter {

    private static final Map<Character, Character> SMALL_CAPS_MAP = Map.ofEntries(
            Map.entry('a', 'ᴀ'), Map.entry('b', 'ʙ'), Map.entry('c', 'ᴄ'), Map.entry('d', 'ᴅ'),
            Map.entry('e', 'ᴇ'), Map.entry('f', 'ꜰ'), Map.entry('g', 'ɢ'), Map.entry('h', 'ʜ'),
            Map.entry('i', 'ɪ'), Map.entry('j', 'ᴊ'), Map.entry('k', 'ᴋ'), Map.entry('l', 'ʟ'),
            Map.entry('m', 'ᴍ'), Map.entry('n', 'ɴ'), Map.entry('o', 'ᴏ'), Map.entry('p', 'ᴘ'),
            Map.entry('q', 'ǫ'), Map.entry('r', 'ʀ'), Map.entry('s', 'ꜱ'), Map.entry('t', 'ᴛ'),
            Map.entry('u', 'ᴜ'), Map.entry('v', 'ᴠ'), Map.entry('w', 'ᴡ'), Map.entry('x', 'x'),
            Map.entry('y', 'ʏ'), Map.entry('z', 'ᴢ')
    );

    private static final Pattern GRADIENT_TAG_PATTERN = Pattern.compile(
            "\\{gradient_start:(#[0-9a-fA-F]{6}):(#[0-9a-fA-F]{6}):([^}]+)}"
    );

    private static final Pattern HEX_PATTERN = Pattern.compile("(?:&#|<#)([0-9a-fA-F]{6})>?");

    private TextFormatter() {
    }

    public static String toSmallCaps(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        String lower = input.toLowerCase(Locale.ROOT);
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            sb.append(SMALL_CAPS_MAP.getOrDefault(c, c));
        }
        return sb.toString();
    }

    public static String rgb(String text, String hexColor, boolean smallCaps) {
        String content = smallCaps ? toSmallCaps(text) : text;
        String norm = normalizeHex(hexColor);
        if (norm == null) {
            norm = "#FFFFFF";
        }
        return ChatColor.of(norm) + content;
    }

    public static String gradient(String text, String startHex, String endHex, boolean smallCaps) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String content = smallCaps ? toSmallCaps(text) : text;
        Color start = parseColor(startHex, Color.YELLOW);
        Color end = parseColor(endHex, Color.ORANGE);

        char[] chars = content.toCharArray();
        int len = chars.length;
        StringBuilder out = new StringBuilder(len * 16);

        for (int i = 0; i < len; i++) {
            double ratio = (len <= 1) ? 0.0 : (double) i / (double) (len - 1);
            int r = (int) Math.round(start.getRed() + ratio * (end.getRed() - start.getRed()));
            int g = (int) Math.round(start.getGreen() + ratio * (end.getGreen() - start.getGreen()));
            int b = (int) Math.round(start.getBlue() + ratio * (end.getBlue() - start.getBlue()));

            String hex = String.format("#%02x%02x%02x", clamp(r), clamp(g), clamp(b));
            out.append(ChatColor.of(hex)).append(chars[i]);
        }
        return out.toString();
    }

    public static String colorize(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }

        Matcher gradMatcher = GRADIENT_TAG_PATTERN.matcher(message);
        StringBuffer gradBuffer = new StringBuffer();
        while (gradMatcher.find()) {
            String startHex = gradMatcher.group(1);
            String endHex = gradMatcher.group(2);
            String innerText = gradMatcher.group(3);
            String rendered = gradient(innerText, startHex, endHex, false);
            gradMatcher.appendReplacement(gradBuffer, Matcher.quoteReplacement(rendered));
        }
        gradMatcher.appendTail(gradBuffer);

        Matcher hexMatcher = HEX_PATTERN.matcher(gradBuffer.toString());
        StringBuffer hexBuffer = new StringBuffer();
        while (hexMatcher.find()) {
            String hex = "#" + hexMatcher.group(1);
            String replacement = ChatColor.of(hex).toString();
            hexMatcher.appendReplacement(hexBuffer, Matcher.quoteReplacement(replacement));
        }
        hexMatcher.appendTail(hexBuffer);

        return ChatColor.translateAlternateColorCodes('&', hexBuffer.toString());
    }

    public static String normalizeHex(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("&#") || cleaned.startsWith("<#")) {
            cleaned = cleaned.substring(2);
            if (cleaned.endsWith(">")) {
                cleaned = cleaned.substring(0, cleaned.length() - 1);
            }
        } else if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        if (!cleaned.matches("[0-9a-fA-F]{6}")) {
            return null;
        }
        return "#" + cleaned.toUpperCase(Locale.ROOT);
    }

    private static Color parseColor(String hex, Color fallback) {
        String norm = normalizeHex(hex);
        if (norm == null) {
            return fallback;
        }
        return Color.decode(norm);
    }

    private static int clamp(int val) {
        return Math.max(0, Math.min(255, val));
    }
}
