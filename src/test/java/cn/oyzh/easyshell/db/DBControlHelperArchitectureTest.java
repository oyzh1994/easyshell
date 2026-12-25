package cn.oyzh.easyshell.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表设计控件架构测试。
 * <p>
 * 控件入口已从「方言 *Control 子类」上提到模型基类（{@code ShellDB*Base}）：
 * 基类统一转发到 {@code cn.oyzh.easyshell.db} 下的公共构造器，方言模型只保留
 * 真正的差异实现。原 *Control 类按项目约定整段注释保留，不得再被引用。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class DBControlHelperArchitectureTest {

    /**
     * JDBC 方言目录
     */
    private static final List<String> DIALECTS = List.of(
            "mysql", "mariadb", "oracle", "postgresql", "sqlserver", "db2", "dameng", "h2", "sqlite");

    /**
     * 控件类别：目录、模型后缀、公共构造器、模型基类
     */
    private static final List<String[]> CATEGORIES = List.of(
            new String[]{"column", "Column", "ShellDBColumnControlHelper", "ShellDBColumnBase"},
            new String[]{"check", "Check", "ShellDBCheckControlHelper", "ShellDBCheckBase"},
            new String[]{"index", "Index", "ShellDBIndexControlHelper", "ShellDBIndexBase"},
            new String[]{"trigger", "Trigger", "ShellDBTriggerControlHelper", "ShellDBTriggerBase"},
            new String[]{"foreignKey", "ForeignKey", "ShellDBForeignKeyControlHelper", "ShellDBForeignKeyBase"});

    /**
     * 允许保留自有控件构造的模型（重命名时需同步重建定义、方言独有的唯一约束等）
     */
    private static final List<String> CONSTRUCT_ALLOWED = List.of(
            "h2/index/H2Index.java",
            "sqlite/index/SQLiteIndex.java");

    /**
     * 公共构造器齐备且位于 db 包
     */
    @Test
    public void helpersArePresent() {
        for (String[] category : CATEGORIES) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/db", category[2] + ".java");
            assertTrue(file.toString(), Files.exists(file));
        }
    }

    /**
     * 模型基类存在且统一委托公共构造器
     */
    @Test
    public void modelBasesDelegateToHelpers() throws Exception {
        for (String[] category : CATEGORIES) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/db/base", category[3] + ".java");
            assertTrue(file.toString(), Files.exists(file));
            String content = Files.readString(file);
            assertTrue(file + " 未使用 " + category[2], content.contains(category[2] + "."));
        }
    }

    /**
     * 禁止在方言模型内重复创建通用控件
     */
    @Test
    public void genericWidgetsAreNotDuplicated() throws Exception {
        for (String dialect : DIALECTS) {
            for (String[] category : CATEGORIES) {
                for (Path file : this.models(dialect, category)) {
                    String normalized = file.toString().replace('\\', '/');
                    if (CONSTRUCT_ALLOWED.stream().anyMatch(normalized::endsWith)) {
                        continue;
                    }
                    String content = Files.readString(file);
                    for (String widget : List.of("new ClearableTextField(",
                            "new NumberTextField(",
                            "new DBFiledTypeComboBox(",
                            "new EditorEnlargeTextFiled(")) {
                        assertFalse(file + " 不应直接创建 " + widget, content.contains(widget));
                    }
                }
            }
        }
    }

    /**
     * 原方言控件类已归档到 legacy（整段注释保留），不得再被引用
     */
    @Test
    public void controlsAreRetired() throws Exception {
        int count = 0;
        for (String dialect : DIALECTS) {
            for (String[] category : CATEGORIES) {
                Path dir = Path.of("legacy/src/main/java/cn/oyzh/easyshell", dialect, category[0]);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                try (Stream<Path> stream = Files.list(dir)) {
                    for (Path item : stream.filter(Files::isRegularFile).toList()) {
                        String name = item.getFileName().toString();
                        if (!name.endsWith(category[1] + "Control.java")) {
                            continue;
                        }
                        String content = Files.readString(item);
                        assertTrue(item + " 未按约定整段注释停用", content.stripLeading().startsWith("// 该类已停用"));
                        count++;
                    }
                }
            }
        }
        assertTrue("停用的方言控件数量异常：" + count, count >= 44);
    }

    /**
     * 列出指定方言、类别的模型文件
     *
     * @param dialect  方言
     * @param category 类别
     * @return 文件列表
     * @throws IOException 异常
     */
    private List<Path> models(String dialect, String[] category) throws IOException {
        Path dir = Path.of("src/main/java/cn/oyzh/easyshell", dialect, category[0]);
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return files;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path item : stream.filter(Files::isRegularFile).toList()) {
                String name = item.getFileName().toString();
                if (name.endsWith(category[1] + ".java")) {
                    files.add(item);
                }
            }
        }
        return files;
    }
}
