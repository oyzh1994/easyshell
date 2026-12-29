package cn.oyzh.easyshell.firebird;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.firebird.generator.function.FirebirdFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.function.FirebirdFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.procedure.FirebirdProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.procedure.FirebirdProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.sequence.FirebirdSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.sequence.FirebirdSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.table.FirebirdTableAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.table.FirebirdTableCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.view.FirebirdViewAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.view.FirebirdViewCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.object.FirebirdCheck;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.firebird.object.FirebirdFunction;
import cn.oyzh.easyshell.firebird.object.FirebirdIndex;
import cn.oyzh.easyshell.firebird.object.FirebirdProcedure;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.easyshell.firebird.object.FirebirdSchema;
import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
import cn.oyzh.easyshell.firebird.object.FirebirdTypeDefinition;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdExecuteResult;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdExplainResult;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdDataUtil;
import cn.oyzh.easyshell.util.db.ShellDBProxyTunnel;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.ssh.domain.SSHConnect;
import cn.oyzh.ssh.jump.SSHJumpForwarder;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.UndeclaredThrowableException;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Firebird数据库客户端
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdClient implements ShellBaseClient, DBClient {

    protected ShellConnect shellConnect;

    protected DBConnManager connManager;

    private SSHJumpForwarder jumpForwarder;

    private ShellDBProxyTunnel proxyTunnel;

    private Map<String, Object> properties;

    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>();

    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    public ShellFirebirdClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.FIREBIRD;
    }

    @Override
    public DBConnManager getConnManager() {
        if (this.connManager == null) {
            this.connManager = new ShellFirebirdConnManager();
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
        return this.shellConnect.isReadonly();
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
    public void setIdentityInsert(DBTableIdentityParam entry) {
        // Firebird GENERATED BY DEFAULT AS IDENTITY 默认允许显式写入
    }

    @Override
    public List<String> tableSpaces() {
        return new ArrayList<>();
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
            JulLog.warn("Firebird client close error.", ex);
        }
    }

    protected void initClient() {
        String host = this.initHost();
        String ip = host.split(":")[0];
        int port = Integer.parseInt(host.split(":")[1]);
        DBConnConfig connConfig = new DBConnConfig();
        ShellDBProviderConfig.apply(connConfig, this.shellConnect, "FIREBIRD");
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
                this.proxyTunnel = new ShellDBProxyTunnel(proxyConfig, ip, port,
                        this.shellConnect.connectTimeOutMs());
                int localPort = this.proxyTunnel.start();
                connConfig.setHost("127.0.0.1");
                connConfig.setPort(localPort);
            } catch (IOException ex) {
                throw new RuntimeException("Failed to start Firebird proxy tunnel", ex);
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
            host = this.shellConnect.hostIp() + ":" + this.shellConnect.hostPort();
        }
        return host;
    }

    @Override
    public boolean isConnected() {
        try {
            if (this.connManager == null) {
                return false;
            }
            Connection connection = this.connection();
            return connection != null && !connection.isClosed()
                    && connection.isValid(Math.max(1, this.getConnManager().getConnectTimeout()));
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
            JulLog.warn("Firebird client start error", cause);
            throw new ShellException(cause);
        }
    }

    // ===== 连接与模式 =====

    private String currentUser(Connection connection) {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT CURRENT_USER FROM RDB$DATABASE")) {
            if (rs.next()) {
                String user = rs.getString(1);
                if (StringUtil.isNotBlank(user)) {
                    return user.trim();
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to query Firebird current user", ex);
        }
        return "SYSDBA";
    }

    @Override
    public List<FirebirdSchema> selectSchemas(String database) {
        List<FirebirdSchema> list = new ArrayList<>();
        try {
            String user = this.currentUser(this.connection(null, database));
            FirebirdSchema schema = new FirebirdSchema();
            schema.setName(user);
            schema.setDbName(database);
            list.add(schema);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public FirebirdSchema schema(String dbName, String schema) {
        FirebirdSchema dbSchema = new FirebirdSchema();
        try {
            dbSchema.setName(StringUtil.isBlank(schema) ? this.currentUser(this.connection(null, dbName)) : schema);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        dbSchema.setDbName(dbName);
        return dbSchema;
    }

    @Override
    public DBSchema newSchema() {
        return new FirebirdSchema();
    }

    @Override
    public void createSchema(DBSchema schema) {
        throw new ShellException("Firebird does not support creating schemas");
    }

    @Override
    public boolean alterSchema(DBSchema schema) {
        throw new ShellException("Firebird does not support altering schemas");
    }

    @Override
    public boolean dropSchema(String dbName, String schema) {
        throw new ShellException("Firebird does not support dropping schemas");
    }

    public boolean existSchema(String schema) {
        if (StringUtil.isBlank(schema)) {
            return false;
        }
        try {
            // Firebird 没有独立模式，树中唯一作用域为当前登录用户；仅该名称视为存在
            return StringUtil.equalsIgnoreCase(schema.trim(), this.currentUser(this.connection(null, null)));
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existSchema(String database, String schema) {
        return this.existSchema(schema);
    }

    @Override
    public boolean dropDatabase(String database) {
        throw new ShellException("Firebird does not support dropping databases through a connection");
    }

    // ===== 元数据辅助 =====

    private static String getString(ResultSet rs, String column) {
        try {
            Object value = rs.getObject(column);
            return value == null ? null : value.toString().trim();
        } catch (Exception ex) {
            return null;
        }
    }

    private String queryScalarString(Connection connection, String sql, Object... args) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    Object value = rs.getObject(1);
                    return value == null ? null : value.toString().trim();
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Firebird query failed: " + sql, ex);
        }
        return null;
    }

    private List<FirebirdColumn> loadColumns(Connection connection, String schema, String tableName) throws Exception {
        String sql = """
                SELECT RF.RDB$FIELD_NAME AS F_NAME,
                       RF.RDB$FIELD_POSITION AS F_POS,
                       RF.RDB$NULL_FLAG AS F_NULL,
                       RF.RDB$DEFAULT_SOURCE AS F_DEFAULT,
                       RF.RDB$IDENTITY_TYPE AS F_IDTYPE,
                       RF.RDB$GENERATOR_NAME AS F_GENERATOR,
                       CAST(RF.RDB$DESCRIPTION AS VARCHAR(8000)) AS F_DESC,
                       F.RDB$FIELD_TYPE AS F_TYPE,
                       F.RDB$FIELD_SUB_TYPE AS F_SUB,
                       F.RDB$CHARACTER_LENGTH AS F_CLEN,
                       F.RDB$FIELD_PRECISION AS F_PREC,
                       F.RDB$FIELD_SCALE AS F_SCALE
                FROM RDB$RELATION_FIELDS RF
                JOIN RDB$FIELDS F ON RF.RDB$FIELD_SOURCE = F.RDB$FIELD_NAME
                WHERE RF.RDB$RELATION_NAME = ?
                ORDER BY RF.RDB$FIELD_POSITION
                """;
        List<String> pkColumns = this.loadPrimaryKeyColumns(connection, tableName);
        List<FirebirdColumn> columns = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdColumn column = new FirebirdColumn();
                    column.setSchema(schema);
                    column.setTableName(tableName);
                    String name = getString(rs, "F_NAME");
                    column.setName(name);
                    column.setPosition(rs.getInt("F_POS") + 1);
                    column.setNullable(rs.getInt("F_NULL") != 1);
                    String defaultSource = getString(rs, "F_DEFAULT");
                    if (StringUtil.isNotBlank(defaultSource)) {
                        String value = defaultSource.trim();
                        if (StringUtil.startWithIgnoreCase(value, "DEFAULT")) {
                            value = value.substring(7).trim();
                        }
                        column.setDefaultValue(value);
                    }
                    int fieldType = rs.getInt("F_TYPE");
                    int subType = rs.getInt("F_SUB");
                    int precision = rs.getInt("F_PREC");
                    int scale = rs.getInt("F_SCALE");
                    int charLength = rs.getInt("F_CLEN");
                    this.fillColumnType(column, fieldType, subType, precision, scale, charLength);
                    Object idType = rs.getObject("F_IDTYPE");
                    String generator = getString(rs, "F_GENERATOR");
                    if (idType != null || StringUtil.isNotBlank(generator)) {
                        column.setAutoIncrement(true);
                        column.setAutoIncrementType("IDENTITY");
                        if (StringUtil.isNotBlank(generator)) {
                            column.setAutoIncrementSequenceName(generator);
                        }
                    }
                    String comment = getString(rs, "F_DESC");
                    if (StringUtil.isNotBlank(comment)) {
                        column.setComment(comment);
                    }
                    if (pkColumns.contains(name.toUpperCase(Locale.ROOT))) {
                        column.parseKey("PRI");
                    }
                    columns.add(column);
                }
            }
        }
        return columns;
    }

    private void fillColumnType(FirebirdColumn column, int fieldType, int subType,
                                int precision, int scale, int charLength) {
        String type;
        Integer size = null;
        Integer digits = null;
        switch (fieldType) {
            case 7 -> type = "SMALLINT";
            case 8 -> type = "INTEGER";
            case 16 -> {
                if (scale < 0) {
                    type = subType == 1 ? "NUMERIC" : "DECIMAL";
                    size = precision;
                    digits = -scale;
                } else {
                    type = "BIGINT";
                }
            }
            case 26 -> type = "INT128";
            case 27 -> type = "DOUBLE PRECISION";
            case 10 -> type = "FLOAT";
            case 12 -> type = "DATE";
            case 13 -> type = "TIME";
            case 35 -> type = "TIMESTAMP";
            case 28 -> type = "TIME WITH TIME ZONE";
            case 29 -> type = "TIMESTAMP WITH TIME ZONE";
            case 23 -> type = "BOOLEAN";
            case 24, 25 -> type = "DECFLOAT";
            case 14 -> {
                type = "CHAR";
                size = charLength;
            }
            case 37 -> {
                type = "VARCHAR";
                size = charLength;
            }
            case 261 -> type = subType == 1 ? "BLOB SUB_TYPE TEXT" : "BLOB";
            default -> type = "VARCHAR";
        }
        column.setType(type);
        if (size != null && size > 0) {
            column.setSize(size);
        }
        if (digits != null) {
            column.setDigits(digits);
        }
    }

    private List<String> loadPrimaryKeyColumns(Connection connection, String tableName) throws Exception {
        List<String> columns = new ArrayList<>();
        String sql = """
                SELECT S.RDB$FIELD_NAME AS F_NAME
                FROM RDB$RELATION_CONSTRAINTS C
                JOIN RDB$INDEX_SEGMENTS S ON C.RDB$INDEX_NAME = S.RDB$INDEX_NAME
                WHERE C.RDB$RELATION_NAME = ? AND C.RDB$CONSTRAINT_TYPE = 'PRIMARY KEY'
                ORDER BY S.RDB$FIELD_POSITION
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    columns.add(getString(rs, "F_NAME").toUpperCase(Locale.ROOT));
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to load Firebird primary keys", ex);
        }
        return columns;
    }

    private String loadTableComment(Connection connection, String tableName) {
        return this.queryScalarString(connection,
                "SELECT CAST(RDB$DESCRIPTION AS VARCHAR(8000)) FROM RDB$RELATIONS WHERE RDB$RELATION_NAME = ?",
                tableName);
    }

    private String loadViewSource(Connection connection, String viewName) {
        return this.queryScalarString(connection,
                "SELECT RDB$VIEW_SOURCE FROM RDB$RELATIONS WHERE RDB$RELATION_NAME = ? AND RDB$VIEW_BLR IS NOT NULL",
                viewName);
    }

    private List<FirebirdIndex> loadIndexes(Connection connection, String schema, String tableName) throws Exception {
        List<FirebirdIndex> indexes = new ArrayList<>();
        String sql = """
                SELECT I.RDB$INDEX_NAME AS IDX_NAME,
                       I.RDB$UNIQUE_FLAG AS IDX_UNIQUE,
                       I.RDB$INDEX_INACTIVE AS IDX_INACTIVE,
                       I.RDB$INDEX_TYPE AS IDX_TYPE,
                       CAST(I.RDB$DESCRIPTION AS VARCHAR(8000)) AS IDX_DESC
                FROM RDB$INDICES I
                WHERE I.RDB$RELATION_NAME = ?
                  AND COALESCE(I.RDB$SYSTEM_FLAG, 0) = 0
                  AND NOT EXISTS (
                      SELECT 1 FROM RDB$RELATION_CONSTRAINTS C
                      WHERE C.RDB$INDEX_NAME = I.RDB$INDEX_NAME
                  )
                ORDER BY I.RDB$INDEX_NAME
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdIndex index = new FirebirdIndex();
                    index.setSchema(schema);
                    index.setTableName(tableName);
                    index.setName(getString(rs, "IDX_NAME"));
                    index.setUnique(rs.getInt("IDX_UNIQUE") == 1);
                    index.setMethod(rs.getInt("IDX_TYPE") == 1 ? "DESC" : "ASC");
                    index.setType("NORMAL");
                    String desc = getString(rs, "IDX_DESC");
                    if (StringUtil.isNotBlank(desc)) {
                        index.setComment(desc);
                    }
                    indexes.add(index);
                }
            }
        }
        for (FirebirdIndex index : indexes) {
            List<String> cols = this.loadIndexColumns(connection, index.getName());
            StringBuilder def = new StringBuilder("CREATE ");
            if (index.getUnique() != null && index.getUnique()) {
                def.append("UNIQUE ");
            }
            def.append("DESC".equalsIgnoreCase(index.getMethod()) ? "DESCENDING " : "ASCENDING ");
            def.append("INDEX ").append(DBUtil.wrap(index.getName(), this.getDialect())).append(" ON ")
                    .append(DBUtil.wrap(tableName, this.getDialect()))
                    .append(" (");
            def.append(String.join(", ", cols.stream().map(c -> DBUtil.wrap(c, this.getDialect())).toList()));
            def.append(")");
            index.setDefinition(def.toString());
            index.setCreateDefinition(def.toString());
            for (String col : cols) {
                index.addColumn(col);
            }
        }
        return indexes;
    }

    private List<String> loadIndexColumns(Connection connection, String indexName) throws Exception {
        List<String> cols = new ArrayList<>();
        String sql = """
                SELECT RDB$FIELD_NAME FROM RDB$INDEX_SEGMENTS
                WHERE RDB$INDEX_NAME = ? ORDER BY RDB$FIELD_POSITION
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, indexName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    cols.add(getString(rs, "RDB$FIELD_NAME"));
                }
            }
        }
        return cols;
    }

    private List<FirebirdCheck> loadChecks(Connection connection, String schema, String tableName) throws Exception {
        List<FirebirdCheck> checks = new ArrayList<>();
        String sql = """
                SELECT C.RDB$CONSTRAINT_NAME AS C_NAME,
                       T.RDB$TRIGGER_SOURCE AS C_SOURCE
                FROM RDB$RELATION_CONSTRAINTS C
                JOIN RDB$CHECK_CONSTRAINTS CC ON CC.RDB$CONSTRAINT_NAME = C.RDB$CONSTRAINT_NAME
                JOIN RDB$TRIGGERS T ON T.RDB$TRIGGER_NAME = CC.RDB$TRIGGER_NAME
                WHERE C.RDB$RELATION_NAME = ? AND C.RDB$CONSTRAINT_TYPE = 'CHECK'
                AND T.RDB$TRIGGER_SOURCE IS NOT NULL
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String name = getString(rs, "C_NAME");
                    boolean exists = checks.stream().anyMatch(c -> StringUtil.equalsIgnoreCase(c.getName(), name));
                    if (exists) {
                        continue;
                    }
                    FirebirdCheck check = new FirebirdCheck();
                    check.setSchema(schema);
                    check.setTableName(tableName);
                    check.setName(name);
                    firebirdCheckClause(check, getString(rs, "C_SOURCE"));
                    checks.add(check);
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to load Firebird checks", ex);
        }
        return checks;
    }

    private static void firebirdCheckClause(FirebirdCheck check, String source) {
        if (StringUtil.isBlank(source)) {
            return;
        }
        String text = source.trim();
        int index = text.toUpperCase(Locale.ROOT).indexOf("CHECK");
        if (index >= 0) {
            text = text.substring(index + 5).trim();
            if (text.startsWith("(") && text.endsWith(")")) {
                text = text.substring(1, text.length() - 1).trim();
            }
        }
        check.setClause(text);
    }

    private List<FirebirdForeignKey> loadForeignKeys(Connection connection, String schema, String tableName) throws Exception {
        List<FirebirdForeignKey> fks = new ArrayList<>();
        String sql = """
                SELECT C.RDB$CONSTRAINT_NAME AS FK_NAME,
                       C.RDB$INDEX_NAME AS FK_INDEX,
                       RC.RDB$CONST_NAME_UQ AS REF_CONSTRAINT,
                       RC.RDB$DELETE_RULE AS DEL_RULE,
                       RC.RDB$UPDATE_RULE AS UPD_RULE
                FROM RDB$RELATION_CONSTRAINTS C
                JOIN RDB$REF_CONSTRAINTS RC ON C.RDB$CONSTRAINT_NAME = RC.RDB$CONSTRAINT_NAME
                WHERE C.RDB$RELATION_NAME = ? AND C.RDB$CONSTRAINT_TYPE = 'FOREIGN KEY'
                """;
        List<String[]> rows = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            getString(rs, "FK_NAME"),
                            getString(rs, "FK_INDEX"),
                            getString(rs, "REF_CONSTRAINT"),
                            getString(rs, "DEL_RULE"),
                            getString(rs, "UPD_RULE")
                    });
                }
            }
        }
        for (String[] row : rows) {
            FirebirdForeignKey fk = new FirebirdForeignKey();
            fk.setSchema(schema);
            fk.setTableName(tableName);
            String name = row[0];
            fk.setName(name);
            fk.setColumns(this.loadIndexColumns(connection, row[1]));
            String refConstraint = row[2];
            String refTable = this.queryScalarString(connection,
                    "SELECT RDB$RELATION_NAME FROM RDB$RELATION_CONSTRAINTS WHERE RDB$CONSTRAINT_NAME = ?",
                    refConstraint);
            String refIndex = this.queryScalarString(connection,
                    "SELECT RDB$INDEX_NAME FROM RDB$RELATION_CONSTRAINTS WHERE RDB$CONSTRAINT_NAME = ?",
                    refConstraint);
            fk.setReferencedTable(refTable);
            if (StringUtil.isNotBlank(refIndex)) {
                fk.setReferencedColumns(this.loadIndexColumns(connection, refIndex));
            }
            fk.setDeletePolicy(this.normalizeFkPolicy(row[3]));
            fk.setUpdatePolicy(this.normalizeFkPolicy(row[4]));
            fks.add(fk);
        }
        return fks;
    }

    private String normalizeFkPolicy(String rule) {
        if (StringUtil.isBlank(rule) || StringUtil.equalsIgnoreCase(rule, "RESTRICT") || StringUtil.equalsIgnoreCase(rule, "0")) {
            return "NO ACTION";
        }
        if ("1".equals(rule)) {
            return "CASCADE";
        }
        if ("2".equals(rule)) {
            return "SET NULL";
        }
        if ("3".equals(rule)) {
            return "SET DEFAULT";
        }
        return rule.trim().toUpperCase(Locale.ROOT);
    }
    private List<FirebirdTrigger> loadTriggers(Connection connection, String schema, String tableName) throws Exception {
        List<FirebirdTrigger> triggers = new ArrayList<>();
        String sql = """
                SELECT RDB$TRIGGER_NAME AS T_NAME,
                       RDB$RELATION_NAME AS T_TABLE,
                       RDB$TRIGGER_TYPE AS T_TYPE,
                       RDB$TRIGGER_INACTIVE AS T_INACTIVE,
                       RDB$TRIGGER_SEQUENCE AS T_SEQ,
                       RDB$TRIGGER_SOURCE AS T_SOURCE
                FROM RDB$TRIGGERS
                WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0
                  AND RDB$TRIGGER_NAME NOT LIKE 'CHECK_%'
                """;
        if (StringUtil.isNotBlank(tableName)) {
            sql += " AND RDB$RELATION_NAME = ?";
        }
        sql += " ORDER BY RDB$TRIGGER_SEQUENCE, RDB$TRIGGER_NAME";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            if (StringUtil.isNotBlank(tableName)) {
                statement.setString(1, tableName);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdTrigger trigger = new FirebirdTrigger();
                    trigger.setSchema(schema);
                    trigger.setTableName(getString(rs, "T_TABLE"));
                    trigger.setName(getString(rs, "T_NAME"));
                    int type = rs.getInt("T_TYPE");
                    trigger.setPolicy(triggerTiming(type), triggerEvent(type));
                    trigger.initEnabled(rs.getInt("T_INACTIVE") != 1);
                    String source = getString(rs, "T_SOURCE");
                    trigger.setDefinition(source);
                    trigger.setCreateDefinition("CREATE OR ALTER TRIGGER " + DBUtil.wrap(trigger.getName(), getDialect()) + " FOR "
                            + DBUtil.wrap(trigger.getTableName(), getDialect()) + " " + (trigger.isEnabled() ? "ACTIVE" : "INACTIVE")
                            + " " + trigger.getPolicy() + " POSITION 0 " + source);
                    triggers.add(trigger);
                }
            }
        }
        return triggers;
    }

    private static String triggerTiming(int type) {
        return switch (type) {
            case 1, 3, 5 -> "BEFORE";
            case 2, 4, 6 -> "AFTER";
            default -> type % 2 == 1 ? "BEFORE" : "AFTER";
        };
    }

    private static String triggerEvent(int type) {
        return switch (type) {
            case 1, 2 -> "INSERT";
            case 3, 4 -> "UPDATE";
            case 5, 6 -> "DELETE";
            default -> type <= 6 ? "INSERT" : "UPDATE";
        };
    }

    // ===== 表 =====

    @Override
    public FirebirdTable selectTable(DBTableSelectParam entry) {
        String schema = entry.getSchema();
        String tableName = entry.getTableName();
        try {
            Connection connection = this.connection(null, schema);
            String exists = this.queryScalarString(connection,
                    "SELECT RDB$RELATION_NAME FROM RDB$RELATIONS WHERE RDB$RELATION_NAME = ? AND RDB$VIEW_BLR IS NULL", tableName);
            if (StringUtil.isBlank(exists)) {
                return null;
            }
            FirebirdTable table = new FirebirdTable();
            table.setSchema(schema);
            table.setName(tableName);
            table.setComment(this.loadTableComment(connection, tableName));
            table.setDefinition(this.buildTableDdl(connection, schema, tableName, tableName));
            table.setCreateDefinition(table.getDefinition());
            return table;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<FirebirdTable> selectTables(DBTableSelectParam entry) {
        String schema = entry.getSchema();
        String tableNameFilter = entry.getTableName();
        List<FirebirdTable> tables = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT RDB$RELATION_NAME AS T_NAME,
                       CAST(RDB$DESCRIPTION AS VARCHAR(8000)) AS T_COMMENT
                FROM RDB$RELATIONS
                WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NULL
                """);
        if (StringUtil.isNotBlank(tableNameFilter)) {
            sql.append(" AND RDB$RELATION_NAME = ?");
        }
        sql.append(" ORDER BY RDB$RELATION_NAME");
        try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql.toString())) {
            if (StringUtil.isNotBlank(tableNameFilter)) {
                statement.setString(1, tableNameFilter);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdTable table = new FirebirdTable();
                    table.setSchema(schema);
                    table.setName(getString(rs, "T_NAME"));
                    String comment = getString(rs, "T_COMMENT");
                    if (StringUtil.isNotBlank(comment)) {
                        table.setComment(comment);
                    }
                    tables.add(table);
                }
            }
            if (entry.isFull()) {
                Connection connection = this.connection(null, schema);
                for (FirebirdTable table : tables) {
                    table.setDefinition(this.buildTableDdl(connection, schema, table.getName(), table.getName()));
                    table.setCreateDefinition(table.getDefinition());
                }
            }
            DBName.sortItems(tables);
            return tables;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createTable(DBTableCreateParam<?> param) {
        Connection connection = null;
        try {
            String schema = param.schema();
            connection = this.connection(null, schema);
            Statement statement = connection.createStatement();
            List<String> sqlList = DBTableCreateSqlGenerator.generateSql(param, FirebirdTableCreateSqlGenerator.class);
            connection.setAutoCommit(false);
            for (String sqlStr : sqlList) {
                if (StringUtil.isBlank(sqlStr)) {
                    continue;
                }
                this.printSql(sqlStr);
                statement.executeUpdate(sqlStr);
            }
            connection.commit();
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Firebird create table error", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void alertTable(DBTableAlertParam<?> param) {
        Connection connection = null;
        Map<String, String[]> indexBackup = ShellDdlHelper.captureDroppedIndexDefinitions(this, param.getIndexes());
        Map<String, String[]> fkBackup = ShellDdlHelper.captureDroppedForeignKeys(param.getForeignKeys(), getDialect(),
                param.getDbName(), param.getSchema(), param.tableName());
        try {
            List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, FirebirdTableAlertSqlGenerator.class);
            if (CollectionUtil.isEmpty(sqlList)) {
                return;
            }
            connection = this.connection(null, param.getSchema());
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : sqlList) {
                    if (StringUtil.isBlank(sql)) {
                        continue;
                    }
                    this.printSql(sql);
                    statement.executeUpdate(sql);
                }
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Firebird alert table error", ex);
            DBUtil.rollback(connection);
            ShellDdlHelper.restoreIndexes(this, indexBackup, ex);
            ShellDdlHelper.restoreForeignKeys(this, fkBackup, ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public void renameTable(DBRenameParam entry) {
        String schema = entry.getSchema();
        String oldName = entry.getName();
        String newName = entry.getNewName();
        Connection connection = null;
        try {
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            String ddl = this.buildTableDdl(connection, schema, oldName, newName);
            List<FirebirdTrigger> triggers = this.loadTriggers(connection, schema, oldName);
            List<FirebirdColumn> columns = this.loadColumns(connection, schema, oldName);
            try (Statement statement = connection.createStatement()) {
                for (String sql : ddl.split(";\\s*\\n")) {
                    String s = sql.trim();
                    if (!s.isEmpty()) {
                        this.printSql(s);
                        statement.executeUpdate(s);
                    }
                }
                connection.commit();
                String columnList = String.join(", ", columns.stream().map(c -> DBUtil.wrap(c.getName(), getDialect())).toList());
                statement.executeUpdate("INSERT INTO " + DBUtil.wrap(newName, getDialect()) + " (" + columnList
                        + ") SELECT " + columnList + " FROM " + DBUtil.wrap(oldName, getDialect()));
                connection.commit();
                for (FirebirdTrigger trigger : triggers) {
                    String newTriggerName = ShellFirebirdHelper.shorten(trigger.getName() + "_" + newName, 63);
                    String source = trigger.getDefinition();
                    String sql = "CREATE OR ALTER TRIGGER " + DBUtil.wrap(newTriggerName, getDialect()) + " FOR "
                            + DBUtil.wrap(newName, getDialect()) + " " + (trigger.isEnabled() ? "ACTIVE" : "INACTIVE") + " "
                            + trigger.getPolicy() + " POSITION 0 " + source;
                    statement.executeUpdate(sql);
                }
                statement.executeUpdate("DROP TABLE " + DBUtil.wrap(oldName, getDialect()));
            }
            connection.commit();
        } catch (Exception ex) {
            JulLog.error("Firebird rename table error", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    private String buildTableDdl(Connection connection, String schema, String tableName, String ddlTableName) throws Exception {
        List<FirebirdColumn> columns = this.loadColumns(connection, schema, tableName);
        StringBuilder ddl = new StringBuilder();
        ddl.append("CREATE TABLE ").append(DBUtil.wrap(ddlTableName, this.getDialect())).append(" (\n");
        List<String> pkColumns = this.loadPrimaryKeyColumns(connection, tableName);
        List<String> parts = new ArrayList<>();
        for (FirebirdColumn column : columns) {
            String col = "    " + ShellFirebirdHelper.columnDefinition(column);
            parts.add(col);
        }
        boolean renamed = !StringUtil.equalsIgnoreCase(tableName, ddlTableName);
        if (!pkColumns.isEmpty()) {
            String pkName = this.queryScalarString(connection,
                    "SELECT RDB$CONSTRAINT_NAME FROM RDB$RELATION_CONSTRAINTS WHERE RDB$RELATION_NAME = ? AND RDB$CONSTRAINT_TYPE = 'PRIMARY KEY'",
                    tableName);
            StringBuilder pk = new StringBuilder("    ");
            if (StringUtil.isNotBlank(pkName)) {
                pk.append("CONSTRAINT ").append(DBUtil.wrap(this.constraintName(pkName, tableName, ddlTableName), this.getDialect())).append(" ");
            }
            pk.append("PRIMARY KEY (")
                    .append(String.join(", ", pkColumns.stream().map(c -> DBUtil.wrap(c, this.getDialect())).toList()))
                    .append(")");
            parts.add(pk.toString());
        }
        List<String[]> uniqueConstraints = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT RDB$CONSTRAINT_NAME AS CN, RDB$INDEX_NAME AS INX FROM RDB$RELATION_CONSTRAINTS WHERE RDB$RELATION_NAME = ? AND RDB$CONSTRAINT_TYPE = 'UNIQUE' ORDER BY RDB$CONSTRAINT_NAME")) {
            ps.setString(1, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    uniqueConstraints.add(new String[]{getString(rs, "CN"), getString(rs, "INX")});
                }
            }
        }
        for (String[] unique : uniqueConstraints) {
            String cn = unique[0];
            List<String> cols = this.loadIndexColumns(connection, unique[1]);
            if (cols.isEmpty()) {
                continue;
            }
            parts.add("    CONSTRAINT " + DBUtil.wrap(this.constraintName(cn, tableName, ddlTableName), getDialect())
                    + " UNIQUE (" + String.join(", ", cols.stream().map(c -> DBUtil.wrap(c, this.getDialect())).toList()) + ")");
        }
        for (FirebirdCheck check : this.loadChecks(connection, schema, tableName)) {
            parts.add("    CONSTRAINT " + DBUtil.wrap(this.constraintName(check.getName(), tableName, ddlTableName), getDialect()) + " CHECK (" + check.getClause() + ")");
        }
        for (FirebirdForeignKey fk : this.loadForeignKeys(connection, schema, tableName)) {
            StringBuilder fkSql = new StringBuilder("    CONSTRAINT ").append(DBUtil.wrap(this.constraintName(fk.getName(), tableName, ddlTableName), getDialect()))
                    .append(" FOREIGN KEY (")
                    .append(String.join(", ", fk.getColumns().stream().map(c -> DBUtil.wrap(c, getDialect())).toList()))
                    .append(") REFERENCES ").append(DBUtil.wrap(StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName) ? ddlTableName : fk.getReferencedTable(), getDialect())).append(" (")
                    .append(String.join(", ", fk.getReferencedColumns().stream().map(c -> DBUtil.wrap(c, getDialect())).toList()))
                    .append(")");
            if (StringUtil.isNotBlank(fk.getDeletePolicy()) && !StringUtil.equalsIgnoreCase(fk.getDeletePolicy(), "NO ACTION")) {
                fkSql.append(" ON DELETE ").append(fk.getDeletePolicy());
            }
            if (StringUtil.isNotBlank(fk.getUpdatePolicy()) && !StringUtil.equalsIgnoreCase(fk.getUpdatePolicy(), "NO ACTION")) {
                fkSql.append(" ON UPDATE ").append(fk.getUpdatePolicy());
            }
            parts.add(fkSql.toString());
        }
        ddl.append(String.join(",\n", parts)).append("\n)");
        String tableComment = this.loadTableComment(connection, tableName);
        if (StringUtil.isNotBlank(tableComment)) {
            ddl.append(";\nCOMMENT ON TABLE ").append(DBUtil.wrap(ddlTableName, getDialect())).append(" IS ")
                    .append(ShellFirebirdHelper.sqlLiteral(tableComment));
        }
        for (FirebirdColumn column : columns) {
            if (StringUtil.isNotBlank(column.getComment())) {
                ddl.append(";\nCOMMENT ON COLUMN ").append(DBUtil.wrap(ddlTableName, getDialect())).append(".")
                        .append(DBUtil.wrap(column.getName(), getDialect())).append(" IS ")
                        .append(ShellFirebirdHelper.sqlLiteral(column.getComment()));
            }
        }
        for (FirebirdIndex index : this.loadIndexes(connection, schema, tableName)) {
            if (renamed) {
                String newIndexName = ShellFirebirdHelper.shorten(index.getName() + "_" + ddlTableName, 63);
                ddl.append(";\n").append(this.indexCreateSql(newIndexName, ddlTableName, index));
            } else {
                ddl.append(";\n").append(index.getDefinition());
            }
        }
        return ddl.toString();
    }

    private String constraintName(String name, String oldTable, String newTable) {
        if (StringUtil.isBlank(name) || StringUtil.equalsIgnoreCase(oldTable, newTable)) {
            return name;
        }
        return ShellFirebirdHelper.shorten(name + "_" + newTable, 63);
    }

    private String indexCreateSql(String indexName, String tableName, FirebirdIndex index) {
        StringBuilder def = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            def.append("UNIQUE ");
        }
        def.append(StringUtil.equalsIgnoreCase(index.getMethod(), "DESC") ? "DESCENDING " : "ASCENDING ");
        def.append("INDEX ").append(DBUtil.wrap(indexName, getDialect())).append(" ON ")
                .append(DBUtil.wrap(tableName, getDialect())).append(" (");
        def.append(String.join(", ", index.getColumns().stream().map(c -> DBUtil.wrap(c.getColumnName(), getDialect())).toList()));
        return def.append(")").toString();
    }

    @Override
    public String cloneTable(DBCloneParam entry) {
        String schema = entry.getSchema();
        Connection connection = null;
        try {
            connection = this.connection(null, schema);
            connection.setAutoCommit(false);
            String ddl = this.buildTableDdl(connection, schema, entry.getName(), entry.getNewName());
            try (Statement statement = connection.createStatement()) {
                for (String sql : ddl.split(";\\s*\n")) {
                    String s = sql.trim();
                    if (!s.isEmpty()) {
                        this.printSql(s);
                        statement.executeUpdate(s);
                    }
                }
                connection.commit();
                if (entry.isIncludeRecord()) {
                    List<FirebirdColumn> columns = this.loadColumns(connection, schema, entry.getName());
                    String columnList = String.join(", ", columns.stream().map(c -> DBUtil.wrap(c.getName(), getDialect())).toList());
                    statement.executeUpdate("INSERT INTO " + DBUtil.wrap(entry.getNewName(), getDialect()) + " (" + columnList
                            + ") SELECT " + columnList + " FROM " + DBUtil.wrap(entry.getName(), getDialect()));
                }
            }
            connection.commit();
            return entry.getNewName();
        } catch (Exception ex) {
            JulLog.error("Firebird clone table error", ex);
            DBUtil.rollback(connection);
            throw new ShellException(ex);
        }
    }

    @Override
    public void clearTable(DBTable object) {
        this.executeSqlSimple(object.getDbName(), object.getSchema(),
                "DELETE FROM " + DBUtil.wrap(object.getName(), this.getDialect()));
    }

    @Override
    public void truncateTable(DBTable object) {
        try {
            Connection connection = this.connection(null, object.getSchema());
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM " + DBUtil.wrap(object.getName(), this.getDialect()));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropTable(DBTable object) {
        this.executeSqlSimple(object.getDbName(), object.getSchema(),
                "DROP TABLE " + DBUtil.wrap(object.getName(), this.getDialect()));
    }

    @Override
    public String showCreateTable(DBTable table) {
        try {
            return this.buildTableDdl(this.connection(null, table.getSchema()), table.getSchema(), table.getName(), table.getName());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public int tableSize(String database, String schema) {
        return 0;
    }

    // ===== 视图 =====

    @Override
    public FirebirdView selectView(DBViewSelectParam entry) {
        String schema = entry.getSchema();
        String viewName = entry.getViewName();
        try {
            Connection connection = this.connection(null, schema);
            FirebirdView view = new FirebirdView();
            view.setSchema(schema);
            view.setName(viewName);
            String source = this.loadViewSource(connection, viewName);
            view.setDefinition(source);
            view.setCreateDefinition(this.buildViewDdl(connection, viewName));
            view.setComment(this.loadTableComment(connection, viewName));
            // 与列表加载共用同一可更新判定，避免树节点 updatable 恒为 false 而隐藏新增/保存按钮
            view.setUpdatable(ShellFirebirdHelper.isViewSourceUpdatable(source));
            return view;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private String buildViewDdl(Connection connection, String viewName) throws Exception {
        String source = this.loadViewSource(connection, viewName);
        String comment = this.loadTableComment(connection, viewName);
        String ddl = "CREATE OR ALTER VIEW " + DBUtil.wrap(viewName, this.getDialect()) + " AS\n" + source;
        if (StringUtil.isNotBlank(comment)) {
            ddl += ";\nCOMMENT ON VIEW " + DBUtil.wrap(viewName, this.getDialect()) + " IS " + ShellFirebirdHelper.sqlLiteral(comment);
        }
        return ddl;
    }

    @Override
    public List<FirebirdView> selectViews(DBViewSelectParam entry) {
        String schema = entry.getSchema();
        String viewNameFilter = entry.getViewName();
        List<FirebirdView> views = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT RDB$RELATION_NAME AS V_NAME,
                       RDB$VIEW_SOURCE AS V_SOURCE,
                       CAST(RDB$DESCRIPTION AS VARCHAR(8000)) AS V_COMMENT
                FROM RDB$RELATIONS
                WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NOT NULL
                """);
        if (StringUtil.isNotBlank(viewNameFilter)) {
            sql.append(" AND RDB$RELATION_NAME = ?");
        }
        sql.append(" ORDER BY RDB$RELATION_NAME");
        try (PreparedStatement statement = this.connection(null, schema).prepareStatement(sql.toString())) {
            if (StringUtil.isNotBlank(viewNameFilter)) {
                statement.setString(1, viewNameFilter);
            }
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdView view = new FirebirdView();
                    view.setSchema(schema);
                    String name = getString(rs, "V_NAME");
                    view.setName(name);
                    String source = getString(rs, "V_SOURCE");
                    view.setDefinition(source);
                    view.setUpdatable(ShellFirebirdHelper.isViewSourceUpdatable(source));
                    String comment = getString(rs, "V_COMMENT");
                    if (StringUtil.isNotBlank(comment)) {
                        view.setComment(comment);
                    }
                    String ddl = "CREATE OR ALTER VIEW " + DBUtil.wrap(name, getDialect()) + " AS\n" + source;
                    if (StringUtil.isNotBlank(comment)) {
                        ddl += ";\nCOMMENT ON VIEW " + DBUtil.wrap(name, getDialect()) + " IS " + ShellFirebirdHelper.sqlLiteral(comment);
                    }
                    view.setCreateDefinition(ddl);
                    views.add(view);
                }
            }
            DBName.sortItems(views);
            return views;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<FirebirdColumn> viewColumns(DBColumnSelectParam param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            List<FirebirdColumn> columns = this.loadColumns(connection, param.getSchema(), param.getTableName());
            this.fillViewPrimaryKeys(connection, param.getTableName(), columns);
            return columns;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private void fillViewPrimaryKeys(Connection connection, String viewName, List<FirebirdColumn> columns) {
        try {
            String sql = """
                    SELECT TRIM(VF.RDB$FIELD_NAME) AS VIEW_FIELD,
                           TRIM(VF.RDB$BASE_FIELD) AS BASE_FIELD,
                           TRIM(VR.RDB$RELATION_NAME) AS BASE_RELATION
                    FROM RDB$RELATION_FIELDS VF
                    JOIN RDB$VIEW_RELATIONS VR
                      ON VR.RDB$VIEW_NAME = VF.RDB$RELATION_NAME
                     AND VR.RDB$VIEW_CONTEXT = VF.RDB$VIEW_CONTEXT
                    WHERE VF.RDB$RELATION_NAME = ?
                      AND COALESCE(VF.RDB$UPDATE_FLAG, 0) = 1
                      AND VF.RDB$BASE_FIELD IS NOT NULL
                    """;
            Map<String, String> fieldMap = new HashMap<>();
            String baseRelation = null;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, viewName);
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        String relation = getString(rs, "BASE_RELATION");
                        if (StringUtil.isBlank(relation)) {
                            continue;
                        }
                        if (baseRelation == null) {
                            baseRelation = relation;
                        } else if (!StringUtil.equalsIgnoreCase(baseRelation, relation)) {
                            return;
                        }
                        String viewField = getString(rs, "VIEW_FIELD");
                        String baseField = getString(rs, "BASE_FIELD");
                        if (StringUtil.isNotBlank(viewField) && StringUtil.isNotBlank(baseField)) {
                            fieldMap.put(viewField.toUpperCase(Locale.ROOT), baseField.toUpperCase(Locale.ROOT));
                        }
                    }
                }
            }
            if (baseRelation == null || fieldMap.isEmpty()) {
                return;
            }
            List<String> pkColumns = this.loadPrimaryKeyColumns(connection, baseRelation);
            if (pkColumns.isEmpty()) {
                return;
            }
            for (FirebirdColumn column : columns) {
                String baseField = fieldMap.get(column.getName().toUpperCase(Locale.ROOT));
                if (baseField != null && pkColumns.contains(baseField)) {
                    column.parseKey("PRI");
                }
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to load Firebird view primary keys", ex);
        }
    }

    @Override
    public List<FirebirdRecord> viewRecords(DBRecordSelectParam<?, ?> param) {
        return this.selectRecords(param);
    }

    @Override
    public boolean existView(DBView object) {
        try {
            String name = this.queryScalarString(this.connection(null, object.getSchema()),
                    "SELECT RDB$RELATION_NAME FROM RDB$RELATIONS WHERE RDB$RELATION_NAME = ? AND RDB$VIEW_BLR IS NOT NULL",
                    object.getName());
            return StringUtil.isNotBlank(name);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createView(DBViewCreateParam<?> param) {
        List<String> sqlList = DBViewCreateSqlGenerator.generateSql(param, FirebirdViewCreateSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void alertView(DBViewAlertParam<?> param) {
        List<String> sqlList = DBViewAlertSqlGenerator.generateSql(param, FirebirdViewAlertSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void executeSqlList(String database, String schema, List<String> sqlList) {
        if (CollectionUtil.isEmpty(sqlList)) {
            return;
        }
        Connection connection = null;
        try {
            connection = this.connection(database, schema);
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : sqlList) {
                    if (StringUtil.isBlank(sql)) {
                        continue;
                    }
                    this.printSql(sql);
                    statement.executeUpdate(sql);
                }
            }
            connection.commit();
        } catch (Exception ex) {
            this.safeRollback(connection);
            throw new ShellException(ex);
        }
    }

    private void safeRollback(Connection connection) {
        try {
            if (connection != null) {
                connection.rollback();
            }
        } catch (Exception ex) {
            JulLog.warn("Firebird rollback error", ex);
        }
    }

    @Override
    public void renameView(DBRenameParam entry) {
        try {
            Connection connection = this.connection(null, entry.getSchema());
            String source = this.loadViewSource(connection, entry.getName());
            String ddl = "CREATE OR ALTER VIEW " + DBUtil.wrap(entry.getNewName(), getDialect()) + " AS\n" + source;
            String comment = this.loadTableComment(connection, entry.getName());
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(
                    ddl,
                    "DROP VIEW " + DBUtil.wrap(entry.getName(), getDialect())));
            if (StringUtil.isNotBlank(comment)) {
                this.executeSqlSimple(entry.getDbName(), entry.getSchema(),
                        "COMMENT ON VIEW " + DBUtil.wrap(entry.getNewName(), getDialect()) + " IS "
                                + ShellFirebirdHelper.sqlLiteral(comment));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneView(DBCloneParam entry) {
        try {
            Connection connection = this.connection(null, entry.getSchema());
            String source = this.loadViewSource(connection, entry.getName());
            String comment = this.loadTableComment(connection, entry.getName());
            List<String> sqls = new ArrayList<>();
            sqls.add("CREATE OR ALTER VIEW " + DBUtil.wrap(entry.getNewName(), getDialect()) + " AS\n" + source);
            if (StringUtil.isNotBlank(comment)) {
                sqls.add("COMMENT ON VIEW " + DBUtil.wrap(entry.getNewName(), getDialect()) + " IS "
                        + ShellFirebirdHelper.sqlLiteral(comment));
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), sqls);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropView(DBView view) {
        this.executeSqlSimple(view.getDbName(), view.getSchema(),
                "DROP VIEW " + DBUtil.wrap(view.getName(), this.getDialect()));
    }

    @Override
    public String showCreateView(DBView view) {
        try {
            return this.buildViewDdl(this.connection(null, view.getSchema()), view.getName());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public int viewSize(String database, String schema) {
        return 0;
    }

    // ===== 列 =====

    @Override
    public List<FirebirdColumn> selectColumns(DBColumnSelectParam param) {
        try {
            return this.loadColumns(this.connection(null, param.getSchema()), param.getSchema(), param.getTableName());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== 约束 =====

    @Override
    public List<FirebirdCheck> selectChecks(DBCheckSelectParam param) {
        try {
            List<FirebirdCheck> checks = this.loadChecks(this.connection(null, param.getSchema()), param.getSchema(), param.getTableName());
            DBName.sortItems(checks);
            return checks;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<String> selectForeignKeyTables(String database, String schema) {
        List<String> list = new ArrayList<>();
        String sql = """
                SELECT DISTINCT C.RDB$RELATION_NAME FROM RDB$RELATION_CONSTRAINTS C
                JOIN RDB$REF_CONSTRAINTS R ON C.RDB$CONSTRAINT_NAME = R.RDB$CONSTRAINT_NAME
                JOIN RDB$RELATION_CONSTRAINTS RC ON R.RDB$CONST_NAME_UQ = RC.RDB$CONSTRAINT_NAME
                WHERE C.RDB$CONSTRAINT_TYPE = 'FOREIGN KEY'
                """;
        try (Statement statement = this.connection(null, schema).createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                list.add(getString(rs, "RDB$RELATION_NAME"));
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return list;
    }

    @Override
    public List<FirebirdForeignKey> selectForeignKeys(DBForeignKeySelectParam param) {
        try {
            List<FirebirdForeignKey> fks = this.loadForeignKeys(this.connection(null, param.getSchema()), param.getSchema(), param.getTableName());
            DBName.sortItems(fks);
            return fks;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public List<String> selectPrimaryKeys(DBTable object) {
        try {
            return this.loadPrimaryKeyColumns(this.connection(null, object.getSchema()), object.getName());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    public List<String> selectConstraintIndexNames(String database, String schema, String tableName) {
        List<String> names = new ArrayList<>();
        try (PreparedStatement statement = this.connection(null, schema).prepareStatement(
                "SELECT RDB$INDEX_NAME FROM RDB$RELATION_CONSTRAINTS WHERE RDB$RELATION_NAME = ?")) {
            statement.setString(1, tableName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    names.add(getString(rs, "RDB$INDEX_NAME"));
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return names;
    }

    // ===== 索引 =====

    @Override
    public List<FirebirdIndex> selectIndexes(DBIndexSelectParam param) {
        try {
            List<FirebirdIndex> list = new ArrayList<>();
            Connection connection = this.connection(null, param.getSchema());
            if (StringUtil.isNotBlank(param.getIndexName())) {
                String tableName = this.queryScalarString(connection,
                        "SELECT RDB$RELATION_NAME FROM RDB$INDICES WHERE RDB$INDEX_NAME = ?", param.getIndexName());
                if (StringUtil.isNotBlank(tableName)) {
                    for (FirebirdIndex index : this.loadIndexes(connection, param.getSchema(), tableName)) {
                        if (StringUtil.equalsIgnoreCase(index.getName(), param.getIndexName())) {
                            list.add(index);
                        }
                    }
                }
            } else if (StringUtil.isNotBlank(param.getTableName())) {
                list = this.loadIndexes(connection, param.getSchema(), param.getTableName());
            } else {
                List<String> tableNames = new ArrayList<>();
                try (Statement statement = connection.createStatement();
                     ResultSet rs = statement.executeQuery(
                             "SELECT DISTINCT RDB$RELATION_NAME FROM RDB$INDICES WHERE COALESCE(RDB$SYSTEM_FLAG,0)=0")) {
                    while (rs.next()) {
                        tableNames.add(getString(rs, "RDB$RELATION_NAME"));
                    }
                }
                for (String table : tableNames) {
                    list.addAll(this.loadIndexes(connection, param.getSchema(), table));
                }
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public String selectIndexDefinition(DBIndex object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        DBIndexSelectParam param = new DBIndexSelectParam(object.getDbName(), object.getSchema(), null);
        param.setTableName(object.getTableName());
        param.setIndexName(object.getName());
        for (FirebirdIndex index : this.selectIndexes(param)) {
            if (StringUtil.equalsIgnoreCase(index.getName(), object.getName())) {
                return index.getDefinition();
            }
        }
        return object.getDefinition();
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.executeSqlSimple(index.getDbName(), index.getSchema(),
                "DROP INDEX " + DBUtil.wrap(index.getName(), this.getDialect()));
    }

    @Override
    public void dropSequence(DBSequence sequence) {
        this.executeSqlSimple(sequence.getDbName(), sequence.getSchema(),
                "DROP SEQUENCE " + DBUtil.wrap(sequence.getName(), this.getDialect()));
    }

    @Override
    public void dropFunction(DBFunction function) {
        this.executeSqlSimple(function.getDbName(), function.getSchema(),
                "DROP FUNCTION " + DBUtil.wrap(function.getName(), this.getDialect()));
    }

    @Override
    public void dropProcedure(DBProcedure procedure) {
        this.executeSqlSimple(procedure.getDbName(), procedure.getSchema(),
                "DROP PROCEDURE " + DBUtil.wrap(procedure.getName(), this.getDialect()));
    }
    @Override
    public void executeIndexSql(String database, String schema, List<String> sqlList) {
        this.executeSqlList(database, schema, sqlList);
    }

    // ===== 触发器 =====

    @Override
    public DBObjects<FirebirdTrigger> selectTriggers(DBTriggerSelectParam param) {
        try {
            List<FirebirdTrigger> triggers = this.loadTriggers(this.connection(null, param.getSchema()), param.getSchema(), param.getTableName());
            if (StringUtil.isNotBlank(param.getTriggerName())) {
                triggers.removeIf(t -> !StringUtil.equalsIgnoreCase(t.getName(), param.getTriggerName()));
            }
            DBObjects<FirebirdTrigger> objects = new DBObjects<>(triggers);
            DBName.sortItems(objects);
            return objects;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.executeSqlSimple(null, trigger.getSchema(),
                "DROP TRIGGER " + DBUtil.wrap(trigger.getName(), this.getDialect()));
    }

    @Override
    public String showCreateTrigger(DBTrigger trigger) {
        FirebirdTrigger source;
        if (trigger instanceof FirebirdTrigger ft) {
            source = ft;
        } else {
            DBObjects<FirebirdTrigger> triggers = this.selectTriggers(new DBTriggerSelectParam(
                    trigger.getDbName(), trigger.getSchema(), trigger.getName()));
            source = triggers.stream()
                    .filter(t -> StringUtil.equalsIgnoreCase(t.getName(), trigger.getName()))
                    .findFirst().orElse(null);
        }
        if (source == null) {
            throw new ShellException("Trigger not found: " + trigger.getName());
        }
        return "CREATE OR ALTER TRIGGER " + DBUtil.wrap(source.getName(), this.getDialect()) + " FOR "
                + DBUtil.wrap(source.getTableName(), this.getDialect()) + " "
                + (source.isEnabled() ? "ACTIVE" : "INACTIVE") + " " + source.getPolicy() + " POSITION 0\n"
                + source.getDefinition();
    }

    // ===== 类型 =====

    private static final String DOMAIN_COLUMNS = """
            F.RDB$FIELD_NAME AS FIELD_NAME,
            F.RDB$FIELD_TYPE AS FIELD_TYPE,
            F.RDB$FIELD_SUB_TYPE AS FIELD_SUB_TYPE,
            F.RDB$FIELD_LENGTH AS FIELD_LENGTH,
            F.RDB$CHARACTER_LENGTH AS CHAR_LEN,
            F.RDB$FIELD_PRECISION AS FIELD_PRECISION,
            F.RDB$FIELD_SCALE AS FIELD_SCALE,
            F.RDB$NULL_FLAG AS NULL_FLAG,
            CAST(F.RDB$DEFAULT_SOURCE AS VARCHAR(2000)) AS DEFAULT_SOURCE,
            CAST(F.RDB$VALIDATION_SOURCE AS VARCHAR(4000)) AS VALIDATION_SOURCE,
            F.RDB$CHARACTER_SET_ID AS CHARACTER_SET_ID,
            F.RDB$COLLATION_ID AS COLLATION_ID,
            CS.RDB$CHARACTER_SET_NAME AS CHARSET_NAME,
            CL.RDB$COLLATION_NAME AS COLLATION_NAME
            """;

    private static final String DOMAIN_FROM = """
            FROM RDB$FIELDS F
            LEFT JOIN RDB$CHARACTER_SETS CS ON CS.RDB$CHARACTER_SET_ID = F.RDB$CHARACTER_SET_ID
            LEFT JOIN RDB$COLLATIONS CL ON CL.RDB$COLLATION_ID = F.RDB$COLLATION_ID
                AND CL.RDB$CHARACTER_SET_ID = F.RDB$CHARACTER_SET_ID
            """;

    private static final String DOMAIN_FILTER = """
            COALESCE(F.RDB$SYSTEM_FLAG,0)=0
            AND F.RDB$FIELD_NAME NOT STARTING WITH 'RDB$'
            """;

    @Override
    public List<FirebirdTypeDefinition> selectTypes(DBTypeSelectParam param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            String sql = "SELECT " + DOMAIN_COLUMNS + DOMAIN_FROM
                    + " WHERE " + DOMAIN_FILTER + " ORDER BY F.RDB$FIELD_NAME";
            this.printSql(sql);
            List<FirebirdTypeDefinition> types = new ArrayList<>();
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String name = getString(rs, "FIELD_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    FirebirdTypeDefinition type = new FirebirdTypeDefinition();
                    type.setDbName(param.getDbName());
                    type.setSchema(param.getSchema());
                    type.setName(name);
                    type.setObjectType("DOMAIN");
                    type.setCreateDefinition(this.buildDomainDdl(name, rs));
                    types.add(type);
                }
            }
            String typeName = param.getTypeName();
            if (StringUtil.isNotBlank(typeName)) {
                types = types.stream()
                        .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), typeName))
                        .toList();
            }
            return types;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existType(DBType object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return false;
        }
        try {
            Connection connection = this.connection(null, object.getSchema());
            String sql = "SELECT 1 FROM RDB$FIELDS F WHERE F.RDB$FIELD_NAME = ? AND " + DOMAIN_FILTER;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, object.getName());
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void dropType(DBType definition) {
        String sql = "DROP DOMAIN " + DBUtil.wrap(definition.getName(), this.getDialect());
        this.executeTypeSql(null, definition.getSchema(), List.of(sql));
    }

    @Override
    public String showCreateType(DBType object) {
        if (object == null || StringUtil.isBlank(object.getName())) {
            return null;
        }
        try {
            Connection connection = this.connection(null, object.getSchema());
            String sql = "SELECT " + DOMAIN_COLUMNS + DOMAIN_FROM
                    + " WHERE F.RDB$FIELD_NAME = ? AND " + DOMAIN_FILTER;
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, object.getName());
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        return this.buildDomainDdl(getString(rs, "FIELD_NAME"), rs);
                    }
                }
            }
            return null;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private String buildDomainDdl(String name, ResultSet rs) throws SQLException {
        StringBuilder ddl = new StringBuilder("CREATE DOMAIN ")
                .append(DBUtil.wrap(name, this.getDialect()))
                .append(" AS ").append(ShellFirebirdHelper.typeName(rs));
        int fieldType = rs.getInt("FIELD_TYPE");
        if (ShellFirebirdHelper.isCharacterType(fieldType)) {
            String charsetName = getString(rs, "CHARSET_NAME");
            if (StringUtil.isNotBlank(charsetName)) {
                ddl.append(" CHARACTER SET ").append(charsetName);
            }
            Object collationId = rs.getObject("COLLATION_ID");
            String collationName = getString(rs, "COLLATION_NAME");
            if (collationId != null && ((Number) collationId).intValue() > 0 && StringUtil.isNotBlank(collationName)) {
                ddl.append(" COLLATE ").append(collationName);
            }
        }
        String defaultSource = getString(rs, "DEFAULT_SOURCE");
        if (StringUtil.isNotBlank(defaultSource)) {
            ddl.append(" ").append(defaultSource.trim());
        }
        Object nullFlag = rs.getObject("NULL_FLAG");
        if (nullFlag != null && ((Number) nullFlag).intValue() == 1) {
            ddl.append(" NOT NULL");
        }
        String validationSource = getString(rs, "VALIDATION_SOURCE");
        if (StringUtil.isNotBlank(validationSource)) {
            ddl.append(" ").append(validationSource.trim());
        }
        return ddl.toString();
    }

    // ===== 序列 =====

    @Override
    public FirebirdSequence selectSequence(DBSequenceSelectParam param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            return this.loadSequence(connection, param.getSchema(), param.getSequenceName());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private FirebirdSequence loadSequence(Connection connection, String schema, String name) throws Exception {
        String sql = """
                SELECT RDB$GENERATOR_NAME AS G_NAME, RDB$INITIAL_VALUE AS G_INIT, RDB$GENERATOR_INCREMENT AS G_INC
                FROM RDB$GENERATORS
                WHERE RDB$GENERATOR_NAME = ? AND COALESCE(RDB$SYSTEM_FLAG,0)=0
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    FirebirdSequence sequence = new FirebirdSequence();
                    sequence.setSchema(schema);
                    sequence.setName(getString(rs, "G_NAME"));
                    Object initial = rs.getObject("G_INIT");
                    if (initial != null) {
                        sequence.setInitialVal(new BigInteger(initial.toString()));
                    }
                    Object increment = rs.getObject("G_INC");
                    if (increment != null) {
                        sequence.setIncrementBy(new BigInteger(increment.toString()));
                    }
                    Long current = this.sequenceCurrentValue(connection, name);
                    if (current != null) {
                        sequence.setCurrentVal(BigInteger.valueOf(current));
                    }
                    sequence.setCreateDefinition(this.buildSequenceDdl(sequence));
                    return sequence;
                }
            }
        }
        return null;
    }

    private Long sequenceCurrentValue(Connection connection, String name) {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT GEN_ID(" + DBUtil.wrap(name, this.getDialect()) + ", 0) FROM RDB$DATABASE")) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read Firebird sequence value: " + name, ex);
        }
        return null;
    }

    private String buildSequenceDdl(FirebirdSequence sequence) {
        StringBuilder ddl = new StringBuilder("CREATE SEQUENCE ").append(DBUtil.wrap(sequence.getName(), getDialect()));
        if (sequence.getInitialVal() != null) {
            ddl.append(" START WITH ").append(sequence.getInitialVal());
        }
        if (sequence.getIncrementBy() != null) {
            ddl.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        return ddl.toString();
    }

    @Override
    public DBObjects<FirebirdSequence> selectSequences(DBSequenceSelectParam param) {
        List<FirebirdSequence> list = new ArrayList<>();
        try {
            Connection connection = this.connection(null, param.getSchema());
            String sql = """
                    SELECT RDB$GENERATOR_NAME FROM RDB$GENERATORS
                    WHERE COALESCE(RDB$SYSTEM_FLAG,0)=0 AND RDB$GENERATOR_NAME NOT LIKE 'RDB$%'
                    ORDER BY RDB$GENERATOR_NAME
                    """;
            List<String> names = new ArrayList<>();
            try (Statement statement = connection.createStatement();
                 ResultSet rs = statement.executeQuery(sql)) {
                while (rs.next()) {
                    String name = getString(rs, "RDB$GENERATOR_NAME");
                    if (StringUtil.isNotBlank(param.getSequenceName()) && !StringUtil.equalsIgnoreCase(name, param.getSequenceName())) {
                        continue;
                    }
                    names.add(name);
                }
            }
            for (String name : names) {
                FirebirdSequence sequence = this.loadSequence(connection, param.getSchema(), name);
                if (sequence != null) {
                    list.add(sequence);
                }
            }
            DBName.sortItems(list);
            return new DBObjects<>(list);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public boolean existAutoIncrement(DBTable object) {
        try {
            List<FirebirdColumn> columns = this.loadColumns(this.connection(null, object.getSchema()), object.getSchema(), object.getName());
            return columns.stream().anyMatch(DBColumn::isAutoIncrement);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void createSequence(DBSequenceCreateParam<?> param) {
        List<String> sqlList = DBSequenceCreateSqlGenerator.generateSql(param, FirebirdSequenceCreateSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void alertSequence(DBSequenceAlertParam<?> param) {
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, FirebirdSequenceAlertSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void renameSequence(DBRenameParam entry) {
        try {
            Connection connection = this.connection(null, entry.getSchema());
            FirebirdSequence old = this.loadSequence(connection, entry.getSchema(), entry.getName());
            if (old == null) {
                throw new ShellException("Sequence not found: " + entry.getName());
            }
            List<String> sqls = new ArrayList<>();
            StringBuilder ddl = new StringBuilder("CREATE SEQUENCE ").append(DBUtil.wrap(entry.getNewName(), getDialect()));
            if (old.getInitialVal() != null) {
                ddl.append(" START WITH ").append(old.getInitialVal());
            }
            if (old.getIncrementBy() != null) {
                ddl.append(" INCREMENT BY ").append(old.getIncrementBy());
            }
            sqls.add(ddl.toString());
            sqls.add("DROP SEQUENCE " + DBUtil.wrap(entry.getName(), getDialect()));
            this.executeSqlList(entry.getDbName(), entry.getSchema(), sqls);
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneSequence(DBCloneParam entry) {
        try {
            Connection connection = this.connection(null, entry.getSchema());
            FirebirdSequence old = this.loadSequence(connection, entry.getSchema(), entry.getName());
            if (old == null) {
                throw new ShellException("Sequence not found: " + entry.getName());
            }
            StringBuilder ddl = new StringBuilder("CREATE SEQUENCE ").append(DBUtil.wrap(entry.getNewName(), getDialect()));
            if (old.getInitialVal() != null) {
                ddl.append(" START WITH ").append(old.getInitialVal());
            }
            if (old.getIncrementBy() != null) {
                ddl.append(" INCREMENT BY ").append(old.getIncrementBy());
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(ddl.toString()));
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateSequence(DBSequence sequence) {
        FirebirdSequence source;
        if (sequence instanceof FirebirdSequence fs) {
            source = fs;
        } else {
            source = this.selectSequence(new DBSequenceSelectParam(
                    sequence.getDbName(), sequence.getSchema(), sequence.getName()));
        }
        if (source == null) {
            throw new ShellException("Sequence not found: " + sequence.getName());
        }
        return this.buildSequenceDdl(source);
    }

    @Override
    public long sequenceSize(String dbName, String schema) {
        return 0;
    }

    // ===== 例程 =====

    @Override
    public FirebirdFunction selectFunction(DBFunctionSelectParam entry) {
        List<FirebirdFunction> functions = this.selectFunctions(entry);
        return functions.stream().filter(f -> StringUtil.equalsIgnoreCase(f.getName(), entry.getFunctionName())).findFirst().orElse(null);
    }

    @Override
    public List<FirebirdFunction> selectFunctions(DBFunctionSelectParam entry) {
        List<FirebirdFunction> list = new ArrayList<>();
        String schema = entry.getSchema();
        try {
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT RDB$FUNCTION_NAME AS R_NAME,
                           RDB$FUNCTION_SOURCE AS R_SOURCE,
                           CAST(RDB$DESCRIPTION AS VARCHAR(8000)) AS R_DESC
                    FROM RDB$FUNCTIONS
                    WHERE COALESCE(RDB$SYSTEM_FLAG,0)=0
                    """;
            if (StringUtil.isNotBlank(entry.getFunctionName())) {
                sql += " AND RDB$FUNCTION_NAME = ?";
            }
            sql += " ORDER BY RDB$FUNCTION_NAME";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (StringUtil.isNotBlank(entry.getFunctionName())) {
                    statement.setString(1, entry.getFunctionName());
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        FirebirdFunction function = new FirebirdFunction();
                        function.setSchema(schema);
                        function.setName(getString(rs, "R_NAME"));
                        String source = getString(rs, "R_SOURCE");
                        function.setDefinition(ShellFirebirdHelper.routineBody(source));
                        String comment = getString(rs, "R_DESC");
                        if (StringUtil.isNotBlank(comment)) {
                            function.setComment(comment);
                        }
                        list.add(function);
                    }
                }
            }
            for (FirebirdFunction function : list) {
                List<FirebirdRoutineParam> params = this.loadFunctionParams(connection, function.getName(), schema);
                function.setParams(params);
                FirebirdRoutineParam returnParam = params.stream().filter(FirebirdRoutineParam::isReturnParam).findFirst().orElse(null);
                if (returnParam != null) {
                    function.setReturnParam(returnParam);
                }
                String createDefinition = this.functionDdl(function, function.getName());
                function.setCreateDefinition(createDefinition);
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private List<FirebirdRoutineParam> loadFunctionParams(Connection connection, String routineName, String schema) throws Exception {
        List<FirebirdRoutineParam> list = new ArrayList<>();
        String sql = """
                SELECT CASE WHEN FA.RDB$ARGUMENT_POSITION = 0 THEN 'RETURN_VALUE' ELSE FA.RDB$ARGUMENT_NAME END AS P_NAME,
                       FA.RDB$ARGUMENT_POSITION AS P_POS,
                       F.RDB$FIELD_TYPE AS F_TYPE, F.RDB$FIELD_SUB_TYPE AS F_SUB,
                       F.RDB$CHARACTER_LENGTH AS F_CLEN, F.RDB$FIELD_PRECISION AS F_PREC, F.RDB$FIELD_SCALE AS F_SCALE
                FROM RDB$FUNCTION_ARGUMENTS FA
                JOIN RDB$FIELDS F ON FA.RDB$FIELD_SOURCE = F.RDB$FIELD_NAME
                WHERE FA.RDB$FUNCTION_NAME = ?
                ORDER BY FA.RDB$ARGUMENT_POSITION
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, routineName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdRoutineParam param = new FirebirdRoutineParam();
                    int position = rs.getInt("P_POS");
                    param.setPosition(position);
                    param.setName(getString(rs, "P_NAME"));
                    param.setMode(position == 0 ? "OUT" : "IN");
                    param.setReturnParam(position == 0);
                    this.fillParamType(param, rs);
                    list.add(param);
                }
            }
        }
        return list;
    }

    private void fillParamType(FirebirdRoutineParam param, ResultSet rs) throws Exception {
        int fieldType = rs.getInt("F_TYPE");
        int subType = rs.getInt("F_SUB");
        int precision = rs.getInt("F_PREC");
        int scale = rs.getInt("F_SCALE");
        int charLength = rs.getInt("F_CLEN");
        String type;
        Integer size = null;
        Integer digits = null;
        switch (fieldType) {
            case 7 -> type = "SMALLINT";
            case 8 -> type = "INTEGER";
            case 16 -> {
                if (scale < 0) {
                    type = subType == 1 ? "NUMERIC" : "DECIMAL";
                    size = precision;
                    digits = -scale;
                } else {
                    type = "BIGINT";
                }
            }
            case 26 -> type = "INT128";
            case 27 -> type = "DOUBLE PRECISION";
            case 10 -> type = "FLOAT";
            case 12 -> type = "DATE";
            case 13 -> type = "TIME";
            case 35 -> type = "TIMESTAMP";
            case 28 -> type = "TIME WITH TIME ZONE";
            case 29 -> type = "TIMESTAMP WITH TIME ZONE";
            case 23 -> type = "BOOLEAN";
            case 24, 25 -> type = "DECFLOAT";
            case 14 -> {
                type = "CHAR";
                size = charLength;
            }
            case 37 -> {
                type = "VARCHAR";
                size = charLength;
            }
            case 261 -> type = subType == 1 ? "BLOB SUB_TYPE TEXT" : "BLOB";
            default -> type = "VARCHAR";
        }
        param.setType(type);
        if (size != null && size > 0) {
            param.setSize(size);
        }
        if (digits != null) {
            param.setDigits(digits);
        }
    }

    @Override
    public FirebirdProcedure selectProcedure(DBProcedureSelectParam param) {
        List<FirebirdProcedure> procedures = this.selectProcedures(param);
        return procedures.stream().filter(p -> StringUtil.equalsIgnoreCase(p.getName(), param.getProcedureName())).findFirst().orElse(null);
    }

    @Override
    public List<FirebirdProcedure> selectProcedures(DBProcedureSelectParam param) {
        List<FirebirdProcedure> list = new ArrayList<>();
        String schema = param.getSchema();
        try {
            Connection connection = this.connection(null, schema);
            String sql = """
                    SELECT RDB$PROCEDURE_NAME AS R_NAME,
                           RDB$PROCEDURE_SOURCE AS R_SOURCE,
                           CAST(RDB$DESCRIPTION AS VARCHAR(8000)) AS R_DESC
                    FROM RDB$PROCEDURES
                    WHERE COALESCE(RDB$SYSTEM_FLAG,0)=0
                    """;
            if (StringUtil.isNotBlank(param.getProcedureName())) {
                sql += " AND RDB$PROCEDURE_NAME = ?";
            }
            sql += " ORDER BY RDB$PROCEDURE_NAME";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (StringUtil.isNotBlank(param.getProcedureName())) {
                    statement.setString(1, param.getProcedureName());
                }
                try (ResultSet rs = statement.executeQuery()) {
                    while (rs.next()) {
                        FirebirdProcedure procedure = new FirebirdProcedure();
                        procedure.setSchema(schema);
                        procedure.setName(getString(rs, "R_NAME"));
                        String source = getString(rs, "R_SOURCE");
                        procedure.setDefinition(ShellFirebirdHelper.routineBody(source));
                        String comment = getString(rs, "R_DESC");
                        if (StringUtil.isNotBlank(comment)) {
                            procedure.setComment(comment);
                        }
                        list.add(procedure);
                    }
                }
            }
            for (FirebirdProcedure procedure : list) {
                procedure.setParams(this.loadProcedureParams(connection, procedure.getName(), schema));
                procedure.setCreateDefinition(this.procedureDdl(procedure, procedure.getName()));
            }
            DBName.sortItems(list);
            return list;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    private List<FirebirdRoutineParam> loadProcedureParams(Connection connection, String procedureName, String schema) throws Exception {
        List<FirebirdRoutineParam> list = new ArrayList<>();
        String sql = """
                SELECT PP.RDB$PARAMETER_NAME AS P_NAME,
                       PP.RDB$PARAMETER_NUMBER AS P_POS,
                       PP.RDB$PARAMETER_TYPE AS P_TYPE,
                       F.RDB$FIELD_TYPE AS F_TYPE, F.RDB$FIELD_SUB_TYPE AS F_SUB,
                       F.RDB$CHARACTER_LENGTH AS F_CLEN, F.RDB$FIELD_PRECISION AS F_PREC, F.RDB$FIELD_SCALE AS F_SCALE
                FROM RDB$PROCEDURE_PARAMETERS PP
                JOIN RDB$FIELDS F ON PP.RDB$FIELD_SOURCE = F.RDB$FIELD_NAME
                WHERE PP.RDB$PROCEDURE_NAME = ?
                ORDER BY PP.RDB$PARAMETER_TYPE, PP.RDB$PARAMETER_NUMBER
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, procedureName);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    FirebirdRoutineParam param = new FirebirdRoutineParam();
                    param.setName(getString(rs, "P_NAME"));
                    param.setPosition(rs.getInt("P_POS"));
                    param.setMode(rs.getInt("P_TYPE") == 1 ? "OUT" : "IN");
                    this.fillParamType(param, rs);
                    list.add(param);
                }
            }
        }
        return list;
    }

    @Override
    public List<FirebirdRoutineParam> listRoutineParam(DBRoutineParamSelectParam entry) throws Exception {
        Connection connection = this.connection(null, entry.getSchema());
        if (StringUtil.equalsIgnoreCase(entry.getRoutineType(), "FUNCTION")) {
            return this.loadFunctionParams(connection, entry.getRoutineName(), entry.getSchema());
        }
        return this.loadProcedureParams(connection, entry.getRoutineName(), entry.getSchema());
    }

    @Override
    public void createFunction(DBFunctionCreateParam<?> param) {
        List<String> sqlList = DBFunctionCreateSqlGenerator.generateSql(param, FirebirdFunctionCreateSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void createProcedure(DBProcedureCreateParam<?> param) {
        List<String> sqlList = DBProcedureCreateSqlGenerator.generateSql(param, FirebirdProcedureCreateSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void alertFunction(DBFunctionAlertParam<?> param) {
        List<String> sqlList = DBFunctionAlertSqlGenerator.generateSql(param, FirebirdFunctionAlertSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    @Override
    public void alertProcedure(DBProcedureAlertParam<?> param) {
        List<String> sqlList = DBProcedureAlertSqlGenerator.generateSql(param, FirebirdProcedureAlertSqlGenerator.class);
        this.executeSqlList(null, null, sqlList);
    }

    private String functionDdl(FirebirdFunction function, String name) {
        List<FirebirdRoutineParam> params = function.getParams();
        List<String> inputs = new ArrayList<>();
        if (params != null) {
            for (FirebirdRoutineParam p : params) {
                if (!p.isReturnParam()) {
                    inputs.add(DBUtil.wrap(p.getName(), getDialect()) + " " + ShellFirebirdHelper.routineType(p));
                }
            }
        }
        StringBuilder sql = new StringBuilder("CREATE OR ALTER FUNCTION ").append(DBUtil.wrap(name, getDialect()))
                .append(" (").append(String.join(", ", inputs)).append(") RETURNS ")
                .append(function.getReturnParam() == null ? "INTEGER" : ShellFirebirdHelper.routineType(function.getReturnParam()));
        String characteristic = function.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic) && StringUtil.containsIgnoreCase(characteristic, "DETERMINISTIC")) {
            sql.append(" DETERMINISTIC");
        }
        sql.append("\nAS\n").append(ShellFirebirdHelper.routineBody(function.getDefinition()));
        return sql.toString();
    }

    private String procedureDdl(FirebirdProcedure procedure, String name) {
        List<String> inputs = new ArrayList<>();
        List<String> outputs = new ArrayList<>();
        List<FirebirdRoutineParam> procedureParams = procedure.getParams();
        if (procedureParams != null) {
            for (FirebirdRoutineParam p : procedureParams) {
                if (StringUtil.containsIgnoreCase(p.getMode(), "OUT")) {
                    outputs.add(DBUtil.wrap(p.getName(), getDialect()) + " " + ShellFirebirdHelper.routineType(p));
                } else {
                    inputs.add(DBUtil.wrap(p.getName(), getDialect()) + " " + ShellFirebirdHelper.routineType(p));
                }
            }
        }
        StringBuilder sql = new StringBuilder("CREATE OR ALTER PROCEDURE ").append(DBUtil.wrap(name, getDialect()))
                .append(" (").append(String.join(", ", inputs)).append(")");
        if (!outputs.isEmpty()) {
            sql.append(" RETURNS (").append(String.join(", ", outputs)).append(")");
        }
        sql.append("\nAS\n").append(ShellFirebirdHelper.routineBody(procedure.getDefinition()));
        return sql.toString();
    }

    @Override
    public void renameFunction(DBRenameParam entry) {
        try {
            FirebirdFunction old = this.selectFunction(new DBFunctionSelectParam(entry.getDbName(), entry.getSchema(), entry.getName()));
            if (old == null) {
                throw new ShellException("Function not found: " + entry.getName());
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(
                    this.functionDdl(old, entry.getNewName()),
                    "DROP FUNCTION " + DBUtil.wrap(entry.getName(), getDialect())));
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void renameProcedure(DBRenameParam entry) {
        try {
            FirebirdProcedure old = this.selectProcedure(new DBProcedureSelectParam(entry.getDbName(), entry.getSchema(), entry.getName()));
            if (old == null) {
                throw new ShellException("Procedure not found: " + entry.getName());
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(
                    this.procedureDdl(old, entry.getNewName()),
                    "DROP PROCEDURE " + DBUtil.wrap(entry.getName(), getDialect())));
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneFunction(DBRenameParam entry) {
        try {
            FirebirdFunction old = this.selectFunction(new DBFunctionSelectParam(entry.getDbName(), entry.getSchema(), entry.getName()));
            if (old == null) {
                throw new ShellException("Function not found: " + entry.getName());
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(this.functionDdl(old, entry.getNewName())));
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public void cloneProcedure(DBRenameParam entry) {
        try {
            FirebirdProcedure old = this.selectProcedure(new DBProcedureSelectParam(entry.getDbName(), entry.getSchema(), entry.getName()));
            if (old == null) {
                throw new ShellException("Procedure not found: " + entry.getName());
            }
            this.executeSqlList(entry.getDbName(), entry.getSchema(), List.of(this.procedureDdl(old, entry.getNewName())));
        } catch (Exception ex) {
            if (ex instanceof ShellException se) {
                throw se;
            }
            throw new ShellException(ex);
        }
    }

    @Override
    public String showCreateFunction(DBFunction function) {
        FirebirdFunction source;
        if (function instanceof FirebirdFunction ff) {
            source = ff;
        } else {
            source = this.selectFunction(new DBFunctionSelectParam(
                    function.getDbName(), function.getSchema(), function.getName()));
        }
        if (source == null) {
            throw new ShellException("Function not found: " + function.getName());
        }
        return this.functionDdl(source, function.getName());
    }

    @Override
    public String showCreateProcedure(DBProcedure procedure) {
        FirebirdProcedure source;
        if (procedure instanceof FirebirdProcedure fp) {
            source = fp;
        } else {
            source = this.selectProcedure(new DBProcedureSelectParam(
                    procedure.getDbName(), procedure.getSchema(), procedure.getName()));
        }
        if (source == null) {
            throw new ShellException("Procedure not found: " + procedure.getName());
        }
        return this.procedureDdl(source, procedure.getName());
    }

    @Override
    public int functionSize(String database, String schema) {
        return 0;
    }

    @Override
    public int procedureSize(String database, String schema) {
        return 0;
    }

    // ===== 记录 =====

    @Override
    public FirebirdRecord selectRecord(DBRecordSelectParam<?, ?> param) {
        try {
            Connection connection = this.connection(null, param.getSchema());
            FirebirdRecordPrimaryKey primaryKey = (FirebirdRecordPrimaryKey) param.getPrimaryKey();
            String sql = "SELECT * FROM " + DBUtil.wrap(param.getTableName(), this.getDialect())
                    + " WHERE " + DBUtil.wrap(primaryKey.getColumnName(), this.getDialect()) + " = ?";
            this.printSql(sql);
            PreparedStatement statement = connection.prepareStatement(sql);
            statement.setObject(1, primaryKey.data());
            ResultSet resultSet = statement.executeQuery();
            DBColumns<FirebirdColumn> columns = ShellFirebirdHelper.parseColumns(resultSet);
            FirebirdRecord record = new FirebirdRecord(columns);
            while (resultSet.next()) {
                for (FirebirdColumn column : columns) {
                    Object data = ShellFirebirdDataUtil.valueStandardization(column, resultSet.getObject(column.getName()));
                    record.putValue(column, data);
                }
            }
            IOUtil.close(resultSet);
            IOUtil.close(statement);
            return record;
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long selectRecordCount(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> param = (DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey>) p;
        long count = 0;
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT COUNT(*) FROM ")
                    .append(DBUtil.wrap(param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(builder.toString())) {
                if (resultSet.next()) {
                    count = resultSet.getLong(1);
                }
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
        return count;
    }

    @Override
    public List<FirebirdRecord> selectRecords(DBRecordSelectParam<?, ?> p) {
        @SuppressWarnings("unchecked")
        DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> param = (DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey>) p;
        try {
            Connection connection = this.connection(null, param.getSchema());
            StringBuilder builder = new StringBuilder("SELECT * FROM ")
                    .append(DBUtil.wrap(param.getTableName(), this.getDialect()));
            String filterCondition = DBUtil.buildCondition(param.getFilters());
            if (StringUtil.isNotBlank(filterCondition)) {
                builder.append(" WHERE ").append(filterCondition);
            }
            if (param.hasPageControl()) {
                long start = param.getStart() + 1;
                builder.append(" ROWS ").append(start).append(" TO ").append(start + param.getLimit() - 1);
            }
            String sql = builder.toString();
            this.printSql(sql);
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery(sql)) {
                List<FirebirdRecord> records = new ArrayList<>();
                List<FirebirdColumn> columns = param.getColumns() != null ? param.getColumns() : ShellFirebirdHelper.parseColumns(resultSet);
                while (resultSet.next()) {
                    FirebirdRecord record = new FirebirdRecord(columns, param.isReadonly());
                    for (FirebirdColumn column : columns) {
                        Object data = ShellFirebirdDataUtil.valueStandardization(column, resultSet.getObject(column.getName()));
                        record.putValue(column, data);
                    }
                    records.add(record);
                }
                return records;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long insertRecord(DBRecordInsertParam<?> p) {
        if (p == null || p.getRecord() == null) {
            return 0;
        }
        try {
            StringBuilder builder = new StringBuilder("INSERT INTO ")
                    .append(DBUtil.wrap(p.getTableName(), this.getDialect())).append(" (");
            List<String> columnNames = new ArrayList<>(p.getRecord().columns());
            for (String column : columnNames) {
                if (!p.getRecord().isDefaultValueSequence(column)) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                }
            }
            StringUtil.deleteLast(builder);
            builder.append(") VALUES (");
            for (String column : columnNames) {
                if (p.getRecord().isDefaultValueSequence(column)) {
                    continue;
                }
                builder.append("?,");
            }
            StringUtil.deleteLast(builder);
            builder.append(")");
            String sql = builder.toString();
            this.printSql(sql);
            Connection connection = this.connection(null, p.getSchema());
            try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                int index = 1;
                for (String column : columnNames) {
                    if (p.getRecord().isDefaultValueSequence(column)) {
                        continue;
                    }
                    ShellFirebirdDataUtil.setVal(statement, p.getRecord().column(column), p.getRecord().value(column), index++);
                }
                int count = statement.executeUpdate();
                FirebirdRecordPrimaryKey primaryKey = (FirebirdRecordPrimaryKey) p.getPrimaryKey();
                if (primaryKey != null) {
                    Long newId = null;
                    try {
                        if (primaryKey.shouldReturnData()) {
                            newId = this.getGeneratedKeys(statement);
                        } else {
                            newId = this.getSequenceCurrVal(statement, primaryKey.getColumn());
                            primaryKey.setData(newId);
                        }
                    } catch (Exception ex) {
                        JulLog.warn("Failed to obtain Firebird generated key", ex);
                    }
                    primaryKey.setReturnData(newId);
                }
                return count;
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public long updateRecord(DBRecordUpdateParam<?> p) {
        try {
            Connection connection = this.connection(null, p.getSchema());
            DBRecordData recordData = p.getUpdateRecord();
            List<String> updateColumns = new ArrayList<>(recordData.columns());
            StringBuilder builder = new StringBuilder("UPDATE ")
                    .append(DBUtil.wrap(p.getTableName(), this.getDialect())).append(" SET ");
            for (String column : updateColumns) {
                builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?,");
            }
            builder.deleteCharAt(builder.length() - 1).append(" WHERE ");
            if (p.getPrimaryKey() == null) {
                DBRecordData originalRecordData = p.getRecord();
                List<String> originalColumns = new ArrayList<>(originalRecordData.columns());
                boolean first = true;
                for (String column : originalColumns) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    Object value = originalRecordData.value(column);
                    if (value == null) {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" IS NULL");
                    } else {
                        builder.append(DBUtil.wrap(column, this.getDialect())).append(" = ?");
                    }
                }
                String sql = builder.toString();
                this.printSql(sql);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    int index = 1;
                    for (String colName : updateColumns) {
                        ShellFirebirdDataUtil.setVal(statement, recordData.column(colName), recordData.value(colName), index++);
                    }
                    for (String colName : originalColumns) {
                        Object value = originalRecordData.value(colName);
                        if (value != null) {
                            ShellFirebirdDataUtil.setVal(statement, originalRecordData.column(colName), value, index++);
                        }
                    }
                    return DBUtil.executeUpdate(statement);
                }
            }
            FirebirdRecordPrimaryKey primaryKey = (FirebirdRecordPrimaryKey) p.getPrimaryKey();
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (String colName : updateColumns) {
                    ShellFirebirdDataUtil.setVal(statement, recordData.column(colName), recordData.value(colName), index++);
                }
                ShellFirebirdDataUtil.setVal(statement, primaryKey.getColumn(), primaryKey.originalData(), index);
                return DBUtil.executeUpdate(statement);
            }
        } catch (Exception ex) {
            JulLog.error("Firebird update record error", ex);
            throw new ShellException(ex);
        }
    }

    @Override
    public long deleteRecord(DBRecordDeleteParam<?> p) {
        try {
            Connection connection = this.connection(null, p.getSchema());
            StringBuilder builder = new StringBuilder("DELETE FROM ")
                    .append(DBUtil.wrap(p.getTableName(), this.getDialect())).append(" WHERE ");
            if (p.getPrimaryKey() == null) {
                DBRecordData recordData = p.getRecord();
                boolean first = true;
                for (String colName : recordData.columns()) {
                    if (first) {
                        first = false;
                    } else {
                        builder.append(" AND ");
                    }
                    if (recordData.hasValue(colName)) {
                        builder.append(DBUtil.wrap(colName, this.getDialect())).append(" = ?");
                    } else {
                        builder.append(DBUtil.wrap(colName, this.getDialect())).append(" IS NULL");
                    }
                }
                String sql = builder.toString();
                this.printSql(sql);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    int index = 1;
                    for (String colName : recordData.notNullColumns()) {
                        ShellFirebirdDataUtil.setVal(statement, recordData.column(colName), recordData.value(colName), index++);
                    }
                    return DBUtil.executeUpdate(statement);
                }
            }
            FirebirdRecordPrimaryKey primaryKey = (FirebirdRecordPrimaryKey) p.getPrimaryKey();
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), this.getDialect())).append(" = ?");
            String sql = builder.toString();
            this.printSql(sql);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                ShellFirebirdDataUtil.setVal(statement, primaryKey.getColumn(), primaryKey.originalData(), 1);
                return DBUtil.executeUpdate(statement);
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    // ===== SQL 执行 =====

    @Override
    public ShellFirebirdExecuteResult executeSingleSql(String dbName, String schema, String sql) {
        Connection connection = null;
        ShellFirebirdExecuteResult result = new ShellFirebirdExecuteResult();
        result.setContent(sql);
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.FIREBIRD);
            String execSql = parser.parseSingleSql();
            connection = this.connection(null, schema);
            Statement statement = connection.createStatement();
            try {
                long startTime = System.nanoTime();
                boolean isQuery = statement.execute(execSql);
                if (isQuery) {
                    try (ResultSet resultSet = statement.getResultSet()) {
                        result.setFullColumn(parser.isFullColumn(sql));
                        result.parseResult(resultSet, connection, !parser.isSelect(sql));
                    }
                    result.setSuccess(true);
                } else {
                    int updateCount = statement.getUpdateCount();
                    connection.commit();
                    result.setUpdateCount(updateCount);
                    result.setSuccess(true);
                }
                result.setUsed(System.nanoTime() - startTime);
            } catch (SQLException ex) {
                result.setMsg(ex.getMessage());
            }
            IOUtil.close(statement);
        } catch (Exception ex) {
            JulLog.error("Firebird execute sql error", ex);
            DBUtil.rollback(connection);
            result.setMsg(ex.getMessage());
        }
        return result;
    }

    @Override
    public DBQueryResults<ShellFirebirdExecuteResult> executeSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellFirebirdExecuteResult> results = new DBQueryResults<>();
        Connection connection = null;
        Statement statement = null;
        boolean autoCommit = true;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.FIREBIRD);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(true);
            statement = connection.createStatement();
            for (String execSql : list) {
                ShellFirebirdExecuteResult result = new ShellFirebirdExecuteResult();
                result.setContent(execSql);
                try {
                    long startTime = System.nanoTime();
                    boolean isQuery = statement.execute(execSql);
                    if (isQuery) {
                        try (ResultSet resultSet = statement.getResultSet()) {
                            result.setFullColumn(parser.isFullColumn(sql));
                            result.parseResult(resultSet, connection, !parser.isSelect(sql));
                        }
                        result.setSuccess(true);
                    } else {
                        result.setUpdateCount(statement.getUpdateCount());
                        result.setSuccess(true);
                    }
                    result.setUsed(System.nanoTime() - startTime);
                } catch (SQLException ex) {
                    result.setMsg(ex.toString());
                }
                results.addResult(result);
            }
        } catch (Exception ex) {
            Throwable cause = ex;
            while ((cause instanceof UndeclaredThrowableException
                    || cause instanceof InvocationTargetException) && cause.getCause() != null) {
                cause = cause.getCause();
            }
            JulLog.error("Firebird execute sql error", cause);
            DBUtil.rollback(connection);
            if (cause instanceof Exception causeEx) {
                results.parseError(causeEx);
            } else {
                results.parseError(ex);
            }
        } finally {
            IOUtil.close(statement);
            if (connection != null) {
                try {
                    connection.setAutoCommit(autoCommit);
                } catch (SQLException ex) {
                    JulLog.warn("restore autocommit error", ex);
                }
            }
        }
        return results;
    }

    @Override
    public DBQueryResults<ShellFirebirdExplainResult> explainSql(String database, String schema, String sql) {
        schema = this.scopeOf(database, schema);
        DBQueryResults<ShellFirebirdExplainResult> results = new DBQueryResults<>();
        Connection connection = null;
        try {
            this.printSql(sql);
            DBSqlParser parser = DBSqlParser.getParser(sql, DBDialect.FIREBIRD);
            List<String> list = parser.parseSql();
            connection = this.connection(database, schema);
            for (String execSql : list) {
                if (StringUtil.isBlank(execSql)) {
                    continue;
                }
                ShellFirebirdExplainResult result = new ShellFirebirdExplainResult();
                result.setContent(execSql);
                try (PreparedStatement statement = connection.prepareStatement(execSql)) {
                    long startTime = System.nanoTime();
                    String plan = this.explainExecutionPlan(statement);
                    this.fillExplainResult(result, plan);
                    result.setUsed(System.nanoTime() - startTime);
                    result.setSuccess(true);
                } catch (Exception ex) {
                    result.setMsg(ex.toString());
                }
                results.addResult(result);
            }
        } catch (Exception ex) {
            JulLog.error("Firebird explain sql error", ex);
            results.parseError(ex);
        }
        return results;
    }

    /**
     * 读取 Firebird 执行计划
     *
     * @param statement 预处理语句
     * @return 执行计划文本
     * @throws Exception 异常
     */
    private String explainExecutionPlan(PreparedStatement statement) throws Exception {
        // Jaybird 是外置运行库，通过反射调用驱动扩展 API 获取执行计划，避免编译期依赖驱动
        try {
            Method explained = statement.getClass().getMethod("getExplainedExecutionPlan");
            Object plan = explained.invoke(statement);
            if (plan instanceof String text && StringUtil.isNotBlank(text)) {
                return text;
            }
        } catch (NoSuchMethodException ignored) {
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw ex;
        }
        try {
            Method planMethod = statement.getClass().getMethod("getExecutionPlan");
            Object plan = planMethod.invoke(statement);
            if (plan instanceof String text && StringUtil.isNotBlank(text)) {
                return text;
            }
        } catch (NoSuchMethodException ignored) {
        } catch (InvocationTargetException ex) {
            if (ex.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw ex;
        }
        return null;
    }

    /**
     * 填充执行计划结果
     *
     * @param result 解释结果
     * @param plan   执行计划文本
     */
    private void fillExplainResult(ShellFirebirdExplainResult result, String plan) {
        FirebirdColumn column = new FirebirdColumn();
        column.setName("PLAN");
        column.setType("VARCHAR");
        DBColumns<FirebirdColumn> columns = new DBColumns<>();
        columns.add(column);
        List<FirebirdRecord> records = new ArrayList<>();
        if (StringUtil.isNotBlank(plan)) {
            for (String line : plan.split("\\R")) {
                FirebirdRecord record = new FirebirdRecord(columns, true);
                record.putValue(column, line);
                records.add(record);
            }
        }
        result.setColumns(columns);
        result.setRecords(records);
    }

    @Override
    public Long getGeneratedKeys(Statement statement) throws Exception {
        Long newId = null;
        try (ResultSet rs = statement.getGeneratedKeys()) {
            if (rs != null && rs.next()) {
                newId = rs.getLong(1);
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read Firebird generated keys", ex);
        }
        return newId;
    }

    public Long getSequenceCurrVal(Statement statement, DBColumn column) throws Exception {
        if (column != null && column.isDefaultValueSequence()) {
            Connection connection = statement.getConnection();
            String sql = "SELECT GEN_ID(" + DBUtil.wrap(column.getSequenceName(), getDialect()) + ", 0) FROM RDB$DATABASE";
            try (Statement newStatement = connection.createStatement();
                 ResultSet resultSet = newStatement.executeQuery(sql)) {
                if (resultSet.next()) {
                    return resultSet.getLong(1);
                }
            }
        }
        return null;
    }

    @Override
    public void printSql(String sql) {
        DBUtil.printSql(sql);
        String compressedSql = DBSqlParser.compressSql(sql, this.getDialect());
        ShellEventUtil.printSql(compressedSql, this.shellConnect);
    }

    @Override
    public String selectProduct() {
        try {
            String product = this.connection(null, null).getMetaData().getDatabaseProductName();
            if (StringUtil.isNotBlank(product)) {
                return product.trim();
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read Firebird product name", ex);
        }
        return "Firebird";
    }

    @Override
    public String selectVersion() {
        try {
            String version = this.queryScalarString(this.connection(null, null),
                    "SELECT RDB$GET_CONTEXT('SYSTEM', 'ENGINE_VERSION') FROM RDB$DATABASE");
            if (StringUtil.isNotBlank(version)) {
                return version.trim();
            }
        } catch (Exception ex) {
            JulLog.warn("Failed to read Firebird version", ex);
        }
        try {
            return this.connection(null, null).getMetaData().getDatabaseProductVersion();
        } catch (Exception ex) {
            return "";
        }
    }

    @Override
    public boolean isSupportFeature(DBFeature feature) {
        if (feature == null) {
            return false;
        }
        return feature == DBFeature.CHECK;
    }

    @Override
    public void rebuildIndex(DBIndex index, String newName, String definition) {
        this.executeSqlList(null, null, List.of(definition));
    }

    @Override
    public String showCreateDdl(DBObjectParam param) {
        String type = param.getObjectType() == null ? "" : param.getObjectType().toUpperCase(Locale.ROOT);
        switch (type) {
            case "TABLE" -> {
                FirebirdTable table = new FirebirdTable();
                table.setSchema(param.getSchema());
                table.setName(param.getName());
                table.setDbName(param.getDbName());
                return this.showCreateTable(table);
            }
            case "VIEW" -> {
                FirebirdView view = new FirebirdView();
                view.setSchema(param.getSchema());
                view.setName(param.getName());
                view.setDbName(param.getDbName());
                return this.showCreateView(view);
            }
            case "TRIGGER" -> {
                DBTriggerSelectParam selectParam = new DBTriggerSelectParam(param.getDbName(), param.getSchema(), param.getName());
                DBObjects<FirebirdTrigger> triggers = this.selectTriggers(selectParam);
                if (!triggers.isEmpty()) {
                    return this.showCreateTrigger(triggers.get(0));
                }
                return "";
            }
            case "SEQUENCE" -> {
                FirebirdSequence sequence = this.selectSequence(new DBSequenceSelectParam(param.getDbName(), param.getSchema(), param.getName()));
                return sequence == null ? "" : this.showCreateSequence(sequence);
            }
            case "FUNCTION" -> {
                FirebirdFunction function = this.selectFunction(new DBFunctionSelectParam(param.getDbName(), param.getSchema(), param.getName()));
                return function == null ? "" : this.showCreateFunction(function);
            }
            case "PROCEDURE" -> {
                FirebirdProcedure procedure = this.selectProcedure(new DBProcedureSelectParam(param.getDbName(), param.getSchema(), param.getName()));
                return procedure == null ? "" : this.showCreateProcedure(procedure);
            }
            default -> {
                return "";
            }
        }
    }
}