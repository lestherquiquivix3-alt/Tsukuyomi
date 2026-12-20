package com.kingofdownlow.tsukuyomi.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.HashMap;
import java.util.Map;

public final class SmallCaps {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Map<Character, Character> MAP = new HashMap<>();

    static {
        String normal = "abcdefghijklmnopqrstuvwxyz";
        String small  = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
        for (int i = 0; i < normal.length(); i++) {
            MAP.put(normal.charAt(i), small.charAt(i));
            MAP.put(Character.toUpperCase(normal.charAt(i)), small.charAt(i));
        }
    }

    private SmallCaps() {}

    public static String convert(String input) {
        if (input == null || input.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(input.length());
        boolean insideTag = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '<') {
                insideTag = true;
                sb.append(c);
                continue;
            }
            if (insideTag) {
                sb.append(c);
                if (c == '>') insideTag = false;
                continue;
            }
            sb.append(MAP.getOrDefault(c, c));
        }
        return sb.toString();
    }

    public static Component mm(String miniMessage) {
        return MM.deserialize(convert(miniMessage));
    }

    public static Component rawMm(String miniMessage) {
        return MM.deserialize(miniMessage);
    }
}
