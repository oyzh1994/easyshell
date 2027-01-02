package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordFilter;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordPrimaryKey;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecord;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordFilter;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordPrimaryKey;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordFilter;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordFilter;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.dameng.object.DamengRecordFilter;
import cn.oyzh.easyshell.dameng.object.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.tdengine.table.ShellTdengineTableTreeItem;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordFilter;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordPrimaryKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordFilter;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordFilter;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordFilter;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordFilter;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordFilter;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.easyshell.access.object.AccessRecordFilter;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordFilter;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.easyshell.derby.object.DerbyRecordFilter;
import cn.oyzh.easyshell.derby.object.DerbyRecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordFilter;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecordFilter;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbRecord;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordFilter;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecord;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordFilter;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordPrimaryKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordFilter;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.easyshell.mysql.object.MysqlRecordFilter;
import cn.oyzh.easyshell.mysql.object.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.tidb.object.TidbRecordFilter;
import cn.oyzh.easyshell.dolt.object.DoltRecordFilter;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecord;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordFilter;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordFilter;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
import cn.oyzh.easyshell.popups.db.ShellDBRecordFilterPopupController;
import cn.oyzh.easyshell.util.db.ShellDBNodeUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordFilter;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordFilter;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordPrimaryKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordFilter;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecord;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordFilter;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordFilter;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordFilter;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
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
        // 表与视图的节点基类已统一承载记录操作（作用域、主键、分页、增删改全部模板化），
        // 这里只按基类分流，不再按 9 个方言 × 表/视图逐一枚举。
        if (source instanceof ShellDBTableTreeItem<?, ?, ?, ?> item) {
            boolean editable = !(item instanceof ShellTdengineTableTreeItem tdengineTable
                    && tdengineTable.value() instanceof TdengineTable table && table.isStable());
            return builder(item, item.getDialect(), item.connectName(), item.scopeName(), item.objectName(),
                    false, editable, item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page(item::recordPage)
                    .insert((data, key) -> item.insertRecord(data, (DBRecordPrimaryKey<?>) key))
                    .update((data, key) -> item.updateRecord(data, (DBRecordPrimaryKey<?>) key))
                    .updateByOriginal(item::updateRecord)
                    .select(key -> item.selectRecord((DBRecordPrimaryKey<?>) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((DBRecordPrimaryKey<?>) key));
        }
        if (source instanceof ShellDBViewTreeItem<?, ?, ?, ?> item) {
            return builder(item, item.getDialect(), item.connectName(), item.scopeName(), item.objectName(), true, item.isUpdatable(), item.client())
                    .columns(item::columns)
                    .primaryKey(item::getPrimaryKey)
                    .page(item::recordPage)
                    .insert((data, key) -> item.insertRecord(data, (DBRecordPrimaryKey<?>) key))
                    .update((data, key) -> item.updateRecord(data, (DBRecordPrimaryKey<?>) key))
                    .updateByOriginal(item::updateRecord)
                    .select(key -> item.selectRecord((DBRecordPrimaryKey<?>) key))
                    .delete((data, key) -> key == null ? item.deleteRecord(data) : item.deleteRecord((DBRecordPrimaryKey<?>) key));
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
            case TIDB -> new TidbRecord(columns(columns));
            case DOLT -> new DoltRecord(columns(columns));
            case GREATSQL -> new GreatsqlRecord(columns(columns));
            case OCEANBASE -> new OceanbaseRecord(columns(columns));
            case POLARDBX -> new PolardbxRecord(columns(columns));
            case DAMENG -> new DamengRecord(columns(columns));
            case FIREBIRD -> new FirebirdRecord(columns(columns));
            case IRIS -> new IrisRecord(DBColumns.of(columns));
            case DB2 -> new Db2Record(columns(columns));
            case ORACLE -> new OracleRecord(columns(columns));
            case POSTGRESQL -> new PostgresqlRecord(columns(columns));
            case OPENGAUSS -> new OpenGaussRecord(columns(columns));
            case KINGBASE -> new KingbaseRecord(columns(columns));
            case COCKROACHDB -> new CockroachDBRecord(columns(columns));
            case SQLSERVER -> new SqlServerRecord(DBColumns.of(columns));
            case H2 -> new H2Record(columns(columns));
            case HSQLDB -> new HsqldbRecord(columns(columns));
            case DERBY -> new DerbyRecord(columns(columns));
            case SQLITE -> new SQLiteRecord(columns(columns));
            case JDBC -> new JdbcRecord(columns(columns));
            case ACCESS -> new AccessRecord(columns(columns));
            case DUCKDB -> new DuckdbRecord(columns(columns));
            case CLICKHOUSE -> new ClickhouseRecord(columns(columns));
            case TDENGINE -> new TdengineRecord(columns(columns));
            case CRATEDB -> new CrateDBRecord(columns(columns));
            case QUESTDB -> new QuestdbRecord(columns(columns));
            case INFLUXDB -> new InfluxdbRecord(columns(columns));
            case PHOENIX -> new PhoenixRecord(columns(columns));
            case HIVE -> new HiveRecord(columns(columns));
            case TRINO -> new TrinoRecord(columns(columns));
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
            case TIDB -> new TidbRecordFilter();
            case DOLT -> new DoltRecordFilter();
            case GREATSQL -> new GreatsqlRecordFilter();
            case OCEANBASE -> new OceanbaseRecordFilter();
            case POLARDBX -> new PolardbxRecordFilter();
            case DAMENG -> new DamengRecordFilter();
            case FIREBIRD -> new FirebirdRecordFilter();
            case IRIS -> new IrisRecordFilter();
            case DB2 -> new Db2RecordFilter();
            case ORACLE -> new OracleRecordFilter();
            case POSTGRESQL -> new PostgresqlRecordFilter();
            case OPENGAUSS -> new OpenGaussRecordFilter();
            case KINGBASE -> new KingbaseRecordFilter();
            case COCKROACHDB -> new CockroachDBRecordFilter();
            case SQLSERVER -> new SqlServerRecordFilter();
            case H2 -> new H2RecordFilter();
            case HSQLDB -> new HsqldbRecordFilter();
            case DERBY -> new DerbyRecordFilter();
            case SQLITE -> new SQLiteRecordFilter();
            case JDBC -> new JdbcRecordFilter();
            case ACCESS -> new AccessRecordFilter();
            case DUCKDB -> new DuckdbRecordFilter();
            case CLICKHOUSE -> new ClickhouseRecordFilter();
            case CRATEDB -> new CrateDBRecordFilter();
            case TDENGINE -> new TdengineRecordFilter();
            case QUESTDB -> new QuestdbRecordFilter();
            case INFLUXDB -> new InfluxdbRecordFilter();
            case PHOENIX -> new PhoenixRecordFilter();
            case TRINO -> new TrinoRecordFilter();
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
        if (record instanceof TidbRecord r && column instanceof TidbColumn c) {
            TidbRecordPrimaryKey key = new TidbRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof DoltRecord r && column instanceof DoltColumn c) {
            DoltRecordPrimaryKey key = new DoltRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof GreatsqlRecord r && column instanceof GreatsqlColumn c) {
            GreatsqlRecordPrimaryKey key = new GreatsqlRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof OceanbaseRecord r && column instanceof OceanbaseColumn c) {
            OceanbaseRecordPrimaryKey key = new OceanbaseRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof PolardbxRecord r && column instanceof PolardbxColumn c) {
            PolardbxRecordPrimaryKey key = new PolardbxRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof FirebirdRecord r && column instanceof FirebirdColumn c) {
            FirebirdRecordPrimaryKey key = new FirebirdRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof IrisRecord r && column instanceof IrisColumn c) {
            IrisRecordPrimaryKey key = new IrisRecordPrimaryKey();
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
        if (record instanceof OpenGaussRecord r && column instanceof OpenGaussColumn c) {
            OpenGaussRecordPrimaryKey key = new OpenGaussRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof KingbaseRecord r && column instanceof KingbaseColumn c) {
            KingbaseRecordPrimaryKey key = new KingbaseRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof CockroachDBRecord r && column instanceof CockroachDBColumn c) {
            CockroachDBRecordPrimaryKey key = new CockroachDBRecordPrimaryKey();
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
        if (record instanceof HsqldbRecord r && column instanceof HsqldbColumn c) {
            HsqldbRecordPrimaryKey key = new HsqldbRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof DerbyRecord r && column instanceof DerbyColumn c) {
            DerbyRecordPrimaryKey key = new DerbyRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof SQLiteRecord r && column instanceof SQLiteColumn c) {
            SQLiteRecordPrimaryKey key = new SQLiteRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof JdbcRecord r) {
            JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
            key.init(column, r);
            return key;
        }
        if (record instanceof AccessRecord r) {
            AccessRecordPrimaryKey key = new AccessRecordPrimaryKey();
            key.init(column, r);
            return key;
        }
        if (record instanceof DuckdbRecord r && column instanceof DuckdbColumn c) {
            DuckdbRecordPrimaryKey key = new DuckdbRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof ClickhouseRecord r && column instanceof ClickhouseColumn c) {
            ClickhouseRecordPrimaryKey key = new ClickhouseRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof CrateDBRecord r && column != null) {
            CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
            key.init(column, r);
            return key;
        }
        if (record instanceof PhoenixRecord r && column != null) {
            PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
            key.init(column, r);
            return key;
        }
        if (record instanceof TdengineRecord r && column instanceof TdengineColumn c) {
            TdengineRecordPrimaryKey key = new TdengineRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof QuestdbRecord r && column instanceof QuestdbColumn c) {
            QuestdbRecordPrimaryKey key = new QuestdbRecordPrimaryKey();
            key.init(c, r);
            return key;
        }
        if (record instanceof InfluxdbRecord r && column instanceof InfluxdbColumn c) {
            InfluxdbRecordPrimaryKey key = new InfluxdbRecordPrimaryKey();
            key.init(c, r);
            key.setOriginalRecord(r.getOriginalRecordData());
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
        if (column instanceof TidbColumn c) {
            return c.getComment();
        }
        if (column instanceof DoltColumn c) {
            return c.getComment();
        }
        if (column instanceof GreatsqlColumn c) {
            return c.getComment();
        }
        if (column instanceof OceanbaseColumn c) {
            return c.getComment();
        }
        if (column instanceof PolardbxColumn c) {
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
        if (column instanceof OpenGaussColumn c) {
            return c.getComment();
        }
        if (column instanceof KingbaseColumn c) {
            return c.getComment();
        }
        if (column instanceof CockroachDBColumn c) {
            return c.getComment();
        }
        if (column instanceof SqlServerColumn c) {
            return c.getComment();
        }
        if (column instanceof H2Column c) {
            return c.getComment();
        }
        if (column instanceof DerbyColumn c) {
            return c.getComment();
        }
        if (column instanceof SQLiteColumn) {
            return null;
        }
        if (column instanceof IrisColumn c) {
            return c.getComment();
        }
        if (column instanceof PhoenixColumn c) {
            return c.getComment();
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
        private String objectName;
        private final boolean view;
        private final boolean editable;
        private final boolean importExport;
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
            // 旧实现：通用 JDBC 兼容模式没有数据适配器，按方言硬编码隐藏记录页导入/导出入口
            // this.importExport = dialect != DBDialect.JDBC;
            this.importExport = true;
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
        public DBDialect getDialect() {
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
        public void updateObjectName(String newName) {
            this.objectName = newName;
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
        public boolean importExport() {
            return this.importExport;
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
            // 作用域取树节点的 dataScope()：SQLServer/PostgreSQL 需要「库.模式」，直接使用展示作用域会丢库名
            ShellDataViewFactory.importData(this.client, this.dataScope());
        }

        @Override
        public void exportData() {
            // 旧实现固定按表类别打开导出页，视图记录页会列出表而不是视图
            // ShellDataViewFactory.exportData(this.client, this.scope, this.objectName);
            ShellDataViewFactory.exportData(this.client, this.dataScope(), this.objectName(), 0, null, this.view);
        }

        /**
         * 获取数据工作流作用域
         * <p>
         * 展示用 scope 只含模式名，分层方言导出/导入需要「库.模式」才能定位对象；
         * 统一从来源树节点取 dataScope()，非树节点来源回退到 scope。
         *
         * @return 数据工作流作用域
         */
        private String dataScope() {
            return this.source instanceof ShellDBTreeItem<?, ?> item ? item.dataScope() : this.scope;
        }
    }
}
