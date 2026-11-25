package com.xiaoyang.portalservice.flash.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 前端工程完整性校验：模型常漏生成被路由引用的组件，导致 vite build 直接失败。
 */
@Slf4j
public class VueProjectValidator {

    /**
     * 匹配 `from 'xxx'` 与 `import 'xxx'`
     */
    private static final Pattern IMPORT_PATTERN = Pattern.compile(
            "(?:from\\s*|import\\s*)['\"]([^'\"]+)['\"]");

    private static final List<String> EXTS = List.of("", ".vue", ".js", ".ts");

    /**
     * 缺失引用
     *
     * @param importer 引用方（相对 frontend 目录，如 src/router/index.js）
     * @param spec     源码里的引用串（如 @/views/ArticleForm.vue）
     * @param target   缺失文件相对 frontend 的路径（如 src/views/ArticleForm.vue）
     */
    public record MissingImport(String importer, String spec, String target) {
        @Override
        public String toString() {
            return importer + " -> " + spec;
        }
    }

    /**
     * 找出被引用但文件不存在的模块。
     */
    public static List<MissingImport> findMissingImports(Path frontendDir) throws IOException {
        Path srcDir = frontendDir.resolve("src");
        if (!Files.isDirectory(srcDir)) {
            return List.of();
        }
        List<Path> sources;
        try (Stream<Path> stream = Files.walk(srcDir)) {
            sources = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return name.endsWith(".vue") || name.endsWith(".js") || name.endsWith(".ts");
                    })
                    .toList();
        }

        Set<MissingImport> missing = new LinkedHashSet<>();
        for (Path source : sources) {
            String content;
            try {
                content = Files.readString(source, StandardCharsets.UTF_8);
            } catch (IOException e) {
                continue;
            }
            Matcher matcher = IMPORT_PATTERN.matcher(content);
            while (matcher.find()) {
                String spec = matcher.group(1).trim();
                if (spec.startsWith("http") || spec.startsWith("data:")) {
                    continue;
                }
                Path base = resolveBase(srcDir, source, spec);
                if (base == null) {
                    // 第三方包，跳过
                    continue;
                }
                if (!existsWithExt(base)) {
                    missing.add(new MissingImport(
                            frontendDir.relativize(source).toString().replace('\\', '/'),
                            spec,
                            frontendDir.relativize(withDefaultExt(base)).toString().replace('\\', '/')));
                }
            }
        }
        return new ArrayList<>(missing);
    }

    private static Path resolveBase(Path srcDir, Path source, String spec) {
        if (spec.startsWith("@/")) {
            return srcDir.resolve(spec.substring(2)).normalize();
        }
        if (spec.startsWith("./") || spec.startsWith("../")) {
            return source.getParent().resolve(spec).normalize();
        }
        return null;
    }

    private static Path withDefaultExt(Path base) {
        String name = base.getFileName().toString();
        if (name.contains(".")) {
            return base;
        }
        return base.resolveSibling(name + ".vue");
    }

    private static boolean existsWithExt(Path base) {
        for (String ext : EXTS) {
            Path candidate = ext.isEmpty() ? base : base.resolveSibling(base.getFileName() + ext);
            if (Files.isRegularFile(candidate)) {
                return true;
            }
        }
        for (String ext : List.of(".vue", ".js", ".ts")) {
            Path index = base.resolve("index" + ext);
            if (Files.isRegularFile(index)) {
                return true;
            }
        }
        return false;
    }
}
