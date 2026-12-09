package cn.oyzh.easyshell.query;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询补全索引架构测试。
 * <p>
 * 索引用「连接对象id」隔离，按需创建、闲置回收；补全解析器与弹窗按编辑器独立存在，
 * 不再共用单例，避免不同连接之间混用对象。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellQueryIndexArchitectureTest {

    /**
     * JDBC 方言目录
     */
    private static final List<String> DIALECTS = List.of(
            "mysql", "mariadb", "oracle", "postgresql", "sqlserver", "db2", "dameng", "h2", "sqlite");

    /**
     * 索引字段必须是按连接管理的容器
     *
     * @throws Exception 异常
     */
    @Test
    public void queryUtilsUseConnectionScopedIndexes() throws Exception {
        for (String dialect : DIALECTS) {
            for (Path file : this.list(dialectDir("query", dialect), "QueryUtil.java")) {
                String source = stripComments(Files.readString(file));
                assertTrue(file + " 应使用按连接管理的索引容器",
                        source.contains("ShellQueryIndexes<"));
                assertFalse(file + " 不得再持有全局索引实例",
                        source.contains("static final ShellQueryIndex<"));
                assertFalse(file + " 不得再持有全局库列表",
                        source.contains("static final List<") && source.contains("DB_DATABASES"));
                assertTrue(file + " 必须按连接标识取索引", source.contains("index(connectId)"));
            }
        }
    }

    /**
     * 读取接口必须按连接取数，不能存在无连接参数的取数方法
     *
     * @throws Exception 异常
     */
    @Test
    public void readsRequireConnectId() throws Exception {
        for (String dialect : DIALECTS) {
            for (Path file : this.list(dialectDir("query", dialect), "QueryUtil.java")) {
                String source = stripComments(Files.readString(file));
                assertFalse(file + " 存在未带连接标识的取数方法",
                        source.contains("getTables()") || source.contains("getViews()")
                                || source.contains("getDatabases()") || source.contains("getSchemas()"));
            }
        }
    }

    /**
     * 解析器与补全弹窗不得共用单例
     *
     * @throws Exception 异常
     */
    @Test
    public void analyzersAndPopupsArePerEditor() throws Exception {
        for (String dialect : DIALECTS) {
            List<Path> analyzers = this.list(dialectDir("query", dialect), "QueryTokenAnalyzer.java");
            assertFalse(dialect + " 缺少补全解析器", analyzers.isEmpty());
            for (Path file : analyzers) {
                String source = stripComments(Files.readString(file));
                assertTrue(file + " 解析器应继承带连接上下文的基类",
                        source.contains("extends ShellDBSqlQueryTokenAnalyzer<"));
                assertFalse(file + " 解析器不得再使用共享单例", source.contains("INSTANCE = new"));
            }
            List<Path> popups = this.list(dialectDir("query", dialect), "QueryPromptPopup.java");
            assertFalse(dialect + " 缺少补全弹窗", popups.isEmpty());
            for (Path file : popups) {
                String source = stripComments(Files.readString(file));
                assertTrue(file + " 弹窗应继承查询弹窗基类",
                        source.contains("extends ShellDBQueryPromptPopup<"));
                assertTrue(file + " 弹窗应按编辑器创建解析器", source.contains("createTokenAnalyzer()"));
            }
        }
    }

    /**
     * 连接打开时不得预加载补全索引
     *
     * @throws Exception 异常
     */
    @Test
    public void indexIsNotPreloadedOnConnect() throws Exception {
        for (String dialect : DIALECTS) {
            Path dir = dialectDir("tabs", dialect);
            for (Path file : this.list(dir, "TabController.java")) {
                String source = stripComments(Files.readString(file));
                assertFalse(file + " 不得在连接打开时预加载补全索引", source.contains("QueryUtil.updateIndex("));
            }
        }
        // 查询页打开时也不再激活索引，改为首次补全时激活
        String controller = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/tabs/db/query/ShellDBQueryMainTabController.java")));
        assertFalse("查询页打开时不得预加载补全索引", controller.contains("target.activateIndex();"));
        // 编辑器持有目标，用于首次补全时延迟激活
        String editor = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/query/ShellQueryEditor.java")));
        assertTrue("编辑器应支持延迟激活补全索引", editor.contains("public void activateIndex()"));
        assertTrue("编辑器应判断索引是否就绪", editor.contains("public boolean isIndexReady()"));
        assertTrue("编辑器应保存连接标识", editor.contains("setConnectId("));
        String popup = stripComments(Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/query/ShellDBQueryPromptPopup.java")));
        assertTrue("索引未就绪时应延迟提示", popup.contains("!shellEditor.isIndexReady()"));
    }

    /**
     * H2/SQLite 补全索引在首次补全时激活，且不会重复加载
     *
     * @throws Exception 异常
     */
    @Test
    public void singleScopeDialectsActivateIndexOnFirstPrompt() throws Exception {
        for (String dialect : List.of("h2", "sqlite")) {
            Path file = dialectDir("query", dialect,
                    dialect.equals("h2") ? "ShellH2QueryUtil.java" : "ShellSqliteQueryUtil.java");
            String source = stripComments(Files.readString(file));
            assertTrue(file + " 缺少首次补全索引激活入口", source.contains("public static void activateIndex("));
            assertTrue(file + " 索引激活未做已加载判断", source.contains("index.scopeOf(null).isLoaded()"));
        }
    }

    /**
     * 剥离注释
     *
     * @param source 源码
     * @return 结果
     */
    private static String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        stripped = stripped.replaceAll("(?m)^\\s*//.*$", "");
        return stripped.replaceAll("\\s//.*$", "");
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
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().endsWith(suffix))
                    .toList();
        }
    }

    private static Path dialectDir(String layer, String dialect, String... more) {
        Path base = ("mysql".equals(dialect) || "dameng".equals(dialect) || "mariadb".equals(dialect) || "postgresql".equals(dialect) || "oracle".equals(dialect) || "sqlserver".equals(dialect) || "db2".equals(dialect) || "h2".equals(dialect) || "sqlite".equals(dialect))
                ? Path.of("src/main/java/cn/oyzh/easyshell", dialect, layer)
                : Path.of("src/main/java/cn/oyzh/easyshell", layer, dialect);
        Path result = base;
        for (String part : more) {
            result = result.resolve(part);
        }
        return result;
    }
}
