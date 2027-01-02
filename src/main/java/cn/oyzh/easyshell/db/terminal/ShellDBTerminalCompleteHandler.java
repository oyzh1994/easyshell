package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryUtil;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineQueryUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbQueryUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdSchema;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.OpenGaussDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.KingbaseDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.CockroachDBDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.object.JdbcDatabase;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mariadb.object.MariadbDatabase;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mariadb.object.MariadbView;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.mysql.object.MysqlView;
import cn.oyzh.easyshell.query.tidb.ShellTidbQueryUtil;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryUtil;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.tidb.object.TidbDatabase;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.tidb.object.TidbTable;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.tidb.object.TidbView;
import cn.oyzh.easyshell.dolt.object.DoltView;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryUtil;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.greatsql.object.GreatsqlView;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleSchema;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.easyshell.kingbase.object.KingbaseSchema;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlView;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryUtil;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryUtil;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryUtil;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryUtil;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryUtil;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryUtil;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryUtil;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryUtil;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryUtil;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryUtil;
import cn.oyzh.easyshell.query.access.ShellAccessQueryUtil;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryUtil;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.terminal.complete.BaseTerminalCompleteHandler;
import cn.oyzh.fx.terminal.complete.TerminalCompleteHandler;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * 数据库终端 Tab 补全处理器。
 * <p>
 * 关键字来自 {@link DBUtil#SQL_KEYWORDS}，库（模式）/视图/表来自查询页已经维护的补全索引，
 * 按当前连接的当前作用域取值，不弹候选窗，只把最接近的候选写回输入行。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBTerminalCompleteHandler implements TerminalCompleteHandler<DBTerminalPane> {

    /**
     * 当前实例
     */
    public static final ShellDBTerminalCompleteHandler INSTANCE = new ShellDBTerminalCompleteHandler();

    /**
     * 空输入时仍沿用内置命令的帮助输出
     */
    private final TerminalCompleteHandler<DBTerminalPane> baseHandler = BaseTerminalCompleteHandler.of();

    @Override
    public boolean completion(String line, DBTerminalPane terminal) {
        try {
            if (terminal == null) {
                return false;
            }
            String input = terminal.getInput();
            // 空输入的光标就在 NOP 边界，必须先交给内置命令处理器展示全部命令
            if (StringUtil.isEmpty(input)) {
                return this.baseHandler.completion(input, terminal);
            }
            if (terminal.checkNop()) {
                return false;
            }
            int caret = Math.max(0, Math.min(terminal.caretPosition() - terminal.getNOP(), input.length()));
            DBSqlQueryToken token = ShellDBTerminalCompletion.token(input, caret);
            String typed = token.getContent() == null ? "" : token.getContent().strip();
            if (typed.isEmpty()) {
                return false;
            }
            DBClient client = terminal.getClient();
            if (!(client instanceof ShellBaseClient base) || !ShellClientUtil.isAvailable(base)) {
                return false;
            }
            String id = base.iid();
            if (StringUtil.isBlank(id)) {
                return false;
            }
            String scope = this.scope(terminal);
            // 索引按需加载：已加载的作用域不会重复拉取
            this.activateScope(terminal, scope);
            List<ShellDBTerminalCompletion.Candidate> candidates = new ArrayList<>(this.objects(terminal, id, scope));
            for (String keyword : DBUtil.SQL_KEYWORDS) {
                candidates.add(new ShellDBTerminalCompletion.Candidate(keyword, DBSqlQueryPromptCategory.KEYWORD));
            }
            String best = ShellDBTerminalCompletion.best(typed, token.getContext(), candidates);
            if (best == null || best.equals(typed)) {
                return false;
            }
            int start = token.getStartIndex();
            int end = ShellDBTerminalCompletion.tokenEnd(input, start);
            terminal.coverInput(ShellDBTerminalCompletion.replace(input, start, end, best));
            terminal.caretPosition(terminal.getNOP() + start + best.length());
            return true;
        } catch (Exception ex) {
            JulLog.warn("DB terminal completion error", ex);
            return false;
        }
    }

    /**
     * 当前终端的补全索引作用域，与查询页目标保持一致
     *
     * @param terminal 终端
     * @return 作用域，无层级的方言返回 null
     */
    private String scope(DBTerminalPane terminal) {
        return switch (terminal.terminalName()) {
case "mysql", "mariadb", "tidb", "dolt", "greatsql", "oceanbase", "polardbx", "clickhouse", "tdengine", "cratedb", "hive" -> terminal.getDbName();
            case "trino" -> TrinoDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "dameng", "db2", "oracle", "firebird", "phoenix" -> terminal.getSchema();
            case "postgresql" -> PostgresqlDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "opengauss" -> OpenGaussDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "kingbase" -> KingbaseDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "cockroachdb" -> CockroachDBDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "sqlserver" -> SqlServerDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            case "iris" -> IrisDataAdapter.scopeName(terminal.getDbName(), terminal.getSchema());
            default -> null;
        };
    }

    /**
     * 终端打开时预热当前作用域的补全索引，避免第一次按 Tab 时索引还没加载
     *
     * @param terminal 终端
     */
    public static void activate(DBTerminalPane terminal) {
        if (terminal == null || terminal.getClient() == null) {
            return;
        }
        INSTANCE.activateScope(terminal, INSTANCE.scope(terminal));
    }

    /**
     * 激活当前作用域的补全索引
     *
     * @param terminal 终端
     * @param scope    作用域
     */
    private void activateScope(DBTerminalPane terminal, String scope) {
        DBClient client = terminal.getClient();
        switch (terminal.terminalName()) {
            case "mysql" -> {
                ShellMysqlClient c = (ShellMysqlClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellMysqlQueryUtil.updateIndex(c);
                } else {
                    ShellMysqlQueryUtil.useScope(c, scope);
                }
            }
            case "tidb" -> {
                ShellTidbClient c = (ShellTidbClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellTidbQueryUtil.updateIndex(c);
                } else {
                    ShellTidbQueryUtil.useScope(c, scope);
                }
            }
            case "dolt" -> {
                ShellDoltClient c = (ShellDoltClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellDoltQueryUtil.updateIndex(c);
                } else {
                    ShellDoltQueryUtil.useScope(c, scope);
                }
            }
            case "greatsql" -> {
                ShellGreatsqlClient c = (ShellGreatsqlClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellGreatsqlQueryUtil.updateIndex(c);
                } else {
                    ShellGreatsqlQueryUtil.useScope(c, scope);
                }
            }
            case "mariadb" -> {
                ShellMariadbClient c = (ShellMariadbClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellMariadbQueryUtil.updateIndex(c);
                } else {
                    ShellMariadbQueryUtil.useScope(c, scope);
                }
            }
            case "oceanbase" -> {
                ShellOceanbaseClient c = (ShellOceanbaseClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellOceanbaseQueryUtil.updateIndex(c);
                } else {
                    ShellOceanbaseQueryUtil.useScope(c, scope);
                }
            }
            case "polardbx" -> {
                ShellPolardbxClient c = (ShellPolardbxClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellPolardbxQueryUtil.updateIndex(c);
                } else {
                    ShellPolardbxQueryUtil.useScope(c, scope);
                }
            }
            case "dameng" -> {
                ShellDamengClient c = (ShellDamengClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellDamengQueryUtil.updateIndex(c);
                } else {
                    ShellDamengQueryUtil.useScope(c, scope);
                }
            }
            case "firebird" -> {
                ShellFirebirdClient c = (ShellFirebirdClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellFirebirdQueryUtil.updateIndex(c);
                } else {
                    ShellFirebirdQueryUtil.useScope(c, scope);
                }
            }
            case "iris" -> {
                ShellIrisClient c = (ShellIrisClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellIrisQueryUtil.updateIndex(c);
                } else {
                    ShellIrisQueryUtil.useScope(c, scope);
                }
            }
            case "db2" -> {
                ShellDb2Client c = (ShellDb2Client) client;
                if (StringUtil.isBlank(scope)) {
                    ShellDb2QueryUtil.updateIndex(c);
                } else {
                    ShellDb2QueryUtil.useScope(c, scope);
                }
            }
            case "oracle" -> {
                ShellOracleClient c = (ShellOracleClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellOracleQueryUtil.updateIndex(c);
                } else {
                    ShellOracleQueryUtil.useScope(c, scope);
                }
            }
            case "postgresql" -> {
                ShellPostgresqlClient c = (ShellPostgresqlClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellPostgresqlQueryUtil.updateIndex(c);
                } else {
                    ShellPostgresqlQueryUtil.useScope(c, scope);
                }
            }
            case "opengauss" -> {
                ShellOpenGaussClient c = (ShellOpenGaussClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellOpenGaussQueryUtil.updateIndex(c);
                } else {
                    ShellOpenGaussQueryUtil.useScope(c, scope);
                }
            }
            case "kingbase" -> {
                ShellKingbaseClient c = (ShellKingbaseClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellKingbaseQueryUtil.updateIndex(c);
                } else {
                    ShellKingbaseQueryUtil.useScope(c, scope);
                }
            }
            case "cockroachdb" -> {
                ShellCockroachDBClient c = (ShellCockroachDBClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellCockroachDBQueryUtil.updateIndex(c);
                } else {
                    ShellCockroachDBQueryUtil.useScope(c, scope);
                }
            }
            case "sqlserver" -> {
                ShellSqlServerClient c = (ShellSqlServerClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellSqlServerQueryUtil.updateIndex(c);
                } else {
                    ShellSqlServerQueryUtil.useScope(c, scope);
                }
            }
            case "h2" -> ShellH2QueryUtil.updateIndex((ShellH2Client) client);
            case "hsqldb" -> ShellHsqldbQueryUtil.updateIndex((ShellHsqldbClient) client);
            case "derby" -> ShellDerbyQueryUtil.updateIndex((ShellDerbyClient) client);
            case "sqlite" -> ShellSqliteQueryUtil.updateIndex((ShellSqliteClient) client);
            case "access" -> ShellAccessQueryUtil.updateIndex((ShellAccessClient) client);
            case "duckdb" -> ShellDuckdbQueryUtil.updateIndex((ShellDuckdbClient) client);
            case "cratedb" -> ShellCrateDBQueryUtil.updateIndex((ShellCrateDBClient) client);
            case "questdb" -> ShellQuestdbQueryUtil.updateIndex((ShellQuestdbClient) client);
            case "influxdb" -> ShellInfluxdbQueryUtil.updateIndex((ShellInfluxdbClient) client);
            case "phoenix" -> ShellPhoenixQueryUtil.updateIndex((ShellPhoenixClient) client);
            case "hive" -> {
                ShellHiveClient c = (ShellHiveClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellHiveQueryUtil.updateIndex(c);
                } else {
                    ShellHiveQueryUtil.useScope(c, scope);
                }
            }
            case "trino" -> {
                ShellTrinoClient c = (ShellTrinoClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellTrinoQueryUtil.updateIndex(c);
                } else {
                    ShellTrinoQueryUtil.useScope(c, scope);
                }
            }
            case "clickhouse" -> {
                ShellClickhouseClient c = (ShellClickhouseClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellClickhouseQueryUtil.updateIndex(c);
                } else {
                    ShellClickhouseQueryUtil.useScope(c, scope);
                }
            }
            case "tdengine" -> {
                ShellTdengineClient c = (ShellTdengineClient) client;
                if (StringUtil.isBlank(scope)) {
                    ShellTdengineQueryUtil.updateIndex(c);
                } else {
                    ShellTdengineQueryUtil.useScope(c, scope);
                }
            }
            default -> {
            }
        }
    }

    /**
     * 读取补全索引中的库（模式）/视图/表，不取函数、过程、事件、序列
     *
     * @param terminal  终端
     * @param connectId 连接标识
     * @param scope     作用域
     * @return 候选列表
     */
    private List<ShellDBTerminalCompletion.Candidate> objects(DBTerminalPane terminal,
                                                              String connectId,
                                                              String scope) {
        return switch (terminal.terminalName()) {
            case "mysql" -> combine(
                    names(ShellMysqlQueryUtil.getDatabases(connectId), MysqlDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellMysqlQueryUtil.getTables(connectId, scope), MysqlTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellMysqlQueryUtil.getViews(connectId, scope), MysqlView::getName, DBSqlQueryPromptCategory.VIEW));
            case "tidb" -> combine(
                    names(ShellTidbQueryUtil.getDatabases(connectId), TidbDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellTidbQueryUtil.getTables(connectId, scope), TidbTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellTidbQueryUtil.getViews(connectId, scope), TidbView::getName, DBSqlQueryPromptCategory.VIEW));
            case "dolt" -> combine(
                    names(ShellDoltQueryUtil.getDatabases(connectId), DoltDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellDoltQueryUtil.getTables(connectId, scope), DoltTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellDoltQueryUtil.getViews(connectId, scope), DoltView::getName, DBSqlQueryPromptCategory.VIEW));
            case "greatsql" -> combine(
                    names(ShellGreatsqlQueryUtil.getDatabases(connectId), GreatsqlDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellGreatsqlQueryUtil.getTables(connectId, scope), GreatsqlTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellGreatsqlQueryUtil.getViews(connectId, scope), GreatsqlView::getName, DBSqlQueryPromptCategory.VIEW));
            case "mariadb" -> combine(
                    names(ShellMariadbQueryUtil.getDatabases(connectId), MariadbDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellMariadbQueryUtil.getTables(connectId, scope), MariadbTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellMariadbQueryUtil.getViews(connectId, scope), MariadbView::getName, DBSqlQueryPromptCategory.VIEW));
            case "oceanbase" -> combine(
                    names(ShellOceanbaseQueryUtil.getDatabases(connectId), OceanbaseDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellOceanbaseQueryUtil.getTables(connectId, scope), OceanbaseTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellOceanbaseQueryUtil.getViews(connectId, scope), OceanbaseView::getName, DBSqlQueryPromptCategory.VIEW));
            case "polardbx" -> combine(
                    names(ShellPolardbxQueryUtil.getDatabases(connectId), PolardbxDatabase::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellPolardbxQueryUtil.getTables(connectId, scope), PolardbxTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellPolardbxQueryUtil.getViews(connectId, scope), PolardbxView::getName, DBSqlQueryPromptCategory.VIEW));
            case "dameng" -> combine(
                    names(ShellDamengQueryUtil.getSchemas(connectId), DamengSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellDamengQueryUtil.getTables(connectId, scope), DamengTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellDamengQueryUtil.getViews(connectId, scope), DamengView::getName, DBSqlQueryPromptCategory.VIEW));
            case "firebird" -> combine(
                    names(ShellFirebirdQueryUtil.getSchemas(connectId), FirebirdSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellFirebirdQueryUtil.getTables(connectId, scope), FirebirdTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellFirebirdQueryUtil.getViews(connectId, scope), FirebirdView::getName, DBSqlQueryPromptCategory.VIEW));
            case "iris" -> combine(
                    names(ShellIrisQueryUtil.getSchemas(connectId), IrisSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellIrisQueryUtil.getTables(connectId, scope), IrisTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellIrisQueryUtil.getViews(connectId, scope), IrisView::getName, DBSqlQueryPromptCategory.VIEW));
            case "db2" -> combine(
                    names(ShellDb2QueryUtil.getSchemas(connectId), Db2Schema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellDb2QueryUtil.getTables(connectId, scope), Db2Table::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellDb2QueryUtil.getViews(connectId, scope), Db2View::getName, DBSqlQueryPromptCategory.VIEW));
            case "oracle" -> combine(
                    names(ShellOracleQueryUtil.getSchemas(connectId), OracleSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellOracleQueryUtil.getTables(connectId, scope), OracleTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellOracleQueryUtil.getViews(connectId, scope), OracleView::getName, DBSqlQueryPromptCategory.VIEW));
            case "postgresql" -> combine(
                    names(ShellPostgresqlQueryUtil.getSchemas(connectId), PostgresqlSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellPostgresqlQueryUtil.getTables(connectId, scope), PostgresqlTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellPostgresqlQueryUtil.getViews(connectId, scope), PostgresqlView::getName, DBSqlQueryPromptCategory.VIEW));
            case "opengauss" -> combine(
                    names(ShellOpenGaussQueryUtil.getSchemas(connectId), OpenGaussSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellOpenGaussQueryUtil.getTables(connectId, scope), OpenGaussTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellOpenGaussQueryUtil.getViews(connectId, scope), OpenGaussView::getName, DBSqlQueryPromptCategory.VIEW));
            case "kingbase" -> combine(
                    names(ShellKingbaseQueryUtil.getSchemas(connectId), KingbaseSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellKingbaseQueryUtil.getTables(connectId, scope), KingbaseTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellKingbaseQueryUtil.getViews(connectId, scope), KingbaseView::getName, DBSqlQueryPromptCategory.VIEW));
            case "cockroachdb" -> combine(
                    names(ShellCockroachDBQueryUtil.getSchemas(connectId), CockroachDBSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellCockroachDBQueryUtil.getTables(connectId, scope), CockroachDBTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellCockroachDBQueryUtil.getViews(connectId, scope), CockroachDBView::getName, DBSqlQueryPromptCategory.VIEW));
            case "sqlserver" -> combine(
                    names(ShellSqlServerQueryUtil.getSchemas(connectId), SqlServerSchema::getName, DBSqlQueryPromptCategory.DATABASE),
                    names(ShellSqlServerQueryUtil.getTables(connectId, scope), SqlServerTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellSqlServerQueryUtil.getViews(connectId, scope), SqlServerView::getName, DBSqlQueryPromptCategory.VIEW));
            case "h2" -> combine(
                    names(ShellH2QueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellH2QueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellH2QueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "hsqldb" -> combine(
                    names(ShellHsqldbQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellHsqldbQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellHsqldbQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "derby" -> combine(
                    names(ShellDerbyQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellDerbyQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellDerbyQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "sqlite" -> combine(
                    names(ShellSqliteQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellSqliteQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellSqliteQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "access" -> combine(
                    names(ShellAccessQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellAccessQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellAccessQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "duckdb" -> combine(
                    names(ShellDuckdbQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellDuckdbQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellDuckdbQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "questdb" -> combine(
                    names(ShellQuestdbQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellQuestdbQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellQuestdbQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "influxdb" -> combine(
                    names(ShellInfluxdbQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellInfluxdbQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE));
            case "phoenix" -> combine(
                    names(ShellPhoenixQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellPhoenixQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellPhoenixQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "hive" -> combine(
                    names(ShellHiveQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellHiveQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellHiveQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "trino" -> combine(
                    names(ShellTrinoQueryUtil.getSchemas(connectId), schema -> schema.getName(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellTrinoQueryUtil.getTables(connectId, scope), TrinoTable::getName, DBSqlQueryPromptCategory.TABLE),
                    names(ShellTrinoQueryUtil.getViews(connectId, scope), TrinoView::getName, DBSqlQueryPromptCategory.VIEW));
            case "clickhouse" -> combine(
                    names(ShellClickhouseQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellClickhouseQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellClickhouseQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "cratedb" -> combine(
                    names(ShellCrateDBQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellCrateDBQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE),
                    names(ShellCrateDBQueryUtil.getViews(connectId), Function.identity(), DBSqlQueryPromptCategory.VIEW));
            case "tdengine" -> combine(
                    names(ShellTdengineQueryUtil.getDatabases(connectId), Function.identity(), DBSqlQueryPromptCategory.DATABASE),
                    names(ShellTdengineQueryUtil.getTables(connectId), Function.identity(), DBSqlQueryPromptCategory.TABLE));
            case "jdbc" -> {
                // 通用 JDBC 客户端不维护补全索引，直接从 JDBC 元数据取终端当前作用域的库/模式/表/视图
                if (terminal.getClient() instanceof ShellJdbcClient jdbc) {
                    yield jdbcObjects(jdbc, terminal.getDbName(), terminal.getSchema());
                }
                yield List.of();
            }
            default -> List.of();
        };
    }

    /**
     * 读取通用 JDBC 终端当前作用域的补全候选。
     * <p>
     * 终端打开在某个模式节点时，终端自身的库/模式与客户端基础连接的默认会话模式可能不同
     * （例如 PostgreSQL 服务端默认模式是 public，而终端打开在 demo 模式）；
     * 必须以终端作用域为准，仅在终端未指定时回退客户端当前库/模式。
     *
     * @param jdbc     通用 JDBC 客户端
     * @param database 终端当前库名称
     * @param schema   终端当前模式名称
     * @return 候选列表（库、模式、表、视图、函数、过程）
     */
    static List<ShellDBTerminalCompletion.Candidate> jdbcObjects(ShellJdbcClient jdbc,
                                                                  String database,
                                                                  String schema) {
        String catalog = StringUtil.isNotBlank(database) ? database : jdbc.currentCatalog();
        String scope = StringUtil.isNotBlank(schema) ? schema : jdbc.currentSchema();
        List<ShellDBTerminalCompletion.Candidate> result = new ArrayList<>();
        result.addAll(names(jdbc.selectDatabases(), JdbcDatabase::getName, DBSqlQueryPromptCategory.DATABASE));
        if (jdbc.supportSchemas()) {
            result.addAll(names(jdbc.selectSchemas(catalog), JdbcSchema::getName, DBSqlQueryPromptCategory.DATABASE));
        }
        result.addAll(names(jdbc.selectTables(new DBTableSelectParam(catalog, scope)), DBTable::getName, DBSqlQueryPromptCategory.TABLE));
        result.addAll(names(jdbc.selectViews(new DBViewSelectParam(catalog, scope, null)), DBView::getName, DBSqlQueryPromptCategory.VIEW));
        // 与查询补全对齐：补充当前作用域的函数与过程候选
        result.addAll(names(jdbc.selectFunctionsSimple(catalog, scope), DBFunction::getName, DBSqlQueryPromptCategory.FUNCTION));
        result.addAll(names(jdbc.selectProceduresSimple(catalog, scope), DBProcedure::getName, DBSqlQueryPromptCategory.PROCEDURE));
        return result;
    }

    /**
     * 转换索引对象为候选
     *
     * @param items    索引对象
     * @param name     取名称
     * @param category 分类
     * @return 候选列表
     */
    private static <T> List<ShellDBTerminalCompletion.Candidate> names(Collection<T> items,
                                                                       Function<T, String> name,
                                                                       DBSqlQueryPromptCategory category) {
        List<ShellDBTerminalCompletion.Candidate> result = new ArrayList<>();
        if (items == null) {
            return result;
        }
        for (T item : items) {
            if (item == null) {
                continue;
            }
            String value = name.apply(item);
            if (!StringUtil.isBlank(value)) {
                result.add(new ShellDBTerminalCompletion.Candidate(value, category));
            }
        }
        return result;
    }

    /**
     * 合并多组候选
     *
     * @param lists 候选组
     * @return 合并结果
     */
    @SafeVarargs
    private static List<ShellDBTerminalCompletion.Candidate> combine(
            List<ShellDBTerminalCompletion.Candidate>... lists) {
        List<ShellDBTerminalCompletion.Candidate> result = new ArrayList<>();
        for (List<ShellDBTerminalCompletion.Candidate> list : lists) {
            result.addAll(list);
        }
        return result;
    }
}
