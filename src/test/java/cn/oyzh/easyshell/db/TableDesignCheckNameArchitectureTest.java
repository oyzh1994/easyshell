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
 * 表设计页新增检查必须带默认名称
 *
 * <p>检查约束在 DDL 里要写 {@code ADD CONSTRAINT name CHECK (...)}，如果新增行没给名称，
 * 预览和保存都会拼出空名称，数据库直接语法错误。所有表设计页新增检查时都必须
 * 用 {@code DBUtil.genCheckName()} 生成默认名称。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class TableDesignCheckNameArchitectureTest {

    /**
     * 表设计页所在目录（按方言分目录）
     */
    private static final Path TABS = Path.of("src/main/java/cn/oyzh/easyshell/tabs");

    /**
     * addCheck 方法体
     */
    private static final Pattern ADD_CHECK = Pattern.compile(
            "private\\s+void\\s+addCheck\\s*\\(\\s*\\)\\s*\\{([\\s\\S]*?)\\n    \\}");

    /**
     * addForeignKey 方法体
     */
    private static final Pattern ADD_FOREIGN_KEY = Pattern.compile(
            "private\\s+void\\s+addForeignKey\\s*\\(\\s*\\)\\s*\\{([\\s\\S]*?)\\n    \\}");

    /**
     * 新增检查时都必须生成默认名称
     *
     * @throws Exception 异常
     */
    @Test
    public void everyAddCheckGeneratesDefaultName() throws Exception {
        this.assertDefaultName(ADD_CHECK, "DBUtil.genCheckName()", "新增检查没有生成默认名称");
    }

    /**
     * 新增外键时都必须生成默认名称
     *
     * @throws Exception 异常
     */
    @Test
    public void everyAddForeignKeyGeneratesDefaultName() throws Exception {
        this.assertDefaultName(ADD_FOREIGN_KEY, "DBUtil.genForeignKeyName()", "新增外键没有生成默认名称");
    }

    /**
     * 断言每个表设计页的新增方法都生成默认名称
     *
     * @param pattern 方法体正则
     * @param marker  默认名称生成调用
     * @param message 违规提示
     * @throws Exception 异常
     */
    private void assertDefaultName(Pattern pattern, String marker, String message) throws Exception {
        List<Path> pages = this.tableDesignPages();
        assertTrue("未找到任何表设计页，守卫可能已失效", pages.size() >= 9);
        List<String> violations = new ArrayList<>();
        for (Path page : pages) {
            String source = this.stripComments(Files.readString(page, StandardCharsets.UTF_8));
            Matcher matcher = pattern.matcher(source);
            if (!matcher.find()) {
                violations.add(page + " 未找到新增方法");
                continue;
            }
            if (!matcher.group(1).contains(marker)) {
                violations.add(page + " " + message);
            }
        }
        assertTrue(String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 查找所有表设计页
     *
     * @return 表设计页
     * @throws Exception 异常
     */
    private List<Path> tableDesignPages() throws Exception {
        try (Stream<Path> stream = Files.walk(TABS)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("TableDesignTabController.java"))
                    .toList();
        }
    }

    /**
     * 去掉注释，避免注释里的内容影响判断
     *
     * @param source 源码
     * @return 结果
     */
    private String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
    }
}
