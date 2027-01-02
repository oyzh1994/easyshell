package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.cratedb.generator.table.CrateDBTableCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.generator.table.PhoenixTableCreateSqlGenerator;
import cn.oyzh.easyshell.phoenix.generator.table.PhoenixTableAlertSqlGenerator;
import cn.oyzh.easyshell.cratedb.generator.table.CrateDBTableAlertSqlGenerator;

import cn.oyzh.easyshell.access.generator.table.AccessTableAlertSqlGenerator;
import cn.oyzh.easyshell.access.generator.table.AccessTableCreateSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.table.ClickhouseTableAlertSqlGenerator;
import cn.oyzh.easyshell.clickhouse.generator.table.ClickhouseTableCreateSqlGenerator;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableAlertSqlGenerator;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableCreateSqlGenerator;
import cn.oyzh.easyshell.duckdb.generator.table.DuckdbTableAlertSqlGenerator;
import cn.oyzh.easyshell.duckdb.generator.table.DuckdbTableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.table.FirebirdTableAlertSqlGenerator;
import cn.oyzh.easyshell.questdb.generator.table.QuestdbTableAlertSqlGenerator;
import cn.oyzh.easyshell.questdb.generator.table.QuestdbTableCreateSqlGenerator;
import cn.oyzh.easyshell.hive.generator.table.HiveTableCreateSqlGenerator;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableCreateSqlGenerator;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableAlertSqlGenerator;
import cn.oyzh.easyshell.hive.generator.table.HiveTableAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.table.FirebirdTableCreateSqlGenerator;
import cn.oyzh.easyshell.iris.generator.table.IrisTableAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.table.IrisTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.table.HsqldbTableCreateSqlGenerator;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableCreateSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.table.OceanbaseTableAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.table.OceanbaseTableCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.tidb.generator.table.TidbTableAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.table.DoltTableAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.tidb.generator.table.TidbTableCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.table.DoltTableCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.table.OpenGaussTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.table.OpenGaussTableCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.table.KingbaseTableAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.table.CockroachDBTableAlertSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.table.KingbaseTableCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.table.CockroachDBTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;

import java.util.List;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * 表设计目标（库节点或模式节点）
 * <p>
 * 公共表设计页只依赖本接口：字段、索引、外键、触发器、检查、注释、预览为公共区；
 * 选项面板、字段额外信息面板由本接口按方言动态加载；H2/SQLite 的表级约束并入选项面板；
 * 保存流程与预览 SQL 按方言下沉。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellTableTarget<C extends ShellBaseClient & DBClient>
        extends ShellDBScopeTarget<C>, DBDialectObject {

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 获取表分组树节点（新建成功后挂树用）
     *
     * @return 表分组节点
     */
    ShellDBTablesTreeItem<C> getTableTypeChild();

    /**
     * 方言表选项面板 FXML
     *
     * @return FXML 路径
     */
    String tableOptionsFxml();

    /**
     * 方言字段额外信息面板 FXML
     *
     * @return FXML 路径
     */
    String tableColumnExtraFxml();

    /**
     * 创建方言表对象
     *
     * @return 表对象
     */
    DBTable newTable();

    /**
     * 创建方言字段对象
     *
     * @return 字段对象
     */
    DBColumn newColumn();

    /**
     * 创建方言索引对象
     *
     * @return 索引对象
     */
    DBIndex newIndex();

    /**
     * 创建方言外键对象
     *
     * @return 外键对象
     */
    DBForeignKey newForeignKey();

    /**
     * 创建方言触发器对象
     *
     * @return 触发器对象
     */
    DBTrigger newTrigger();

    /**
     * 创建方言检查约束对象
     *
     * @return 检查约束对象
     */
    DBCheck newCheck();

    /**
     * 新增字段默认类型
     *
     * @return 默认类型
     */
    default String defaultColumnType() {
        DBDialect dialect = this.getDialect();
        if (dialect == DBDialect.HSQLDB) {
            return "CHARACTER VARYING";
        }
        if (dialect == DBDialect.INFLUXDB) {
            return "FLOAT";
        }
        if (dialect == DBDialect.QUESTDB) {
            return "LONG";
        }
        if (dialect == DBDialect.PHOENIX) {
            return "VARCHAR";
        }
        if (dialect == DBDialect.HIVE) {
            return "STRING";
        }
        if (dialect == DBDialect.TRINO) {
            return "VARCHAR";
        }
        if (dialect == DBDialect.DERBY) {
            return "VARCHAR(255)";
        }
        return dialect == DBDialect.H2 || dialect == DBDialect.SQLITE || dialect == DBDialect.ACCESS ? "TEXT" : null;
    }

    /**
     * 初始化新增字段
     *
     * @param column 字段对象
     */
    default void initDesignColumn(DBColumn column) {
        column.setCreated(true);
        column.setNullable(true);
        String type = this.defaultColumnType();
        if (type != null) {
            column.setType(type);
        }
    }

    /**
     * 初始化新增索引
     *
     * @param index     索引对象
     * @param columns   候选字段
     * @param tableName 表名称
     */
    void initDesignIndex(DBIndex index, List<DBColumn> columns, String tableName);

    /**
     * 初始化新增外键
     *
     * @param foreignKey 外键对象
     * @param columns    候选字段
     * @param tableName  表名称
     */
    void initDesignForeignKey(DBForeignKey foreignKey, List<DBColumn> columns, String tableName);

    /**
     * 初始化新增触发器
     *
     * @param trigger   触发器对象
     * @param tableName 表名称
     */
    void initDesignTrigger(DBTrigger trigger, String tableName);

    /**
     * 初始化新增检查约束
     *
     * @param check 检查约束对象
     */
    default void initDesignCheck(DBCheck check) {
        check.setCreated(true);
    }

    /**
     * 加载已有表结构到公共数据集合
     *
     * @param data      公共数据集合
     * @param tableName 表名称
     */
    void loadDesignData(ShellDBTableDesignData data, String tableName);

    /**
     * 构造创建表参数
     *
     * @param table       表对象
     * @param columns     字段集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     * @return 创建表参数
     */
    default DBTableCreateParam<?> createTableDesignParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                         DBIndexs<? extends DBIndex> indexes,
                                                         DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                         DBTriggers<? extends DBTrigger> triggers,
                                                         DBChecks<? extends DBCheck> checks) {
        return this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks);
    }

    /**
     * 构造修改表参数
     *
     * @param table       表对象
     * @param columns     字段集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     * @return 修改表参数
     */
    default DBTableAlertParam<?> alterTableDesignParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                       DBIndexs<? extends DBIndex> indexes,
                                                       DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                       DBTriggers<? extends DBTrigger> triggers,
                                                       DBChecks<? extends DBCheck> checks) {
        return this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks);
    }

    /**
     * 执行创建表并挂树
     *
     * @param param 创建表参数
     * @return 新建表对象
     */
    @SuppressWarnings("unchecked")
    default DBTable createTableDesign(DBTableCreateParam<?> param) {
        this.createTable(param);
        return (DBTable) this.selectTable(param.tableName());
    }

    /**
     * 执行修改表并发布变更事件
     *
     * @param originalName 原表名称
     * @param param        修改表参数
     */
    default void alterTableDesign(String originalName, DBTableAlertParam<?> param) {
        this.alterTable(param);
        ShellDBTableEventUtil.tableAlerted(originalName, (ShellDBTreeItem<?, ?>) this);
    }

    /**
     * 生成创建表预览 SQL
     *
     * @param param 创建表参数
     * @return SQL
     */
    default String createTableDesignSql(DBTableCreateParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBTableCreateSqlGenerator.generateSqlSingle(param, MysqlTableCreateSqlGenerator.class);
            case MARIADB -> DBTableCreateSqlGenerator.generateSqlSingle(param, MariadbTableCreateSqlGenerator.class);
            case TIDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, TidbTableCreateSqlGenerator.class);
            case DOLT -> DBTableCreateSqlGenerator.generateSqlSingle(param, DoltTableCreateSqlGenerator.class);
            case GREATSQL -> DBTableCreateSqlGenerator.generateSqlSingle(param, GreatsqlTableCreateSqlGenerator.class);
            case OCEANBASE -> DBTableCreateSqlGenerator.generateSqlSingle(param, OceanbaseTableCreateSqlGenerator.class);
            case POLARDBX -> DBTableCreateSqlGenerator.generateSqlSingle(param, PolardbxTableCreateSqlGenerator.class);
            case POSTGRESQL -> DBTableCreateSqlGenerator.generateSqlSingle(param, PostgresqlTableCreateSqlGenerator.class);
            case OPENGAUSS -> DBTableCreateSqlGenerator.generateSqlSingle(param, OpenGaussTableCreateSqlGenerator.class);
            case KINGBASE -> DBTableCreateSqlGenerator.generateSqlSingle(param, KingbaseTableCreateSqlGenerator.class);
            case COCKROACHDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, CockroachDBTableCreateSqlGenerator.class);
            case ORACLE -> DBTableCreateSqlGenerator.generateSqlSingle(param, OracleTableCreateSqlGenerator.class);
            case SQLSERVER -> DBTableCreateSqlGenerator.generateSqlSingle(param, SqlServerTableCreateSqlGenerator.class);
            case DB2 -> DBTableCreateSqlGenerator.generateSqlSingle(param, Db2TableCreateSqlGenerator.class);
            case DAMENG -> DBTableCreateSqlGenerator.generateSqlSingle(param, DamengTableCreateSqlGenerator.class);
            case FIREBIRD -> DBTableCreateSqlGenerator.generateSqlSingle(param, FirebirdTableCreateSqlGenerator.class);
            case IRIS -> DBTableCreateSqlGenerator.generateSqlSingle(param, IrisTableCreateSqlGenerator.class);
            case H2 -> DBTableCreateSqlGenerator.generateSqlSingle(param, H2TableCreateSqlGenerator.class);
            case HSQLDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, HsqldbTableCreateSqlGenerator.class);
            case DERBY -> DBTableCreateSqlGenerator.generateSqlSingle(param, DerbyTableCreateSqlGenerator.class);
            case SQLITE -> DBTableCreateSqlGenerator.generateSqlSingle(param, SQLiteTableCreateSqlGenerator.class);
            case ACCESS -> DBTableCreateSqlGenerator.generateSqlSingle(param, AccessTableCreateSqlGenerator.class);
            case DUCKDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, DuckdbTableCreateSqlGenerator.class);
            case CLICKHOUSE -> DBTableCreateSqlGenerator.generateSqlSingle(param, ClickhouseTableCreateSqlGenerator.class);
            case TDENGINE -> DBTableCreateSqlGenerator.generateSqlSingle(param, TdengineTableCreateSqlGenerator.class);
            case CRATEDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, CrateDBTableCreateSqlGenerator.class);
            case QUESTDB -> DBTableCreateSqlGenerator.generateSqlSingle(param, QuestdbTableCreateSqlGenerator.class);
            case INFLUXDB -> throw new UnsupportedOperationException("InfluxDB does not support table design");
            case PHOENIX -> DBTableCreateSqlGenerator.generateSqlSingle(param, PhoenixTableCreateSqlGenerator.class);
            case HIVE -> DBTableCreateSqlGenerator.generateSqlSingle(param, HiveTableCreateSqlGenerator.class);
            case TRINO -> DBTableCreateSqlGenerator.generateSqlSingle(param, TrinoTableCreateSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    /**
     * 生成修改表预览 SQL
     *
     * @param param 修改表参数
     * @return SQL
     */
    default String alterTableDesignSql(DBTableAlertParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBTableAlertSqlGenerator.generateSqlSingle(param, MysqlTableAlertSqlGenerator.class);
            case MARIADB -> DBTableAlertSqlGenerator.generateSqlSingle(param, MariadbTableAlertSqlGenerator.class);
            case TIDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, TidbTableAlertSqlGenerator.class);
            case DOLT -> DBTableAlertSqlGenerator.generateSqlSingle(param, DoltTableAlertSqlGenerator.class);
            case GREATSQL -> DBTableAlertSqlGenerator.generateSqlSingle(param, GreatsqlTableAlertSqlGenerator.class);
            case OCEANBASE -> DBTableAlertSqlGenerator.generateSqlSingle(param, OceanbaseTableAlertSqlGenerator.class);
            case POLARDBX -> DBTableAlertSqlGenerator.generateSqlSingle(param, PolardbxTableAlertSqlGenerator.class);
            case POSTGRESQL -> DBTableAlertSqlGenerator.generateSqlSingle(param, PostgresqlTableAlertSqlGenerator.class);
            case OPENGAUSS -> DBTableAlertSqlGenerator.generateSqlSingle(param, OpenGaussTableAlertSqlGenerator.class);
            case KINGBASE -> DBTableAlertSqlGenerator.generateSqlSingle(param, KingbaseTableAlertSqlGenerator.class);
            case COCKROACHDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, CockroachDBTableAlertSqlGenerator.class);
            case ORACLE -> DBTableAlertSqlGenerator.generateSqlSingle(param, OracleTableAlertSqlGenerator.class);
            case SQLSERVER -> DBTableAlertSqlGenerator.generateSqlSingle(param, SqlServerTableAlertSqlGenerator.class);
            case DB2 -> DBTableAlertSqlGenerator.generateSqlSingle(param, Db2TableAlertSqlGenerator.class);
            case DAMENG -> DBTableAlertSqlGenerator.generateSqlSingle(param, DamengTableAlertSqlGenerator.class);
            case FIREBIRD -> DBTableAlertSqlGenerator.generateSqlSingle(param, FirebirdTableAlertSqlGenerator.class);
            case IRIS -> DBTableAlertSqlGenerator.generateSqlSingle(param, IrisTableAlertSqlGenerator.class);
            case H2 -> DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
            case HSQLDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, HsqldbTableAlertSqlGenerator.class);
            case DERBY -> DBTableAlertSqlGenerator.generateSqlSingle(param, DerbyTableAlertSqlGenerator.class);
            case SQLITE -> DBTableAlertSqlGenerator.generateSqlSingle(param, SQLiteTableAlertSqlGenerator.class);
            case ACCESS -> DBTableAlertSqlGenerator.generateSqlSingle(param, AccessTableAlertSqlGenerator.class);
            case DUCKDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, DuckdbTableAlertSqlGenerator.class);
            case CLICKHOUSE -> DBTableAlertSqlGenerator.generateSqlSingle(param, ClickhouseTableAlertSqlGenerator.class);
            case CRATEDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, CrateDBTableAlertSqlGenerator.class);
            case TDENGINE -> DBTableAlertSqlGenerator.generateSqlSingle(param, TdengineTableAlertSqlGenerator.class);
            case QUESTDB -> DBTableAlertSqlGenerator.generateSqlSingle(param, QuestdbTableAlertSqlGenerator.class);
            case INFLUXDB -> throw new UnsupportedOperationException("InfluxDB does not support table design");
            case PHOENIX -> DBTableAlertSqlGenerator.generateSqlSingle(param, PhoenixTableAlertSqlGenerator.class);
            case HIVE -> DBTableAlertSqlGenerator.generateSqlSingle(param, HiveTableAlertSqlGenerator.class);
            case TRINO -> DBTableAlertSqlGenerator.generateSqlSingle(param, TrinoTableAlertSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Unsupported table design dialect: " + this.getDialect());
        };
    }

    /**
     * 是否展示字段小数位
     *
     * @return 是否展示
     */
    default boolean showColumnDigits() {
        return this.getDialect() != DBDialect.SQLITE;
    }

    /**
     * 是否展示字段注释（SQLite 不支持字段注释：SQL 生成与元数据回读均无注释）
     *
     * @return 是否展示
     */
    default boolean showColumnComment() {
        // 原实现所有方言都展示字段注释列（SQLite 底层不生成也不回读注释，编辑后保存不生效）
        // return true;
        DBDialect dialect = this.getDialect();
        return dialect != DBDialect.SQLITE && dialect != DBDialect.ACCESS && dialect != DBDialect.CRATEDB
                && dialect != DBDialect.QUESTDB && dialect != DBDialect.DERBY && dialect != DBDialect.PHOENIX
                && dialect != DBDialect.INFLUXDB;
    }

    /**
     * 是否支持表注释。
     * <p>
     * SQLite 没有表注释能力（CREATE/ALTER 生成器不写注释、元数据也不回读注释），
     * 表设计页应移除注释页签；其余方言均通过 COMMENT ON TABLE 或扩展属性落库并可回读。
     *
     * @return 是否支持
     */
    default boolean supportTableComment() {
        DBDialect dialect = this.getDialect();
        return dialect != DBDialect.SQLITE && dialect != DBDialect.ACCESS && dialect != DBDialect.IRIS
                && dialect != DBDialect.CRATEDB && dialect != DBDialect.QUESTDB && dialect != DBDialect.DERBY
                && dialect != DBDialect.PHOENIX && dialect != DBDialect.INFLUXDB;
    }

    /**
     * 是否展示字段唯一列
     *
     * @return 是否展示
     */
    default boolean showColumnUnique() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.H2 || dialect == DBDialect.HSQLDB || dialect == DBDialect.SQLITE;
    }

    /**
     * 是否展示索引类型列
     *
     * @return 是否展示
     */
    default boolean showIndexType() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.TIDB || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL || dialect == DBDialect.OCEANBASE || dialect == DBDialect.POLARDBX
                || dialect == DBDialect.H2 || dialect == DBDialect.HSQLDB || dialect == DBDialect.DERBY;
    }

    /**
     * 是否展示索引方式列
     *
     * @return 是否展示
     */
    default boolean showIndexUnique() {
        DBDialect dialect = this.getDialect();
        return this.getDialect() != DBDialect.CLICKHOUSE
                && this.getDialect() != DBDialect.TDENGINE
                && dialect != DBDialect.CRATEDB;
    }

    /**
     * 是否展示索引方式列
     *
     * @return 是否展示
     */
    default boolean showIndexMethod() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.TIDB || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL || dialect == DBDialect.OCEANBASE || dialect == DBDialect.POLARDBX
                || dialect == DBDialect.POSTGRESQL || dialect == DBDialect.OPENGAUSS || dialect == DBDialect.KINGBASE || dialect == DBDialect.ORACLE
                || dialect == DBDialect.SQLSERVER || dialect == DBDialect.DB2
                || dialect == DBDialect.DAMENG || dialect == DBDialect.FIREBIRD || dialect == DBDialect.CRATEDB
                || dialect == DBDialect.COCKROACHDB || dialect == DBDialect.PHOENIX || dialect == DBDialect.TRINO;
    }

    /**
     * 是否展示索引注释列
     * <p>
     * 仅 MySQL/MariaDB 的索引 DDL 生成 {@code COMMENT}、回读 {@code Index_comment}，
     * 索引注释可真正落地；其余方言（达梦、PG、Oracle、DB2、SQLServer、H2、SQLite）
     * 不生成也不回读索引注释，展示该列会让用户填写后不生效，故按需隐藏。
     *
     * @return 是否展示
     */
    default boolean showIndexComment() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.TIDB || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL || dialect == DBDialect.OCEANBASE || dialect == DBDialect.POLARDBX;
    }

    /**
     * 是否展示索引条件列
     *
     * @return 是否展示
     */
    default boolean showIndexWhere() {
        return this.newIndex().supportIndexWhere();
    }

    /**
     * 是否展示外键引用库列
     *
     * @return 是否展示
     */
    default boolean showForeignKeyDatabase() {
        DBDialect dialect = this.getDialect();
        return dialect != DBDialect.H2 && dialect != DBDialect.HSQLDB && dialect != DBDialect.DERBY
                && dialect != DBDialect.SQLITE && dialect != DBDialect.ACCESS && dialect != DBDialect.QUESTDB
                && dialect != DBDialect.INFLUXDB;
    }

    /**
     * 是否支持表索引页签。
     * <p>
     * TDengine 仅超级表标签列支持索引，普通表/子表隐藏索引页签。
     *
     * @param table 表对象
     * @return 是否支持
     */
    default boolean supportIndex(DBTable table) {
        if (this.getDialect() == DBDialect.HIVE || this.getDialect() == DBDialect.TRINO
                || this.getDialect() == DBDialect.INFLUXDB) {
            return false;
        }
        if (this.getDialect() != DBDialect.TDENGINE) {
            return true;
        }
        return table == null || table.isNew() || (table instanceof TdengineTable tdengine && tdengine.isStable());
    }

    /**
     * 是否支持检查约束页签
     *
     * @return 是否支持
     */
    default boolean supportCheck() {
        if (this.getDialect() == DBDialect.QUESTDB || this.getDialect() == DBDialect.PHOENIX
                || this.getDialect() == DBDialect.HIVE || this.getDialect() == DBDialect.TRINO
                || this.getDialect() == DBDialect.INFLUXDB) {
            return false;
        }
        return this.isSupportCheckFeature();
    }

    /**
     * 是否支持索引页签。
     * <p>
     * QuestDB 不存在独立的索引命名对象，索引只是 SYMBOL 列的属性（列扩展面板维护），
     * 因此隐藏索引页签，避免生成不存在的 CREATE INDEX 语句。
     *
     * @return 是否支持
     */
    default boolean supportIndex() {
        return this.getDialect() != DBDialect.QUESTDB && this.getDialect() != DBDialect.HIVE
                && this.getDialect() != DBDialect.TRINO && this.getDialect() != DBDialect.INFLUXDB;
    }

    /**
     * 是否支持外键约束页签。
     * <p>
     * ClickHouse 不提供外键约束（含建表与 ALTER 均无 FOREIGN KEY 能力），
     * 隐藏页签与树分组，避免编辑后无法保存或产生无效 SQL。
     *
     * @return 是否支持
     */
    default boolean supportForeignKey() {
        DBDialect dialect = this.getDialect();
        return dialect != DBDialect.CLICKHOUSE
                && dialect != DBDialect.TDENGINE
                && dialect != DBDialect.CRATEDB
                && dialect != DBDialect.QUESTDB
                && dialect != DBDialect.INFLUXDB
                && dialect != DBDialect.PHOENIX && dialect != DBDialect.HIVE && dialect != DBDialect.TRINO;
    }

    /**
     * 是否支持触发器页签。
     * <p>
     * Access/Jet 不提供触发器对象；TiDB 7.5 不支持 CREATE TRIGGER，DuckDB 按引擎版本判断，
     * 不支持的版本和数据库一样隐藏入口，避免编辑后无法保存。
     *
     * @return 是否支持
     */
    default boolean supportTrigger() {
        DBDialect dialect = this.getDialect();
        if (dialect == DBDialect.ACCESS
                || dialect == DBDialect.TIDB
                || dialect == DBDialect.CLICKHOUSE
                || dialect == DBDialect.CRATEDB
                || dialect == DBDialect.COCKROACHDB
                || dialect == DBDialect.TDENGINE
                || dialect == DBDialect.QUESTDB
                || dialect == DBDialect.INFLUXDB
                || dialect == DBDialect.PHOENIX || dialect == DBDialect.HIVE || dialect == DBDialect.TRINO) {
            return false;
        }
        if (dialect == DBDialect.DUCKDB) {
            return this.isSupportTriggerFeature();
        }
        return true;
    }
}
