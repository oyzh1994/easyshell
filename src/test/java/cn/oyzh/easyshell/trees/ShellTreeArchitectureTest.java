package cn.oyzh.easyshell.trees;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 数据库树节点架构测试。
 * <p>
 * 固定按对象类型独立实现的结构：表、视图、函数、过程、事件、序列各自一套节点与分组基类，
 * 根节点由各方言独立实现，不再存在统一的数据库对象节点抽象。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellTreeArchitectureTest {

    /**
     * JDBC 方言目录
     */
    private static final List<String> DIALECTS = List.of(
            "mysql", "mariadb", "oracle", "postgresql", "sqlserver", "db2", "dameng", "h2", "sqlite");

    /**
     * 对象类别与对应基类后缀
     */
    private static final List<String[]> KINDS = List.of(
            new String[]{"table", "Table"},
            new String[]{"view", "View"},
            new String[]{"function", "Function"},
            new String[]{"procedure", "Procedure"},
            new String[]{"event", "Event"},
            new String[]{"sequence", "Sequence"});

    /**
     * 已移除的统一对象抽象
     */
    private static final List<String> REMOVED_ABSTRACTIONS = List.of(
            "DBObjectTreeItem",
            "DBObjectActions",
            "DBObjectCapability",
            "DBObjectKind",
            "DBObjectMenuSupport",
            "DBObjectGroupTreeItem",
            "DBRootTreeItem",
            "DBScopeType",
            "DBScopeOwner",
            "DBScopeTreeItem",
            "DBTypeScopeTreeItem");

    /**
     * 统一对象抽象已全部移除
     */
    @Test
    public void unifiedObjectAbstractionsAreRemoved() {
        for (String name : REMOVED_ABSTRACTIONS) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db", name + ".java");
            assertFalse(file.toString(), Files.exists(file));
        }
    }

    /**
     * 各类型对象基类彼此独立，不共用对象父类
     */
    @Test
    public void objectBasesAreIndependent() throws Exception {
        for (String[] kind : KINDS) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object",
                    "ShellDB" + kind[1] + "TreeItem.java");
            String content = Files.readString(file);
            assertTrue(file.toString(), content.contains("extends ShellDBTreeItem<"));
            for (String[] other : KINDS) {
                if (other[1].equals(kind[1])) {
                    continue;
                }
                assertFalse(file + " 不应继承 " + other[1],
                        content.contains("extends ShellDB" + other[1] + "TreeItem<"));
            }
        }
    }

    /**
     * 各类型分组基类彼此独立
     */
    @Test
    public void groupBasesAreIndependent() throws Exception {
        for (String[] kind : KINDS) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group",
                    "ShellDB" + kind[1] + "GroupTreeItem.java");
            String content = Files.readString(file);
            assertTrue(file.toString(), content.contains("extends ShellDBTreeItem<"));
            assertTrue(file.toString(), content.contains("implements ShellDBGroupItem"));
            for (String[] other : KINDS) {
                if (other[1].equals(kind[1])) {
                    continue;
                }
                assertFalse(file + " 不应继承 " + other[1],
                        content.contains("extends ShellDB" + other[1] + "GroupTreeItem<"));
            }
        }
    }

    /**
     * 各方言叶子节点继承对应类型基类
     */
    @Test
    public void leafNodesExtendTypedBases() throws Exception {
        int count = 0;
        for (String dialect : DIALECTS) {
            for (String[] kind : KINDS) {
                Path dir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, kind[0]);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                try (Stream<Path> stream = Files.list(dir)) {
                    for (Path file : stream.filter(Files::isRegularFile).toList()) {
                        String name = file.getFileName().toString();
                        if (!name.endsWith("TreeItem.java") || name.endsWith("sTreeItem.java")) {
                            continue;
                        }
                        String content = Files.readString(file);
                        assertTrue(file.toString(), content.contains("extends ShellDB" + kind[1] + "TreeItem<"));
                        count++;
                    }
                }
            }
        }
        assertEquals(42, count);
    }

    /**
     * 各方言分组节点继承对应类型分组基类
     */
    @Test
    public void groupNodesExtendTypedGroupBases() throws Exception {
        int count = 0;
        for (String dialect : DIALECTS) {
            for (String[] kind : KINDS) {
                Path dir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, kind[0]);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                try (Stream<Path> stream = Files.list(dir)) {
                    for (Path file : stream.filter(Files::isRegularFile).toList()) {
                        String name = file.getFileName().toString();
                        if (!name.endsWith("sTreeItem.java")) {
                            continue;
                        }
                        String content = Files.readString(file);
                        // 同类薄子类不计入（如 H2 函数/过程共用例程分组），只校验真正持有实现的节点
                        if (content.matches("(?s).*extends Shell\\w+sTreeItem\\b.*")) {
                            continue;
                        }
                        assertTrue(file.toString(), content.contains("extends ShellDB" + kind[1] + "GroupTreeItem<"));
                        count++;
                    }
                }
            }
        }
        assertEquals(42, count);
    }

    /**
     * 根节点由各方言独立实现，直接继承 ShellDBTreeItem
     */
    @Test
    public void rootNodesAreDialectOwned() throws Exception {
        int count = 0;
        for (String dialect : DIALECTS) {
            Path dir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "root");
            assertTrue(dir.toString(), Files.isDirectory(dir));
            try (Stream<Path> stream = Files.list(dir)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    if (!name.endsWith("RootTreeItem.java")) {
                        continue;
                    }
                    String content = Files.readString(file);
                    assertTrue(file.toString(), content.contains("extends ShellDBTreeItem<"));
                    assertTrue(file.toString(), content.contains("implements ShellDBScopeItem"));
                    assertTrue(file.toString(), content.contains("public void loadChild()"));
                    assertTrue(file.toString(), content.contains("public List<MenuItem> getMenuItems()"));
                    count++;
                }
            }
        }
        assertEquals(9, count);
    }

    /**
     * 作用域节点按数据库、模式独立实现
     * <p>
     * 数据库节点有两种形态：库与模式扁平的方言（如 MySQL、MariaDB）子节点为对象分组，
     * 直接继承 {@code ShellDBDatabaseTreeItem}；库与模式分层的方言（如 PostgreSQL、SqlServer、DB2）
     * 子节点为模式节点，直接继承 {@code ShellDBTreeItem} 并标记为作用域节点。
     * 无论哪种形态，数据库节点都不得与模式节点共用父类。
     */
    @Test
    public void scopeNodesAreIndependent() throws Exception {
        for (String dialect : DIALECTS) {
            Path databaseDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "database");
            if (Files.isDirectory(databaseDir)) {
                for (Path file : this.list(databaseDir, "DatabaseTreeItem.java")) {
                    String content = Files.readString(file);
                    // 扁平库：子节点为对象分组
                    boolean flat = content.contains("extends ShellDBDatabaseTreeItem<");
                    // 分层库：子节点为模式节点
                    boolean hierarchical = content.contains("extends ShellDBTreeItem<")
                            && content.contains("implements ShellDBScopeItem");
                    assertTrue(file.toString(), flat || hierarchical);
                    assertFalse(file.toString(), content.contains("extends ShellDBSchemaTreeItem<"));
                }
            }
            Path schemaDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "schema");
            if (Files.isDirectory(schemaDir)) {
                for (Path file : this.list(schemaDir, "SchemaTreeItem.java")) {
                    String content = Files.readString(file);
                    assertTrue(file.toString(), content.contains("extends ShellDBSchemaTreeItem<"));
                    assertFalse(file.toString(), content.contains("extends ShellDBDatabaseTreeItem<"));
                }
            }
        }
    }

    /**
     * 凌晨删除的树节点文件已恢复并整体注释
     */
    @Test
    public void removedNodeFilesAreRestoredAsComments() throws Exception {
        int count = 0;
        for (Path file : this.commentedFiles()) {
            count++;
        }
        assertTrue("恢复的注释文件数量异常：" + count, count >= 138);
    }

    /**
     * 找出已整体注释的树节点文件
     *
     * @return 文件列表
     * @throws IOException 异常
     */
    private List<Path> commentedFiles() throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            for (Path file : stream.filter(Files::isRegularFile).toList()) {
                String relative = file.toString();
                // 仅检查 JDBC 方言目录
                if (DIALECTS.stream().noneMatch(dialect -> relative.contains("/trees/" + dialect + "/"))) {
                    continue;
                }
                String name = file.getFileName().toString();
                if (!name.endsWith("TreeItemValue.java")
                        && !name.endsWith("TreeItemFilter.java")
                        && !name.matches("Shell(Mysql|Mariadb|H2)TreeItem\\.java")) {
                    continue;
                }
                String content = Files.readString(file);
                // 整体注释：去掉注释行后为空
                String stripped = content.replaceAll("(?m)^//.*$", "").strip();
                assertTrue(file.toString(), stripped.isEmpty());
                files.add(file);
            }
        }
        return files;
    }

    /**
     * 列出指定后缀的文件
     *
     * @param dir    目录
     * @param suffix 后缀
     * @return 文件列表
     * @throws IOException 异常
     */
    private List<Path> list(Path dir, String suffix) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().endsWith(suffix))
                    .toList();
        }
    }
}
