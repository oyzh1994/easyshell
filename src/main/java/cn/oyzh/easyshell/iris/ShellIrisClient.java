package cn.oyzh.easyshell.iris;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.iris.generator.function.IrisFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.function.IrisFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.iris.generator.table.IrisTableAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.table.IrisTableCreateSqlGenerator;
import cn.oyzh.easyshell.iris.generator.view.IrisViewAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.view.IrisViewCreateSqlGenerator;
import cn.oyzh.easyshell.iris.object.IrisCheck;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisDatabase;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRoutine;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisSequence;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisTypeDefinition;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.query.iris.ShellIrisExplainResult;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.easyshell.util.iris.ShellIrisDataUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisSqlScopeUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableIdentityParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * InterSystems IRIS数据库客户端
 * <p>
 * 按专用协议接入：作用域第一层为命名空间（namespace），第二层为 SQL 模式（schema，默认 SQLUser）。
 * 通过外置厂商 Type 4 驱动访问，业务代码仅依赖 java.sql API，不使用通用 JDBC 客户端分支。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisClient implements ShellBaseClient, DBClient {

    /**
     * Guard for IRIS DROP TRIGGER prefix-package fallback, which can delete a same-named trigger in another schema.
     */
    private static final Pattern DROP_TRIGGER_SQL_PATTERN = Pattern.compile(
            "(?is)^\\s*DROP\\s+TRIGGER\\s+(?:IF\\s+EXISTS\\s+)?(?:(\"[^\"]+\"|[A-Za-z0-9_$]+)\\s*\\.\\s*(\"[^\"]+\"|[A-Za-z0-9_$]+)|(\"[^\"]+\"|[A-Za-z0-9_$]+))\\s*$");

    protected ShellConnect shellConnect;

    protected DBConnManager connManager;

    private SSHJumpForwarder jumpForwarder;

    private ShellDBProxyTunnel proxyTunnel;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    public ShellIrisClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.IRIS;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellIrisConnManager();
        }
        return this.connManager;
    }

    @Override
    public Map<String, Object> getProperties() {
        if (this.properties == null) {
            this.properties = new HashMap<>();
        }
        return this.properties;
    }

    @Override
    public boolean isReadonly() {
        return this.shellConnect != null && this.shellConnect.isReadonly();
    }

    @Override
    public void printSql(String sql) {
        JulLog.debug("IRIS SQL: {}", sql);
    }

    @Override
    public String selectProduct() {
        try (Statement st = this.connection().createStatement(); ResultSet rs = st.executeQuery("SELECT 1")) {
            String p = this.connection().getMetaData().getDatabaseProductName();
            return StringUtil.isNotBlank(p) ? p : "InterSystems IRIS";
        } catch (Exception ex) {
            return "InterSystems IRIS";
        }
    }

    @Override
    public String selectVersion() {
        try {
            String v = this.connection().getMetaData().getDatabaseProductVersion();
            return StringUtil.isNotBlank(v) ? v.trim() : "";
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connection();
            return connection != null && !connection.isClosed() && connection.isValid(2);
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        this.initClient();
        this.getConnManager().setConnectTimeout(Math.max(1, timeout / 1000));
        try {
            this.state.set(ShellConnState.CONNECTING);
            this.connection().isValid(Math.max(1, timeout / 1000));
            this.state.set(ShellConnState.CONNECTED);
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            JulLog.warn("IRIS client start error", cause);
            throw new ShellException(cause);
        }
    }

    public void closeDatabase(String name) {
        this.getConnManager().removeConnections(name);
    }

    @Override
    public void close() {
        try {
            IOUtil.close(this.connManager);
            if (this.proxyTunnel != null) {
                this.proxyTunnel.close();
                this.proxyTunnel = null;
            }
            IOUtil.close(this.jumpForwarder);
            this.jumpForwarder = null;
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            this.connManager = null;
        } catch (Exception ex) {
            JulLog.warn("IRIS client close error.", ex);
        }
    }

    protected void initClient() {
        String host = this.initHost();
        int sep = host.lastIndexOf(':');
        String ip = host.substring(0, sep);
        int port = Integer.parseInt(host.substring(sep + 1));
        DBConnConfig connConfig = new DBConnConfig();
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "IRIS");
        connConfig.setHost(ip);
        connConfig.setPort(port);
        connConfig.setUser(this.shellConnect.getUser());
        connConfig.setPassword(this.shellConnect.getPassword());
        connConfig.setDatabase(this.shellConnect.getDatabase());
        connConfig.setEnv(this.shellConnect.getEnvironment());
        if (this.shellConnect.isEnableProxy()) {
            ShellProxyConfig proxyConfig = this.shellConnect.getProxyConfig();
            try {
                if (this.proxyTunnel != null) {
                    this.proxyTunnel.close();
                }
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, ip, port, this.shellConnect.connectTimeOutMs());
                int localPort = this.proxyTunnel.start();
                connConfig.setHost("127.0.0.1");
                connConfig.setPort(localPort);
            } catch (IOException ex) {
                throw new ShellException("Failed to start IRIS proxy tunnel", ex);
            }
        }
        this.getConnManager().setConfig(connConfig);
    }

    private String initHost() {
        String host;
        if (this.shellConnect.isEnableJump()) {
            if (this.jumpForwarder == null) {
                this.jumpForwarder = new SSHJumpForwarder();
            }
            List<ShellJumpConfig> jumpConfigs = this.shellConnect.getEnableJumpConfigs();
            SSHConnect target = new SSHConnect();
            target.setHost(this.shellConnect.hostIp());
            target.setPort(this.shellConnect.hostPort());
            int localPort = this.jumpForwarder.forward(jumpConfigs, target);
            host = "127.0.0.1:" + localPort;
        } else {
            if (this.jumpForwarder != null) {
                IOUtil.close(this.jumpForwarder);
                this.jumpForwarder = null;
            }
            int port = this.shellConnect.hostPort();
            host = this.shellConnect.hostIp() + ":" + (port > 0 ? port : 1972);
        }
        return host;
    }

    public String defaultDatabase() {
        String ns = this.shellConnect == null ? null : this.shellConnect.getDatabase();
        return StringUtil.isBlank(ns) ? "USER" : ns.trim();
    }

    @Override
    public List<String> databaseNames() {
        List<String> names = new ArrayList<>();
        Connection sysConn = this.connection("%SYS");
        String sql = "SELECT Name FROM Config.Namespaces WHERE SectionHeader = 'Namespaces' ORDER BY Name";
        try (Statement st = sysConn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String name = rs.getString(1);
                if (StringUtil.isNotBlank(name)) {
                    names.add(name.trim());
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        String def = this.defaultDatabase();
        if (!names.contains(def)) {
            names.add(def);
        }
        return names;
    }

    @Override
    public List<IrisDatabase> selectDatabases() {
        List<IrisDatabase> list = new ArrayList<>();
        String defSchema = this.defaultSchema(this.defaultDatabase());
        for (String name : this.databaseNames()) {
            IrisDatabase db = new IrisDatabase();
            db.setName(name);
                        list.add(db);
        }
        return list;
    }

    public List<IrisDatabase> selectDatabases(String database) {
        return this.selectDatabases();
    }

    @Override
    public DBDatabase newDatabase() {
        return new IrisDatabase();
    }

    @Override
    public DBSchema newSchema() {
        return new IrisSchema();
    }

    @Override
    public IrisDatabase database(String dbName) {
        IrisDatabase db = new IrisDatabase();
        db.setName(dbName);
                return db;
    }

    @Override
    public String defaultSchema(String database) {
        return "SQLUser";
    }

    @Override
    public IrisSchema schema(String dbName, String schema) {
        String s = StringUtil.isBlank(schema) ? this.defaultSchema(dbName) : schema;
        IrisSchema item = new IrisSchema();
        item.setName(s);
                item.setDbName(StringUtil.isBlank(dbName) ? this.defaultDatabase() : dbName);
        return item;
    }

    @Override
    public boolean existDatabase(String database) {
        if (StringUtil.isBlank(database)) {
            return false;
        }
        for (String ns : this.databaseNames()) {
            if (ns.equalsIgnoreCase(database)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void createDatabase(DBDatabase database) {
        if (database == null || StringUtil.isBlank(database.getName())) {
            throw new ShellException("IRIS namespace name must not be blank");
        }
        this.executeSqlList("%SYS", null, List.of("CREATE DATABASE " + ShellIrisHelper.quote(database.getName())));
    }

    @Override
    public boolean dropDatabase(String database) {
        if (StringUtil.isBlank(database)) {
            return false;
        }
        this.getConnManager().removeConnection(database);
        this.executeSqlList("%SYS", null, List.of("DROP DATABASE " + ShellIrisHelper.quote(database)));
        return true;
    }

    @Override
    public List<IrisSchema> selectSchemas(String database) {
        String namespace = StringUtil.isBlank(database) ? this.defaultDatabase() : database;
        List<IrisSchema> list = new ArrayList<>();
        for (String name : this.schemaCatalog(namespace)) {
            list.add(this.schema(namespace, name));
        }
        list.sort(Comparator.comparing(DBSchema::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    /**
     * 查询命名空间下的全部模式名（含空模式）
     * <p>IRIS 的 JDBC getSchemas 与 INFORMATION_SCHEMA.SCHEMATA 不返回空模式，
     * 而 CREATE SCHEMA 会写入包定义的 sqlname，因此合并包定义中的模式名补齐。</p>
     *
     * @param namespace 命名空间
     * @return 模式名集合（忽略大小写去重）
     */
    private Set<String> schemaCatalog(String namespace) {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try (ResultSet rs = this.connection(namespace).getMetaData().getSchemas(null, null)) {
            while (rs.next()) {
                String s = rs.getString("TABLE_SCHEM");
                s = s == null ? null : s.trim();
                if (StringUtil.isNotBlank(s) && !isSystemSchema(s)) {
                    names.add(s);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        names.addAll(this.packageSchemas(namespace));
        return names;
    }

    /**
     * 从 IRIS 包定义全局读取 SQL 模式名（空模式仅存在于包定义中）
     *
     * @param namespace 命名空间
     * @return 模式名集合（忽略大小写去重）
     */
    private Set<String> packageSchemas(String namespace) {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        String sql = "CALL %Library.Global_Get(?, '^oddPKG(,\"sqlname\")', '', 1, 1, 0)";
        try (PreparedStatement ps = this.connection(namespace).prepareStatement(sql)) {
            ps.setString(1, namespace);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String s = rs.getString(2);
                    s = s == null ? null : s.trim();
                    // 跳过系统模式与无法作为 IRIS SQL 标识符使用的历史包 sqlname（含 '.'）
                    if (StringUtil.isNotBlank(s) && !isSystemSchema(s) && s.indexOf('.') < 0) {
                        names.add(s);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read IRIS package schemas failed for namespace {}: {}", namespace, ex.getMessage());
        }
        return names;
    }

    public List<IrisSchema> selectSchemas(String database, String schema) {
        List<IrisSchema> list = new ArrayList<>();
        if (StringUtil.isNotBlank(schema)) {
            list.add(this.schema(database, schema));
        } else {
            list.addAll(this.selectSchemas(database));
        }
        return list;
    }

    @Override
    public boolean existSchema(String database, String schema) {
        if (StringUtil.isBlank(schema) || isSystemSchema(schema)) {
            return false;
        }
        String namespace = StringUtil.isBlank(database) ? this.defaultDatabase() : database;
        return this.schemaCatalog(namespace).contains(schema.trim());
    }

    @Override
    public void createSchema(DBSchema schema) {
        if (schema == null || StringUtil.isBlank(schema.getName())) {
            throw new ShellException("IRIS schema name must not be blank");
        }
        String db = StringUtil.isNotBlank(schema.getDbName()) ? schema.getDbName() : this.defaultDatabase();
        String name = schema.getName();
        if (this.existSchema(db, name)) {
            return;
        }
        this.executeSqlList(db, null, List.of("CREATE SCHEMA IF NOT EXISTS " + ShellIrisHelper.quote(name)));
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        throw new UnsupportedOperationException("IRIS does not support altering schema properties via SQL");
    }

    @Override
    public boolean supportSchemaRename() {
        return false;
    }

    @Override
    public boolean dropSchema(String database, String schema) {
        if (StringUtil.isBlank(schema)) {
            return false;
        }
        String db = StringUtil.isBlank(database) ? this.defaultDatabase() : database;
        if (!this.existSchema(db, schema)) {
            return false;
        }
        this.executeSqlList(db, null, List.of("DROP SCHEMA " + ShellIrisHelper.quote(schema) + " CASCADE"));
        return true;
    }

    @Override
    public IrisTable table(String dbName, String schema, String name) {
        IrisTable t = new IrisTable();
        String ns = StringUtil.isBlank(dbName) ? this.defaultDatabase() : dbName;
        t.setDbName(ns);
        t.setSchema(StringUtil.isBlank(schema) ? this.defaultSchema(ns) : schema);
        t.setName(name);
                return t;
    }

    public DBTable newTable() {
        return new IrisTable();
    }

    @Override
    public List<IrisTable> selectTables(DBTableSelectParam param) {
        String ns = StringUtil.isBlank(param.getDbName()) ? this.defaultDatabase() : param.getDbName();
        String schema = StringUtil.isBlank(param.getSchema()) ? null : param.getSchema();
        String pattern = StringUtil.isBlank(param.getTableName()) ? null : param.getTableName();
        List<IrisTable> list = new ArrayList<>();
        Connection conn = this.connection(ns);
        try (ResultSet rs = conn.getMetaData().getTables(null, schema, pattern, new String[]{"TABLE"})) {
            while (rs.next()) {
                String sch = rs.getString("TABLE_SCHEM");
                String name = rs.getString("TABLE_NAME");
                String type = rs.getString("TABLE_TYPE");
                if (isSystemSchema(sch)) {
                    continue;
                }
                if (type != null && !"TABLE".equalsIgnoreCase(type) && !"BASE TABLE".equalsIgnoreCase(type)) {
                    continue;
                }
                IrisTable t = this.table(ns, sch, name);
                t.setComment(ShellIrisHelper.cleanColumnComment(name, rs.getString("REMARKS")));
                list.add(t);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (param.isFull()) {
            for (IrisTable t : list) {
                t.setCreateDefinition(this.showCreateTable(t));
            }
        }
        list.sort(Comparator.comparing(IrisTable::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    @Override
    public List<IrisTable> selectTables(String database, String schema) {
        DBTableSelectParam p = new DBTableSelectParam(database, schema);
        return this.selectTables(p);
    }

    @Override
    public List<IrisTable> selectTablesSimple(String database, String schema) {
        return this.selectTables(database, schema);
    }

    @Override
    public IrisTable selectTable(DBTableSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return null;
        }
        String ns = StringUtil.isBlank(param.getDbName()) ? this.defaultDatabase() : param.getDbName();
        String sch = StringUtil.isBlank(param.getSchema()) ? this.defaultSchema(ns) : param.getSchema();
        for (IrisTable t : this.selectTables(new DBTableSelectParam(ns, sch))) {
            if (t.getName().equals(param.getTableName())) {
                t.setCreateDefinition(this.showCreateTable(t));
                return t;
            }
        }
        return null;
    }

    @Override
    public IrisTable selectTableSimple(DBTableSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getTableName())) {
            return null;
        }
        String ns = StringUtil.isBlank(param.getDbName()) ? this.defaultDatabase() : param.getDbName();
        String sch = StringUtil.isBlank(param.getSchema()) ? this.defaultSchema(ns) : param.getSchema();
        DBTableSelectParam p = new DBTableSelectParam(ns, sch);
        p.setTableName(param.getTableName());
        for (IrisTable t : this.selectTables(p)) {
            if (t.getName().equals(param.getTableName())) {
                return t;
            }
        }
        return null;
    }

    @Override
    public boolean existTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return false;
        }
        String ns = StringUtil.isBlank(table.getDbName()) ? this.defaultDatabase() : table.getDbName();
        String sch = StringUtil.isBlank(table.getSchema()) ? this.defaultSchema(ns) : table.getSchema();
        try (ResultSet rs = this.connection(ns).getMetaData().getTables(null, sch, table.getName(), new String[]{"TABLE"})) {
            while (rs.next()) {
                String name = rs.getString("TABLE_NAME");
                if (table.getName().equals(name) && !isSystemSchema(rs.getString("TABLE_SCHEM"))) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        IrisTable table = (IrisTable) param.getTable();
        if (table.getSchema() == null) {
            table.setSchema(StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(param.getDbName()));
        }
        if (table.getDbName() == null) {
            table.setDbName(StringUtil.isNotBlank(param.getDbName()) ? param.getDbName() : this.defaultDatabase());
        }
        param.setSchema(table.getSchema());
        param.setDbName(table.getDbName());
        List<String> sqls = IrisTableCreateSqlGenerator.generateSql(param, IrisTableCreateSqlGenerator.class);
        this.executeDdlBatch(table.getDbName(), table.getSchema(), sqls);
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        List<String> sqls = IrisTableAlertSqlGenerator.generateSql(param, IrisTableAlertSqlGenerator.class);
        String ns = StringUtil.isNotBlank(param.getDbName()) ? param.getDbName() : (param.getTable() != null ? param.getTable().getDbName() : this.defaultDatabase());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : (param.getTable() != null ? param.getTable().getSchema() : this.defaultSchema(ns));
        this.executeDdlBatch(ns, sch, sqls);
    }

    @Override
    public void renameTable(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String sql = "ALTER TABLE " + ShellIrisHelper.qualify(sch, param.getName()) + " RENAME " + ShellIrisHelper.quote(param.getNewName());
        this.executeSingleDdl(ns, sch, sql);
    }

    @Override
    public String cloneTable(DBCloneParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String oldTarget = ShellIrisHelper.qualify(sch, param.getName());
        String newTarget = ShellIrisHelper.qualify(sch, param.getNewName());
        String ddl = this.showCreateTable(this.table(ns, sch, param.getName()));
        if (StringUtil.isBlank(ddl)) {
            throw new ShellException("IRIS table DDL not found: " + oldTarget);
        }
        String replaced = ddl.replace(oldTarget, newTarget);
        this.executeDdlBatch(ns, sch, ShellIrisUtil.splitSqlBatches(replaced));
        if (param.isIncludeRecord()) {
            List<String> copyCols = new ArrayList<>();
            for (IrisColumn c : this.selectColumns(new DBColumnSelectParam(ns, sch, param.getName()))) {
                if (!c.isGenerated() && !"IDENTITY".equalsIgnoreCase(c.getAutoIncrementType())) {
                    copyCols.add(ShellIrisHelper.quote(c.getName()));
                }
            }
            String colsSql = String.join(", ", copyCols);
            this.executeSingleDdl(ns, sch, "INSERT INTO " + newTarget + " (" + colsSql + ") SELECT " + colsSql + " FROM " + oldTarget);
        }
        return param.getNewName();
    }

    @Override
    public void clearTable(DBTable table) {
        String ns = this.resolveNs(table.getDbName());
        String sch = StringUtil.isNotBlank(table.getSchema()) ? table.getSchema() : this.defaultSchema(ns);
        this.executeSqlSimple(ns, sch, "DELETE FROM " + ShellIrisHelper.qualify(sch, table.getName()));
    }

    @Override
    public void truncateTable(DBTable table) {
        String ns = this.resolveNs(table.getDbName());
        String sch = StringUtil.isNotBlank(table.getSchema()) ? table.getSchema() : this.defaultSchema(ns);
        this.executeSqlSimple(ns, sch, "TRUNCATE TABLE " + ShellIrisHelper.qualify(sch, table.getName()));
    }

    @Override
    public void dropTable(DBTable table) {
        this.dropTableInternal(table, false);
    }

    @Override
    public void dropTableIfExists(DBTable table) {
        this.dropTableInternal(table, true);
    }

    @Override
    public String showCreateTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return null;
        }
        String ns = this.resolveNs(table.getDbName());
        String sch = StringUtil.isNotBlank(table.getSchema()) ? table.getSchema() : this.defaultSchema(ns);
        IrisTable model = this.table(ns, sch, table.getName());
        model.setComment(table.getComment());
        DBTableSelectParam tp = new DBTableSelectParam(ns, sch);
        tp.setTableName(table.getName());
        for (IrisTable t : this.selectTables(tp)) {
            if (t.getName().equals(table.getName())) {
                model.setComment(t.getComment());
                break;
            }
        }
        List<IrisColumn> cols = this.selectColumns(new DBColumnSelectParam(ns, sch, table.getName()));
        DBForeignKeySelectParam fkp = new DBForeignKeySelectParam(ns, sch, table.getName());
        List<IrisForeignKey> fks = this.selectForeignKeys(fkp);
        DBIndexSelectParam ip = new DBIndexSelectParam(ns, sch, null);
        ip.setTableName(table.getName());
        List<IrisIndex> indexes = this.selectIndexes(ip);
        DBColumns<IrisColumn> dc = new DBColumns<>();
        dc.addAll(cols);
        DBIndexs<IrisIndex> di = new DBIndexs<>();
        di.addAll(indexes);
        DBForeignKeys<IrisForeignKey> df = new DBForeignKeys<>();
        df.addAll(fks);
        DBTableCreateParam<IrisTable> cp = new DBTableCreateParam<>(model);
        cp.setDbName(ns);
        cp.setSchema(sch);
        cp.setColumns(dc);
        cp.setIndexes(di);
        cp.setForeignKeys(df);
        List<String> sqls = IrisTableCreateSqlGenerator.generateSql(cp, IrisTableCreateSqlGenerator.class);
        return String.join(";\n", sqls);
    }

    @Override
    public List<IrisColumn> selectColumns(DBColumnSelectParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String table = StringUtil.isBlank(param.getTableName()) ? null : param.getTableName();
        List<IrisColumn> list = new ArrayList<>();
        Connection conn = this.connection(ns);
        Set<String> pkCols = new HashSet<>();
        if (table != null) {
            try (ResultSet rs = conn.getMetaData().getPrimaryKeys(null, sch, table)) {
                while (rs.next()) {
                    pkCols.add(rs.getString("COLUMN_NAME"));
                }
            } catch (Exception ex) {
                JulLog.debug("Read IRIS primary keys failed for {}.{}: {}", sch, table, ex.getMessage());
            }
        }
        try (ResultSet rs = conn.getMetaData().getColumns(null, sch, table, null)) {
            while (rs.next()) {
                String tName = rs.getString("TABLE_NAME");
                String tSch = rs.getString("TABLE_SCHEM");
                if (isSystemSchema(tSch)) {
                    continue;
                }
                if (table != null && !table.equals(tName)) {
                    continue;
                }
                IrisColumn col = new IrisColumn();
                col.setDbName(ns);
                col.setSchema(tSch != null ? tSch : sch);
                col.setTableName(tName);
                String cname = rs.getString("COLUMN_NAME");
                col.setName(cname);
                String type = rs.getString("TYPE_NAME");
                if (type != null) {
                    type = type.toUpperCase(Locale.ROOT);
                }
                col.setType(type);
                int size = rs.getInt("COLUMN_SIZE");
                int digits = rs.getInt("DECIMAL_DIGITS");
                if ("TIME".equals(type)) {
                    col.setSize(digits > 0 ? digits : null);
                    col.setDigits(digits);
                } else if ("TIMESTAMP".equals(type) || "LONGVARCHAR".equals(type) || "LONGVARBINARY".equals(type) || "BIT".equals(type)) {
                    col.setSize(null);
                    col.setDigits("BIT".equals(type) ? 0 : digits);
                } else {
                    col.setSize(size);
                    col.setDigits(digits);
                }
                col.setNullable(rs.getInt("NULLABLE") != 0);
                String rawDef = rs.getString("COLUMN_DEF");
                col.setDefaultValue(ShellIrisHelper.cleanDefaultValue(rawDef, type));
                boolean ai = "YES".equalsIgnoreCase(rs.getString("IS_AUTOINCREMENT"));
                col.setAutoIncrement(ai);
                if (ai) {
                    col.setAutoIncrementType(StringUtil.isNotBlank(rawDef) ? "IDENTITY" : "AUTO_INCREMENT");
                }
                col.setComment(ShellIrisHelper.cleanColumnComment(cname, rs.getString("REMARKS")));
                col.setPosition(rs.getInt("ORDINAL_POSITION"));
                col.setPrimaryKey(pkCols.contains(cname));
                list.add(col);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        list.sort(Comparator.comparing(IrisColumn::getPosition, Comparator.nullsLast(Integer::compareTo)));
        return list;
    }

    @Override
    public List<IrisColumn> viewColumns(DBColumnSelectParam param) {
        return this.selectColumns(param);
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable table) {
        String ns = this.resolveNs(table.getDbName());
        String sch = StringUtil.isNotBlank(table.getSchema()) ? table.getSchema() : this.defaultSchema(ns);
        List<String> names = new ArrayList<>();
        try (ResultSet rs = this.connection(ns).getMetaData().getPrimaryKeys(null, sch, table.getName())) {
            while (rs.next()) {
                names.add(rs.getString("COLUMN_NAME"));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return names;
    }

    public List<String> selectConstraintIndexNames(String database, String schema, String tableName) {
        List<String> list = new ArrayList<>();
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        try (ResultSet rs = this.connection(ns).getMetaData().getPrimaryKeys(null, sch, tableName)) {
            while (rs.next()) {
                String pkName = rs.getString("PK_NAME");
                if (StringUtil.isNotBlank(pkName) && !list.contains(pkName)) {
                    list.add(pkName);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Read IRIS constraint index names failed", ex);
        }
        return list;
    }

    @Override
    public List<IrisIndex> selectIndexes(DBIndexSelectParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String table = StringUtil.isBlank(param.getTableName()) ? null : param.getTableName();
        List<IrisIndex> result = new ArrayList<>();
        Set<String> bitmapKeys = this.selectBitmapIndexKeys(ns, sch);
        StringBuilder sql = new StringBuilder("SELECT TABLE_NAME, INDEX_NAME, COLUMN_NAME, NON_UNIQUE, ORDINAL_POSITION FROM INFORMATION_SCHEMA.INDEXES WHERE TABLE_SCHEMA = ? AND PRIMARY_KEY = 0");
        List<Object> args = new ArrayList<>();
        args.add(sch);
        if (table != null) {
            sql.append(" AND TABLE_NAME = ?");
            args.add(table);
        }
        if (StringUtil.isNotBlank(param.getIndexName())) {
            sql.append(" AND INDEX_NAME = ?");
            args.add(param.getIndexName());
        }
        sql.append(" ORDER BY INDEX_NAME, ORDINAL_POSITION");
        Map<String, IrisIndex> map = new LinkedHashMap<>();
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) {
                ps.setObject(i + 1, args.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String iname = rs.getString("INDEX_NAME");
                    if ("IDKEY".equalsIgnoreCase(iname)) {
                        continue;
                    }
                    IrisIndex ix = map.get(iname);
                    if (ix == null) {
                        ix = new IrisIndex();
                        ix.setName(iname);
                        ix.setDbName(ns);
                        ix.setSchema(sch);
                        String rowTable = rs.getString("TABLE_NAME");
                        String tname = table != null ? table : (StringUtil.isNotBlank(rowTable) ? rowTable : this.lookupTableForIndex(ns, sch, iname));
                        ix.setTableName(tname);
                        ix.setUnique(rs.getInt("NON_UNIQUE") == 0);
                        boolean bitmap = bitmapKeys.contains(sch + "\u0000" + tname + "\u0000" + iname);
                        ix.setMethod(bitmap ? "BITMAP" : "BTREE");
                        ix.setType(bitmap ? "BITMAP" : "BTREE");
                        ix.setDefinition("");
                        map.put(iname, ix);
                    }
                    String col = rs.getString("COLUMN_NAME");
                    if (StringUtil.isNotBlank(col)) {
                        ix.addColumn(col);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        result.addAll(map.values());
        for (IrisIndex ix : result) {
            if (StringUtil.isNotBlank(ix.getTableName())) {
                ix.setDefinition(IrisTableAlertSqlGenerator.createIndexSql(ix, ShellIrisHelper.qualify(ix.getSchema(), ix.getTableName())));
            }
        }
        return result;
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        DBIndexSelectParam p = new DBIndexSelectParam(object.getDbName(), object.getSchema(), null);
        p.setIndexName(object.getName());
        if (StringUtil.isNotBlank(object.getTableName())) {
            p.setTableName(object.getTableName());
        }
        for (IrisIndex ix : this.selectIndexes(p)) {
            if (object.getName().equals(ix.getName())) {
                return ix.getDefinition();
            }
        }
        String sch = StringUtil.isNotBlank(object.getSchema()) ? object.getSchema() : this.defaultSchema(object.getDbName());
        String table = object.getTableName();
        return IrisTableAlertSqlGenerator.createIndexSql(object, ShellIrisHelper.qualify(sch, table));
    }

    @Override
    public void dropIndex(DBIndex index) {
        String ns = this.resolveNs(index.getDbName());
        String sch = StringUtil.isNotBlank(index.getSchema()) ? index.getSchema() : this.defaultSchema(ns);
        String table = index.getTableName();
        if (StringUtil.isBlank(table)) {
            throw new ShellException("IRIS DROP INDEX requires table name");
        }
        this.executeSingleDdl(ns, sch, "DROP INDEX " + ShellIrisHelper.quote(index.getName()) + " ON " + ShellIrisHelper.qualify(sch, table));
    }

    @Override
    public void dropIndexIfExists(DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName())) {
            return;
        }
        String ns = this.resolveNs(index.getDbName());
        String sch = StringUtil.isNotBlank(index.getSchema()) ? index.getSchema() : this.defaultSchema(ns);
        String table = index.getTableName();
        if (StringUtil.isNotBlank(table)) {
            this.executeSqlSimple(ns, sch, "DROP INDEX " + ShellIrisHelper.quote(index.getName()) + " ON " + ShellIrisHelper.qualify(sch, table));
        }
    }

    @Override
    public List<IrisForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String table = StringUtil.isBlank(param.getTableName()) ? null : param.getTableName();
        Map<String, IrisForeignKey> map = new LinkedHashMap<>();
        try (ResultSet rs = this.connection(ns).getMetaData().getImportedKeys(null, sch, table)) {
            while (rs.next()) {
                String fkt = rs.getString("FKTABLE_NAME");
                String fks = rs.getString("FKTABLE_SCHEM");
                String fkName = rs.getString("FK_NAME");
                if (fkName == null || (table != null && !table.equals(fkt))) {
                    continue;
                }
                IrisForeignKey fk = map.get(fkName);
                if (fk == null) {
                    fk = new IrisForeignKey();
                    fk.setName(fkName);
                    fk.setDbName(ns);
                    fk.setSchema(StringUtil.isNotBlank(fks) ? fks : sch);
                    fk.setTableName(fkt);
                    fk.setReferencedTable(rs.getString("PKTABLE_NAME"));
                    fk.setReferencedDatabase(rs.getString("PKTABLE_SCHEM"));
                    fk.setDeletePolicy(mapFkRule(rs.getInt("DELETE_RULE")));
                    fk.setUpdatePolicy(mapFkRule(rs.getInt("UPDATE_RULE")));
                    fk.setDbClient(this);
                    map.put(fkName, fk);
                }
                String col = rs.getString("FKCOLUMN_NAME");
                String refCol = rs.getString("PKCOLUMN_NAME");
                if (StringUtil.isNotBlank(col)) {
                    fk.addColumn(col);
                }
                if (StringUtil.isNotBlank(refCol)) {
                    fk.addReferencedColumn(refCol);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        List<IrisForeignKey> list = new ArrayList<>(map.values());
        for (IrisForeignKey fk : list) {
            List<IrisColumn> cols = new ArrayList<>();
            if (fk.getColumns() != null) {
                for (String c : fk.getColumns()) {
                    IrisColumn ic = new IrisColumn();
                    ic.setName(c);
                    ic.setTableName(fk.getTableName());
                    ic.setSchema(fk.getSchema());
                    ic.setDbName(ns);
                    cols.add(ic);
                }
            }
            fk.setColumnList(cols);
        }
        return list;
    }

    @Override
    public List<String> selectForeignKeyTables(String database, String schema) {
        List<String> list = new ArrayList<>();
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        try (ResultSet rs = this.connection(ns).getMetaData().getImportedKeys(null, sch, null)) {
            while (rs.next()) {
                String name = rs.getString("FKTABLE_NAME");
                if (name != null && !list.contains(name)) {
                    list.add(name);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public IrisView view(String dbName, String schema, String name) {
        IrisView v = new IrisView();
        String ns = StringUtil.isNotBlank(dbName) ? dbName : this.defaultDatabase();
        v.setDbName(ns);
        v.setSchema(StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns));
        v.setName(name);
        return v;
    }

    @Override
    public List<IrisView> selectViews(DBViewSelectParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isBlank(param.getSchema()) ? null : param.getSchema();
        String pattern = StringUtil.isBlank(param.getViewName()) ? null : param.getViewName();
        List<IrisView> list = new ArrayList<>();
        Connection conn = this.connection(ns);
        try (ResultSet rs = conn.getMetaData().getTables(null, sch, pattern, new String[]{"VIEW"})) {
            while (rs.next()) {
                String vs = rs.getString("TABLE_SCHEM");
                String vn = rs.getString("TABLE_NAME");
                if (isSystemSchema(vs)) {
                    continue;
                }
                if (pattern != null && !pattern.equals(vn)) {
                    continue;
                }
                IrisView v = this.view(ns, vs, vn);
                v.setComment(ShellIrisHelper.cleanColumnComment(vn, rs.getString("REMARKS")));
                list.add(v);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        for (IrisView v : list) {
            try (PreparedStatement ps = this.connection(ns).prepareStatement("SELECT VIEW_DEFINITION, IS_UPDATABLE FROM INFORMATION_SCHEMA.VIEWS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
                ps.setString(1, v.getSchema());
                ps.setString(2, v.getName());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        v.setDefinition(ShellIrisHelper.cleanViewDefinition(rs.getString("VIEW_DEFINITION")));
                        v.setUpdatable("YES".equalsIgnoreCase(rs.getString("IS_UPDATABLE")));
                    }
                }
            } catch (Exception ex) {
                JulLog.debug("Read IRIS view definition failed for {}: {}", v.getName(), ex.getMessage());
            }
            if (StringUtil.isBlank(v.getDefinition())) {
                continue;
            }
            v.setCreateDefinition("CREATE VIEW " + ShellIrisHelper.qualify(v.getSchema(), v.getName()) + " AS\n" + v.getDefinition());
        }
        return list;
    }

    @Override
    public List<IrisView> selectViews(String database, String schema) {
        return this.selectViews(new DBViewSelectParam(database, schema, null));
    }

    @Override
    public List<IrisView> selectViewsSimple(String database, String schema) {
        String ns = StringUtil.isBlank(database) ? this.defaultDatabase() : database;
        String sch = StringUtil.isBlank(schema) ? this.defaultSchema(ns) : schema;
        DBViewSelectParam param = new DBViewSelectParam(ns, sch, null);
        param.setFull(false);
        return this.selectViews(param);
    }

    @Override
    public IrisView selectView(DBViewSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getViewName())) {
            return null;
        }
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        for (IrisView v : this.selectViews(new DBViewSelectParam(ns, sch, null))) {
            if (v.getName().equals(param.getViewName())) {
                return v;
            }
        }
        return null;
    }

    @Override
    public IrisView selectViewSimple(DBViewSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getViewName())) {
            return null;
        }
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        return this.view(ns, sch, param.getViewName());
    }

    @Override
    public boolean existView(DBView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return false;
        }
        String ns = this.resolveNs(view.getDbName());
        String sch = StringUtil.isNotBlank(view.getSchema()) ? view.getSchema() : this.defaultSchema(ns);
        try (ResultSet rs = this.connection(ns).getMetaData().getTables(null, sch, view.getName(), new String[]{"VIEW"})) {
            while (rs.next()) {
                if (view.getName().equals(rs.getString("TABLE_NAME"))) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        DBView view = param.getView();
        String ns = view.getDbName() != null ? view.getDbName() : param.getDbName();
        if (view.getSchema() == null) {
            view.setSchema(StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(this.resolveNs(ns)));
        }
        param.setDbName(view.getDbName());
        param.setSchema(view.getSchema());
        List<String> sqls = IrisViewCreateSqlGenerator.generateSql(param, IrisViewCreateSqlGenerator.class);
        this.executeDdlBatch(this.resolveNs(view.getDbName()), view.getSchema(), sqls);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        DBView view = param.getView();
        String ns = this.resolveNs(view.getDbName() != null ? view.getDbName() : param.getDbName());
        if (view.getSchema() == null) {
            view.setSchema(StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns));
        }
        List<String> sqls = IrisViewAlertSqlGenerator.generateSql(param, IrisViewAlertSqlGenerator.class);
        this.executeDdlBatch(ns, view.getSchema(), sqls);
    }

    @Override
    public void renameView(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String oldFull = ShellIrisHelper.qualify(sch, param.getName());
        IrisView v = this.view(ns, sch, param.getNewName());
        String def = null;
        for (IrisView item : this.selectViews(new DBViewSelectParam(ns, sch, null))) {
            if (item.getName().equals(param.getName())) {
                def = item.getDefinition();
                break;
            }
        }
        if (StringUtil.isBlank(def)) {
            throw new ShellException("IRIS view definition not found: " + param.getName());
        }
        List<String> sqls = List.of("CREATE OR REPLACE VIEW " + ShellIrisHelper.qualify(sch, param.getNewName()) + " AS\n" + def, "DROP VIEW " + oldFull);
        this.executeDdlBatch(ns, sch, sqls);
    }

    @Override
    public void cloneView(DBCloneParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        String def = null;
        for (IrisView item : this.selectViews(new DBViewSelectParam(ns, sch, null))) {
            if (item.getName().equals(param.getName())) {
                def = item.getDefinition();
                break;
            }
        }
        if (StringUtil.isBlank(def)) {
            throw new ShellException("IRIS view definition not found: " + param.getName());
        }
        this.executeSingleDdl(ns, sch, "CREATE VIEW " + ShellIrisHelper.qualify(sch, param.getNewName()) + " AS\n" + def);
    }

    @Override
    public void dropView(DBView view) {
        String ns = this.resolveNs(view.getDbName());
        String sch = StringUtil.isNotBlank(view.getSchema()) ? view.getSchema() : this.defaultSchema(ns);
        this.executeSingleDdl(ns, sch, "DROP VIEW " + ShellIrisHelper.qualify(sch, view.getName()));
    }

    @Override
    public void dropViewIfExists(DBView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return;
        }
        String ns = this.resolveNs(view.getDbName());
        String sch = StringUtil.isNotBlank(view.getSchema()) ? view.getSchema() : this.defaultSchema(ns);
        this.executeSqlSimple(ns, sch, "DROP VIEW IF EXISTS " + ShellIrisHelper.qualify(sch, view.getName()));
    }

    @Override
    public String showCreateView(DBView view) {
        if (view == null) {
            return null;
        }
        String ns = this.resolveNs(view.getDbName());
        String sch = StringUtil.isNotBlank(view.getSchema()) ? view.getSchema() : this.defaultSchema(ns);
        IrisView found = this.selectView(new DBViewSelectParam(ns, sch, view.getName()));
        String def = found != null ? found.getDefinition() : view.getDefinition();
        if (StringUtil.isBlank(def)) {
            return null;
        }
        return "CREATE VIEW " + ShellIrisHelper.qualify(sch, view.getName()) + " AS\n" + ShellIrisHelper.cleanViewDefinition(def);
    }

    @Override
    public IrisTrigger trigger(String dbName, String schema, String name) {
        IrisTrigger t = new IrisTrigger();
        String ns = this.resolveNs(dbName);
        t.setDbName(ns);
        t.setSchema(StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns));
        t.setName(name);
        return t;
    }

    @Override
    public List<IrisTrigger> selectTriggers(DBTriggerSelectParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isBlank(param.getSchema()) ? null : param.getSchema();
        StringBuilder sql = new StringBuilder("SELECT TRIGGER_NAME, TABLE_SCHEMA, TABLE_NAME, EVENT_MANIPULATION, ACTION_TIMING, ACTION_STATEMENT FROM INFORMATION_SCHEMA.TRIGGERS WHERE 1=1");
        List<String> args = new ArrayList<>();
        if (StringUtil.isNotBlank(sch)) {
            sql.append(" AND TABLE_SCHEMA = ?");
            args.add(sch);
        }
        if (StringUtil.isNotBlank(param.getTableName())) {
            sql.append(" AND TABLE_NAME = ?");
            args.add(param.getTableName());
        }
        if (StringUtil.isNotBlank(param.getTriggerName())) {
            sql.append(" AND TRIGGER_NAME = ?");
            args.add(param.getTriggerName());
        }
        List<IrisTrigger> list = new ArrayList<>();
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) {
                ps.setString(i + 1, args.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ts = rs.getString("TABLE_SCHEMA");
                    if (isSystemSchema(ts)) {
                        continue;
                    }
                    String tn = rs.getString("TRIGGER_NAME");
                    String tb = rs.getString("TABLE_NAME");
                    String timing = rs.getString("ACTION_TIMING");
                    String events = rs.getString("EVENT_MANIPULATION");
                    String body = ShellIrisHelper.triggerSqlBodyFromMetadata(rs.getString("ACTION_STATEMENT"));
                    IrisTrigger t = this.trigger(ns, ts, tn);
                    t.setTableName(tb);
                    t.setPolicy(StringUtil.isBlank(timing) ? ShellIrisHelper.normalizeEvents(events) : timing + " " + ShellIrisHelper.normalizeEvents(events));
                    t.setDefinition(body);
                    t.setCreateDefinition(ShellIrisHelper.buildTriggerCreateSql(ts, tn, tb, timing, events, body));
                    list.add(t);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    public List<IrisTrigger> selectTriggers(String database, String schema, String tableName) {
        DBTriggerSelectParam p = new DBTriggerSelectParam(database, schema, null);
        p.setTableName(tableName);
        return this.selectTriggers(p);
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.dropTriggerGuarded(trigger);
    }

    @Override
    public void dropTriggerIfExists(DBTrigger trigger) {
        this.dropTriggerGuarded(trigger);
    }

    /**
     * IRIS resolves DROP TRIGGER by package prefix when the trigger is absent in the target schema, which can drop
     * a same-named trigger in another schema (e.g. schema FOO dropping trigger from schema FOO_BAR). Verify exact
     * existence via INFORMATION_SCHEMA first and only execute DROP TRIGGER when the trigger exists in that schema.
     */
    private void dropTriggerGuarded(DBTrigger trigger) {
        if (trigger == null || StringUtil.isBlank(trigger.getName())) {
            return;
        }
        String ns = this.resolveNs(trigger.getDbName());
        String sch = StringUtil.isNotBlank(trigger.getSchema()) ? trigger.getSchema() : this.defaultSchema(ns);
        // IRIS DROP TRIGGER expects the internal trigger member Name (e.g. TGSAME), not SqlName (TG_SAME).
        String lookup = "SELECT c.Name FROM %Dictionary.CompiledTrigger c "
                + "JOIN %Dictionary.CompiledClass k ON c.parent = k.ID "
                + "WHERE k.SqlSchemaName = ? AND (c.SqlName = ? OR c.Name = ?)";
        List<String> internalNames = new ArrayList<>();
        try (PreparedStatement ps = this.connection(ns, sch).prepareStatement(lookup)) {
            ps.setString(1, sch);
            ps.setString(2, trigger.getName());
            ps.setString(3, trigger.getName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String member = rs.getString(1);
                    if (StringUtil.isNotBlank(member) && !internalNames.contains(member)) {
                        internalNames.add(member);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        if (internalNames.isEmpty()) {
            return;
        }
        Connection connection = this.connection(ns, sch);
        try (Statement statement = connection.createStatement()) {
            for (String member : internalNames) {
                String dropSql = "DROP TRIGGER " + ShellIrisHelper.qualify(sch, member);
                this.printSql(dropSql);
                statement.execute(dropSql);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private boolean handleDropTriggerSql(String sql, String ns, String defaultSchema) {
        Matcher m = DROP_TRIGGER_SQL_PATTERN.matcher(sql);
        if (!m.matches()) {
            return false;
        }
        String targetSchema = StringUtil.isNotBlank(m.group(1)) ? unquoteTriggerIdent(m.group(1)) : defaultSchema;
        String trigName = unquoteTriggerIdent(m.group(2) != null ? m.group(2) : m.group(3));
        if (StringUtil.isNotBlank(trigName)) {
            this.dropTriggerGuarded(this.trigger(ns, targetSchema, trigName));
        }
        return true;
    }

    private static String unquoteTriggerIdent(String token) {
        if (token == null) {
            return null;
        }
        String t = token.strip();
        if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
            return t.substring(1, t.length() - 1).replace("\"\"", "\"");
        }
        return t;
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        if (trigger == null) {
            return null;
        }
        String ns = this.resolveNs(trigger.getDbName());
        String sch = StringUtil.isNotBlank(trigger.getSchema()) ? trigger.getSchema() : this.defaultSchema(ns);
        DBTriggerSelectParam tp = new DBTriggerSelectParam(ns, sch, trigger.getName());
        if (StringUtil.isNotBlank(trigger.getTableName())) {
            tp.setTableName(trigger.getTableName());
        }
        List<IrisTrigger> list = this.selectTriggers(tp);
        if (!list.isEmpty()) {
            return list.get(0).getCreateDefinition();
        }
        return ShellIrisHelper.buildTriggerCreateSql(sch, trigger.getName(), trigger.getTableName(),
                ShellIrisHelper.triggerTiming(trigger), ShellIrisHelper.triggerEvents(trigger), trigger.getDefinition());
    }

    @Override
    public IrisFunction function(String dbName, String schema, String name) {
        IrisFunction f = new IrisFunction();
        String ns = this.resolveNs(dbName);
        f.setDbName(ns);
        f.setSchema(StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns));
        f.setName(name);
        return f;
    }

    @Override
    public IrisProcedure procedure(String dbName, String schema, String name) {
        IrisProcedure p = new IrisProcedure();
        String ns = this.resolveNs(dbName);
        p.setDbName(ns);
        p.setSchema(StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns));
        p.setName(name);
        return p;
    }

    @Override
    public DBFunctionSelectParam functionParam(String dbName, String schema, String functionName) {
        return new DBFunctionSelectParam(StringUtil.isNotBlank(dbName) ? dbName : this.defaultDatabase(), StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(dbName), functionName);
    }

    @Override
    public DBProcedureSelectParam procedureParam(String dbName, String schema, String procedureName) {
        return new DBProcedureSelectParam(StringUtil.isNotBlank(dbName) ? dbName : this.defaultDatabase(), StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(dbName), procedureName);
    }

    @Override
    public List<IrisFunction> selectFunctions(DBFunctionSelectParam param) {
        return this.selectRoutinesInternal(param.getDbName(), param.getSchema(), param.getFunctionName(), false).stream().map(r -> (IrisFunction) r).collect(Collectors.toList());
    }

    @Override
    public List<IrisFunction> selectFunctions(String database, String schema) {
        return this.selectFunctions(new DBFunctionSelectParam(database, schema, null));
    }

    @Override
    public List<IrisFunction> selectFunctionsSimple(String database, String schema) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<IrisFunction> list = new ArrayList<>();
        String sql = "SELECT ROUTINE_SCHEMA, ROUTINE_NAME FROM INFORMATION_SCHEMA.ROUTINES WHERE ROUTINE_TYPE = 'FUNCTION' AND DATA_TYPE IS NOT NULL";
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String rsch = rs.getString("ROUTINE_SCHEMA");
                String rname = rs.getString("ROUTINE_NAME");
                if (isSystemSchema(rsch) || StringUtil.isBlank(rname) || rname.startsWith("%")) {
                    continue;
                }
                if (StringUtil.isNotBlank(schema) && !sch.equalsIgnoreCase(rsch)) {
                    continue;
                }
                list.add(this.function(ns, rsch, rname));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public IrisFunction selectFunction(DBFunctionSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getFunctionName())) {
            return null;
        }
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        List<IrisFunction> list = this.selectFunctions(new DBFunctionSelectParam(ns, sch, param.getFunctionName()));
        for (IrisFunction f : list) {
            if (f.getName().equals(param.getFunctionName())) {
                return f;
            }
        }
        return null;
    }

    @Override
    public List<IrisProcedure> selectProcedures(DBProcedureSelectParam param) {
        return this.selectRoutinesInternal(param.getDbName(), param.getSchema(), param.getProcedureName(), true).stream().map(r -> (IrisProcedure) r).collect(Collectors.toList());
    }

    @Override
    public List<IrisProcedure> selectProcedures(String database, String schema) {
        return this.selectProcedures(new DBProcedureSelectParam(database, schema, null));
    }

    @Override
    public List<IrisProcedure> selectProceduresSimple(String database, String schema) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<IrisProcedure> list = new ArrayList<>();
        String sql = "SELECT ROUTINE_SCHEMA, ROUTINE_NAME FROM INFORMATION_SCHEMA.ROUTINES WHERE DATA_TYPE IS NULL AND (METHOD_OR_QUERY_NAME IS NULL OR METHOD_OR_QUERY_NAME <> 'Extent')";
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String rsch = rs.getString("ROUTINE_SCHEMA");
                String rname = rs.getString("ROUTINE_NAME");
                if (isSystemSchema(rsch) || StringUtil.isBlank(rname) || rname.startsWith("%")) {
                    continue;
                }
                if (StringUtil.isNotBlank(schema) && !sch.equalsIgnoreCase(rsch)) {
                    continue;
                }
                list.add(this.procedure(ns, rsch, rname));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public IrisProcedure selectProcedure(DBProcedureSelectParam param) {
        if (param == null || StringUtil.isBlank(param.getProcedureName())) {
            return null;
        }
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        List<IrisProcedure> list = this.selectProcedures(new DBProcedureSelectParam(ns, sch, param.getProcedureName()));
        for (IrisProcedure p : list) {
            if (p.getName().equals(param.getProcedureName())) {
                return p;
            }
        }
        return null;
    }

    @Override
    public List<IrisRoutineParam> listFunctionParam(DBRoutineParamSelectParam param) throws Exception {
        return this.listRoutineParams(param.getDbName(), param.getSchema(), param.getRoutineName(), false);
    }

    @Override
    public List<IrisRoutineParam> listProcedureParam(DBRoutineParamSelectParam param) throws Exception {
        return this.listRoutineParams(param.getDbName(), param.getSchema(), param.getRoutineName(), true);
    }

    @Override
    public List<IrisRoutineParam> listRoutineParam(DBRoutineParamSelectParam param) throws Exception {
        return this.listRoutineParams(param.getDbName(), param.getSchema(), param.getRoutineName(), param.getRoutineType() != null && param.getRoutineType().toUpperCase(Locale.ROOT).contains("PROC"));
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        IrisFunction f = (IrisFunction) param.getFunction();
        if (f.getDbName() == null) {
            f.setDbName(this.resolveNs(param.getDbName()));
        }
        if (f.getSchema() == null) {
            f.setSchema(StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(f.getDbName()));
        }
        param.setDbName(f.getDbName());
        param.setSchema(f.getSchema());
        this.executeDdlBatch(f.getDbName(), f.getSchema(), IrisFunctionCreateSqlGenerator.generateSql(param, IrisFunctionCreateSqlGenerator.class));
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        IrisProcedure p = (IrisProcedure) param.getProcedure();
        if (p.getDbName() == null) {
            p.setDbName(this.resolveNs(param.getDbName()));
        }
        if (p.getSchema() == null) {
            p.setSchema(StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(p.getDbName()));
        }
        param.setDbName(p.getDbName());
        param.setSchema(p.getSchema());
        this.executeDdlBatch(p.getDbName(), p.getSchema(), IrisProcedureCreateSqlGenerator.generateSql(param, IrisProcedureCreateSqlGenerator.class));
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        List<String> sqls = IrisFunctionAlertSqlGenerator.generateSql(param, IrisFunctionAlertSqlGenerator.class);
        DBFunction f = param.getFunction();
        String ns = this.resolveNs(f != null && f.getDbName() != null ? f.getDbName() : param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : (f != null ? f.getSchema() : this.defaultSchema(ns));
        this.executeDdlBatch(ns, sch, sqls);
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        List<String> sqls = IrisProcedureAlertSqlGenerator.generateSql(param, IrisProcedureAlertSqlGenerator.class);
        DBProcedure p = param.getProcedure();
        String ns = this.resolveNs(p != null && p.getDbName() != null ? p.getDbName() : param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : (p != null ? p.getSchema() : this.defaultSchema(ns));
        this.executeDdlBatch(ns, sch, sqls);
    }

    @Override
    public void dropFunction(DBFunction function) {
        String ns = this.resolveNs(function.getDbName());
        String sch = StringUtil.isNotBlank(function.getSchema()) ? function.getSchema() : this.defaultSchema(ns);
        this.executeSingleDdl(ns, sch, "DROP FUNCTION " + ShellIrisHelper.qualify(sch, function.getName()));
    }

    @Override
    public void dropFunctionIfExists(DBFunction function) {
        if (function == null || StringUtil.isBlank(function.getName())) {
            return;
        }
        String ns = this.resolveNs(function.getDbName());
        String sch = StringUtil.isNotBlank(function.getSchema()) ? function.getSchema() : this.defaultSchema(ns);
        this.executeSqlSimple(ns, sch, "DROP FUNCTION IF EXISTS " + ShellIrisHelper.qualify(sch, function.getName()));
    }

    @Override
    public void dropProcedure(DBProcedure procedure) {
        String ns = this.resolveNs(procedure.getDbName());
        String sch = StringUtil.isNotBlank(procedure.getSchema()) ? procedure.getSchema() : this.defaultSchema(ns);
        this.executeSingleDdl(ns, sch, "DROP PROCEDURE " + ShellIrisHelper.qualify(sch, procedure.getName()));
    }

    @Override
    public void dropProcedureIfExists(DBProcedure procedure) {
        if (procedure == null || StringUtil.isBlank(procedure.getName())) {
            return;
        }
        String ns = this.resolveNs(procedure.getDbName());
        String sch = StringUtil.isNotBlank(procedure.getSchema()) ? procedure.getSchema() : this.defaultSchema(ns);
        this.executeSqlSimple(ns, sch, "DROP PROCEDURE IF EXISTS " + ShellIrisHelper.qualify(sch, procedure.getName()));
    }

    @Override
    public void renameFunction(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        IrisFunction f = this.selectFunction(new DBFunctionSelectParam(ns, sch, param.getName()));
        if (f == null) {
            throw new ShellException("IRIS function not found: " + param.getName());
        }
        IrisFunction oldRef = this.function(ns, sch, param.getName());
        f.setName(param.getNewName());
        f.setOriginalName(f.getName());
        DBFunctionCreateParam<IrisFunction> cp = new DBFunctionCreateParam<>(ns, sch);
        cp.setFunction(f);
        cp.setFunctionName(f.getName());
        this.executeDdlBatch(ns, sch, IrisFunctionCreateSqlGenerator.generateSql(cp, IrisFunctionCreateSqlGenerator.class));
        this.dropFunction(oldRef);
    }

    @Override
    public void renameProcedure(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        IrisProcedure p = this.selectProcedure(new DBProcedureSelectParam(ns, sch, param.getName()));
        if (p == null) {
            throw new ShellException("IRIS procedure not found: " + param.getName());
        }
        IrisProcedure oldRef = this.procedure(ns, sch, param.getName());
        p.setName(param.getNewName());
        p.setOriginalName(p.getName());
        DBProcedureCreateParam<IrisProcedure> cp = new DBProcedureCreateParam<>(ns, sch);
        cp.setProcedure(p);
        cp.setProcedureName(p.getName());
        this.executeDdlBatch(ns, sch, IrisProcedureCreateSqlGenerator.generateSql(cp, IrisProcedureCreateSqlGenerator.class));
        this.dropProcedure(oldRef);
    }

    @Override
    public void cloneFunction(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        IrisFunction f = this.selectFunction(new DBFunctionSelectParam(ns, sch, param.getName()));
        if (f == null) {
            throw new ShellException("IRIS function not found: " + param.getName());
        }
        f.setName(param.getNewName());
        f.setOriginalName(f.getName());
        DBFunctionCreateParam<IrisFunction> cp = new DBFunctionCreateParam<>(ns, sch);
        cp.setFunction(f);
        cp.setFunctionName(f.getName());
        this.executeDdlBatch(ns, sch, IrisFunctionCreateSqlGenerator.generateSql(cp, IrisFunctionCreateSqlGenerator.class));
    }

    @Override
    public void cloneProcedure(DBRenameParam param) {
        String ns = this.resolveNs(param.getDbName());
        String sch = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : this.defaultSchema(ns);
        IrisProcedure p = this.selectProcedure(new DBProcedureSelectParam(ns, sch, param.getName()));
        if (p == null) {
            throw new ShellException("IRIS procedure not found: " + param.getName());
        }
        p.setName(param.getNewName());
        p.setOriginalName(p.getName());
        DBProcedureCreateParam<IrisProcedure> cp = new DBProcedureCreateParam<>(ns, sch);
        cp.setProcedure(p);
        cp.setProcedureName(p.getName());
        this.executeDdlBatch(ns, sch, IrisProcedureCreateSqlGenerator.generateSql(cp, IrisProcedureCreateSqlGenerator.class));
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        if (function == null) {
            return null;
        }
        String ns = this.resolveNs(function.getDbName());
        String sch = StringUtil.isNotBlank(function.getSchema()) ? function.getSchema() : this.defaultSchema(ns);
        IrisFunction f = this.selectFunction(new DBFunctionSelectParam(ns, sch, function.getName()));
        if (f == null) {
            return null;
        }
        List<IrisRoutineParam> inParams = f.getParams() == null ? new ArrayList<>() : new ArrayList<>(f.getParams());
        StringBuilder sb = new StringBuilder("CREATE OR REPLACE FUNCTION ").append(ShellIrisHelper.qualify(sch, f.getName())).append(" (");
        List<String> ps = new ArrayList<>();
        for (DBRoutineParam p : inParams) {
            if (p.isReturnParam()) continue;
            ps.add(ShellIrisHelper.quote(p.getName()).replace("\"", "") + " " + ShellIrisHelper.columnType(p.getType(), p.getSize(), p.getDigits()));
        }
        sb.append(String.join(", ", ps)).append(") RETURNS ").append(f.getReturnParam() != null ? ShellIrisHelper.columnType(f.getReturnParam().getType(), f.getReturnParam().getSize(), f.getReturnParam().getDigits()) : "INTEGER");
        sb.append(' ').append(ShellIrisHelper.normalizeRoutineBody(f.getDefinition()));
        return sb.toString();
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        if (procedure == null) {
            return null;
        }
        String ns = this.resolveNs(procedure.getDbName());
        String sch = StringUtil.isNotBlank(procedure.getSchema()) ? procedure.getSchema() : this.defaultSchema(ns);
        IrisProcedure p = this.selectProcedure(new DBProcedureSelectParam(ns, sch, procedure.getName()));
        if (p == null) {
            return null;
        }
        List<String> ps = new ArrayList<>();
        if (p.getParams() != null) {
            for (DBRoutineParam item : p.getParams()) {
                if (item.isReturnParam()) continue;
                String mode = StringUtil.isBlank(item.getMode()) ? "IN" : item.getMode().toUpperCase(Locale.ROOT);
                ps.add(mode + " " + item.getName().replace("\"", "") + " " + ShellIrisHelper.columnType(item.getType(), item.getSize(), item.getDigits()));
            }
        }
        StringBuilder sb = new StringBuilder("CREATE OR REPLACE PROCEDURE ").append(ShellIrisHelper.qualify(sch, p.getName())).append(" (");
        sb.append(String.join(", ", ps)).append(") ");
        sb.append(ShellIrisHelper.normalizeRoutineBody(p.getDefinition(), true));
        return sb.toString();
    }

    @Override
    public List<IrisSequence> selectSequences(DBSequenceSelectParam param) {
        return new ArrayList<>();
    }

    @Override
    public List<IrisTypeDefinition> selectTypes(DBTypeSelectParam param) {
        return new ArrayList<>();
    }

    @Override
    public List<IrisCheck> selectChecks(DBCheckSelectParam param) {
        return new ArrayList<>();
    }

    @Override
    public List<DBEvent> selectEvents(DBEventSelectParam param) {
        return new ArrayList<>();
    }

    @Override
    public List<IrisSequence> selectSequencesSimple(String database, String schema) {
        return new ArrayList<>();
    }

    @Override
    public IrisSequence selectSequence(DBSequenceSelectParam param) {
        return null;
    }

    public IrisTypeDefinition selectType(DBTypeSelectParam param) {
        return null;
    }

    public IrisCheck selectCheck(DBCheckSelectParam param) {
        return null;
    }

    @Override
    public DBEvent selectEvent(DBEventSelectParam param) {
        return null;
    }

    public DBEvent selectEvent(String database, String schema, String name) {
        return null;
    }

    @Override
    public void dropSequenceIfExists(DBSequence sequence) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public void dropSequence(DBSequence sequence) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public void restartSequence(DBSequenceRestartParam param) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        throw new UnsupportedOperationException("IRIS does not support SQL sequences");
    }

    @Override
    public IrisTypeDefinition type(String dbName, String schema, String name) {
        return new IrisTypeDefinition();
    }

    @Override
    public IrisSequence sequence(String dbName, String schema, String name) {
        return new IrisSequence();
    }

    @Override
    public void dropTypeIfExists(DBType type) {
        throw new UnsupportedOperationException("IRIS does not support user-defined SQL types");
    }

    @Override
    public void dropType(DBType type) {
        throw new UnsupportedOperationException("IRIS does not support user-defined SQL types");
    }

    @Override
    public String showCreateType(DBType type) {
        throw new UnsupportedOperationException("IRIS does not support user-defined SQL types");
    }

    public void dropCheck(DBCheck check) {
        throw new UnsupportedOperationException("IRIS does not support SQL CHECK constraints");
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        return feature != null && feature != DBFeature.CHECK && feature != DBFeature.EVENT;
    }

    @Override
    public boolean isSupportCheckFeature() {
        return false;
    }

    @Override
    public boolean isSupportEventFeature() {
        return false;
    }

    @Override
    public void setIdentityInsert(DBTableIdentityParam param) {
        throw new UnsupportedOperationException("IRIS manages identity columns automatically and does not use SET IDENTITY_INSERT");
    }

    @Override
    public List<String> tableSpaces() {
        return new ArrayList<>();
    }

    @Override
    public void dropObjectIfExists(DBObjectParam param) {
        if (param == null || StringUtil.isBlank(param.getName())) {
            return;
        }
        String type = StringUtil.isNotBlank(param.getObjectType()) ? param.getObjectType().toUpperCase(Locale.ROOT) : "";
        if (type.contains("TABLE")) {
            this.dropTableIfExists(this.table(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("VIEW")) {
            this.dropViewIfExists(this.view(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("TRIGGER")) {
            this.dropTriggerIfExists(this.trigger(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("FUNCTION")) {
            IrisFunction f = this.function(param.getDbName(), param.getSchema(), param.getName());
            this.dropFunctionIfExists(f);
        } else if (type.contains("PROC")) {
            this.dropProcedureIfExists(this.procedure(param.getDbName(), param.getSchema(), param.getName()));
        }
    }

    @Override
    public String showCreateDdl(DBObjectParam param) {
        if (param == null) {
            return null;
        }
        String type = StringUtil.isNotBlank(param.getObjectType()) ? param.getObjectType().toUpperCase(Locale.ROOT) : "";
        if (type.contains("TABLE")) {
            return this.showCreateTable(this.table(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("VIEW")) {
            return this.showCreateView(this.view(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("TRIGGER")) {
            return this.showCreateTrigger(this.trigger(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("FUNCTION")) {
            return this.showCreateFunction(this.function(param.getDbName(), param.getSchema(), param.getName()));
        } else if (type.contains("PROC")) {
            return this.showCreateProcedure(this.procedure(param.getDbName(), param.getSchema(), param.getName()));
        }
        return null;
    }

    @Override
    public List<IrisRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        String ns = this.resolveNs(p.getDbName());
        String sch = StringUtil.isNotBlank(p.getSchema()) ? p.getSchema() : this.defaultSchema(ns);
        String table = p.getTableName();
        StringBuilder sql = new StringBuilder("SELECT ");
        if (p.getColumns() != null && !p.getColumns().isEmpty()) {
            List<String> selected = new ArrayList<>();
            for (Object colObj : p.getColumns()) {
                selected.add(ShellIrisHelper.quote(((DBColumn) colObj).getName()));
            }
            sql.append(String.join(", ", selected));
        } else {
            sql.append("*");
        }
        sql.append(" FROM ").append(ShellIrisHelper.qualify(sch, table));
        sql.append(this.recordWhereClause(p));
        if (p.hasPageControl()) {
            long limit = p.getLimit() != null ? p.getLimit() : 100L;
            long start = p.getStart() != null ? p.getStart() : 0L;
            sql.append(" LIMIT ").append(limit).append(" OFFSET ").append(Math.max(0L, start));
        }
        this.printSql(sql.toString());
        Connection conn = this.connection(ns, sch);
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql.toString())) {
            DBColumns<IrisColumn> cols = ShellIrisHelper.parseColumns(rs);
            if (cols == null || cols.isEmpty()) {
                return new ArrayList<>();
            }
            ShellIrisHelper.enrichColumnMetadata(conn, sch, table, cols);
            // IRIS 驱动对视图查询结果返回的 getTableName 是基表名，而记录页变更监听按「模式:当前表/视图名」注册，
            // 这里统一以本次查询对象归属覆盖，避免视图记录编辑后保存按钮无法启用
            for (IrisColumn col : cols) {
                col.setDbName(ns);
                col.setSchema(sch);
                col.setTableName(table);
            }
            List<IrisRecord> records = new ArrayList<>();
            while (rs.next()) {
                IrisRecord record = new IrisRecord(cols, p.isReadonly());
                for (IrisColumn col : cols) {
                    Object val;
                    String t = col.getType();
                    if ("LONGVARBINARY".equals(t) || "VARBINARY".equals(t)) {
                        val = rs.getBytes(col.getName());
                    } else if ("LONGVARCHAR".equals(t)) {
                        val = rs.getString(col.getName());
                    } else {
                        val = rs.getObject(col.getName());
                    }
                    record.putValue(col, ShellIrisDataUtil.valueStandardization(col, val));
                }
                records.add(record);
            }
            return records;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<IrisRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        return this.selectRecords(param);
    }

    @Override
    public IrisRecord selectRecord(DBRecordSelectParam<?, ?> p) {
        List<IrisRecord> list = this.selectRecords(p);
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public boolean existAutoIncrement(DBTable object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        String ns = this.resolveNs(object.getDbName());
        String sch = StringUtil.isNotBlank(object.getSchema()) ? object.getSchema() : this.defaultSchema(ns);
        DBColumnSelectParam param = new DBColumnSelectParam(ns, sch, object.getName());
        for (IrisColumn col : this.selectColumns(param)) {
            if (col.isAutoIncrement()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        String ns = this.resolveNs(p.getDbName());
        String sch = StringUtil.isNotBlank(p.getSchema()) ? p.getSchema() : this.defaultSchema(ns);
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM ").append(ShellIrisHelper.qualify(sch, p.getTableName()));
        sql.append(this.recordWhereClause(p));
        try (Statement st = this.connection(ns, sch).createStatement(); ResultSet rs = st.executeQuery(sql.toString())) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> p) {
        if (p == null || p.getRecord() == null) {
            return 0;
        }
        String ns = this.resolveNs(p.getDbName());
        String sch = StringUtil.isNotBlank(p.getSchema()) ? p.getSchema() : this.defaultSchema(ns);
        String tableQ = ShellIrisHelper.qualify(sch, p.getTableName());
        DBRecordData data = p.getRecord();
        List<IrisColumn> allCols = this.selectColumns(new DBColumnSelectParam(ns, sch, p.getTableName()));
        Map<String, IrisColumn> byName = new LinkedHashMap<>();
        for (IrisColumn c : allCols) {
            byName.put(c.getName(), c);
        }
        List<String> names = new ArrayList<>();
        List<String> types = new ArrayList<>();
        List<String> vals = new ArrayList<>();
        for (IrisColumn c : allCols) {
            String name = c.getName();
            if (!data.columns().contains(name)) {
                continue;
            }
            if ("IDENTITY".equalsIgnoreCase(c.getAutoIncrementType()) || c.isGenerated()) {
                continue;
            }
            names.add(ShellIrisHelper.quote(name));
            vals.add("?");
            types.add(name);
        }
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(tableQ);
        if (names.isEmpty()) {
            sql.append(" DEFAULT VALUES");
        } else {
            sql.append(" (").append(String.join(", ", names)).append(") VALUES (").append(String.join(", ", vals)).append(')');
        }
        this.printSql(sql.toString());
        Connection conn = this.connection(ns, sch);
        try (PreparedStatement ps = conn.prepareStatement(sql.toString(), Statement.RETURN_GENERATED_KEYS)) {
            int idx = 1;
            for (String name : types) {
                DBColumn dc = byName.get(name);
                ShellIrisDataUtil.setVal(ps, dc != null ? dc : data.column(name), data.value(name), idx++);
            }
            int count = ps.executeUpdate();
            DBRecordPrimaryKey<?> pk = p.getPrimaryKey();
            if (pk != null && pk.shouldReturnData()) {
                try (ResultSet gk = ps.getGeneratedKeys()) {
                    if (gk.next()) {
                        pk.setReturnData(gk.getObject(1));
                    }
                } catch (Exception ex) {
                    JulLog.debug("IRIS generated keys read skipped: {}", ex.getMessage());
                }
            }
            return count;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        String ns = this.resolveNs(p.getDbName());
        String sch = StringUtil.isNotBlank(p.getSchema()) ? p.getSchema() : this.defaultSchema(ns);
        DBRecordData recordData = p.getUpdateRecord();
        if (recordData == null || recordData.isColumnsEmpty()) {
            return 0;
        }
        StringBuilder builder = new StringBuilder("UPDATE ").append(ShellIrisHelper.qualify(sch, p.getTableName())).append(" SET ");
        for (String column : recordData.columns()) {
            builder.append(ShellIrisHelper.quote(column)).append(" = ?,");
        }
        builder.deleteCharAt(builder.length() - 1).append(" WHERE ");
        Connection conn = this.connection(ns, sch);
        if (p.getPrimaryKey() == null) {
            DBRecordData orig = p.getRecord();
            boolean first = true;
            for (String column : orig.columns()) {
                if (!first) builder.append(" AND ");
                first = false;
                if (orig.hasValue(column) && orig.value(column) != null) {
                    builder.append(ShellIrisHelper.quote(column)).append(" = ?");
                } else {
                    builder.append(ShellIrisHelper.quote(column)).append(" IS NULL");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(builder.toString())) {
                int idx = 1;
                for (String column : recordData.columns()) {
                    ShellIrisDataUtil.setVal(ps, recordData.column(column), recordData.value(column), idx++);
                }
                for (String column : orig.columns()) {
                    if (orig.hasValue(column) && orig.value(column) != null) {
                        ShellIrisDataUtil.setVal(ps, orig.column(column), orig.value(column), idx++);
                    }
                }
                return DBUtil.executeUpdate(ps);
            } catch (Exception ex) {
                throw new ShellException(ex);
            }
        }
        DBRecordPrimaryKey<?> pk = p.getPrimaryKey();
        builder.append(ShellIrisHelper.quote(pk.getColumnName())).append(" = ?");
        try (PreparedStatement ps = conn.prepareStatement(builder.toString())) {
            int idx = 1;
            for (String column : recordData.columns()) {
                ShellIrisDataUtil.setVal(ps, recordData.column(column), recordData.value(column), idx++);
            }
            ShellIrisDataUtil.setVal(ps, pk.getColumn(), pk.originalData(), idx);
            return DBUtil.executeUpdate(ps);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        String ns = this.resolveNs(p.getDbName());
        String sch = StringUtil.isNotBlank(p.getSchema()) ? p.getSchema() : this.defaultSchema(ns);
        StringBuilder builder = new StringBuilder("DELETE FROM ").append(ShellIrisHelper.qualify(sch, p.getTableName())).append(" WHERE ");
        Connection conn = this.connection(ns, sch);
        if (p.getPrimaryKey() != null) {
            DBRecordPrimaryKey<?> pk = p.getPrimaryKey();
            builder.append(ShellIrisHelper.quote(pk.getColumnName())).append(" = ?");
            try (PreparedStatement ps = conn.prepareStatement(builder.toString())) {
                ShellIrisDataUtil.setVal(ps, pk.getColumn(), pk.originalData(), 1);
                return DBUtil.executeUpdate(ps);
            } catch (Exception ex) {
                throw new ShellException(ex);
            }
        }
        DBRecordData data = p.getRecord();
        boolean first = true;
        for (String colName : data.columns()) {
            if (!first) builder.append(" AND ");
            first = false;
            if (data.hasValue(colName) && data.value(colName) != null) {
                builder.append(ShellIrisHelper.quote(colName)).append(" = ?");
            } else {
                builder.append(ShellIrisHelper.quote(colName)).append(" IS NULL");
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(builder.toString())) {
            int index = 1;
            for (String colName : data.columns()) {
                if (data.hasValue(colName) && data.value(colName) != null) {
                    ShellIrisDataUtil.setVal(ps, data.column(colName), data.value(colName), index++);
                }
            }
            return DBUtil.executeUpdate(ps);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public DBQueryResults<ShellIrisExecuteResult> executeSql(String sql) {
        return this.executeSql(this.defaultDatabase(), this.defaultSchema(null), sql);
    }

    @Override
    public DBQueryResults<ShellIrisExecuteResult> executeSql(String database, String schema, String sql) {
        DBQueryResults<ShellIrisExecuteResult> results = new DBQueryResults<>();
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<String> batchErrors = new ArrayList<>();
        Connection connection = null;
        boolean autoCommit = true;
        try {
            List<String> batches = ShellIrisUtil.splitSqlBatches(sql);
            if (batches.isEmpty() && StringUtil.isNotBlank(sql)) {
                batches = List.of(stripTrailingSemicolon(sql));
            }
            connection = this.connection(ns, sch);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(true);
            try (Statement statement = connection.createStatement()) {
                for (String batch : batches) {
                    String execSql = ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(stripTrailingSemicolon(batch), sch);
                    if (StringUtil.isBlank(execSql)) {
                        continue;
                    }
                    DBSqlParser parser = DBSqlParser.getParser(batch, this.getDialect());
                    ShellIrisExecuteResult result = new ShellIrisExecuteResult();
                    result.setContent(batch);
                    this.printSql(execSql);
                    long start = System.nanoTime();
                    try {
                        boolean isQuery = statement.execute(execSql);
                        if (isQuery) {
                            try (ResultSet rs = statement.getResultSet()) {
                                result.setFullColumn(parser.isFullColumn(execSql));
                                result.parseResult(rs, connection, !parser.isSelect(execSql));
                            }
                        } else {
                            result.setUpdateCount(statement.getUpdateCount());
                        }
                        result.setSuccess(true);
                    } catch (SQLException ex) {
                        result.setSuccess(false);
                        result.setMsg(ex.getMessage());
                        batchErrors.add(ex.getMessage());
                    } finally {
                        result.setUsed(System.nanoTime() - start);
                    }
                    results.addResult(result);
                }
            }
            if (!batchErrors.isEmpty()) {
                results.setErrMsg(String.join("; ", batchErrors));
            }
        } catch (Exception ex) {
            results.setErrMsg(ex.getMessage());
            JulLog.error("IRIS execute SQL failed", ex);
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
        return results;
    }

    @Override
    public ShellIrisExecuteResult executeSingleSql(String database, String schema, String sql) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        ShellIrisExecuteResult result = new ShellIrisExecuteResult();
        result.setContent(sql);
        String execSql = ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(stripTrailingSemicolon(sql), sch);
        DBSqlParser parser = DBSqlParser.getParser(sql, this.getDialect());
        this.printSql(execSql);
        Connection connection = null;
        boolean autoCommit = true;
        try {
            connection = this.connection(ns, sch);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(true);
            try (Statement statement = connection.createStatement()) {
                long start = System.nanoTime();
                try {
                    boolean isQuery = statement.execute(execSql);
                    if (isQuery) {
                        try (ResultSet rs = statement.getResultSet()) {
                            result.setFullColumn(parser.isFullColumn(execSql));
                            result.parseResult(rs, connection, !parser.isSelect(execSql));
                        }
                    } else {
                        result.setUpdateCount(statement.getUpdateCount());
                    }
                    result.setSuccess(true);
                } catch (SQLException ex) {
                    result.setSuccess(false);
                    result.setMsg(ex.getMessage());
                } finally {
                    result.setUsed(System.nanoTime() - start);
                }
            }
        } catch (Exception ex) {
            result.setSuccess(false);
            result.setMsg(ex.getMessage());
        } finally {
            if (connection != null) {
                try {
                    connection.setAutoCommit(autoCommit);
                } catch (SQLException ignored) {
                }
            }
        }
        return result;
    }

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<String> expanded = new ArrayList<>();
        for (String s : sqlList) {
            if (StringUtil.isBlank(s)) {
                continue;
            }
            for (String b : ShellIrisUtil.splitSqlBatches(s)) {
                String clean = stripTrailingSemicolon(b);
                if (StringUtil.isNotBlank(clean)) {
                    expanded.add(clean);
                }
            }
        }
        if (expanded.isEmpty()) {
            return;
        }
        Connection connection = this.connection(ns, sch);
        try (Statement statement = connection.createStatement()) {
            for (String execSql : expanded) {
                if (this.handleDropTriggerSql(execSql, ns, sch)) {
                    continue;
                }
                this.printSql(execSql);
                statement.execute(ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(execSql, sch));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void executeSqlSimple(String database, String schema, String sql) {
        List<String> list = ShellIrisUtil.splitSqlBatches(sql);
        if (list.isEmpty() && StringUtil.isNotBlank(sql)) {
            list = List.of(stripTrailingSemicolon(sql));
        }
        this.executeSqlList(database, schema, list);
    }

    @Override
    public DBQueryResults<ShellIrisExplainResult> explainSql(String database, String schema, String sql) {
        DBQueryResults<ShellIrisExplainResult> results = new DBQueryResults<>();
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        Connection conn = this.connection(ns, sch);
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("EXPLAIN " + ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(stripTrailingSemicolon(sql), sch))) {
            ShellIrisExplainResult result = new ShellIrisExplainResult();
            result.setContent(sql);
            result.parseResult(rs, conn, true);
            result.setSuccess(true);
            results.addResult(result);
        } catch (Exception ex) {
            results.setErrMsg(ex.getMessage());
        }
        return results;
    }

    private String resolveNs(String database) {
        return StringUtil.isNotBlank(database) ? database : this.defaultDatabase();
    }

    public Connection connection() {
        return this.connection(this.defaultDatabase(), this.defaultSchema(null));
    }

    public Connection connection(String database) {
        return this.connection(database, null);
    }

    public Connection connection(String database, String schema) {
        String ns = this.resolveNs(database);
        try {
            return this.getConnManager().connection(ns);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    public Connection newConnection(String database, String schema) {
        try {
            return this.getConnManager().newConnection(this.resolveNs(database));
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private static boolean isSystemSchema(String schema) {
        return StringUtil.isBlank(schema) || "INFORMATION_SCHEMA".equalsIgnoreCase(schema) || schema.startsWith("%");
    }

    private static String stripTrailingSemicolon(String sql) {
        if (sql == null) {
            return "";
        }
        String s = sql.strip();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).stripTrailing();
        }
        return s;
    }

    private static String mapFkRule(int rule) {
        switch (rule) {
            case DatabaseMetaData.importedKeyCascade:
                return "CASCADE";
            case DatabaseMetaData.importedKeySetNull:
                return "SET NULL";
            case DatabaseMetaData.importedKeySetDefault:
                return "SET DEFAULT";
            case DatabaseMetaData.importedKeyRestrict:
            case DatabaseMetaData.importedKeyNoAction:
            default:
                return "NO ACTION";
        }
    }

    private void dropTableInternal(DBTable table, boolean ifExists) {
        String ns = this.resolveNs(table.getDbName());
        String sch = StringUtil.isNotBlank(table.getSchema()) ? table.getSchema() : this.defaultSchema(ns);
        String sql = "DROP TABLE " + (ifExists ? "IF EXISTS " : "") + ShellIrisHelper.qualify(sch, table.getName());
        this.executeSingleDdl(ns, sch, sql);
    }

    private void executeDdlBatch(String database, String schema, List<String> sqls) {
        if (CollectionUtil.isEmpty(sqls)) {
            return;
        }
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<String> clean = new ArrayList<>();
        for (String s : sqls) {
            for (String part : ShellIrisUtil.splitSqlBatches(s)) {
                String t = stripTrailingSemicolon(part);
                if (StringUtil.isNotBlank(t)) {
                    clean.add(t);
                }
            }
        }
        this.executeSqlList(ns, sch, clean);
    }

    private void executeSingleDdl(String database, String schema, String sql) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        this.executeSqlList(ns, sch, List.of(stripTrailingSemicolon(sql)));
    }

    private String recordWhereClause(DBRecordSelectParam<?, ?> p) {
        List<String> parts = new ArrayList<>();
        try {
            String cond = DBUtil.buildCondition(p.getFilters());
            if (StringUtil.isNotBlank(cond)) {
                parts.add("(" + cond + ")");
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        DBRecordPrimaryKey<?> pk = p.getPrimaryKey();
        if (pk != null && StringUtil.isNotBlank(pk.getColumnName())) {
            Object pv = pk.data() != null ? pk.data() : pk.originalData();
            parts.add(ShellIrisHelper.quote(pk.getColumnName()) + " = " + ShellIrisHelper.sqlLiteral(pv));
        }
        return parts.isEmpty() ? "" : " WHERE " + String.join(" AND ", parts);
    }

    private Set<String> selectBitmapIndexKeys(String ns, String sch) {
        Set<String> keys = new HashSet<>();
        String sql = "SELECT k.SqlTableName, COALESCE(c.SqlName, c.Name) FROM %Dictionary.CompiledIndex c JOIN %Dictionary.CompiledClass k ON c.parent = k.ID WHERE k.SqlSchemaName = ? AND LOWER(c.Type) = 'bitmap'";
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql)) {
            ps.setString(1, sch);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String t = rs.getString(1);
                    String ix = rs.getString(2);
                    if (StringUtil.isNotBlank(t) && StringUtil.isNotBlank(ix)) {
                        keys.add(sch + "\u0000" + t + "\u0000" + ix);
                    }
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Query IRIS bitmap index metadata failed: {}", ex.getMessage());
        }
        return keys;
    }

    private String lookupTableForIndex(String ns, String sch, String indexName) {
        try (PreparedStatement ps = this.connection(ns).prepareStatement("SELECT TABLE_NAME FROM INFORMATION_SCHEMA.INDEXES WHERE TABLE_SCHEMA = ? AND INDEX_NAME = ?")) {
            ps.setString(1, sch);
            ps.setString(2, indexName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Lookup table for IRIS index failed: {}", ex.getMessage());
        }
        return null;
    }

    private List<IrisRoutineParam> listRoutineParams(String database, String schema, String routineName, boolean procedure) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isNotBlank(schema) ? schema : this.defaultSchema(ns);
        List<IrisRoutineParam> list = new ArrayList<>();
        String sql = "SELECT ORDINAL_POSITION, PARAMETER_NAME, PARAMETER_MODE, DATA_TYPE FROM INFORMATION_SCHEMA.PARAMETERS WHERE SPECIFIC_SCHEMA = ? AND SPECIFIC_NAME = ? ORDER BY ORDINAL_POSITION";
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql)) {
            ps.setString(1, sch);
            ps.setString(2, routineName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    IrisRoutineParam p = new IrisRoutineParam();
                    p.setName(rs.getString("PARAMETER_NAME"));
                    int pos = rs.getInt("ORDINAL_POSITION");
                    p.setPosition(pos);
                    String mode = rs.getString("PARAMETER_MODE");
                    String dt = rs.getString("DATA_TYPE");
                    String typeStr = dt != null ? dt.toUpperCase(Locale.ROOT).trim() : "INTEGER";
                    Integer size = null;
                    Integer digits = null;
                    int l = typeStr.indexOf('(');
                    if (l > 0 && typeStr.endsWith(")")) {
                        String inner = typeStr.substring(l + 1, typeStr.length() - 1);
                        String[] parts = inner.split(",");
                        try {
                            size = Integer.parseInt(parts[0].trim());
                            if (parts.length > 1) digits = Integer.parseInt(parts[1].trim());
                        } catch (NumberFormatException ignored) {
                        }
                        typeStr = typeStr.substring(0, l);
                    }
                    if ("VARCHAR".equals(typeStr) || "CHAR".equals(typeStr) || "VARBINARY".equals(typeStr)) {
                        p.setSize(size);
                    } else if ("TIME".equals(typeStr)) {
                        p.setSize(size);
                    } else if ("NUMERIC".equals(typeStr) || "DECIMAL".equals(typeStr)) {
                        p.setSize(size);
                        p.setDigits(digits);
                    }
                    p.setType(typeStr);
                    if (pos == 0 || "_isc_sp_ret_val".equalsIgnoreCase(p.getName())) {
                        p.setMode("OUT");
                    } else {
                        p.setMode(StringUtil.isNotBlank(mode) ? mode.toUpperCase(Locale.ROOT) : "IN");
                    }
                    list.add(p);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        list.sort(Comparator.comparing(IrisRoutineParam::getPosition, Comparator.nullsLast(Integer::compareTo)));
        return list;
    }

    private List<? extends DBRoutine> selectRoutinesInternal(String database, String schema, String name, boolean procedure) {
        String ns = this.resolveNs(database);
        String sch = StringUtil.isBlank(schema) ? null : schema;
        List<IrisRoutine> list = new ArrayList<>();
        String sql = "SELECT ROUTINE_SCHEMA, ROUTINE_NAME, ROUTINE_TYPE, ROUTINE_DEFINITION, DATA_TYPE, CHARACTER_MAXIMUM_LENGTH, NUMERIC_PRECISION, NUMERIC_SCALE FROM INFORMATION_SCHEMA.ROUTINES"
                + (procedure
                        ? " WHERE DATA_TYPE IS NULL AND (METHOD_OR_QUERY_NAME IS NULL OR METHOD_OR_QUERY_NAME <> 'Extent')"
                        : " WHERE ROUTINE_TYPE = 'FUNCTION' AND DATA_TYPE IS NOT NULL");
        try (PreparedStatement ps = this.connection(ns).prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String rsch = rs.getString("ROUTINE_SCHEMA");
                    String rname = rs.getString("ROUTINE_NAME");
                    if (isSystemSchema(rsch) || StringUtil.isBlank(rname) || rname.startsWith("%")) {
                        continue;
                    }
                    if (sch != null && !sch.equals(rsch)) {
                        continue;
                    }
                    if (StringUtil.isNotBlank(name) && !name.equals(rname)) {
                        continue;
                    }
                    String body = ShellIrisHelper.routineBodyFromMetadata(rs.getString("ROUTINE_DEFINITION"), procedure);
                    if (procedure) {
                        IrisProcedure proc = this.procedure(ns, rsch, rname);
                        proc.setDefinition(body);
                        List<IrisRoutineParam> params = this.listRoutineParams(ns, rsch, rname, true);
                        List<IrisRoutineParam> nonRet = new ArrayList<>();
                        for (IrisRoutineParam p : params) {
                            if (!p.isReturnParam()) nonRet.add(p);
                        }
                        proc.setParams(nonRet);
                        proc.setCreateDefinition(this.buildRoutineCreateSql(proc, true, nonRet, null, body));
                        list.add(proc);
                    } else {
                        IrisFunction fn = this.function(ns, rsch, rname);
                        fn.setDefinition(body);
                        List<IrisRoutineParam> params = this.listRoutineParams(ns, rsch, rname, false);
                        List<IrisRoutineParam> inParams = new ArrayList<>();
                        IrisRoutineParam ret = null;
                        for (IrisRoutineParam p : params) {
                            if (p.isReturnParam()) {
                                ret = p;
                            } else {
                                inParams.add(p);
                            }
                        }
                        if (ret == null) {
                            ret = new IrisRoutineParam();
                            ret.setName("_isc_sp_ret_val");
                            ret.setPosition(0);
                            ret.setMode("OUT");
                            String rtypeStr = ShellIrisHelper.routineType(rs.getString("DATA_TYPE"), rs.getInt("NUMERIC_PRECISION"), rs.getInt("NUMERIC_SCALE"), rs.getInt("CHARACTER_MAXIMUM_LENGTH"));
                            int paren = rtypeStr.indexOf('(');
                            if (paren > 0 && rtypeStr.endsWith(")")) {
                                ret.setType(rtypeStr.substring(0, paren));
                                try { ret.setSize(Integer.parseInt(rtypeStr.substring(paren + 1, rtypeStr.indexOf(',')))); } catch (Exception ignored) {
                                    try { ret.setSize(Integer.parseInt(rtypeStr.substring(paren + 1, rtypeStr.length() - 1))); } catch (Exception ignored2) {}
                                }
                            } else {
                                ret.setType(rtypeStr);
                            }
                        }
                        fn.setReturnParam(ret);
                        fn.setOriginalReturnParam(ret);
                        fn.setParams(inParams);
                        fn.setCreateDefinition(this.buildRoutineCreateSql(fn, false, inParams, ret, body));
                        list.add(fn);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    private String buildRoutineCreateSql(DBRoutine routine, boolean proc, List<IrisRoutineParam> inParams, IrisRoutineParam ret, String body) {
        StringBuilder sb = new StringBuilder("CREATE OR REPLACE ").append(proc ? "PROCEDURE " : "FUNCTION ");
        sb.append(ShellIrisHelper.qualify(routine.getSchema(), routine.getName())).append(" (");
        List<String> parts = new ArrayList<>();
        for (DBRoutineParam p : inParams) {
            if (p.isReturnParam()) continue;
            String ptype = ShellIrisHelper.columnType(p.getType(), p.getSize(), p.getDigits());
            if (proc) {
                String mode = StringUtil.isNotBlank(p.getMode()) ? p.getMode().toUpperCase(Locale.ROOT) : "IN";
                parts.add(mode + " " + p.getName() + " " + ptype);
            } else {
                parts.add(p.getName() + " " + ptype);
            }
        }
        sb.append(String.join(", ", parts)).append(')');
        if (!proc) {
            String rtype = ret != null ? ShellIrisHelper.columnType(ret.getType(), ret.getSize(), ret.getDigits()) : "INTEGER";
            sb.append(" RETURNS ").append(rtype);
        }
        sb.append(' ').append(ShellIrisHelper.normalizeRoutineBody(body, proc));
        return sb.toString();
    }

}
