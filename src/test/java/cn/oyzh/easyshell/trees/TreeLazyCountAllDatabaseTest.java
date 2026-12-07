package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;

import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.mongo.ShellMongoTreeView;
import cn.oyzh.easyshell.trees.mongo.bucket.ShellMongoBucketsTreeItem;
import cn.oyzh.easyshell.trees.mongo.collection.ShellMongoCollectionsTreeItem;
import cn.oyzh.easyshell.trees.mongo.function.ShellMongoFunctionsTreeItem;
import cn.oyzh.easyshell.trees.mongo.user.ShellMongoUsersTreeItem;
import cn.oyzh.easyshell.trees.mongo.view.ShellMongoViewsTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.function.ShellSqliteFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 各数据库树类型节点数量懒加载测试。
 * <p>
 * 场景：打开模式/数据库节点时不应查询表、视图、函数等数量（旧实现会在渲染时同步查询，导致打开缓慢），
 * 只有对应类型列表真正加载后才显示数量，且数量直接取自已加载的子节点。
 * <p>
 * 说明：树视图不设置客户端，若数量取值再回退为查询数据库，这里会直接空指针失败。
 *
 * @since 2026-11-27
 */
public class TreeLazyCountAllDatabaseTest {

    /**
     * 待校验的类型节点
     */
    private static final List<Object[]> NODES = new ArrayList<>();

    /**
     * 初始化测试环境
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));

        ShellOracleTreeView oracle = new ShellOracleTreeView();
        add(oracle, new ShellDBTableGroupTreeItem<ShellOracleClient>(oracle), "getTableSize");
        add(oracle, new ShellDBViewGroupTreeItem<ShellOracleClient>(oracle), "getViewSize");
        add(oracle, new ShellDBFunctionGroupTreeItem<>(oracle), "getFunctionSize");
        add(oracle, new ShellDBProcedureGroupTreeItem<>(oracle), "getProcedureSize");
        add(oracle, new ShellDBSequenceGroupTreeItem<>(oracle), "getSequenceSize");
        add(oracle, new ShellIndexesTreeItem(oracle, null), "getIndexSize");
        add(oracle, new ShellTriggersTreeItem(oracle, null), "getTriggerSize");
        add(oracle, new ShellTypesTreeItem(oracle, null), "getTypeSize");

        ShellMysqlTreeView mysql = new ShellMysqlTreeView();
        add(mysql, new ShellDBTableGroupTreeItem<ShellMysqlClient>(mysql), "getTableSize");
        add(mysql, new ShellDBViewGroupTreeItem<ShellMysqlClient>(mysql), "getViewSize");
        add(mysql, new ShellDBFunctionGroupTreeItem<>(mysql), "getFunctionSize");
        add(mysql, new ShellDBProcedureGroupTreeItem<>(mysql), "getProcedureSize");
        add(mysql, new ShellDBEventGroupTreeItem<>(mysql), "getEventSize");

        ShellMariadbTreeView mariadb = new ShellMariadbTreeView();
        add(mariadb, new ShellDBTableGroupTreeItem<ShellMariadbClient>(mariadb), "getTableSize");
        add(mariadb, new ShellDBViewGroupTreeItem<ShellMariadbClient>(mariadb), "getViewSize");
        add(mariadb, new ShellDBFunctionGroupTreeItem<>(mariadb), "getFunctionSize");
        add(mariadb, new ShellDBProcedureGroupTreeItem<>(mariadb), "getProcedureSize");
        add(mariadb, new ShellDBEventGroupTreeItem<>(mariadb), "getEventSize");

        ShellPostgresqlTreeView postgresql = new ShellPostgresqlTreeView();
        add(postgresql, new ShellDBTableGroupTreeItem<ShellPostgresqlClient>(postgresql), "getTableSize");
        add(postgresql, new ShellDBViewGroupTreeItem<ShellPostgresqlClient>(postgresql), "getViewSize");
        add(postgresql, new ShellDBFunctionGroupTreeItem<>(postgresql), "getFunctionSize");
        add(postgresql, new ShellDBProcedureGroupTreeItem<>(postgresql), "getProcedureSize");
        add(postgresql, new ShellDBSequenceGroupTreeItem<>(postgresql), "getSequenceSize");

        ShellSqlServerTreeView sqlserver = new ShellSqlServerTreeView();
        add(sqlserver, new ShellDBTableGroupTreeItem<ShellSqlServerClient>(sqlserver), "getTableSize");
        add(sqlserver, new ShellDBViewGroupTreeItem<ShellSqlServerClient>(sqlserver), "getViewSize");
        add(sqlserver, new ShellDBFunctionGroupTreeItem<>(sqlserver), "getFunctionSize");
        add(sqlserver, new ShellDBProcedureGroupTreeItem<>(sqlserver), "getProcedureSize");
        add(sqlserver, new ShellDBSequenceGroupTreeItem<>(sqlserver), "getSequenceSize");

        ShellDamengTreeView dameng = new ShellDamengTreeView();
        add(dameng, new ShellDBTableGroupTreeItem<ShellDamengClient>(dameng), "getTableSize");
        add(dameng, new ShellDBViewGroupTreeItem<ShellDamengClient>(dameng), "getViewSize");
        add(dameng, new ShellDBFunctionGroupTreeItem<>(dameng), "getFunctionSize");
        add(dameng, new ShellDBProcedureGroupTreeItem<>(dameng), "getProcedureSize");
        add(dameng, new ShellDBSequenceGroupTreeItem<>(dameng), "getSequenceSize");

        ShellSqliteTreeView sqlite = new ShellSqliteTreeView();
        add(sqlite, new ShellDBTableGroupTreeItem<ShellSqliteClient>(sqlite), "getTableSize");
        add(sqlite, new ShellDBViewGroupTreeItem<ShellSqliteClient>(sqlite), "getViewSize");
        add(sqlite, new ShellSqliteFunctionsTreeItem(sqlite), "getFunctionSize");

        ShellMongoTreeView mongo = new ShellMongoTreeView();
        add(mongo, new ShellMongoCollectionsTreeItem(mongo), "getCollectionsSize");
        add(mongo, new ShellMongoViewsTreeItem(mongo), "getViewSize");
        add(mongo, new ShellMongoFunctionsTreeItem(mongo), "getFunctionSize");
        add(mongo, new ShellMongoUsersTreeItem(mongo), "getUserSize");
        add(mongo, new ShellMongoBucketsTreeItem(mongo), "getBucketsSize");

        assertTrue("未覆盖到所有数据库类型节点", NODES.size() >= 33);
    }

    /**
     * 添加
     *
     * @param view 视图
     * @param node 节点
     * @param getter 参数
     */
    private static void add(RichTreeView view, RichTreeItem<?> node, String getter) {
        NODES.add(new Object[]{node.getClass().getSimpleName(), node, getter});
    }

    /**
     * 执行类型节点CountsAreLazyLoaded处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void typeNodeCountsAreLazyLoaded() throws Throwable {
        runOnFx(() -> NODES.forEach(node -> {
            String label = (String) node[0];
            RichTreeItem<?> item = (RichTreeItem<?>) node[1];
            try {
                Method method = item.getClass().getMethod((String) node[2]);
                // 未加载时不显示数量，且不访问数据库
                assertNull(label + " 未加载时不应返回数量", method.invoke(item));
                assertNull(label + " 未加载时不应渲染数量", item.getValue().extra());
                // 加载完成后数量等于子节点数量，不发起数量查询
                item.setLoaded(true);
                assertEquals(label + " 加载后数量应等于子节点数", Integer.valueOf(0), method.invoke(item));
                // 加载中不显示数量
                item.setLoading(true);
                assertNull(label + " 加载中不应显示数量", method.invoke(item));
                item.setLoading(false);
            } catch (Exception ex) {
                throw new IllegalStateException(label + " count lazy-load verification failed", ex);
            }
        }));
    }

    /**
     * 在JavaFX线程执行任务并等待完成
     *
     * @param task 任务
     */
    private static void runOnFx(Runnable task) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                errorRef.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX task timed out", latch.await(20, TimeUnit.SECONDS));
        if (errorRef.get() != null) {
            throw errorRef.get();
        }
    }
}
