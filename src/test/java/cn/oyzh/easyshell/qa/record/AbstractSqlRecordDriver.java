package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;

/**
 * SQL 系真库记录页适配器公共部分。
 *
 * <p>方言子类只需提供树节点构造、过滤因子类型与自增 DDL；DDL/DML、回读与限定名走统一实现。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public abstract class AbstractSqlRecordDriver implements RecordDriver {

    protected final DBClient client;
    protected final String database;
    protected final String schema;
    protected final String quote;
    private final DbDriver db;

    protected AbstractSqlRecordDriver(String id, DBDialect dialect, DBClient client,
                                      String database, String schema, String quote) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.quote = quote;
        this.db = new SimpleLiveDbDriver(id, dialect, client, database, schema, quote);
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public void createTable(String tableName, String columnsDef) {
        this.exec("CREATE TABLE " + this.qualified(tableName) + " (" + columnsDef + ")");
    }

    @Override
    public void createView(String viewName, String selectSql) {
        this.exec("CREATE VIEW " + this.qualified(viewName) + " AS " + selectSql);
    }

    @Override
    public void dropTable(String tableName) {
        // 部分方言不支持 DROP TABLE IF EXISTS；清理阶段忽略不存在。
        try {
            this.exec("DROP TABLE " + this.qualified(tableName));
        } catch (Exception ignored) {
            // 表不存在时按清理成功处理。
        }
    }

    @Override
    public void dropView(String viewName) {
        // SQLServer/DB2/达梦/Oracle 不支持 DROP VIEW IF EXISTS；cleanup 阶段忽略不存在。
        try {
            this.exec("DROP VIEW " + this.qualified(viewName));
        } catch (Exception ignored) {
            // 视图不存在时按清理成功处理。
        }
    }

    @Override
    public String scalar(String sql) {
        return RecordSql.scalar(this, sql);
    }

    @Override
    public long count(String sql) {
        return RecordSql.count(this, sql);
    }

    @Override
    public void exec(String sql) {
        this.db.execute(sql);
    }

    @Override
    public String qualified(String name) {
        return this.schema + "." + this.quote + name + this.quote;
    }

    /**
     * 构造树节点 target 时复用：在 FX 线程执行并等待。
     */
    protected ShellRecordTarget target(RichTreeItem<?> item) {
        return RecordFx.toTarget(item);
    }
}
