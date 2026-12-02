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
 * 各方言的 *Control 只声明自己的字段类型与方言特有控件，控件的创建与绑定必须走
 * {@code cn.oyzh.easyshell.db} 下的公共构造器，禁止再各写一份。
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
     * 控件类别与公共构造器
     */
    private static final List<String[]> CATEGORIES = List.of(
            new String[]{"column", "Column", "ShellDBColumnControlHelper"},
            new String[]{"check", "Check", "ShellDBCheckControlHelper"},
            new String[]{"index", "Index", "ShellDBIndexControlHelper"},
            new String[]{"trigger", "Trigger", "ShellDBTriggerControlHelper"},
            new String[]{"foreignKey", "ForeignKey", "ShellDBForeignKeyControlHelper"});

    /**
     * 允许保留自有控件构造的节点（重命名时需同步重建定义、方言独有的唯一约束等）
     */
    private static final List<String> CONSTRUCT_ALLOWED = List.of(
            "h2/index/H2IndexControl.java",
            "sqlite/index/SQLiteIndexControl.java");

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
     * 各方言控件统一委托公共构造器
     */
    @Test
    public void dialactControlsDelegateToHelpers() throws Exception {
        int count = 0;
        for (String dialect : DIALECTS) {
            for (String[] category : CATEGORIES) {
                for (Path file : this.controls(dialect, category)) {
                    String content = Files.readString(file);
                    assertTrue(file + " 未使用 " + category[2],
                            content.contains(category[2] + "."));
                    count++;
                }
            }
        }
        assertTrue("方言控件数量异常：" + count, count >= 44);
    }

    /**
     * 禁止在方言控件内重复创建通用控件
     */
    @Test
    public void genericWidgetsAreNotDuplicated() throws Exception {
        for (String dialect : DIALECTS) {
            for (String[] category : CATEGORIES) {
                for (Path file : this.controls(dialect, category)) {
                    if (CONSTRUCT_ALLOWED.stream().anyMatch(file.toString()::endsWith)) {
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
     * 模型到控件的复制统一走公共构造器
     */
    @Test
    public void copyFactoryDelegatesToHelper() throws Exception {
        for (String dialect : DIALECTS) {
            for (String[] category : CATEGORIES) {
                for (Path file : this.controls(dialect, category)) {
                    String content = Files.readString(file);
                    assertTrue(file + " 的 of() 未走公共构造器", content.contains("::new);"));
                    assertFalse(file + " 的 of() 仍在手工复制", content.contains("control.copy("));
                }
            }
        }
    }

    /**
     * 列出指定方言、类别的控件文件
     *
     * @param dialect  方言
     * @param category 类别
     * @return 文件列表
     * @throws IOException 异常
     */
    private List<Path> controls(String dialect, String[] category) throws IOException {
        Path dir = Path.of("src/main/java/cn/oyzh/easyshell", dialect, category[0]);
        // 直接按后缀匹配，避免各方言类名前缀不一致
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return files;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path item : stream.filter(Files::isRegularFile).toList()) {
                String name = item.getFileName().toString();
                if (name.endsWith(category[1] + "Control.java")) {
                    files.add(item);
                }
            }
        }
        if (files.isEmpty()) {
            throw new IOException("未找到控件：" + dialect + "/" + category[0]);
        }
        return files;
    }

}
