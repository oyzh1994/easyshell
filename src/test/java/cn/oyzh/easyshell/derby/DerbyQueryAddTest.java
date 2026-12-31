package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.store.ShellStoreUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Derby 新增/保存查询回归。
 * <p>
 * Derby 查询分组挂在模式节点下，保存时必须写 {@code (dbName, schema)} 两个维度：
 * 旧实现把模式节点降级成根节点，写成 {@code (dbName, null)}，导致查询虽然保存成功，
 * 但分组按 {@code (dbName, PUBLIC)} 回读不到，当前会话也不会回写节点。
 * 本测试同时覆盖自定义模式与根节点新建查询，避免只修 PUBLIC 默认模式。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DerbyQueryAddTest {

    private static final String CUSTOM_SCHEMA = "QUERY_ADD_DEMO";

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellStoreUtil.init();
    }

    @Test
    public void savedQueryIsVisibleInTreeNodeAndStore() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-derby-query-add-");
        Path file = directory.resolve("db");
        ShellConnect connect = new ShellConnect();
        String iid = "derby-query-add-" + UUID.randomUUID();
        connect.setId(iid);
        connect.setName("db");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(file.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        ShellDerbyClient client = new ShellDerbyClient(connect);
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + CUSTOM_SCHEMA);
            Fixture fixture = new Fixture();
            AtomicReference<Throwable> failure = new AtomicReference<>();
            // 分三段执行：树节点创建/触加载 -> 测试线程等待异步任务 -> FX 线程执行保存与断言。
            // 不能在 FX runnable 内 waitUntil，否则负载的 Platform.runLater 永远没有机会执行。
            ComponentTestSupport.runOnFx(() -> {
                try {
                    ShellDerbyTreeView treeView = new ShellDerbyTreeView();
                    treeView.setClient(client);
                    ShellDerbyRootTreeItem root = new ShellDerbyRootTreeItem(treeView);
                    treeView.root().addChild(root);
                    fixture.root = root;
                    root.loadChild();
                    return null;
                } catch (Throwable ex) {
                    failure.set(ex);
                    return null;
                }
            });
            this.rethrow(failure);
            this.waitUntil(() -> fixture.root.schemaGroup("APP") != null
                            && fixture.root.schemaGroup(CUSTOM_SCHEMA) != null,
                    "Derby 模式节点未加载");
            ComponentTestSupport.runOnFx(() -> {
                try {
                    fixture.publicItem = fixture.root.schemaGroup("APP");
                    fixture.demoItem = fixture.root.schemaGroup(CUSTOM_SCHEMA);
                    fixture.publicItem.loadChild();
                    fixture.demoItem.loadChild();
                    return null;
                } catch (Throwable ex) {
                    failure.set(ex);
                    return null;
                }
            });
            this.rethrow(failure);
            this.waitUntil(() -> fixture.publicItem.child(ShellDBQueriesTreeItem.class) != null
                            && fixture.demoItem.child(ShellDBQueriesTreeItem.class) != null,
                    "查询分组未加载");
            ComponentTestSupport.runOnFx(() -> {
                try {
                    this.verifySchemaQuery(fixture.root, fixture.publicItem, "APP", "APP_Q");
                    this.verifySchemaQuery(fixture.root, fixture.demoItem, CUSTOM_SCHEMA, "DEMO_Q");
                    this.verifyRootQuery(fixture.root, fixture.publicItem, "ROOT_Q");
                    return null;
                } catch (Throwable ex) {
                    failure.set(ex);
                    return null;
                }
            });
            this.rethrow(failure);
        } finally {
            ShellQueryStore.INSTANCE.deleteByIid(iid);
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 从模式节点的查询分组新增查询，必须落在当前模式并立即回写节点。
     */
    private void verifySchemaQuery(ShellDerbyRootTreeItem root, ShellDerbySchemaTreeItem schemaItem,
                                   String schema, String queryName) throws Exception {
        assertNotNull("Derby 模式节点不存在: " + schema, schemaItem);
        ShellDBQueriesTreeItem<?> queryGroup = schemaItem.child(ShellDBQueriesTreeItem.class);
        assertNotNull("查询分组未加载: " + schema, queryGroup);

        ShellQueryTarget target = ShellQueryTargets.of(schemaItem);
        assertSame("新增查询事件来源是模式节点，目标 source 不能被降级成根节点", schemaItem, target.source());
        assertEquals(schema, target.scope());
        assertNull("Derby 补全索引按连接单作用域缓存", target.indexScope());

        ShellQuery query = new ShellQuery();
        query.setName(queryName);
        query.setContent("SELECT 1");
        assertTrue("保存查询失败: " + queryName, target.saveQuery(query));
        assertEquals(root.dbName(), query.getDbName());
        assertEquals("查询必须按当前模式保存: " + queryName, schema, query.getSchema());
        this.assertStored(root, schema, queryName, true);
        this.assertNode(queryGroup, queryName, true);
    }

    /**
     * 根节点新建查询回退连接默认模式，且仍与查询分组维度一致。
     */
    private void verifyRootQuery(ShellDerbyRootTreeItem root, ShellDerbySchemaTreeItem publicItem,
                                 String queryName) throws Exception {
        assertNotNull(publicItem);
        ShellDBQueriesTreeItem<?> queryGroup = publicItem.child(ShellDBQueriesTreeItem.class);
        assertNotNull("APP 查询分组未加载", queryGroup);

        ShellQueryTarget target = ShellQueryTargets.of(root);
        assertSame(root, target.source());
        assertEquals(root.schema(), target.scope());

        ShellQuery query = new ShellQuery();
        query.setName(queryName);
        query.setContent("SELECT 2");
        assertTrue("根节点保存查询失败", target.saveQuery(query));
        assertEquals(root.dbName(), query.getDbName());
        assertEquals(root.schema(), query.getSchema());
        this.assertStored(root, root.schema(), queryName, true);
        this.assertNode(queryGroup, queryName, true);
    }

    /**
     * 校验查询存储维度。
     */
    private void assertStored(ShellDerbyRootTreeItem root, String schema, String queryName, boolean expected) {
        String iid = root.connect().getId();
        String dbName = root.dbName();
        List<ShellQuery> scoped = ShellQueryStore.INSTANCE.list(iid, dbName, schema);
        boolean found = scoped.stream().anyMatch(item -> queryName.equals(item.getName()));
        assertEquals("查询未按「库+模式」写入/回读: " + queryName, expected, found);
        if (expected) {
            // list(iid, dbName, null) 是按库维度的宽松查询，会包含所有模式；
            // 这里用回读对象校验 schema 字段确实写入，而不是误判为旧的两维结构。
            ShellQuery stored = ShellQueryStore.INSTANCE.list(iid, dbName, null).stream()
                    .filter(item -> queryName.equals(item.getName()))
                    .findFirst().orElse(null);
            assertNotNull("按库维度回读不到查询: " + queryName, stored);
            assertEquals("查询 schema 字段未写入: " + queryName, schema, stored.getSchema());
        }
    }

    /**
     * 校验查询节点即时回写。
     */
    private void assertNode(ShellDBQueriesTreeItem<?> queryGroup, String queryName, boolean expected) {
        boolean found = queryGroup.richChildren().stream()
                .filter(child -> child instanceof ShellDBQueryTreeItem<?>)
                .map(child -> (ShellDBQueryTreeItem<?>) child)
                .anyMatch(item -> queryName.equals(item.queryName()));
        assertEquals("查询节点未即时回写: " + queryName, expected, found);
    }

    /**
     * 等待异步加载查询分组。
     */
    private void waitUntil(BooleanSupplier condition, String message) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000L;
        while (System.currentTimeMillis() < deadline && !condition.getAsBoolean()) {
            Thread.sleep(30);
        }
        assertTrue(message, condition.getAsBoolean());
    }

    /**
     * 重抛 FX 线程中的断言异常。
     */
    private void rethrow(AtomicReference<Throwable> failure) throws Throwable {
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    /**
     * 异步树加载夹具。
     */
    private static final class Fixture {
        private ShellDerbyRootTreeItem root;
        private ShellDerbySchemaTreeItem publicItem;
        private ShellDerbySchemaTreeItem demoItem;
    }
}
