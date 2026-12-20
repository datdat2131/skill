package com.astrax.skillweapon.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tien ich mau: ho tro &-code va hex dang &#RRGGBB, xuat ra chuoi dung section-sign. */
public final class Text {

    private static final Pattern HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private Text() {
    }

    public static String color(String input) {
        if (input == null) {
            return "";
        }
        Matcher m = HEX.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            StringBuilder rep = new StringBuilder("§x");
            for (char c : m.group(1).toCharArray()) {
                rep.append('§').append(c);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(rep.toString()));
        }
        m.appendTail(sb);
        StringBuilder out = new StringBuilder(sb.length());
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (c == '&' && i + 1 < sb.length() && "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx".indexOf(sb.charAt(i + 1)) >= 0) {
                out.append('§');
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    public static List<String> color(List<String> lines) {
        List<String> out = new ArrayList<>(lines.size());
        for (String s : lines) {
            out.add(color(s));
        }
        return out;
    }

    public static String strip(String colored) {
        if (colored == null) {
            return "";
        }
        return colored.replaceAll("§[0-9A-Fa-fKkLlMmNnOoRrXx]", "");
    }

    /** Thay the {key} bang gia tri; mang dang key1, value1, key2, value2... */
    public static String replace(String input, Object... pairs) {
        String out = input;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            out = out.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        }
        return out;
    }

    public static String replace(String input, Map<String, String> map) {
        String out = input;
        for (Map.Entry<String, String> e : map.entrySet()) {
            out = out.replace("{" + e.getKey() + "}", e.getValue());
        }
        return out;
    }

    /** Thanh tien trinh xanh duong - trang, vi du: ||||||------ */
    public static String bar(double progress, int length) {
        progress = Math.max(0, Math.min(1, progress));
        int filled = (int) Math.round(progress * length);
        StringBuilder sb = new StringBuilder();
        sb.append("§b");
        for (int i = 0; i < length; i++) {
            if (i == filled) {
                sb.append("§8");
            }
            sb.append('▌');
        }
        return sb.toString();
    }

    public static String formatSeconds(double seconds) {
        return String.format(java.util.Locale.ROOT, "%.1f", seconds);
    }
}
