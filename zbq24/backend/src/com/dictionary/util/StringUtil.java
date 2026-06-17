package com.dictionary.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 字符串工具类
 */
public class StringUtil {

    private static final Pattern ILLEGAL_CHARS = Pattern.compile("[<>|\\\\/*?\":]");

    private StringUtil() {}

    /**
     * 判断字符串是否为空或空白
     */
    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * 判断字符串是否非空
     */
    public static boolean isNotBlank(String str) {
        return !isBlank(str);
    }

    /**
     * 检查是否包含非法字符
     */
    public static boolean containsIllegalChars(String str) {
        if (str == null) return false;
        return ILLEGAL_CHARS.matcher(str).find();
    }

    /**
     * 模糊匹配：判断目标字符串是否包含关键词（忽略大小写）
     */
    public static boolean fuzzyMatch(String target, String keyword) {
        if (target == null || keyword == null) return false;
        return target.toLowerCase().contains(keyword.toLowerCase());
    }

    /**
     * 前缀匹配（忽略大小写）
     */
    public static boolean prefixMatch(String target, String prefix) {
        if (target == null || prefix == null) return false;
        return target.toLowerCase().startsWith(prefix.toLowerCase());
    }

    /**
     * 解析CSV行，处理引号内的逗号
     */
    public static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        if (isBlank(line)) return fields;

        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(Character.toLowerCase(c));
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

    /**
     * 将分号分隔的字符串拆分为列表
     */
    public static List<String> splitBySemicolon(String str) {
        List<String> result = new ArrayList<>();
        if (isBlank(str)) return result;
        String[] parts = str.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    /**
     * 安全trim
     */
    public static String safeTrim(String str) {
        return str == null ? "" : str.trim();
    }
}
