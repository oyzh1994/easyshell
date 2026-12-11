package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 表设计保存时索引/触发器变更列表测试。
 *
 * <p>重建表事务内，未变更对象由客户端按库中定义重建；只有变更对象才进入
 * drop/create 列表。若把未变更对象也放进 create 列表，就会与重建出的同名
 * 对象冲突（index xxx already exists）。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBTreeItemSqliteAlterTest {

    /**
     * 启动 JavaFX（树节点构造需要 Control 初始化）。
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    private static SQLiteIndex loadedIndex(String name, String definition) {
        SQLiteIndex index = new SQLiteIndex(name);
        index.setTableName("t");
        index.setDefinition(definition);
        return index;
    }

    private static SQLiteTrigger loadedTrigger(String definition) {
        return SQLiteTrigger.of("trg_t", "t", definition);
    }

    private static ShellSqliteClient client(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("createIfMissing=true\nforeign_keys=true\n");
        ShellSqliteClient client = new ShellSqliteClient(connect);
        client.start();
        return client;
    }

    /**
     * 仅新增字段时，索引与触发器未被编辑，不应进入 drop/create 列表。
     */
    @Test
    public void testUnchangedObjectsAreNotCreatedTwice() {
        DBIndexs<SQLiteIndex> indexes = new DBIndexs<>(List.of(
                loadedIndex("idx_name", "CREATE INDEX idx_name ON t(name)"),
                loadedIndex("idx_parent", "CREATE INDEX idx_parent ON t(parent_code)")));
        DBTriggers<SQLiteTrigger> triggers = new DBTriggers<>(List.of(
                loadedTrigger("CREATE TRIGGER trg_t AFTER INSERT ON t BEGIN INSERT INTO log(id) VALUES (NEW.id); END")));

        assertTrue("未变更索引不应删除", ShellDBTreeItem.sqliteDropIndexNames(indexes).isEmpty());
        assertTrue("未变更索引不应重复创建",
                ShellDBTreeItem.sqliteCreateIndexSql(indexes, "t", "t").isEmpty());
        assertTrue("未变更触发器不应删除", ShellDBTreeItem.sqliteDropTriggerNames(triggers).isEmpty());
        assertTrue("未变更触发器不应重复创建",
                ShellDBTreeItem.sqliteCreateTriggerSql(triggers, "t", "t").isEmpty());
    }

    /**
     * 定义变更的索引：按原名删除，按新 SQL 创建，且只进列表一次。
     */
    @Test
    public void testChangedIndexIsDroppedByOriginalNameAndCreatedOnce() {
        SQLiteIndex index = loadedIndex("idx_name", "CREATE INDEX idx_name ON t(name)");
        index.setDefinition("CREATE INDEX idx_name ON t(upper(name))");
        DBIndexs<SQLiteIndex> indexes = new DBIndexs<>(List.of(index));

        assertEquals(List.of("idx_name"), ShellDBTreeItem.sqliteDropIndexNames(indexes));
        List<String> sql = ShellDBTreeItem.sqliteCreateIndexSql(indexes, "t", "t_copy");
        assertEquals(1, sql.size());
        assertTrue(sql.get(0).contains("upper(name)"));
        assertTrue("创建 SQL 应指向目标表", sql.get(0).contains("t_copy"));
    }

    /**
     * 新建索引只创建不删除；删除的索引只删除不创建。
     */
    @Test
    public void testNewAndDeletedIndexesAreHandledOnce() {
        SQLiteIndex created = loadedIndex("idx_new", "CREATE INDEX idx_new ON t(id)");
        created.setCreated(true);
        SQLiteIndex deleted = loadedIndex("idx_old", "CREATE INDEX idx_old ON t(id)");
        deleted.setDeleted(true);
        DBIndexs<SQLiteIndex> indexes = new DBIndexs<>(List.of(created, deleted));

        assertEquals("新建索引没有旧对象", List.of("idx_old"), ShellDBTreeItem.sqliteDropIndexNames(indexes));
        List<String> sql = ShellDBTreeItem.sqliteCreateIndexSql(indexes, "t", "t");
        assertEquals(1, sql.size());
        assertTrue(sql.get(0).contains("idx_new"));
        assertFalse("已删除索引不应再创建", sql.get(0).contains("idx_old"));
    }

    /**
     * 端到端：新增字段后保存，未变更索引由重建语句创建一次，设计页不再重复 CREATE。
     */
    @Test
    public void testAlterTableWithLoadedIndexesDoesNotDuplicate() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-alter-", ".db");
        Files.delete(file);
        ShellSqliteClient client = client(file);
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE t (id INTEGER PRIMARY KEY, name TEXT, parent TEXT)");
            client.executeSqlSimple(null, null, "CREATE INDEX idx_name ON t(name)");
            client.executeSqlSimple(null, null, "CREATE INDEX idx_parent ON t(parent)");

            SQLiteIndex nameIndex = loadedIndex("idx_name", "CREATE INDEX idx_name ON t(name)");
            SQLiteIndex parentIndex = loadedIndex("idx_parent", "CREATE INDEX idx_parent ON t(parent)");
            DBIndexs<SQLiteIndex> indexes = new DBIndexs<>(List.of(nameIndex, parentIndex));

            SQLiteColumn id = new SQLiteColumn();
            id.setName("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            SQLiteColumn name = new SQLiteColumn();
            name.setName("name");
            name.setType("TEXT");
            SQLiteColumn parent = new SQLiteColumn();
            parent.setName("parent");
            parent.setType("TEXT");
            SQLiteColumn added = new SQLiteColumn();
            added.setName("added");
            added.setType("TEXT");
            SQLiteTable table = new SQLiteTable();
            table.setName("t");
            table.setColumns(new ArrayList<>(List.of(id, name, parent, added)));

            // 新增字段但索引未编辑：drop/create 列表都为空。
            client.updateTable(null, null, "t", table,
                    ShellDBTreeItem.sqliteDropIndexNames(indexes),
                    ShellDBTreeItem.sqliteCreateIndexSql(indexes, "t", "t"),
                    List.of(), List.of());
            assertEquals(2, client.selectIndexes(client.indexesParam(null, null, "t")).size());
            assertTrue(client.selectColumns(new DBColumnSelectParam(null, null, "t")).stream()
                    .anyMatch(column -> "added".equals(column.getName())));

            // 模拟设计页把索引定义改写为带引号的 SQL（旧逻辑会在此重复 CREATE）。
            nameIndex.setDefinition("CREATE INDEX \"idx_name\" ON t (\"name\");");
            client.updateTable(null, null, "t", table,
                    ShellDBTreeItem.sqliteDropIndexNames(indexes),
                    ShellDBTreeItem.sqliteCreateIndexSql(indexes, "t", "t"),
                    List.of(), List.of());
            assertEquals("变更索引只应存在一份", 2,
                    client.selectIndexes(client.indexesParam(null, null, "t")).size());
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 增删字段触发的设计页刷新，不能把库里已有索引/触发器标成新增。
     */
    @Test
    public void testInitDesignObjectsKeepsExistingState() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-init-", ".db");
        Files.delete(file);
        ShellSqliteClient client = client(file);
        try {
            ShellSqliteTreeView treeView = new ShellSqliteTreeView();
            treeView.setClient(client);
            ShellSqliteRootTreeItem root = treeView.root();

            SQLiteColumn name = new SQLiteColumn();
            name.setName("name");
            name.setType("TEXT");
            List<DBColumn> columns = List.of(name);

            SQLiteIndex loaded = loadedIndex("idx_name", "CREATE INDEX idx_name ON t(name)");
            root.initDesignIndex(loaded, columns, "t");
            assertFalse("字段变化刷新不应把已有索引标为新增", loaded.isCreated());
            assertFalse("字段变化刷新不应把已有索引标为变更", loaded.isChangedDefinition());

            SQLiteIndex created = new SQLiteIndex("idx_new");
            created.setDefinition("CREATE INDEX idx_new ON t(name)");
            created.setCreated(true);
            root.initDesignIndex(created, columns, "t");
            assertTrue("新增入口设置的标记应保留", created.isCreated());

            SQLiteTrigger trigger = loadedTrigger(
                    "CREATE TRIGGER trg_t AFTER INSERT ON t BEGIN INSERT INTO log(id) VALUES (NEW.id); END");
            root.initDesignTrigger(trigger, "t");
            assertFalse("字段变化刷新不应把已有触发器标为新增", trigger.isCreated());
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 触发器改名后，删除旧名、创建新名。
     */
    @Test
    public void testRenamedTriggerUsesOriginalNameForDrop() {
        SQLiteTrigger trigger = loadedTrigger(
                "CREATE TRIGGER trg_old AFTER INSERT ON t BEGIN INSERT INTO log(id) VALUES (NEW.id); END");
        trigger.setOriginalName("trg_old");
        trigger.setName("trg_new");
        DBTriggers<SQLiteTrigger> triggers = new DBTriggers<>(List.of(trigger));

        assertEquals(List.of("trg_old"), ShellDBTreeItem.sqliteDropTriggerNames(triggers));
        List<String> sql = ShellDBTreeItem.sqliteCreateTriggerSql(triggers, "t", "t_copy");
        assertEquals(1, sql.size());
        assertTrue(sql.get(0).contains("trg_new"));
        assertTrue(sql.get(0).contains("t_copy"));
    }
}
