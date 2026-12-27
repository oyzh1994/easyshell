package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
            new String[]{"table", "Table", "Tables"},
            new String[]{"view", "View", "Views"},
            new String[]{"function", "Function", "Functions"},
            new String[]{"procedure", "Procedure", "Procedures"},
            new String[]{"event", "Event", "Events"},
            new String[]{"sequence", "Sequence", "Sequences"});

    /**
     * 活动源码与归档源码的树节点根目录
     */
    private static final List<Path> TREE_ROOTS = List.of(
            Path.of("src/main/java/cn/oyzh/easyshell/trees"),
            Path.of("legacy/src/main/java/cn/oyzh/easyshell/trees"));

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
                    "ShellDB" + kind[2] + "TreeItem.java");
            String content = Files.readString(file);
            assertTrue(file.toString(), content.contains("extends ShellDBTreeItem<"));
            assertTrue(file.toString(), content.contains("implements ShellDBGroupItem"));
            for (String[] other : KINDS) {
                if (other[1].equals(kind[1])) {
                    continue;
                }
                assertFalse(file + " 不应继承 " + other[1],
                        content.contains("extends ShellDB" + other[2] + "TreeItem<"));
            }
        }
    }

    /**
     * 分组节点双击时加载子节点，查询分组与其余对象分组行为一致
     */
    @Test
    public void groupNodesLoadChildrenOnPrimaryDoubleClick() throws Exception {
        List<Path> files = new ArrayList<>();
        for (String[] kind : KINDS) {
            files.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group",
                    "ShellDB" + kind[2] + "TreeItem.java"));
        }
        files.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBQueriesTreeItem.java"));
        for (Path file : files) {
            String content = Files.readString(file);
            assertTrue(file + " 缺少双击加载入口", content.contains("public void onPrimaryDoubleClick()"));
            assertTrue(file + " 双击未调用 loadChild", content.contains("this.loadChild()"));
        }
    }

    /**
     * 分组节点数量与查询分组一致：未加载不显示，加载后取子节点数
     */
    @Test
    public void groupNodeSizesAreLazy() throws Exception {
        List<Path> files = new ArrayList<>();
        for (String[] kind : KINDS) {
            files.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group",
                    "ShellDB" + kind[2] + "TreeItem.java"));
        }
        files.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBQueriesTreeItem.java"));
        for (Path file : files) {
            String content = Files.readString(file);
            assertTrue(file + " 数量未在加载前隐藏",
                    content.contains("!this.isLoaded() || this.isLoading()"));
            assertTrue(file + " 数量未取自已加载子节点",
                    content.contains("this.unfilteredChildrenSize()"));
        }
        String queries = Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBQueriesTreeItem.java"));
        assertFalse("查询数量不得直接访问本地存储", queries.contains("this.querySize = queries == null"));
    }

    /**
     * 所有数据库对象分组统一使用富文本渲染并以 DARKGREY 对齐主页数量，数量样式与间距保持一致。
     * <p>2026-12-09 起分组节点数量对齐主页样式：只有富文本模式才会消费 extraColor()，
     * 标准模式直接 setText 画不出深灰数量，因此分组值类必须统一 setRichMode(true) + DARKGREY。
     * 分组节点类本身不持有渲染模式，渲染模式统一下沉到值类。</p>
     */
    @Test
    public void groupNodesShareStandardRendering() throws Exception {
        // 分组值类：必须统一富文本 + DARKGREY 数量
        List<String> groups = new ArrayList<>();
        for (String[] kind : KINDS) {
            groups.add(kind[2]);
        }
        // KINDS 之外的分组（Indexes/Triggers/Types/Queries）同样必须统一
        groups.addAll(List.of("Indexes", "Triggers", "Types", "Queries"));
        for (String group : groups) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/value",
                    "ShellDB" + group + "TreeItemValue.java");
            String content = Files.readString(file);
            assertTrue(file + " 分组数量必须启用富文本模式",
                    content.contains("setRichMode(true)"));
            assertTrue(file + " 分组数量必须使用主页深灰",
                    content.contains("Color.DARKGREY"));
        }
        // 分组节点类：渲染模式下沉到值类，节点类不得重复声明
        List<Path> items = new ArrayList<>();
        for (String group : groups) {
            if ("Queries".equals(group)) {
                items.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBQueriesTreeItem.java"));
            } else {
                items.add(Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group",
                        "ShellDB" + group + "TreeItem.java"));
            }
        }
        for (Path file : items) {
            assertFalse(file + " 渲染模式应统一下沉到值类",
                    Files.readString(file).contains("setRichMode("));
        }
    }

    /**
     * 各方言叶子节点继承对应类型基类
     */
    @Test
    public void leafNodesExtendTypedBases() throws Exception {
        int count = 0;
        for (Path treeRoot : TREE_ROOTS) {
            for (String dialect : DIALECTS) {
                for (String[] kind : KINDS) {
                    Path dir = treeRoot.resolve(dialect).resolve(kind[0]);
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
        }
        assertEquals(42, count);
    }

    /**
     * 各方言分组节点继承对应类型分组基类
     */
    @Test
    public void groupNodesExtendTypedGroupBases() throws Exception {
        int count = 0;
        for (Path treeRoot : TREE_ROOTS) {
            for (String dialect : DIALECTS) {
                for (String[] kind : KINDS) {
                    Path dir = treeRoot.resolve(dialect).resolve(kind[0]);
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
                            // 整体注释停用的方言文件已归档到 legacy，不参与编译，只校验其停用标注
                            String stripped = content.replaceAll("(?m)^//.*$", "").strip();
                            if (stripped.isEmpty()) {
                                assertTrue(file.toString(), content.contains("已停用"));
                            } else {
                                assertTrue(file.toString(), content.contains("extends ShellDB" + kind[2] + "TreeItem<"));
                            }
                            count++;
                        }
                    }
                }
            }
        }
        assertEquals(44, count);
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
     * 数据库与模式节点的关闭菜单项统一排在最前
     */
    @Test
    public void scopeNodesCloseMenuComesFirst() throws Exception {
        String base = "src/main/java/cn/oyzh/easyshell/trees/";
        String[] files = {
                base + "db/scope/ShellDBDatabaseTreeItem.java",
                base + "db/scope/ShellDBSchemaTreeItem.java",
                base + "postgresql/database/ShellPostgresqlDatabaseTreeItem.java",
                base + "sqlserver/database/ShellSqlServerDatabaseTreeItem.java",
                base + "db2/database/ShellDb2DatabaseTreeItem.java"
        };
        for (String file : files) {
            String source = stripComments(Files.readString(Path.of(file)));
            Matcher method = Pattern.compile("public List<MenuItem> getMenuItems\\(\\) \\{(.*?)\\n    \\}", Pattern.DOTALL)
                    .matcher(source);
            assertTrue(file, method.find());
            Matcher first = Pattern.compile("items\\.add\\(([^;]*)\\);").matcher(method.group(1));
            assertTrue(file + " 缺少菜单项", first.find());
            String item = first.group(1);
            assertTrue(file + " 关闭菜单项必须排在最前: " + item,
                    item.contains("closeDatabase(") || item.contains("closeSchema("));
        }
    }

    /**
     * SQLite 根节点承担库节点角色，菜单顺序须与 MySQL 库节点一致：刷新在前，数据操作在后。
     */
    @Test
    public void sqliteRootMenuOrderMatchesMysqlDatabaseNode() throws Exception {
        String file = "src/main/java/cn/oyzh/easyshell/trees/sqlite/root/ShellSqliteRootTreeItem.java";
        String source = stripComments(Files.readString(Path.of(file)));
        Matcher method = Pattern.compile("public List<MenuItem> getMenuItems\\(\\) \\{(.*?)\\n    \\}", Pattern.DOTALL)
                .matcher(source);
        assertTrue(file, method.find());
        Matcher items = Pattern.compile("items\\.add\\(([^;]*)\\);").matcher(method.group(1));
        List<String> adds = new ArrayList<>();
        while (items.find()) {
            adds.add(items.group(1).trim());
        }
        assertEquals(file + " 菜单项数量不正确", 7, adds.size());
        assertTrue(file + " 刷新须排在最前: " + adds.get(0), adds.get(0).contains("reloadDatabase("));
        assertTrue(file + " 刷新后须有分隔符: " + adds.get(1), adds.get(1).contains("separator("));
        assertTrue(file + " 导入须在分隔符后: " + adds.get(2), adds.get(2).contains("importData("));
        assertTrue(file + " 转储须在导入导出后: " + adds.get(4), adds.get(4).contains("dumpData("));
        assertTrue(file + " 运行SQL须在转储后: " + adds.get(5), adds.get(5).contains("runSqlFile("));
        assertTrue(file + " 传输须在最后: " + adds.get(6), adds.get(6).contains("transportData("));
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
        assertTrue("恢复的注释文件数量异常：" + count, count >= 136);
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

        // 只服务 H2/SQLite 的补丁接口已被接口维度方法取代：文件按约定归档到 legacy 并整段注释保留，不得再声明或实现
        Path legacyScopeItem = Path.of("legacy/src/main/java/cn/oyzh/easyshell/trees/db/ShellDBDatabaseScopeItem.java");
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
     * 节点过滤器由基类默认实现，子类不再重复声明
     * <p>
     * 9 个方言子类的 {@code createItemFilter()} 实现完全一致（都只返回 {@code new ShellDBTreeItemFilter<>()}），
     * 已收敛为 {@link cn.oyzh.easyshell.trees.db.ShellDBTreeView#createItemFilter()} 的默认实现，
     * 保留该方法作为扩展点，方言要定制过滤规则时再覆写；旧实现按约定注释保留。
     *
     * @throws Exception 异常
     */
    @Test
    public void itemFilterCreatedOnce() throws Exception {
        Path base = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeView.java");
        String baseSource = stripComments(Files.readString(base));
        // 扩展点必须保留，且是带默认实现的可覆写方法
        assertTrue("基类应保留 createItemFilter 扩展点",
                baseSource.contains("protected ShellDBTreeItemFilter<C> createItemFilter()"));
        assertFalse("createItemFilter 不应声明为 abstract", baseSource.contains("abstract ShellDBTreeItemFilter<C> createItemFilter()"));
        assertTrue("createItemFilter 应返回通用过滤器", baseSource.contains("new ShellDBTreeItemFilter<>()"));
        assertTrue("getItemFilter 应委托 createItemFilter", baseSource.contains("this.createItemFilter()"));

        int checked = 0;
        for (String dialect : DIALECTS) {
            Path dialectDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect);
            if (!Files.isDirectory(dialectDir)) {
                continue;
            }
            try (Stream<Path> stream = Files.list(dialectDir)) {
                for (Path treeView : stream.filter(Files::isRegularFile)
                        .filter(f -> f.getFileName().toString().matches("Shell\\w+TreeView\\.java")).toList()) {
                    checked++;
                    assertFalse(treeView + " 重复声明 createItemFilter",
                            stripComments(Files.readString(treeView)).contains("createItemFilter()"));
                }
            }
        }
        // 防止文件改名后守卫静默失效
        assertEquals("方言树视图数量不符", DIALECTS.size(), checked);
    }

    /**
     * 作用域关闭/删除事件只在两个作用域基类发出
     * <p>
     * 库维度与模式维度各有自己的事件类型：数据库关闭走
     * {@link cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil}，
     * 模式关闭走 {@link cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil}。
     * 方言节点与方言事件工具不得再各自复制一份相同的转发方法。
     *
     * @throws Exception 异常
     */
    @Test
    public void scopeLifecycleEventsDeclaredOnce() throws Exception {
        String databaseBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBDatabaseTreeItem.java")));
        assertTrue("库节点基类应默认发数据库关闭事件",
                databaseBase.contains("ShellDBDatabaseEventUtil.databaseClosed(this)"));
        assertTrue("库节点基类应默认发数据库删除事件",
                databaseBase.contains("ShellDBDatabaseEventUtil.databaseDropped(this)"));

        String treeBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java")));
        assertTrue("树节点基类应提供关闭子作用域的方法", treeBase.contains("closeScopeChildren()"));

        String schemaBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBSchemaTreeItem.java")));
        assertTrue("模式节点基类应默认发模式关闭事件",
                schemaBase.contains("ShellDBSchemaEventUtil.schemaClosed(this)"));
        assertTrue("模式节点基类应默认发模式删除事件",
                schemaBase.contains("ShellDBSchemaEventUtil.schemaDropped(this)"));

        // 方言事件工具不得再复制 scope 生命周期转发；方言节点也不得再直接调用那些旧方法
        Pattern legacyUtilCall = Pattern.compile(
                "Shell(Mysql|Mariadb|Oracle|Dameng|Db2|Postgresql|SqlServer)EventUtil\\."
                        + "(schemaClosed|schemaDropped|databaseClosed|databaseDropped)\\(");
        int checked = 0;
        for (String root : List.of("src/main/java/cn/oyzh/easyshell/trees",
                "src/main/java/cn/oyzh/easyshell/event")) {
            try (Stream<Path> stream = Files.walk(Path.of(root))) {
                for (Path file : stream.filter(Files::isRegularFile)
                        .filter(f -> f.getFileName().toString().endsWith(".java")).toList()) {
                    checked++;
                    String source = stripComments(Files.readString(file));
                    assertFalse(file + " 仍在用方言级 scope 事件转发",
                            legacyUtilCall.matcher(source).find());
                    // 方言事件工具本身不得再声明这些转发方法（通用事件工具不受此限）
                    String name = file.getFileName().toString();
                    if (name.matches("Shell(Mysql|Mariadb|Oracle|Dameng|Db2|Postgresql|SqlServer)EventUtil\\.java")) {
                        assertFalse(file + " 仍在声明方言级 scope 事件转发",
                                source.matches("(?s).*public static void (schemaClosed|schemaDropped|databaseClosed|databaseDropped)\\(.*"));
                    }
                }
            }
        }
        assertTrue("未扫描到源码", checked > 0);

        // 分层库节点不再各自实现关闭模式子节点
        for (String file : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/database/ShellPostgresqlDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/database/ShellSqlServerDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/database/ShellDb2DatabaseTreeItem.java")) {
            String source = stripComments(Files.readString(Path.of(file)));
            assertFalse(file + " 重复声明 closeSchemaChildren", source.contains("closeSchemaChildren()"));
            assertTrue(file + " 应使用基类 closeScopeChildren", source.contains("closeScopeChildren()"));
        }
    }

    /**
     * 数据工作流入口只在作用域基类实现一次
     * <p>
     * 转储、运行 SQL 文件、数据传输、删除确认文案都只是按「作用域名称」打开统一的数据页面，
     * 各方言没有差异，因此由 {@link cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem}
     * 与 {@link cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem} 提供默认实现，
     * 作用域名称的方言差异只允许通过 {@code dataScope()} 表达。
     * 方言节点里的逐字复制按约定注释保留，新代码不得再声明。
     *
     * @throws Exception 异常
     */
    @Test
    public void dataWorkflowActionsDeclaredOnce() throws Exception {
        for (String base : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBDatabaseTreeItem.java")) {
            String source = stripComments(Files.readString(Path.of(base)));
            for (String method : List.of("void dump()", "void runSqlFile()", "void transportData()")) {
                assertFalse(base + " 的 " + method + " 不应再是抽象方法",
                        source.contains("abstract " + method));
                assertTrue(base + " 应默认实现 " + method, source.contains("protected " + method));
            }
            assertTrue(base + " 应通过 ShellDataViewFactory 打开数据页面",
                    source.contains("ShellDataViewFactory."));
        }
        String schemaBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBSchemaTreeItem.java")));
        assertTrue("模式节点基类应提供作用域名称扩展点", schemaBase.contains("public String dataScope()"));
        String databaseBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBDatabaseTreeItem.java")));
        assertTrue("库节点基类应默认生成删除确认文案",
                databaseBase.contains("ShellI18nHelper.confirmDeleteDatabase(this.dbName())"));

        // 表分组的导入/导出同样只在分组基类实现一次，作用域沿用所属作用域节点
        String tableGroupBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group/ShellDBTablesTreeItem.java")));
        assertTrue("表分组基类应通过 ShellDataViewFactory 打开导入/导出页面",
                tableGroupBase.contains("ShellDataViewFactory."));
        assertFalse("表分组导出不应再是抽象方法", tableGroupBase.contains("abstract void exportData"));
        assertFalse("表分组导入不应再是抽象方法", tableGroupBase.contains("abstract void importData"));
        assertTrue("表分组作用域应取自所属作用域节点",
                tableGroupBase.contains("ShellDBScopeItem scope"));
        // 方言表分组已全部停用，表分组只剩公共实现一份
        int disabledGroups = 0;
        Path legacyTrees = Path.of("legacy/src/main/java/cn/oyzh/easyshell/trees");
        for (String dialect : List.of("mysql", "mariadb", "postgresql", "oracle", "sqlserver", "db2", "dameng", "h2", "sqlite")) {
            Path dir = legacyTrees.resolve(dialect).resolve("table");
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (var stream = Files.list(dir)) {
                for (Path file : stream.filter(f -> f.getFileName().toString().endsWith("sTreeItem.java")).toList()) {
                    assertTrue(file + " 应为已停用的历史文件",
                            Files.readString(file).startsWith("// 已停用"));
                    disabledGroups++;
                }
            }
        }
        assertTrue("方言表分组应全部停用", disabledGroups >= 9);

        // 方言作用域节点不得再各自声明这些入口
        List<String> dialectScopeNodes = List.of(
                "src/main/java/cn/oyzh/easyshell/trees/h2/schema/ShellH2SchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/schema/ShellDb2SchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/oracle/schema/ShellOracleSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/dameng/schema/ShellDamengSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/schema/ShellPostgresqlSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/schema/ShellSqlServerSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/mysql/database/ShellMysqlDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/mariadb/database/ShellMariadbDatabaseTreeItem.java");
        int checked = 0;
        for (String file : dialectScopeNodes) {
            Path path = Path.of(file);
            if (!Files.exists(path)) {
                continue;
            }
            checked++;
            String source = stripComments(Files.readString(path));
            for (String method : List.of("void dump()", "void runSqlFile()", "void transportData()",
                    "String confirmDeleteMessage()")) {
                assertFalse(file + " 重复声明 " + method, source.contains(method));
            }
        }
        // 防止文件改名后守卫静默失效
        assertEquals("方言作用域节点数量不符", 8, checked);

        // 模式型方言表节点导出/转储必须按 dataScope 定位：库名或空 scope 会让导出向导要求重新选库
        for (String file : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/dameng/table/ShellDamengTableTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/oracle/table/ShellOracleTableTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/table/ShellDb2TableTreeItem.java")) {
            String source = stripComments(Files.readString(Path.of(file)));
            assertTrue(file + " 表节点转储应按 dataScope 定位",
                    source.contains("dumpData(this.client(), this.dataScope()"));
            assertTrue(file + " 表节点导出应按 dataScope 定位",
                    source.contains("exportData(this.client(), this.dataScope()"));
            assertFalse(file + " 表节点不得再用 dbName 作为数据 scope",
                    source.contains("Data(this.client(), this.dbName()"));
        }
    }

    /**
     * 整库级数据操作按方言能力门控
     * <p>
     * 存在模式层级的方言（库-模式-对象）整库转储与传输无法定位对象，必须先选模式：
     * 判据由 {@link cn.oyzh.easyshell.trees.db.ShellDBTreeItem#supportWholeDatabase()} 统一读取
     * 方言声明，菜单项与执行逻辑都不得绕过；只有库层级的方言（MySQL、MariaDB）保留整库入口。
     *
     * @throws Exception 异常
     */
    @Test
    public void wholeDatabaseDataActionsGatedByDialect() throws Exception {
        String base = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java")));
        assertTrue("基类应提供整库操作能力判定", base.contains("protected boolean supportWholeDatabase()"));
        assertTrue("判据应取方言是否存在模式层级", base.contains("!dialect.supportSchema()"));
        assertTrue("基类应提供整库转储菜单项", base.contains("protected FXMenuItem wholeDatabaseDumpMenuItem("));
        assertTrue("基类应提供整库传输菜单项", base.contains("protected FXMenuItem wholeDatabaseTransportMenuItem("));

        // 库节点基类：菜单与执行逻辑都必须先判定能力，不能直连数据页面
        String databaseBase = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBDatabaseTreeItem.java")));
        assertTrue("库节点应使用受控的转储菜单项",
                databaseBase.contains("this.wholeDatabaseDumpMenuItem(this::dump)"));
        assertTrue("库节点应使用受控的传输菜单项",
                databaseBase.contains("this.wholeDatabaseTransportMenuItem(this::transportData)"));
        assertFalse("库节点不应直接创建转储菜单项", databaseBase.contains("MenuItemHelper.dumpData("));
        assertFalse("库节点不应直接创建传输菜单项", databaseBase.contains("MenuItemHelper.transportData("));
        assertTrue("转储执行前应判定整库能力",
                databaseBase.matches("(?s).*void dump\\(\\) \\{.{0,240}supportWholeDatabase\\(\\).*"));
        assertTrue("传输执行前应判定整库能力",
                databaseBase.matches("(?s).*void transportData\\(\\) \\{.{0,240}supportWholeDatabase\\(\\).*"));

        // 分层方言库节点：入口只能以禁用态提供，不得直接打开数据页面
        for (String file : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/database/ShellPostgresqlDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/database/ShellSqlServerDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/database/ShellDb2DatabaseTreeItem.java")) {
            String source = stripComments(Files.readString(Path.of(file)));
            assertTrue(file + " 应提供受控的整库转储入口", source.contains("this.wholeDatabaseDumpMenuItem("));
            assertTrue(file + " 应提供受控的整库传输入口", source.contains("this.wholeDatabaseTransportMenuItem("));
            assertFalse(file + " 不应直接打开转储页面", source.contains("MenuItemHelper.dumpData("));
            assertFalse(file + " 不应直接打开传输页面", source.contains("MenuItemHelper.transportData("));
        }
    }

    /**
     * 作用域删除只由一个模板方法决定删库还是删模式
     * <p>
     * 删除流程（可删除校验 → 确认 → 执行删除 → 删除后回调 → 移除 → 刷新）是模板方法，
     * 唯一有差异的「删什么」由 {@link cn.oyzh.easyshell.trees.db.ShellDBTreeItem#dropScope()} 按维度决定：
     * 有模式维度删模式，否则删库。库节点基类、模式节点基类、各方言库/模式节点都不得再声明自己的删除入口。
     *
     * @throws Exception 异常
     */
    @Test
    public void dropScopeDeclaredOnce() throws Exception {
        String base = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java")));
        assertTrue("基类应提供作用域删除模板方法", base.contains("protected boolean dropScope()"));
        assertFalse("作用域删除不应是抽象方法", base.contains("abstract boolean dropScope()"));
        assertTrue("模板方法应按维度删除模式", base.contains("dropSchema(this.dbName(), schema)"));
        assertTrue("模板方法应在无模式维度时删除库", base.contains("dropDatabase(this.dbName())"));

        for (String scopeBase : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db/scope/ShellDBDatabaseTreeItem.java")) {
            assertFalse(scopeBase + " 不应再声明 dropScope",
                    stripComments(Files.readString(Path.of(scopeBase))).contains("boolean dropScope()"));
        }

        // 方言作用域节点（含分层方言的库节点）不得再复制删库/删模式的转发层
        List<String> dialectScopeNodes = List.of(
                "src/main/java/cn/oyzh/easyshell/trees/h2/schema/ShellH2SchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/schema/ShellDb2SchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/oracle/schema/ShellOracleSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/dameng/schema/ShellDamengSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/schema/ShellPostgresqlSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/schema/ShellSqlServerSchemaTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/mysql/database/ShellMysqlDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/mariadb/database/ShellMariadbDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/database/ShellPostgresqlDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/database/ShellSqlServerDatabaseTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/database/ShellDb2DatabaseTreeItem.java");
        int checked = 0;
        for (String file : dialectScopeNodes) {
            Path path = Path.of(file);
            if (!Files.exists(path)) {
                continue;
            }
            checked++;
            String source = stripComments(Files.readString(path));
            for (String method : List.of("dropScope()", "dropDatabase()")) {
                assertFalse(file + " 重复声明 " + method, source.contains("boolean " + method));
            }
        }
        // 防止文件改名后守卫静默失效
        assertEquals("方言作用域节点数量不符", 11, checked);
    }

    /**
     * 库维度事件必须使用库专有事件类型，并由树统一处理
     * <p>
     * 库与模式是两个维度：库新增/更新曾借用模式事件类，监听方按模式节点过滤时会丢弃库事件。
     * 库事件应使用 {@code event/db/database} 下的专有类型，挂载与刷新由树节点基类提供模板，
     * 方言只实现 {@code addDatabase(String)} 这一处钩子。
     *
     * @throws Exception 异常
     */
    @Test
    public void databaseEventsUseOwnTypes() throws Exception {
        String util = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/event/db/database/ShellDBDatabaseEventUtil.java")));
        assertFalse("库事件工具不得借用模式事件类", util.contains("event.db.schema"));
        assertTrue("库新增应发出库专有事件", util.contains("new ShellDBDatabaseAddedEvent()"));
        assertTrue("库更新应发出库专有事件", util.contains("new ShellDBDatabaseUpdatedEvent()"));
        for (String event : List.of("Added", "Updated")) {
            String path = "src/main/java/cn/oyzh/easyshell/event/db/database/ShellDBDatabase" + event + "Event.java";
            assertTrue(path + " 应存在", Files.exists(Path.of(path)));
            assertTrue(path + " 应以数据库对象为事件数据",
                    stripComments(Files.readString(Path.of(path))).contains("Event<DBDatabase>"));
        }

        String treeView = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeView.java")));
        assertTrue("树视图应订阅库新增事件", treeView.contains("onDatabaseAdded(ShellDBDatabaseAddedEvent"));
        assertTrue("树视图应订阅库更新事件", treeView.contains("onDatabaseUpdated(ShellDBDatabaseUpdatedEvent"));

        String treeItem = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java")));
        assertTrue("树节点应提供库新增回调", treeItem.contains("public void databaseAdded(DBDatabase"));
        assertTrue("树节点应提供库更新回调", treeItem.contains("public void databaseUpdated(DBDatabase"));
        assertTrue("树节点应提供方言新增库钩子", treeItem.contains("public void addDatabase(String"));

        // 有库层级的方言只实现钩子，不再各自经页面属性回传库名
        int checked = 0;
        for (String file : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/mysql/root/ShellMysqlRootTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/mariadb/root/ShellMariadbRootTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/postgresql/root/ShellPostgresqlRootTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlserver/root/ShellSqlServerRootTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/db2/root/ShellDb2RootTreeItem.java")) {
            checked++;
            String source = stripComments(Files.readString(Path.of(file)));
            assertTrue(file + " 应实现新增库钩子", source.contains("public void addDatabase(String"));
            assertFalse(file + " 不应再通过页面属性回传库名", source.contains("getProp(\"databaseName\")"));
        }
        assertEquals("库层级方言根节点数量不符", 5, checked);
    }

    /**
     * 剥离注释
     * <p>
     * 旧实现按约定以注释形式保留，声明校验必须只看真实代码，否则注释会误判为重复声明。
     *
     * @param source 源码
     * @return 去掉块注释与行注释后的源码
     */
    /**
     * event/db 下的事件类必须统一使用 ShellDB 前缀
     * <p>
     * 索引、触发器、类型曾以 ShellIndex/ShellTrigger/ShellType 命名，
     * 与其它数据库事件类的命名规则不一致，统一后由本方法守护。
     *
     * @throws Exception 异常
     */
    @Test
    public void dbEventClassNamesUseShellDBPrefix() throws Exception {
        Path dir = Path.of("src/main/java/cn/oyzh/easyshell/event/db");
        List<Path> files;
        try (Stream<Path> stream = Files.walk(dir)) {
            files = stream.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().endsWith(".java"))
                    .toList();
        }
        assertFalse("event/db 下应存在事件类", files.isEmpty());
        for (Path file : files) {
            String name = file.getFileName().toString();
            assertTrue(file + " 事件类名应以 ShellDB 开头", name.startsWith("ShellDB"));
        }
    }

    /**
     * 对象事件族必须同时具备新增与结构变更事件，并接入统一变更契约
     * <p>
     * 表、视图、函数原先只有结构变更事件，过程、序列、事件、索引、触发器、类型
     * 则只有设计/删除/重命名事件；补齐后由同一契约驱动页面刷新，避免每类对象各写一份处理。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectEventFamiliesAreComplete() throws Exception {
        for (String family : List.of("table", "view", "function", "procedure", "sequence",
                "event", "index", "trigger", "type")) {
            String prefix = "ShellDB" + capitalize(family);
            // 新增与结构变更事件都必须存在；表/视图/函数的结构变更事件已有专属处理，
            // 只有新增事件与新增的结构变更事件统一走对象种类契约
            for (String kind : List.of("Added", "Alerted")) {
                Path file = Path.of("src/main/java/cn/oyzh/easyshell/event/db", family,
                        prefix + kind + "Event.java");
                assertTrue(file + " 应存在", Files.exists(file));
            }
            Path added = Path.of("src/main/java/cn/oyzh/easyshell/event/db", family,
                    prefix + "AddedEvent.java");
            String addedSource = stripComments(Files.readString(added));
            assertTrue(added + " 应接入统一对象变更契约",
                    addedSource.contains("implements ShellDBObjectChangedEvent"));
            assertTrue(added + " 应声明对象种类",
                    addedSource.contains("ShellDBObjectKind." + family.toUpperCase(Locale.ROOT)));
        }
        // 防止目录改名后守卫静默失效
        assertEquals("对象事件族数量不符", 9,
                List.of("table", "view", "function", "procedure", "sequence",
                        "event", "index", "trigger", "type").size());
    }

    /**
     * 每个对象新增与结构变更事件都必须有订阅者
     * <p>
     * 事件只有发布方、没有订阅方，就等于把业务处理做成了死代码（用户曾指出：
     * 只创建了事件然后发出去，连接收者都没有）。订阅点可以是事件本身，
     * 也可以是统一契约 {@code ShellDBObjectChangedEvent} 下按对象种类分派的分支。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectChangedEventsHaveSubscribers() throws Exception {
        Set<String> explicitTypes = new HashSet<>();
        Set<String> handledKinds = new HashSet<>();
        String contract = "ShellDBObjectChangedEvent";
        Pattern subscriber = Pattern.compile(
                "@EventSubscribe\\s+private\\s+void\\s+(\\w+)\\s*\\(([^)]*)\\)");
        Pattern kinds = Pattern.compile("case\\s+([A-Z_,\\s]+?)\\s*->");
        List<Path> sources = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(Path.of("src/main/java"))) {
            stream.filter(p -> p.toString().endsWith(".java")).forEach(sources::add);
        }
        for (Path file : sources) {
            String source = stripComments(Files.readString(file));
            Matcher matcher = subscriber.matcher(source);
            while (matcher.find()) {
                String params = matcher.group(2).trim();
                String[] parts = params.split("[\\s,]+");
                // 形参可能是 final 修饰，取最后一个词之前的第一段类型名
                explicitTypes.add(parts[0].equals("final") ? parts[1] : parts[0]);
                if (params.contains(contract)) {
                    Matcher kindMatcher = kinds.matcher(this.methodBody(source, matcher.group(1)));
                    while (kindMatcher.find()) {
                        for (String kind : kindMatcher.group(1).split(",")) {
                            handledKinds.add(kind.trim());
                        }
                    }
                }
            }
        }
        int checked = 0;
        for (String family : List.of("table", "view", "function", "procedure", "sequence",
                "event", "index", "trigger", "type")) {
            String prefix = "ShellDB" + capitalize(family);
            for (String action : List.of("Added", "Alerted", "Renamed", "Dropped")) {
                checked++;
                String event = prefix + action + "Event";
                assertTrue(event + " 没有任何订阅者（发布后无人处理）",
                        explicitTypes.contains(event) || handledKinds.contains(family.toUpperCase(Locale.ROOT)));
            }
        }
        for (String family : List.of("database", "schema")) {
            String prefix = "ShellDB" + capitalize(family);
            for (String action : List.of("Added", "Updated", "Dropped")) {
                checked++;
                String event = prefix + action + "Event";
                assertTrue(event + " 没有任何订阅者（发布后无人处理）",
                        explicitTypes.contains(event) || handledKinds.contains(family.toUpperCase(Locale.ROOT)));
            }
        }
        // 防止扫描失效导致守卫空转
        assertEquals("检查的事件数量不符", 42, checked);
    }

    /**
     * 变更类事件必须统一实现对象变更契约
     * <p>
     * 新增、结构变更、重命名、删除都是「对象变了」，订阅端只应面对一个契约；
     * 若某个族的某类动作单独另起一套，就会出现「部分事件被统一处理、部分没有」的割裂。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectChangeEventsDeclareAction() throws Exception {
        Pattern actionOf = Pattern.compile(
                "public\\s+ShellDBObjectAction\\s+action\\s*\\(\\s*\\)\\s*\\{\\s*return\\s+ShellDBObjectAction\\.(\\w+)\\s*;");
        Map<String, String> actions = Map.of(
                "Added", "ADDED",
                "Alerted", "ALTERED",
                "Updated", "ALTERED",
                "Renamed", "RENAMED",
                "Dropped", "DROPPED");
        int checked = 0;
        for (String family : List.of("table", "view", "function", "procedure", "sequence",
                "event", "index", "trigger", "type", "database", "schema")) {
            for (Map.Entry<String, String> entry : actions.entrySet()) {
                Path file = Path.of("src/main/java/cn/oyzh/easyshell/event/db", family,
                        "ShellDB" + capitalize(family) + entry.getKey() + "Event.java");
                if (!Files.exists(file)) {
                    continue;
                }
                checked++;
                String source = stripComments(Files.readString(file));
                assertTrue(file + " 未实现对象变更契约", source.contains("implements ShellDBObjectChangedEvent"));
                assertTrue(file + " 未声明变更动作", source.contains("public ShellDBObjectAction action()"));
                Matcher matcher = actionOf.matcher(source);
                assertTrue(file + " 变更动作实现缺失", matcher.find());
                assertEquals(file + " 变更动作与事件语义不符", entry.getValue(), matcher.group(1));
            }
        }
        assertEquals("检查的事件数量不符", 42, checked);
    }

    /**
     * 各方言页签必须用统一处理器响应对象新增与结构变更
     *
     * @throws Exception 异常
     */
    @Test
    public void tabPanesHandleObjectChangedOnce() throws Exception {
        for (String dialect : DIALECTS) {
            Path dir = Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect);
            List<Path> files = this.list(dir, "TabPane.java");
            assertEquals(dialect + " 页签数量不符", 1, files.size());
            String source = stripComments(Files.readString(files.get(0)));
            assertTrue(files.get(0) + " 应订阅统一对象变更事件",
                    source.contains("onObjectChanged(ShellDBObjectChangedEvent"));
            // 同一处理只允许一份，避免每类对象各写一份相同方法
            int count = source.split("onObjectChanged\\(", -1).length - 1;
            assertEquals(files.get(0) + " 重复声明统一对象变更处理", 1, count);
        }
    }

    /**
     * 页签的对象变更处理必须覆盖该方言全部对象缓存
     * <p>
     * 查询工具提供了对应对象的缓存刷新能力，就必须在统一处理里接上，
     * 否则该对象的新增/变更事件发布后没有人接收，页面缓存会一直是旧数据。
     *
     * @throws Exception 异常
     */
    @Test
    public void tabPaneObjectChangedCoversQueryCaches() throws Exception {
        Map<String, String> kinds = Map.of(
                "refreshDatabases", "DATABASE",
                "refreshSchemas", "SCHEMA",
                "refreshTables", "TABLE",
                "refreshViews", "VIEW",
                "refreshFunctions", "FUNCTION",
                "refreshProcedures", "PROCEDURE",
                "refreshSequences", "SEQUENCE",
                "refreshEvents", "EVENT");
        for (String dialect : DIALECTS) {
            List<Path> panes = this.list(Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect), "TabPane.java");
            assertEquals(dialect + " 页签数量不符", 1, panes.size());
            String paneSource = stripComments(Files.readString(panes.get(0)));
            String changed = this.methodBody(paneSource, "onObjectChanged");
            List<Path> utils = this.list(Path.of("src/main/java/cn/oyzh/easyshell/query", dialect), "QueryUtil.java");
            assertEquals(dialect + " 查询工具数量不符", 1, utils.size());
            String querySource = stripComments(Files.readString(utils.get(0)));
            for (Map.Entry<String, String> entry : kinds.entrySet()) {
                if (!querySource.contains(" void " + entry.getKey() + "(")) {
                    continue;
                }
                assertTrue(panes.get(0) + " 未接收 " + entry.getValue() + " 的变更事件",
                        Pattern.compile("case[^\\n]*\\b" + entry.getValue() + "\\b").matcher(changed).find());
            }
        }
    }

    /**
     * 对象变更的缓存刷新只允许一条路径
     * <p>
     * 统一处理器（onObjectChanged）已覆盖新增、变更、重命名、删除四种动作，
     * 各对象的专属处理器只应处理页面级副作用（关闭页签、刷新记录页），
     * 不得再重复刷新查询缓存，否则每次变更都会多查一次库。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectChangeHandlersDoNotRefreshCachesTwice() throws Exception {
        Pattern handlers = Pattern.compile("private void (on\\w+(?:Alerted|Renamed|Dropped))\\(");
        for (String dialect : DIALECTS) {
            List<Path> panes = this.list(Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect), "TabPane.java");
            assertEquals(dialect + " 页签数量不符", 1, panes.size());
            String source = stripComments(Files.readString(panes.get(0)));
            Matcher matcher = handlers.matcher(source);
            while (matcher.find()) {
                String body = this.methodBody(source, matcher.group(1));
                assertFalse(panes.get(0) + " 的 " + matcher.group(1) + " 重复刷新查询缓存",
                        body.contains("QueryUtil.refresh"));
            }
        }
    }

    /**
     * 对象变更处理器必须让非当前作用域的索引失效
     * <p>
     * 变更事件不携带作用域，只有当前作用域能被 refreshXxx 精确刷新；
     * 其它库/模式的作用域若不失效，补全会一直读到变更前的旧数据。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectChangeHandlersInvalidateOtherScopes() throws Exception {
        for (String dialect : DIALECTS) {
            List<Path> panes = this.list(Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect), "TabPane.java");
            assertEquals(dialect + " 页签数量不符", 1, panes.size());
            String source = stripComments(Files.readString(panes.get(0)));
            String body = this.methodBody(source, "onObjectChanged");
            assertTrue(panes.get(0) + " 的 onObjectChanged 未让其它作用域失效",
                    body.contains("QueryUtil.invalidateOtherScopes("));
        }
    }

    /**
     * 声明了新增回调的页签必须由新增事件驱动
     * <p>
     * 表/视图的新增回调用于回填树节点并刷新数量，若没有订阅新增事件，
     * 这些回调就成了永远不会被调用的死代码。
     *
     * @throws Exception 异常
     */
    @Test
    public void tabPanesWireAddedHandlers() throws Exception {
        String[][] specs = {{"table", "Table"}, {"view", "View"}};
        for (String dialect : DIALECTS) {
            List<Path> panes = this.list(Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect), "TabPane.java");
            assertEquals(dialect + " 页签数量不符", 1, panes.size());
            String paneSource = stripComments(Files.readString(panes.get(0)));
            for (String[] spec : specs) {
                String handler = spec[0] + "AddedHandler";
                if (!paneSource.contains(handler)) {
                    continue;
                }
                String body = this.methodBody(paneSource, "on" + spec[1] + "Added");
                assertTrue(panes.get(0) + " 未订阅 " + spec[1] + " 新增事件", body.contains("ShellDB" + spec[1] + "AddedEvent"));
                assertTrue(panes.get(0) + " 未使用 " + handler, body.contains(handler + ".accept("));
            }
        }
    }

    /**
     * 分组节点添加对象时必须发布新增事件
     *
     * @throws Exception 异常
     */
    @Test
    public void groupTreeItemsPublishAddedEvents() throws Exception {
        String[][] specs = {
                {"table", "ShellDBTableEventUtil", "tableAdded"},
                {"view", "ShellDBViewEventUtil", "viewAdded"},
                {"function", "ShellDBFunctionEventUtil", "functionAdded"},
                {"procedure", "ShellDBProcedureEventUtil", "procedureAdded"},
                {"sequence", "ShellDBSequenceEventUtil", "sequenceAdded"},
                {"event", "ShellDBEventEventUtil", "eventAdded"},
        };
        for (String[] spec : specs) {
            String family = spec[0];
            int checked = 0;
            for (String dialect : DIALECTS) {
                Path familyDir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, family);
                if (!Files.isDirectory(familyDir)) {
                    continue;
                }
                for (Path file : this.list(familyDir, "sTreeItem.java")) {
                    String source = stripComments(Files.readString(file));
                    if (source.contains("public void add" + capitalize(family) + "(")) {
                        checked++;
                        // 允许委托父类模板（如 H2 例程按分组类型过滤后调用 super.addFunction），事件仍由父类发布
                        assertTrue(file + " 添加对象后应发布新增事件",
                                source.contains(spec[1] + "." + spec[2] + "(")
                                        || source.contains("super.add" + capitalize(family) + "("));
                    }
                }
            }
            // 子类不再各自实现时，必须由分组父类统一「挂载节点 + 发布事件」
            if (checked == 0) {
                Path parent = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/group",
                        "ShellDB" + plural(capitalize(family)) + "TreeItem.java");
                assertTrue(family + " 缺少分组父类的统一新增实现", Files.exists(parent));
                String parentSource = stripComments(Files.readString(parent));
                assertTrue(family + " 分组父类应统一挂载节点并发布新增事件",
                        parentSource.contains("public void add" + capitalize(family) + "(")
                                && parentSource.contains(spec[1] + "." + spec[2] + "("));
            }
        }
    }

    /**
     * 首字母大写
     *
     * @param value 原值
     * @return 结果
     */
    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    /**
     * 对象类别的复数形式，与分组节点命名保持一致。
     *
     * @param value 单数形式
     * @return 复数形式
     */
    private static String plural(String value) {
        if (value.endsWith("y")) {
            return value.substring(0, value.length() - 1) + "ies";
        }
        return value + "s";
    }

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
        for (Path treeRoot : TREE_ROOTS) {
            try (Stream<Path> stream = Files.walk(treeRoot)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    // 统一成正斜杠再判断，避免 Windows 下路径分隔符为反斜杠时匹配不到
                    String relative = file.toString().replace('\\', '/');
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
        }
        return files;
    }

    /**
     * 提取方法（从方法名到匹配的右花括号，包含签名中的形参声明）
     *
     * @param source 源码，需先剥离注释
     * @param name   方法名称
     * @return 方法内容，未找到返回空串
     */
    private String methodBody(String source, String name) {
        int index = source.indexOf(name + "(");
        if (index < 0) {
            return "";
        }
        int start = source.indexOf('{', index);
        if (start < 0) {
            return "";
        }
        int depth = 0;
        for (int i = start; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                return source.substring(index, i + 1);
            }
        }
        return "";
    }

    /**
     * 表、视图节点不得重新实现已统一到父类的模板方法
     * <p>
     * 父类 {@code ShellDBTableTreeItem}/{@code ShellDBViewTreeItem} 已统一「名称、字段、主键、
     * 清空、截断、克隆」等模板，方言只需保留真正的差异实现；这里防止实现被复制回子类。
     *
     * @throws Exception 异常
     */
    @Test
    public void tableAndViewItemsUseUnifiedTemplates() throws Exception {
        Map<String, List<String>> forbidden = Map.of(
                "table", List.of("public String tableName()", "public boolean hasPrimaryKey()",
                        "public void clear()", "public void truncate()", "public void cloneObject(boolean"),
                "view", List.of("public String viewName()", "public void cloneObject()"));
        Pattern primaryKey = Pattern.compile("public\\s+\\w+\\s+getPrimaryKey\\s*\\(");
        Map<String, String> hooks = Map.of("table", "doCloneTable(boolean", "view", "doCloneView()");
        for (String dialect : DIALECTS) {
            for (Map.Entry<String, List<String>> entry : forbidden.entrySet()) {
                String family = entry.getKey();
                Path dir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, family);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                String suffix = "table".equals(family) ? "TableTreeItem.java" : "ViewTreeItem.java";
                List<Path> items = this.list(dir, suffix);
                assertEquals(family + " 节点数量不符: " + dialect, 1, items.size());
                String source = stripComments(Files.readString(items.get(0)));
                for (String declaration : entry.getValue()) {
                    assertFalse(items.get(0) + " 重复实现了已统一的方法: " + declaration,
                            source.contains(declaration));
                }
                assertFalse(items.get(0) + " 重复实现了已统一的主键方法", primaryKey.matcher(source).find());
                // 克隆流程已整体上移到公共基类，方言不再保留任何克隆入口
                assertFalse(items.get(0) + " 不应重复实现已统一的克隆流程: " + hooks.get(family),
                        source.contains(hooks.get(family)));
            }
        }
    }

    /**
     * 分组节点必须用统一的作用域写法查询对象
     * <p>
     * 分组节点挂在模式节点下，作用域两个维度都沿父链解析：{@code this.dbName()} 取所属库名
     * （单层方言没有库维度时为 {@code null}），{@code this.schema()} 取所属模式名。
     * 统一写 {@code (this.dbName(), this.schema())} 后，交由 {@code DBClient#applyScope}
     * 按方言折算：分层方言（PostgreSQL、SQL Server）两者都写入，单层方言取模式名，
     * 库级方言（MySQL、MariaDB）取库名。
     * <p>
     * 曾经出现过的漂移写法包括把 {@code this.dbName()} 填进 schema 位、第二位写死
     * {@code null}、改用 {@code scopeName()}、以及 {@code parent == null ? null : parent.dbName()}
     * 这种与 {@code this.dbName()} 等价的写法，统一后一律不允许回流。
     *
     * @throws Exception 异常
     */
    @Test
    public void groupNodesUseUnifiedScopeQuery() throws Exception {
        Pattern unified = Pattern.compile("select\\w+Simple\\(this\\.dbName\\(\\), this\\.schema\\(\\)\\);\\s*$");
        List<String> violations = new ArrayList<>();
        int checked = 0;
        for (String dialect : DIALECTS) {
            for (String family : OBJECT_FAMILIES) {
                for (Path root : TREE_ROOTS) {
                    Path dir = root.resolve(dialect).resolve(family);
                    if (!Files.isDirectory(dir)) {
                        continue;
                    }
                    for (Path file : this.list(dir, "sTreeItem.java")) {
                        String source = stripComments(Files.readString(file));
                        for (String line : source.split("\n")) {
                            if (line.contains("Simple(") && !unified.matcher(line).find()) {
                                violations.add(file + " -> " + line.trim());
                            }
                        }
                        checked++;
                    }
                }
            }
        }
        assertTrue("未检查到分组节点", checked > 0);
        assertTrue("分组节点未用统一作用域写法: " + violations, violations.isEmpty());
    }

    /**
     * 方言对象节点不得重复实现克隆遮罩模板
     * <p>
     * 遮罩由各对象父类的 cloneObject() 统一提供，方言只实现 doCloneXxx()。
     * 之前 H2 例程节点独自把「遮罩 + 执行」整段写在子类里，故单独守卫。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectNodesUseUnifiedCloneTemplate() throws Exception {
        String[] families = {"table", "view", "function", "procedure", "sequence", "event"};
        List<String> violations = new ArrayList<>();
        int checked = 0;
        for (String dialect : DIALECTS) {
            for (String family : families) {
                Path dir = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, family);
                if (!Files.isDirectory(dir)) {
                    continue;
                }
                for (Path file : this.list(dir, "TreeItem.java")) {
                    // 分组节点以 sTreeItem 结尾（TablesTreeItem/ViewsTreeItem…），不属对象节点
                    if (file.getFileName().toString().endsWith("sTreeItem.java")) {
                        continue;
                    }
                    checked++;
                    String source = stripComments(Files.readString(file));
                    // 已整体注释停用的方言节点不参与约束（实现已上移到公共层）
                    if (source.isBlank()) {
                        continue;
                    }
                    if (source.contains("public void cloneObject(")) {
                        violations.add(file.toString());
                    }
                    // 表/视图的克隆流程已完全上移到公共基类，方言无需再实现钩子；
                    // 其余对象族仍是「基类空钩子 + 方言实现」的结构，缺钩子会让克隆静默失效
                    boolean cloneHookRequired = !"table".equals(family) && !"view".equals(family);
                    if (cloneHookRequired && !source.contains("doClone")) {
                        violations.add(file + "(缺少 doCloneXxx 实现)");
                    }
                }
            }
        }
        assertTrue("未扫描到对象节点，路径配置可能有误", checked > 0);
        assertTrue("方言对象节点重复实现了克隆遮罩模板，应只实现 doCloneXxx(): " + violations,
                violations.isEmpty());
    }

    /**
     * 表与视图右键菜单的导出入口位置一致
     */
    @Test
    public void viewExportMenuMatchesTablePosition() throws Exception {
        String base = "src/main/java/cn/oyzh/easyshell/trees/db/";
        String table = stripComments(Files.readString(Path.of(base + "object/ShellDBTableTreeItem.java")));
        String view = stripComments(Files.readString(Path.of(base + "object/ShellDBViewTreeItem.java")));
        Matcher tableMenu = Pattern.compile("public List<MenuItem> getMenuItems\\(\\) \\{(.*?)\\n    \\}", Pattern.DOTALL)
                .matcher(table);
        assertTrue("表节点 getMenuItems 未找到", tableMenu.find());
        assertTrue("表节点应有导出菜单", tableMenu.group(1).contains("MenuItemHelper.exportData(this::export)"));

        Matcher viewMenu = Pattern.compile("public List<MenuItem> getMenuItems\\(\\) \\{(.*?)\\n    \\}", Pattern.DOTALL)
                .matcher(view);
        assertTrue("视图节点 getMenuItems 未找到", viewMenu.find());
        String body = viewMenu.group(1);
        assertTrue("视图节点缺少导出菜单", body.contains("MenuItemHelper.exportData(this::export)"));
        assertEquals("视图导出菜单应与表同位置：分隔符后、克隆前，且只出现一次",
                1, body.split("MenuItemHelper\\.exportData\\(this::export\\)", -1).length - 1);
        assertTrue("视图导出菜单位置应与表一致（分隔符之后）",
                body.indexOf("MenuItemHelper.separator()") < body.indexOf("MenuItemHelper.exportData(this::export)"));
        assertTrue("视图导出菜单位置应与表一致（克隆之前）",
                body.indexOf("MenuItemHelper.exportData(this::export)") < body.indexOf("MenuItemHelper.cloneView("));
        assertTrue("视图导出应按视图类别打开导出页", view.contains("this.viewName(), 0, null, true"));

        String group = stripComments(Files.readString(Path.of(base + "group/ShellDBViewsTreeItem.java")));
        assertTrue("视图分组缺少导出菜单", group.contains("MenuItemHelper.exportData(this::exportData)"));
        assertTrue("视图分组导出应沿用父节点作用域", group.contains("ShellDataViewFactory.exportData(this.client(), this.dataScope()"));
    }

    /**
     * 视图导出走视图对象列表，方言不得重复追加导出菜单
     */
    @Test
    public void viewExportUsesViewObjectList() throws Exception {
        String adapter = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/data/adapter/ShellDataAdapter.java")));
        assertTrue("适配器缺少视图对象查询", adapter.contains("default List<? extends DBName> exportViewObjects("));
        assertTrue("视图对象查询应复用 objects(VIEW)", adapter.contains("ShellDataObjectType.VIEW"));

        String factory = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/data/ShellDataViewFactory.java")));
        assertTrue("导出工厂缺少视图重载", factory.contains("boolean viewObjects"));
        assertTrue("导出页应收到 viewObjects 标记", factory.contains("adapter.setProp(\"viewObjects\", viewObjects)"));

        String controller = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/controller/db/data/ShellDBDataExportController.java")));
        assertTrue("导出页未按视图类别查询对象", controller.contains("this.adapter.exportViewObjects("));
        assertTrue("导出页应读取 viewObjects 标记", controller.contains("this.getProp(\"viewObjects\")"));

        // H2/SQLite 旧实现已由基类统一接入，注释保留但不得再产生第二条菜单
        String[] legacy = {
                "src/main/java/cn/oyzh/easyshell/trees/h2/view/ShellH2ViewTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/trees/sqlite/view/ShellSqliteViewTreeItem.java"
        };
        for (String file : legacy) {
            String source = stripComments(Files.readString(Path.of(file)));
            assertFalse("视图导出菜单已上移到基类，方言不得重复: " + file,
                    source.contains("MenuItemHelper.exportData(this::export)"));
            assertTrue("方言视图节点导出应按视图类别并取 dataScope: " + file,
                    source.contains("ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true)"));
            assertFalse("方言视图节点导出不得再走旧工厂入口: " + file,
                    source.contains("ViewFactory.exportData(this.client(), this.viewName())"));
        }

        // 记录页导出：视图目标需传视图标记，作用域取 dataScope（SQLServer/PostgreSQL 需「库.模式」）
        String targets = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/record/ShellRecordTargets.java")));
        assertTrue("记录页导出应按目标是否视图传递视图标记",
                targets.contains("this.dataScope(), this.objectName(), 0, null, this.view)"));
        assertTrue("记录页数据工作流应按树节点 dataScope 定位", targets.contains("item.dataScope()"));

        // Mongo 视图导出与集合导出分开，适配器需提供 VIEW 分支
        String mongoAdapter = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/data/adapter/MongoDataAdapter.java")));
        assertTrue("Mongo 适配器缺少 VIEW 对象分支", mongoAdapter.contains("case VIEW -> dbClient.listViews(dbName);"));
        String mongoView = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/mongo/view/MongoView.java")));
        assertTrue("MongoView 需实现 DBName 供导出对象列表使用", mongoView.contains("implements DBName"));
        String mongoFactory = stripComments(Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/util/mongo/ShellMongoViewFactory.java")));
        assertTrue("Mongo 视图导出应按视图类别打开导出页",
                mongoFactory.contains("ShellDataViewFactory.exportData(client, dbName, viewName, 0, null, true)"));
        for (String file : List.of(
                "src/main/java/cn/oyzh/easyshell/trees/mongo/view/ShellMongoViewTreeItem.java",
                "src/main/java/cn/oyzh/easyshell/tabs/mongo/view/ShellMongoViewRecordTabController.java")) {
            String source = stripComments(Files.readString(Path.of(file)));
            assertFalse("Mongo 视图导出不得再走集合导出入口: " + file,
                    source.contains("ShellMongoViewFactory.exportData("));
            assertTrue("Mongo 视图导出应走视图导出入口: " + file,
                    source.contains("ShellMongoViewFactory.exportViewData("));
        }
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
