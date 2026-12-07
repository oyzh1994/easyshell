package cn.oyzh.easyshell.db;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * 表设计页校验提示架构守卫
 * <p>
 * 九种数据库的表设计页曾是同一份复制的校验代码：只要有一个对象无效就弹出「无效列」「无效索引」，
 * 用户无法知道问题出在哪一行。现在统一经 {@link ShellDBInvalidUtil} 生成提示，由它把具体名称
 * （或行号）拼进文案。本守卫固定住两点：没有表设计页再退回无参数提示；工具类必须真的把名称
 * 交给 i18n 文案。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class TableDesignInvalidMessageArchitectureTest {

    /**
     * 表设计页所在目录（按方言分目录）
     */
    private static final Path TABS = Path.of("src/main/java/cn/oyzh/easyshell/tabs");

    /**
     * 校验的五类对象族
     */
    private static final List<String> FAMILIES = List.of(
            "invalidColumn", "invalidIndex", "invalidForeignKey", "invalidTrigger", "invalidCheck");

    /**
     * 每个方言的表设计页都按对象族生成带名称的提示
     *
     * @throws Exception 异常
     */
    @Test
    public void everyTableDesignPageReportsObjectNames() throws Exception {
        List<Path> pages = this.tableDesignPages();
        assertTrue("未找到任何表设计页，守卫可能已失效", pages.size() >= 9);
        List<String> violations = new ArrayList<>();
        for (Path page : pages) {
            String source = this.stripComments(Files.readString(page, StandardCharsets.UTF_8));
            for (String family : FAMILIES) {
                if (!source.contains("ShellDBInvalidUtil." + family + "(")) {
                    violations.add(page + " 未使用 " + family + " 生成提示");
                }
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 主源码里不得再出现无参数的对象族无效提示
     * <p>
     * 无参数提示只说明「有无效项」，不指出对象，属于被替换掉的旧实现。
     *
     * @throws Exception 异常
     */
    @Test
    public void noBareInvalidWarningsRemain() throws Exception {
        Path root = Path.of("src/main/java");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String source = this.stripComments(Files.readString(file, StandardCharsets.UTF_8));
                for (String family : FAMILIES) {
                    if (source.contains("I18nHelper." + family + "()")) {
                        violations.add(file + " 仍在使用无参数提示 I18nHelper." + family + "()");
                    }
                }
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 工具类把对象名称交给 i18n 文案，而不是自建拼接
     *
     * @throws Exception 异常
     */
    @Test
    public void namesFlowIntoLocalizedText() throws Exception {
        Path util = Path.of("src/main/java/cn/oyzh/easyshell/db/ShellDBInvalidUtil.java");
        String source = this.stripComments(Files.readString(util, StandardCharsets.UTF_8));
        List<String> violations = new ArrayList<>();
        for (String family : FAMILIES) {
            if (!source.contains("ShellI18nHelper." + family + "(")) {
                violations.add("ShellDBInvalidUtil 未通过 ShellI18nHelper." + family + " 生成提示");
            }
        }
        if (!source.contains("ShellI18nHelper.unnamedRow(")) {
            violations.add("ShellDBInvalidUtil 未对名称为空的对象提供行号提示");
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 查找表设计页
     *
     * @return 表设计页路径
     * @throws Exception 异常
     */
    private List<Path> tableDesignPages() throws Exception {
        List<Path> pages = new ArrayList<>();
        try (Stream<Path> files = Files.walk(TABS)) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith("TableDesignTabController.java")) {
                    pages.add(file);
                }
            }
        }
        return pages;
    }

    /**
     * 剥离块注释与行注释，避免已注释的旧实现被误判
     *
     * @param source 源码
     * @return 去掉注释后的源码
     */
    private String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        // 去掉行注释与行尾注释，但保留字符串内的 http:// 之类
        Pattern lineComment = Pattern.compile("(?m)^\\s*//.*$|(?<![:\"'])\\s//.*$");
        Matcher matcher = lineComment.matcher(stripped);
        return matcher.replaceAll("");
    }
}
