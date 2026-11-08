package com.xiaoyang.portalservice.flash.utils;

import com.xiaoyang.portalservice.flash.domain.enums.AppType;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class ModelOutputParser {

    /**
     * 应用类型：第一行 APP_TYPE=HTML / APP_TYPE=VUE3 / APP_TYPE=VUE3_SPRING
     */
    private static final Pattern APP_TYPE_PATTERN = Pattern.compile("APP_TYPE\\s*=\\s*([A-Za-z0-9_]+)");

    /**
     * 文件块：
     * FILE: <relative_path>
     * ```<language>
     * <complete_file_content>
     * ```
     */
    private static final Pattern FILE_PATTERN = Pattern.compile(
            "FILE\\s*:\\s*([^\\r\\n]+)\\s*\\r?\\n```[^\\r\\n]*\\r?\\n([\\s\\S]*?)\\r?\\n```"
    );

    @Data
    public static class ParsedResult {
        private Integer appType;

        private Map<String, String> files = new LinkedHashMap<>();
    }

    /**
     * 解析模型输出
     * @param output
     * @return
     */
    public static ParsedResult parse(String output) {
        ParsedResult result = new ParsedResult();
        if (output == null || output.isBlank()) {
            return result;
        }

        // 1. 解析应用类型
        Matcher typeMatcher = APP_TYPE_PATTERN.matcher(output);
        if (typeMatcher.find()) {
            result.setAppType(resolveAppType(typeMatcher.group(1).trim()));
        }

        // 2. 解析文件
        Matcher fileMatcher = FILE_PATTERN.matcher(output);
        while (fileMatcher.find()) {
            String path = fileMatcher.group(1).trim();
            String content = fileMatcher.group(2);
            result.getFiles().put(path, content);
        }

        return result;
    }

    /**
     * 将模型输出的应用类型映射为 AppType 枚举对应的数值（0=HTML，1=VUE3，2=VUE3_SPRING）
     * @param rawType 模型输出的类型，如 HTML / VUE3 / VUE3_SPRING
     * @return 0/1/2，无法识别时返回 null
     */
    private static Integer resolveAppType(String rawType) {
        for (AppType appType : AppType.values()) {
            if (appType.name().equalsIgnoreCase(rawType) || appType.getType().equalsIgnoreCase(rawType)) {
                log.info("解析的应用类型：{} 对应的数值为：{}", rawType, appType.getValue());
                return appType.getValue();
            }
        }
        return null;
    }
}
