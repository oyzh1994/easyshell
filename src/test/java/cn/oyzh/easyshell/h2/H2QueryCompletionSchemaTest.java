package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.h2.ShellH2QueryPromptItem;
import cn.oyzh.easyshell.query.h2.ShellH2QueryToken;
import cn.oyzh.easyshell.query.h2.ShellH2QueryTokenAnalyzer;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * H2 查询补全索引跨模式测试。
 *
 * <p>H2 是单库多模式方言，业务对象常位于 PUBLIC 之外的自定义模式（如 DEMO）。
 * 补全索引若只加载 client.schema()（固定 PUBLIC），这些对象就不会出现在候选里，
 * 表现为「补全一个表都没有」。本测试用真实 H2 客户端在自定义模式建表/视图，
 * 走真实 QueryUtil 的激活与刷新入口，断言对象进入索引并生成候选项。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2QueryCompletionSchemaTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    /**
     * 自定义模式下的表与视图应进入补全索引，并出现在候选项中
     */
    @Test
    public void customSchemaObjectsEnterCompletionIndex() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-completion-schema-");
        Path file = directory.resolve("schema");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-completion-schema-" + UUID.randomUUID());
        connect.setName("schema");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            String schema = "DEMO";
            String table = "COMPLETION_SEED";
            String view = "COMPLETION_VIEW";
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA IF NOT EXISTS " + schema);
            client.executeSqlSimple(null, client.schema(), "DROP VIEW IF EXISTS " + schema + "." + view);
            client.executeSqlSimple(null, client.schema(), "DROP TABLE IF EXISTS " + schema + "." + table);
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE " + schema + "." + table + " (ID INT PRIMARY KEY)");
            client.executeSqlSimple(null, client.schema(),
                    "CREATE VIEW " + schema + "." + view + " AS SELECT ID FROM " + schema + "." + table);

            String connectId = client.iid();
            // 首次激活：异步加载所有用户模式的表/视图
            ShellH2QueryUtil.activateIndex(client);
            waitUntil(() -> ShellH2QueryUtil.index(connectId).isDatabasesLoaded()
                    && ShellH2QueryUtil.index(connectId).scopeOf(null).isLoaded(), 8000);

            Set<String> tables = ShellH2QueryUtil.getTables(connectId);
            Set<String> views = ShellH2QueryUtil.getViews(connectId);
            assertTrue("补全索引应包含自定义模式的表 " + table + "，实际=" + tables,
                    tables.contains(table));
            assertTrue("补全索引应包含自定义模式的视图 " + view + "，实际=" + views,
                    views.contains(view));
            assertFalse("系统模式 INFORMATION_SCHEMA 的表不应混入补全候选",
                    tables.contains("COLUMNS") || tables.contains("TABLES"));

            // 候选生成：输入表名前缀应能看到自定义模式的表
            ShellH2QueryTokenAnalyzer analyzer = new ShellH2QueryTokenAnalyzer();
            analyzer.context(connectId, null);
            String text = "SELECT * FROM COMPLETION_";
            ShellH2QueryToken token = analyzer.currentToken(text, text.length());
            List<ShellH2QueryPromptItem> prompts = analyzer.initPrompts(token, 0.5f);
            assertTrue("候选项应包含自定义模式的表 " + table,
                    prompts.stream().anyMatch(p -> table.equalsIgnoreCase(p.getContent())));

            // 精确刷新：新增模式下的表后应出现在索引
            String added = "COMPLETION_ADDED";
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE " + schema + "." + added + " (ID INT PRIMARY KEY)");
            ShellH2QueryUtil.refreshTables(client);
            waitUntil(() -> ShellH2QueryUtil.getTables(connectId).contains(added), 8000);

            // 清理
            client.executeSqlSimple(null, client.schema(), "DROP VIEW IF EXISTS " + schema + "." + view);
            client.executeSqlSimple(null, client.schema(), "DROP TABLE IF EXISTS " + schema + "." + table);
            client.executeSqlSimple(null, client.schema(), "DROP TABLE IF EXISTS " + schema + "." + added);
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 等待条件成立
     */
    private static void waitUntil(java.util.function.BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(30);
        }
        assertTrue("等待索引加载/刷新超时", condition.getAsBoolean());
    }
}
