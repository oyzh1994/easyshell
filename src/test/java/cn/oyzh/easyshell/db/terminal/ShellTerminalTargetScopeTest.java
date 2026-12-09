package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerDatabase;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.postgresql.trees.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.postgresql.trees.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.database.ShellSqlServerDatabaseTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 数据库终端作用域维度的适配测试。
 * <p>
 * 终端标签页与提示符都按 {@link ShellTerminalTarget#scope()} 显示作用域：模式节点必须报模式名，
 * 库节点报库名。曾统一取 {@code dbName()}，模式节点因此沿父链拿到所属库名，
 * 提示符把库名印在模式的位置上（看着像「没有模式」），语句限定也按库名去补模式。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellTerminalTargetScopeTest {

    /**
     * 构造库节点并挂上模式子节点
     *
     * @return 库节点
     */
    private ShellSqlServerDatabaseTreeItem databaseItem() {
        SqlServerDatabase database = new SqlServerDatabase();
        database.setName("EASYSHELL_SQLSERVER");
        ShellSqlServerDatabaseTreeItem databaseItem = new ShellSqlServerDatabaseTreeItem(database, null);
        SqlServerSchema schema = new SqlServerSchema();
        schema.setName("EASYSHELL_DST");
        // 挂上父节点后，模式节点才能沿父链拿到所属库名
        databaseItem.unfilteredChildren().add(new ShellSqlServerSchemaTreeItem(schema, null));
        return databaseItem;
    }

    /**
     * 模式节点报模式名，所属库另有维度
     */
    @Test
    public void schemaNodeReportsSchemaAsScope() {
        ShellSqlServerDatabaseTreeItem databaseItem = this.databaseItem();
        ShellSqlServerSchemaTreeItem schemaItem = (ShellSqlServerSchemaTreeItem) databaseItem.unfilteredChildren().get(0);
        ShellTerminalTarget target = ShellTerminalTargets.of(schemaItem);
        assertEquals("EASYSHELL_DST", target.scope());
        assertEquals("EASYSHELL_SQLSERVER", target.database());
    }

    /**
     * 库节点报库名，没有额外的库维度（库本身即终端的库上下文）
     */
    @Test
    public void databaseNodeReportsDatabaseAsScope() {
        ShellTerminalTarget target = ShellTerminalTargets.of(this.databaseItem());
        assertEquals("EASYSHELL_SQLSERVER", target.scope());
        assertNull(target.database());
    }

    /**
     * PostgreSQL 同样分层：模式节点报模式名，所属库由库维度提供
     */
    @Test
    public void postgresqlSchemaNodeReportsSchemaAsScope() {
        PostgresqlDatabase database = new PostgresqlDatabase();
        database.setName("easyshell_pg");
        ShellPostgresqlDatabaseTreeItem databaseItem = new ShellPostgresqlDatabaseTreeItem(database, null);
        PostgresqlSchema schema = new PostgresqlSchema();
        schema.setName("public");
        databaseItem.unfilteredChildren().add(new ShellPostgresqlSchemaTreeItem(schema, null));
        ShellPostgresqlSchemaTreeItem schemaItem = (ShellPostgresqlSchemaTreeItem) databaseItem.unfilteredChildren().get(0);
        ShellTerminalTarget target = ShellTerminalTargets.of(schemaItem);
        assertEquals("public", target.scope());
        assertEquals("easyshell_pg", target.database());
    }
}
