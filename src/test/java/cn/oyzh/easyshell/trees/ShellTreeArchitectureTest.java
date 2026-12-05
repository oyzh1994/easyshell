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
     * 对象节点目录
     * <p>
     * 这些节点只描述对象本身，作用域维度必须沿父链解析，不得各自覆写。
     */
    private static final List<String> OBJECT_FAMILIES = List.of(
            "table", "view", "function", "procedure", "sequence");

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
     * 作用域维度只在接口与基类声明一次
     * <p>
     * 库名与模式名由 {@code ShellDBScopeItem} 约定，库节点基类自报库名、模式节点基类自报模式名，
     * 方言目录不得重复声明，否则改一处漏一处的老问题会重新长回来。
     *
     * @throws Exception 异常
     */
    @Test
    public void scopeDimensionsDeclaredOnce() throws Exception {
        Path scopeItem = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBScopeItem.java");
        String content = Files.readString(scopeItem);
        assertTrue(scopeItem.toString(), content.contains("default String dbName()"));
        assertTrue(scopeItem.toString(), content.contains("default String schema()"));

        // 只服务 H2/SQLite 的补丁接口已被接口维度方法取代：文件按约定整段注释保留，不得再声明或实现
        Path legacyScopeItem = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBDatabaseScopeItem.java");
        assertTrue("ShellDBDatabaseScopeItem 应保留为注释", Files.exists(legacyScopeItem));
        assertFalse("ShellDBDatabaseScopeItem 不得再声明接口",
                stripComments(Files.readString(legacyScopeItem)).contains("interface ShellDBDatabaseScopeItem"));
        try (Stream<Path> stream = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            for (Path file : stream.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().endsWith(".java")).toList()) {
                assertFalse(file + " 不得再实现 ShellDBDatabaseScopeItem",
                        stripComments(Files.readString(file)).contains("implements ShellDBDatabaseScopeItem"));
            }
        }

        for (String dialect : DIALECTS) {
            Path databaseDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "database");
            if (Files.isDirectory(databaseDir)) {
                for (Path file : this.list(databaseDir, "DatabaseTreeItem.java")) {
                    // 注释掉的旧实现不算重复声明，比对前先剥离注释
                    String source = stripComments(Files.readString(file));
                    // 扁平库节点继承 ShellDBDatabaseTreeItem，维度由基类统一回答；
                    // 分层库节点直接继承 ShellDBTreeItem，没有共用基类，只能各自自报
                    if (!source.contains("extends ShellDBDatabaseTreeItem<")) {
                        continue;
                    }
                    assertFalse(file + " 重复声明 dbName", source.contains("public String dbName()"));
                    assertFalse(file + " 重复声明 scopeName", source.contains("public String scopeName()"));
                }
            }
            Path schemaDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "schema");
            if (Files.isDirectory(schemaDir)) {
                for (Path file : this.list(schemaDir, "SchemaTreeItem.java")) {
                    assertFalse(file + " 重复声明 schema",
                            stripComments(Files.readString(file)).contains("public String schema()"));
                }
            }
            // 表/视图/函数/过程/序列节点不得各自覆写维度：历史上 26 处
            // schema(){ return this.dbName(); } 把库名当模式名（分层方言错、Oracle/达梦返回 null）
            for (String family : OBJECT_FAMILIES) {
                Path familyDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, family);
                if (!Files.isDirectory(familyDir)) {
                    continue;
                }
                for (Path file : this.list(familyDir, "TreeItem.java")) {
                    String source = stripComments(Files.readString(file));
                    assertFalse(file + " 重复声明 schema", source.contains("public String schema()"));
                    assertFalse(file + " 重复声明 dbName", source.contains("public String dbName()"));
                    assertFalse(file + " 重复声明 scopeName", source.contains("public String scopeName()"));
                }
            }
        }
    }

    /**
     * 连接信息访问器只在基类声明一次
     * <p>
     * {@code info()} / {@code infoName()} 与 {@code connect()} / {@code connectName()} 完全等价，
     * 历史上每个节点都复制一份 {@code this.parent().info()} 转发；现已统一到
     * {@link cn.oyzh.easyshell.trees.db.ShellDBTreeItem}，旧实现按约定注释保留，新代码不得再声明。
     *
     * @throws Exception 异常
     */
    @Test
    public void connectionAccessorsDeclaredOnce() throws Exception {
        Path base = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java");
        String baseSource = stripComments(Files.readString(base));
        assertTrue("基类应提供 connect()", baseSource.contains("public ShellConnect connect()"));
        assertTrue("基类应提供 connectName()", baseSource.contains("public String connectName()"));
        assertFalse("基类不应再声明 info()", baseSource.contains("public ShellConnect info()"));
        assertFalse("基类不应再声明 infoName()", baseSource.contains("public String infoName()"));

        for (String dialect : DIALECTS) {
            Path dialectDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect);
            if (!Files.isDirectory(dialectDir)) {
                continue;
            }
            try (Stream<Path> stream = Files.walk(dialectDir)) {
                for (Path file : stream.filter(Files::isRegularFile)
                        .filter(f -> f.getFileName().toString().endsWith(".java")).toList()) {
                    // 注释掉的旧实现不算重复声明，比对前先剥离注释
                    String source = stripComments(Files.readString(file));
                    assertFalse(file + " 重复声明 info", source.contains("public ShellConnect info()"));
                    assertFalse(file + " 重复声明 infoName", source.contains("public String infoName()"));
                }
            }
        }
    }

    /**
     * 剥离注释
     * <p>
     * 旧实现按约定以注释形式保留，声明校验必须只看真实代码，否则注释会误判为重复声明。
     *
     * @param source 源码
     * @return 去掉块注释与行注释后的源码
     */
    private static String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        stripped = stripped.replaceAll("(?m)^\\s*//.*$", "");
        return stripped.replaceAll("\\s//.*$", "");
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
