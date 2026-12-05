package cn.oyzh.easyshell.db.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordFilter;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordFilter;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.column.H2Column;
import cn.oyzh.easyshell.h2.record.H2Record;
import cn.oyzh.easyshell.h2.record.H2RecordFilter;
import cn.oyzh.easyshell.h2.record.H2RecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordFilter;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.record.MysqlRecord;
import cn.oyzh.easyshell.mysql.record.MysqlRecordFilter;
import cn.oyzh.easyshell.mysql.record.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.record.OracleRecord;
import cn.oyzh.easyshell.oracle.record.OracleRecordFilter;
import cn.oyzh.easyshell.oracle.record.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
import cn.oyzh.easyshell.popups.db.ShellDBRecordFilterPopupController;
import cn.oyzh.easyshell.util.db.ShellDBNodeUtil;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecordFilter;
import cn.oyzh.easyshell.postgresql.record.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecordFilter;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordFilter;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.trees.mariadb.table.ShellMariadbTableTreeItem;
import cn.oyzh.easyshell.trees.mariadb.view.ShellMariadbViewTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.mysql.view.ShellMysqlViewTreeItem;
import cn.oyzh.easyshell.trees.oracle.table.ShellOracleTableTreeItem;
import cn.oyzh.easyshell.trees.oracle.view.ShellOracleViewTreeItem;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.easyshell.trees.postgresql.view.ShellPostgresqlViewTreeItem;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.mouse.MouseUtil;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 统一记录页目标适配。
 * <p>
 * 使用显式 instanceof 分支将 9 种 JDBC 数据库的表/视图树节点转换为
 * {@link ShellRecordTarget}，不删除、不修改旧树节点与旧记录页。
 * Mongo 树节点不在这里处理。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellRecordTargets {

    /**
     * 构造ShellRecordTargets实例
     */
    private ShellRecordTargets() {
    }

    /**
     * 将表/视图树节点转换为统一记录页目标。
     *
     * @param source 树节点
     * @return 目标对象，不支持时返回 null
     */
    public static ShellRecordTarget of(Object source) {
        if (source instanceof ShellMysqlTableTreeItem item) {
            return builder(item, DBDialect.MYSQL, item.connectName(), item.dbName(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (MysqlRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (MysqlRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((MysqlRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((MysqlRecordPrimaryKey) key));
        }
        if (source instanceof ShellMysqlViewTreeItem item) {
            return builder(item, DBDialect.MYSQL, item.connectName(), item.dbName(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (MysqlRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (MysqlRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((MysqlRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((MysqlRecordPrimaryKey) key));
        }
        if (source instanceof ShellMariadbTableTreeItem item) {
            return builder(item, DBDialect.MARIADB, item.connectName(), item.dbName(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (MariadbRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (MariadbRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((MariadbRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((MariadbRecordPrimaryKey) key));
        }
        if (source instanceof ShellMariadbViewTreeItem item) {
            return builder(item, DBDialect.MARIADB, item.connectName(), item.dbName(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (MariadbRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (MariadbRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((MariadbRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((MariadbRecordPrimaryKey) key));
        }
        if (source instanceof ShellDamengTableTreeItem item) {
            return builder(item, DBDialect.DAMENG, item.connectName(), item.schema(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (DamengRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (DamengRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((DamengRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((DamengRecordPrimaryKey) key));
        }
        if (source instanceof ShellDamengViewTreeItem item) {
            return builder(item, DBDialect.DAMENG, item.connectName(), item.schema(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (DamengRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (DamengRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((DamengRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((DamengRecordPrimaryKey) key));
        }
        if (source instanceof ShellDb2TableTreeItem item) {
            return builder(item, DBDialect.DB2, item.connectName(), item.schema(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (Db2RecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (Db2RecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((Db2RecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((Db2RecordPrimaryKey) key));
        }
        if (source instanceof ShellDb2ViewTreeItem item) {
            return builder(item, DBDialect.DB2, item.connectName(), item.schema(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (Db2RecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (Db2RecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((Db2RecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((Db2RecordPrimaryKey) key));
        }
        if (source instanceof ShellOracleTableTreeItem item) {
            return builder(item, DBDialect.ORACLE, item.connectName(), item.schema(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (OracleRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (OracleRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((OracleRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((OracleRecordPrimaryKey) key));
        }
        if (source instanceof ShellOracleViewTreeItem item) {
            return builder(item, DBDialect.ORACLE, item.connectName(), item.schema(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (OracleRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (OracleRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((OracleRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((OracleRecordPrimaryKey) key));
        }
        if (source instanceof ShellPostgresqlTableTreeItem item) {
            return builder(item, DBDialect.POSTGRESQL, item.connectName(), item.schema(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (PostgresqlRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (PostgresqlRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((PostgresqlRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((PostgresqlRecordPrimaryKey) key));
        }
        if (source instanceof ShellPostgresqlViewTreeItem item) {
            return builder(item, DBDialect.POSTGRESQL, item.connectName(), item.schema(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (PostgresqlRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (PostgresqlRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((PostgresqlRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((PostgresqlRecordPrimaryKey) key));
        }
        if (source instanceof ShellSqlServerTableTreeItem item) {
            return builder(item, DBDialect.SQLSERVER, item.connectName(), item.schema(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (SqlServerRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (SqlServerRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((SqlServerRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((SqlServerRecordPrimaryKey) key));
        }
        if (source instanceof ShellSqlServerViewTreeItem item) {
            return builder(item, DBDialect.SQLSERVER, item.connectName(), item.schema(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (SqlServerRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (SqlServerRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((SqlServerRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((SqlServerRecordPrimaryKey) key));
        }
        if (source instanceof ShellH2TableTreeItem item) {
            return builder(item, DBDialect.H2, item.connectName(), item.dbName(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (H2RecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (H2RecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((H2RecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((H2RecordPrimaryKey) key));
        }
        if (source instanceof ShellH2ViewTreeItem item) {
            return builder(item, DBDialect.H2, item.connectName(), item.dbName(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (H2RecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (H2RecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((H2RecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((H2RecordPrimaryKey) key));
        }
        if (source instanceof ShellSqliteTableTreeItem item) {
            return builder(item, DBDialect.SQLITE, item.connectName(), item.dbName(), item.tableName(), false, true, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (SQLiteRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (SQLiteRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((SQLiteRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((SQLiteRecordPrimaryKey) key));
        }
        if (source instanceof ShellSqliteViewTreeItem item) {
            return builder(item, DBDialect.SQLITE, item.connectName(), item.dbName(), item.viewName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page((pageNo, limit, filters, columns) -> item.recordPage(pageNo, limit, filters(filters), columns(columns)))
                    .insert((data, key) -> {
                        if (key == null) {
                            item.insertRecord(data);
                        } else {
                            item.insertRecord(data, (SQLiteRecordPrimaryKey) key);
                        }
                    })
                    .update((data, key) -> item.updateRecord(data, (SQLiteRecordPrimaryKey) key))
                    .updateByOriginal((data, original) -> item.updateRecord(data, original))
                    .select(key -> item.selectRecord((SQLiteRecordPrimaryKey) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((SQLiteRecordPrimaryKey) key));
        }
        return null;
    }

    /**
     * 获取构建器
     *
     * @param source 来源
     * @param dialect 参数
     * @param connectName connect名称
     * @param scope 作用域
     * @param objectName 对象名称
     * @param view 视图
     * @param editable 参数
     * @param client 客户端
     * @return 处理结果
     */
    private static TargetBuilder builder(Object source, DBDialect dialect, String connectName, String scope,
                                         String objectName, boolean view, boolean editable, Object client) {
        return new TargetBuilder(source, dialect, connectName, scope, objectName, view, editable, client);
    }

    /**
     * 获取filters
     *
     * @param <T> 泛型类型
     * @param filters 参数
     * @return 结果集合
     */
    @SuppressWarnings("unchecked")
    private static <T extends DBRecordFilter> List<T> filters(List<? extends DBRecordFilter> filters) {
        return (List<T>) filters;
    }

    /**
     * 获取columns
     *
     * @param <T> 泛型类型
     * @param columns 参数
     * @return 结果集合
     */
    @SuppressWarnings("unchecked")
    private static <T extends DBColumn> List<T> columns(List<? extends DBColumn> columns) {
        return (List<T>) columns;
    }

    /**
     * 获取paging
     *
     * @param paging 参数
     * @return 处理结果
     */
    @SuppressWarnings("unchecked")
    private static Paging<DBRecord> paging(Paging<? extends DBRecord> paging) {
        return (Paging<DBRecord>) paging;
    }

    /**
     * 按方言创建空记录。
     *
     * @param dialect 参数
     * @param columns 参数
     */
    public static DBRecord createRecord(DBDialect dialect, List<? extends DBColumn> columns) {
        if (columns == null) {
            return null;
        }
        return switch (dialect) {
            case MYSQL -> new MysqlRecord(columns(columns));
            case MARIADB -> new MariadbRecord(columns(columns));
            case DAMENG -> new DamengRecord(columns(columns));
            case DB2 -> new Db2Record(columns(columns));
            case ORACLE -> new OracleRecord(columns(columns));
            case POSTGRESQL -> new PostgresqlRecord(columns(columns));
            case SQLSERVER -> new SqlServerRecord(DBColumns.of(columns));
            case H2 -> new H2Record(columns(columns));
            case SQLITE -> new SQLiteRecord(columns(columns));
            default -> null;
        };
    }

    /**
     * 按方言创建空记录过滤条件。
     *
     * @param dialect 参数
     */
    private static DBRecordFilter createFilter(DBDialect dialect) {
        return switch (dialect) {
            case MYSQL -> new MysqlRecordFilter();
            case MARIADB -> new MariadbRecordFilter();
            case DAMENG -> new DamengRecordFilter();
            case DB2 -> new Db2RecordFilter();
            case ORACLE -> new OracleRecordFilter();
            case POSTGRESQL -> new PostgresqlRecordFilter();
            case SQLSERVER -> new SqlServerRecordFilter();
            case H2 -> new H2RecordFilter();
            case SQLITE -> new SQLiteRecordFilter();
            default -> null;
        };
    }

    /**
     * 按字段类型生成展示标签。
     * <p>
     * 已统一到 {@link ShellDBNodeUtil#generateTags(DBColumn)}，各方言差异由该方法内部处理。
     *
     * @param column 字段
     * @return 标签列表
     */
    private static List<FXLabel> columnTags(DBColumn column) {
        return ShellDBNodeUtil.generateTags(column);
    }
//    private static List<FXLabel> columnTags(DBColumn column) {
//        if (column instanceof MysqlColumn c) {
//            return ShellMysqlNodeUtil.generateTags(c);
//        }
//        if (column instanceof MariadbColumn c) {
//            return ShellMariadbNodeUtil.generateTags(c);
//        }
//        if (column instanceof DamengColumn c) {
//            return ShellDamengNodeUtil.generateTags(c);
//        }
//        if (column instanceof Db2Column c) {
//            return ShellDb2NodeUtil.generateTags(c);
//        }
//        if (column instanceof OracleColumn c) {
//            return ShellOracleNodeUtil.generateTags(c);
//        }
//        if (column instanceof PostgresqlColumn c) {
//            return ShellPostgresqlNodeUtil.generateTags(c);
//        }
//        if (column instanceof SqlServerColumn c) {
//            return ShellSqlServerNodeUtil.generateTags(c);
//        }
//        if (column instanceof H2Column c) {
//            return ShellH2NodeUtil.generateTags(c);
//        }
//        if (column instanceof SQLiteColumn c) {
//            return ShellSqliteNodeUtil.generateTags(c);
//        }
//        return null;
//    }

    /**
     * 按记录类型创建主键对象。
     *
     * @param column 列
     * @param record 记录
     */
    public static Object createKey(DBColumn column, DBRecord record) {
        if (column == null || record == null) {
            return null;
        }
        if (record instanceof MysqlRecord r && column instanceof MysqlColumn c) {
            MysqlRecordPrimaryKey key = new MysqlRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof MariadbRecord r && column instanceof MariadbColumn c) {
            MariadbRecordPrimaryKey key = new MariadbRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof DamengRecord r && column instanceof DamengColumn c) {
            DamengRecordPrimaryKey key = new DamengRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof Db2Record r && column instanceof Db2Column c) {
            Db2RecordPrimaryKey key = new Db2RecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof OracleRecord r && column instanceof OracleColumn c) {
            OracleRecordPrimaryKey key = new OracleRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof PostgresqlRecord r && column instanceof PostgresqlColumn c) {
            PostgresqlRecordPrimaryKey key = new PostgresqlRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof SqlServerRecord r && column instanceof SqlServerColumn c) {
            SqlServerRecordPrimaryKey key = new SqlServerRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof H2Record r && column instanceof H2Column c) {
            H2RecordPrimaryKey key = new H2RecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof SQLiteRecord r && column instanceof SQLiteColumn c) {
            SQLiteRecordPrimaryKey key = new SQLiteRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        return null;
    }

    /**
     * 获取字段注释。
     *
     * @param column 字段
     * @return 注释
     */
    public static String columnComment(DBColumn column) {
        if (column instanceof MysqlColumn c) {
            return c.getComment();
        }
        if (column instanceof MariadbColumn c) {
            return c.getComment();
        }
        if (column instanceof DamengColumn c) {
            return c.getComment();
        }
        if (column instanceof Db2Column c) {
            return c.getComment();
        }
        if (column instanceof OracleColumn c) {
            return c.getComment();
        }
        if (column instanceof PostgresqlColumn c) {
            return c.getComment();
        }
        if (column instanceof SqlServerColumn c) {
            return c.getComment();
        }
        if (column instanceof H2Column c) {
            return c.getComment();
        }
        if (column instanceof SQLiteColumn) {
            return null;
        }
        return null;
    }

    @FunctionalInterface
    private interface PageLoader {
        /**
         * 加载
         *
         * @param pageNo pageNo
         * @param limit 限制
         * @param filters 参数
         * @param columns 参数
         * @return 处理结果
         */
        Paging<? extends DBRecord> load(long pageNo, long limit, List<? extends DBRecordFilter> filters,
                                        List<? extends DBColumn> columns);
    }

    @FunctionalInterface
    private interface InsertOp {
        /**
         * 应用
         *
         * @param data 数据
         * @param key 键
         */
        void apply(DBRecordData data, Object key);
    }

    @FunctionalInterface
    private interface UpdateOp {
        /**
         * 应用
         *
         * @param data 数据
         * @param key 键
         */
        void apply(DBRecordData data, Object key);
    }

    @FunctionalInterface
    private interface UpdateOriginalOp {
        /**
         * 应用
         *
         * @param data 数据
         * @param original 原始值
         */
        void apply(DBRecordData data, DBRecordData original);
    }

    @FunctionalInterface
    private interface DeleteOp {
        /**
         * 应用
         *
         * @param data 数据
         * @param key 键
         * @return 处理结果
         */
        long apply(DBRecordData data, Object key);
    }

    /**
     * 目标构建器，默认行为由方言、树节点和字段类型推导。
     */
    private static final class TargetBuilder implements ShellRecordTarget {

        private final Object source;
        private final DBDialect dialect;
        private final String connectName;
        private final String scope;
        private final String objectName;
        private final boolean view;
        private final boolean editable;
        private final Object client;
        private Supplier<List<? extends DBColumn>> columnSupplier;
        private Supplier<DBColumn> primaryKeySupplier;
        private PageLoader pageLoader;
        private InsertOp insertOp;
        private UpdateOp updateOp;
        private UpdateOriginalOp updateOriginalOp;
        private Function<Object, DBRecord> selector;
        private DeleteOp deleteOp;

        /**
         * 构造TargetBuilder实例
         *
         * @param source 来源
         * @param dialect 参数
         * @param connectName connect名称
         * @param scope 作用域
         * @param objectName 对象名称
         * @param view 视图
         * @param editable 参数
         * @param client 客户端
         */
        private TargetBuilder(Object source, DBDialect dialect, String connectName, String scope,
                              String objectName, boolean view, boolean editable, Object client) {
            this.source = source;
            this.dialect = dialect;
            this.connectName = connectName;
            this.scope = scope;
            this.objectName = objectName;
            this.view = view;
            this.editable = editable;
            this.client = client;
        }

        /**
         * 获取columns
         *
         * @param supplier 参数
         * @return 处理结果
         */
        private TargetBuilder columns(Supplier<List<? extends DBColumn>> supplier) {
            this.columnSupplier = supplier;
            return this;
        }

        /**
         * 获取primary键
         *
         * @param supplier 参数
         * @return 处理结果
         */
        private TargetBuilder primaryKey(Supplier<DBColumn> supplier) {
            this.primaryKeySupplier = supplier;
            return this;
        }

        /**
         * 获取page
         *
         * @param loader 参数
         * @return 处理结果
         */
        private TargetBuilder page(PageLoader loader) {
            this.pageLoader = loader;
            return this;
        }

        /**
         * 插入
         *
         * @param op 操作
         * @return 处理结果
         */
        private TargetBuilder insert(InsertOp op) {
            this.insertOp = op;
            return this;
        }

        /**
         * 更新
         *
         * @param op 操作
         * @return 处理结果
         */
        private TargetBuilder update(UpdateOp op) {
            this.updateOp = op;
            return this;
        }

        /**
         * 更新By原始值
         *
         * @param op 操作
         * @return 处理结果
         */
        private TargetBuilder updateByOriginal(UpdateOriginalOp op) {
            this.updateOriginalOp = op;
            return this;
        }

        /**
         * 查询
         *
         * @param selector 参数
         * @return 处理结果
         */
        private TargetBuilder select(Function<Object, DBRecord> selector) {
            this.selector = selector;
            return this;
        }

        /**
         * 删除
         *
         * @param op 操作
         * @return 处理结果
         */
        private TargetBuilder delete(DeleteOp op) {
            this.deleteOp = op;
            return this;
        }

        @Override
        public Object source() {
            return this.source;
        }

        @Override
        public DBDialect dialect() {
            return this.dialect;
        }

        @Override
        public String connectName() {
            return this.connectName;
        }

        @Override
        public String scope() {
            return this.scope;
        }

        @Override
        public String objectName() {
            return this.objectName;
        }

        @Override
        public boolean view() {
            return this.view;
        }

        @Override
        public boolean editable() {
            return this.editable;
        }

        @Override
        public List<? extends DBColumn> columns() {
            return this.columnSupplier == null ? null : this.columnSupplier.get();
        }

        @Override
        public DBColumn primaryKey() {
            return this.primaryKeySupplier == null ? null : this.primaryKeySupplier.get();
        }

        @Override
        public Paging<DBRecord> selectPage(long pageNo, long limit, List<? extends DBRecordFilter> filters) {
            if (this.pageLoader == null) {
                return null;
            }
            return paging(this.pageLoader.load(pageNo, limit, filters, this.columns()));
        }

        @Override
        public DBRecord newRecord() {
            return createRecord(this.dialect, this.columns());
        }

        @Override
        public Object createKey(DBColumn column, DBRecord record) {
            return ShellRecordTargets.createKey(column, record);
        }

        @Override
        public void insert(DBRecordData data, Object key) {
            if (this.insertOp != null) {
                this.insertOp.apply(data, key);
            }
        }

        @Override
        public void update(DBRecordData data, Object key) {
            if (this.updateOp != null) {
                this.updateOp.apply(data, key);
            }
        }

        @Override
        public void updateByOriginal(DBRecordData data, DBRecordData original) {
            if (this.updateOriginalOp != null) {
                this.updateOriginalOp.apply(data, original);
            }
        }

        @Override
        public DBRecord select(Object key) {
            return this.selector == null ? null : this.selector.apply(key);
        }

        @Override
        public long delete(DBRecordData data, Object key) {
            return this.deleteOp == null ? 0 : this.deleteOp.apply(data, key);
        }

        @Override
        public void openFilter(Node owner, List<DBRecordFilter> filters, Consumer<List<DBRecordFilter>> onSubmit) {
            PopupAdapter adapter = PopupManager.parsePopup(ShellDBRecordFilterPopupController.class);
            adapter.setProp("item", this.source);
            adapter.setProp("filters", filters);
            adapter.setProp("filterSupplier", (Supplier<DBRecordFilter>) () -> ShellRecordTargets.createFilter(this.dialect));
            adapter.showPopup(owner);
            adapter.setSubmitHandler(result -> {
                List<DBRecordFilter> submitted = new ArrayList<>();
                if (result instanceof List<?> values) {
                    for (Object value : values) {
                        if (value instanceof DBRecordFilter filter) {
                            submitted.add(filter);
                        }
                    }
                }
                onSubmit.accept(submitted);
            });
        }

        @Override
        public void showColumnInfo(DBColumn column) {
            PopupAdapter adapter = PopupManager.parsePopup(ShellDBFieldInfoPopupController.class);
            adapter.setProp("column", column);
            adapter.setProp("tags", ShellRecordTargets.columnTags(column));
            adapter.showPopup(StageManager.getFrontWindow(), MouseUtil.getMouseX(), MouseUtil.getMouseY());
        }

        @Override
        public void importData() {
            ShellDataViewFactory.importData(this.client, this.scope);
        }

        @Override
        public void exportData() {
            ShellDataViewFactory.exportData(this.client, this.scope, this.objectName);
        }
    }
}
