package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordProperty;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import org.junit.BeforeClass;
import cn.oyzh.easyshell.trees.jdbc.schema.ShellJdbcSchemaTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import org.junit.Test;

import java.sql.Types;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * 通用 JDBC 查询结果页记录变更监听键测试。
 * <p>
 * 查询结果页控制器按 {@code target.scope(result) + ":" + result.tableName()} 注册监听器，
 * 修改单元格时记录属性按 {@code column.schema（空则 dbName） + ":" + tableName} 通知；
 * PostgreSQL 等库+模式结构的查询结果若作用域取了库名，保存按钮不会被启用。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcQueryScopeTest {

    @BeforeClass
    public static void startToolkit() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 构造一个带单字段的查询结果
     *
     * @param dbName    库名
     * @param schema    模式名
     * @param tableName 表名
     * @return 查询结果
     */
/**
     * 构造挂载了 JDBC 树视图客户端的模式节点，查询目标按树视图客户端解析方言
     *
     * @param schema 模式
     * @return 模式节点
     */
    private static ShellJdbcSchemaTreeItem schemaItem(JdbcSchema schema) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        ShellJdbcTreeView treeView = new ShellJdbcTreeView();
        treeView.setClient(new ShellJdbcClient(connect));
        return new ShellJdbcSchemaTreeItem(schema, treeView);
    }

    private static ShellJdbcExecuteResult result(String dbName, String schema, String tableName) {
        JdbcColumn column = new JdbcColumn(Types.INTEGER);
        column.setName("id");
        column.setDbName(dbName);
        column.setSchema(schema);
        column.setTableName(tableName);
        ShellJdbcExecuteResult result = new ShellJdbcExecuteResult();
        result.setColumns(new DBColumns<>(List.of(column)));
        return result;
    }

    /**
     * 验证查询结果页修改单元格后能通知到保存按钮监听器
     *
     * @param result 查询结果
     */
    private static void assertQueryResultEditNotifiesApply(ShellJdbcExecuteResult result) {
        JdbcSchema schema = new JdbcSchema(result.dbName(), result.schema());
        ShellJdbcSchemaTreeItem item = schemaItem(schema);
        ShellQueryTarget target = ShellQueryTargets.of(item);
        assertNotNull("JDBC 模式节点应生成查询目标", target);

        String key = target.scope(result) + ":" + result.tableName();
        AtomicInteger events = new AtomicInteger();
        DBStatusListener listener = new DBStatusListener(key) {
            @Override
            public void changed(javafx.beans.value.ObservableValue<?> observable, Object oldValue, Object newValue) {
                events.incrementAndGet();
            }
        };
        DBColumn column = result.columnList().getFirst();
        JdbcRecord record = new JdbcRecord(result.columnList());
        JdbcRecordProperty property = record.putValue(column, 1);
        try {
            property.setChanged(true);
            assertEquals("查询结果页修改单元格应通知保存按钮启用，监听键=" + key, 1, events.get());
        } finally {
            DBStatusListenerManager.removeListener(listener);
        }
    }

    /**
     * 有模式名时查询结果页监听键按模式名匹配记录属性
     */
    @Test
    public void queryResultScopeUsesSchema() {
        ShellJdbcExecuteResult result = result("postgres", "demo", "complex_types");
        ShellJdbcSchemaTreeItem item = schemaItem(new JdbcSchema("postgres", "demo"));
        ShellQueryTarget target = ShellQueryTargets.of(item);
        assertNotNull(target);
        assertEquals("查询结果作用域应优先模式名", "demo", target.scope(result));
        assertQueryResultEditNotifiesApply(result);
    }

    /**
     * 没有模式名时查询结果页监听键回退库名
     */
    @Test
    public void queryResultScopeFallsBackToDbNameWithoutSchema() {
        ShellJdbcExecuteResult result = result("mydb", null, "demo_table");
        ShellJdbcSchemaTreeItem item = schemaItem(new JdbcSchema("mydb", null));
        ShellQueryTarget target = ShellQueryTargets.of(item);
        assertNotNull(target);
        assertEquals("schema 为空时作用域应回退库名", "mydb", target.scope(result));
        assertQueryResultEditNotifiesApply(result);
    }
}
