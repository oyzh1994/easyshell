package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBEventAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerConnManager;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBScopeLevel;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTableIdentityParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.type.DBType;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据库客户端三级模型架构测试
 * <p>
 * 校验 {@link DBClient} 与各数据库客户端统一采用「库 + 模式」双入参，
 * 并保留仅单作用域的兼容入口；同时校验方言声明的层级与连接划分。
 *
 * @author oyzh
 * @since 2026-12-04
 */
public class DBClientScopeArchitectureTest {

    /**
     * 全部数据库客户端实现类
     */
    private static final List<Class<?>> CLIENTS = List.of(
            ShellMysqlClient.class,
            ShellMariadbClient.class,
            ShellOracleClient.class,
            ShellDamengClient.class,
            ShellDb2Client.class,
            ShellPostgresqlClient.class,
            ShellSqlServerClient.class,
            ShellH2Client.class,
            ShellSqliteClient.class
    );

    /**
     * 支持函数设计的客户端
     */
    private static final List<Class<?>> FUNCTION_CLIENTS = List.of(
            ShellMysqlClient.class,
            ShellMariadbClient.class,
            ShellOracleClient.class,
            ShellDamengClient.class,
            ShellDb2Client.class,
            ShellPostgresqlClient.class,
            ShellSqlServerClient.class,
            ShellSqliteClient.class
    );

    /**
     * 支持过程设计的客户端
     */
    private static final List<Class<?>> PROCEDURE_CLIENTS = List.of(
            ShellMysqlClient.class,
            ShellMariadbClient.class,
            ShellOracleClient.class,
            ShellDamengClient.class,
            ShellDb2Client.class,
            ShellPostgresqlClient.class,
            ShellSqlServerClient.class
    );

    /**
     * 支持序列设计的客户端
     */
    private static final List<Class<?>> SEQUENCE_CLIENTS = List.of(
            ShellOracleClient.class,
            ShellDamengClient.class,
            ShellDb2Client.class,
            ShellPostgresqlClient.class,
            ShellSqlServerClient.class
    );

    /**
     * 双入参（库、模式）必须存在的作用域级方法
     */
    private static final String[] SCOPE_METHODS = {
            "tableSize", "viewSize", "functionSize", "procedureSize",
            "selectTables", "selectTablesSimple",
            "selectViews", "selectViewsSimple"
    };

    /**
     * 双入参（库、模式、表名）必须存在的对象级方法
     */
    private static final String[] OBJECT_SCOPE_METHODS = {
            "selectIndexes", "selectParentTables"
    };

    /**
     * 已下线（模式、对象名）两参入口的方法：统一走（库、模式、对象名）
     */
    private static final String[] OBJECT_PAIR_ONLY_METHODS = {
            "selectParentTables"
    };

    /**
     * 已下线多参数入口、只保留查询参数入口的方法（库 + 模式 + 对象名）
     */
    private static final String[] PARAM_ONLY_METHODS = {
            "selectTriggers", "viewColumns", "selectColumns", "selectSequence"
    };

    /**
     * 已下线多参数入口、只保留查询参数入口的方法（库 + 模式）
     */
    private static final String[] PARAM_ONLY_SCOPE_METHODS = {
            "selectTypes"
    };

    /**
     * 已下线单作用域（库或模式）两参入口的方法：统一走（库、模式）
     */
    private static final String[] SINGLE_SCOPE_ONLY_METHODS = {
            "executeSql", "executeSqlSimple"
    };

    /**
     * 方言层方法：必须由各客户端实现（DBClient 只保留模版与单参折算）
     */
    private static final String[] DIALECT_METHODS = {
            "selectTables", "selectViews", "selectIndexes", "selectTriggers"
    };

    /**
     * 测试客户端Declares数据库SchemaOverloads
     */
    @Test
    public void testClientDeclaresDatabaseAndSchemaOverloads() {
        for (Class<?> client : CLIENTS) {
            // 契约收敛后只保留双入参入口，实现可位于 DBClient 模版层
            for (String name : SCOPE_METHODS) {
                assertNotNull(client.getSimpleName() + " 缺少 " + name + "(database, schema)",
                        this.findMethodRecursive(client, name, String.class, String.class));
                // 不允许再自行实现单作用域入口
                assertTrue(client.getSimpleName() + " 不应声明单作用域 " + name + "(scope)",
                        this.findMethodRecursive(client, name, String.class) == null);
            }
            assertNotNull(client.getSimpleName() + " 缺少 selectIndexes(SelectParam)",
                    this.findMethodRecursive(client, "selectIndexes", DBIndexSelectParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 selectParentTables(DBTable)",
                    this.findMethodRecursive(client, "selectParentTables", DBTable.class));
            assertNull(client.getSimpleName() + " 不应再声明 selectIndexes(database, schema, objectName)",
                    this.findMethodRecursive(client, "selectIndexes", String.class, String.class, String.class));
            // 这些方法只保留查询参数入口，多参数重载必须已下线
            for (String name : PARAM_ONLY_METHODS) {
                assertTrue(client.getSimpleName() + " 不应再声明 " + name + "(database, schema, objectName)",
                        this.findMethodRecursive(client, name, String.class, String.class, String.class) == null);
            }
            for (String name : PARAM_ONLY_SCOPE_METHODS) {
                assertTrue(client.getSimpleName() + " 不应再声明 " + name + "(database, schema)",
                        this.findMethodRecursive(client, name, String.class, String.class) == null);
            }
            for (String name : OBJECT_PAIR_ONLY_METHODS) {
                assertTrue(client.getSimpleName() + " 不应再声明 " + name + "(schema, objectName)",
                        this.findMethodRecursive(client, name, String.class, String.class) == null);
            }
            // 单作用域执行入口已下线，统一走（库、模式）
            for (String name : SINGLE_SCOPE_ONLY_METHODS) {
                assertTrue(client.getSimpleName() + " 不应再声明单作用域 " + name + "(scope, sql)",
                        this.findMethodRecursive(client, name, String.class, String.class) == null);
            }
            assertTrue(client.getSimpleName() + " 不应再声明单作用域 insertBatch(dbName, sqlList)",
                    this.findMethodRecursive(client, "insertBatch", String.class, List.class) == null);
        }
    }

    /**
     * 测试客户端DeclaresDialect参数Methods
     */
    @Test
    public void testClientDeclaresDialectParamMethods() {
        for (Class<?> client : CLIENTS) {
            for (String name : DIALECT_METHODS) {
                Method method = this.findParamMethod(client, name);
                assertNotNull(client.getSimpleName() + " 缺少方言层 " + name + "(SelectParam)", method);
                assertTrue(client.getSimpleName() + " 的 " + name
                        + "(SelectParam) 应声明在客户端中", method.getDeclaringClass() == client);
            }
        }
    }

    /**
     * 测试客户端DeclaresGenericDesign参数
     */
    @Test
    public void testClientDeclaresGenericDesignParams() {
        // 各客户端必须以通用参数对象实现设计入口，避免落到 DBClient 的空实现
        for (Class<?> client : CLIENTS) {
            this.assertDesignMethod(client, "createView", DBViewCreateParam.class);
            this.assertDesignMethod(client, "alertView", DBViewAlertParam.class);
        }
        for (Class<?> client : FUNCTION_CLIENTS) {
            this.assertDesignMethod(client, "createFunction", DBFunctionCreateParam.class);
            this.assertDesignMethod(client, "alertFunction", DBFunctionAlertParam.class);
        }
        for (Class<?> client : PROCEDURE_CLIENTS) {
            this.assertDesignMethod(client, "createProcedure", DBProcedureCreateParam.class);
            this.assertDesignMethod(client, "alertProcedure", DBProcedureAlertParam.class);
        }
        for (Class<?> client : SEQUENCE_CLIENTS) {
            this.assertDesignMethod(client, "createSequence", DBSequenceCreateParam.class);
            this.assertDesignMethod(client, "alertSequence", DBSequenceAlertParam.class);
        }
    }

    /**
     * 断言客户端自身声明了指定设计方法
     *
     * @param client    客户端
     * @param name      方法名
     * @param paramType 参数类型
     */
    private void assertDesignMethod(Class<?> client, String name, Class<?> paramType) {
        Method method = this.findMethod(client, name, paramType);
        assertNotNull(client.getSimpleName() + " 缺少 " + name + "(" + paramType.getSimpleName() + "<?>)", method);
    }

    /**
     * 测试Exist索引Inherits数据库客户端Template
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void testExistIndexInheritsDbClientTemplate() throws NoSuchMethodException {
        for (Class<?> client : CLIENTS) {
            Method method = client.getMethod("existIndex", DBIndex.class);
            assertEquals(client.getSimpleName() + " 不应覆盖 existIndex(DBIndex)",
                    DBClient.class, method.getDeclaringClass());
            assertNull(client.getSimpleName() + " 不应再声明 existIndex(database, schema, name)",
                    this.findMethodRecursive(client, "existIndex",
                            String.class, String.class, String.class));
        }
    }

    /**
     * 测试客户端Declares对象级别Overloads
     */
    @Test
    public void testClientDeclaresObjectLevelOverloads() {
        for (Class<?> client : CLIENTS) {
            assertNotNull(client.getSimpleName() + " 缺少 selectTable(DBTableSelectParam)",
                    this.findMethodRecursive(client, "selectTable", DBTableSelectParam.class));
            assertNull(client.getSimpleName() + " 不应再声明 selectTable(database, schema, tableName)",
                    this.findMethodRecursive(client, "selectTable", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 showCreateTable(DBTable)",
                    this.findMethodRecursive(client, "showCreateTable", DBTable.class));
            assertNull(client.getSimpleName() + " 不应再声明 showCreateTable(database, schema, tableName)",
                    this.findMethodRecursive(client, "showCreateTable", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 renameTable(DBRenameParam)",
                    this.findMethodRecursive(client, "renameTable", DBRenameParam.class));
            assertNull(client.getSimpleName() + " 不应再声明 renameTable(database, schema, old, new)",
                    this.findMethodRecursive(client, "renameTable", String.class, String.class,
                            String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 clearTable(DBTable)",
                    this.findMethodRecursive(client, "clearTable", DBTable.class));
            assertNull(client.getSimpleName() + " 不应再声明 clearTable(database, schema, table)",
                    this.findMethodRecursive(client, "clearTable", String.class, String.class, String.class));
        }
    }

    /**
     * 测试数据库客户端DeclaresPairs
     */
    @Test
    public void testDbClientDeclaresPairs() {
        // 作用域级：库 + 模式
        for (String name : SCOPE_METHODS) {
            assertNotNull("DBClient 缺少 " + name + "(database, schema)",
                    this.findMethod(DBClient.class, name, String.class, String.class));
        }
        // 对象级：统一走对象或查询参数
        assertNotNull(this.findMethod(DBClient.class, "selectColumns", DBColumnSelectParam.class));
        assertNotNull(this.findMethod(DBClient.class, "selectIndexes", DBIndexSelectParam.class));
        assertNotNull(this.findMethod(DBClient.class, "selectParentTables", DBTable.class));
        assertNull("DBClient 不应保留 selectIndexes(database, schema, objectName)",
                this.findMethod(DBClient.class, "selectIndexes", String.class, String.class, String.class));
        // 只保留查询参数入口的方法，多参数重载必须已下线
        for (String name : PARAM_ONLY_METHODS) {
            assertTrue("DBClient 不应保留 " + name + "(database, schema, objectName)",
                    this.findMethod(DBClient.class, name, String.class, String.class, String.class) == null);
        }
        for (String name : PARAM_ONLY_SCOPE_METHODS) {
            assertTrue("DBClient 不应保留 " + name + "(database, schema)",
                    this.findMethod(DBClient.class, name, String.class, String.class) == null);
        }
        // 连接：单参由双参折算，双参为唯一实现
        assertNotNull(this.findMethod(DBClient.class, "connection", String.class));
        assertNotNull(this.findMethod(DBClient.class, "connection", String.class, String.class));
        // 单作用域作用域级入口必须已被移除，避免库/模式语义被二次折叠
        for (String name : SCOPE_METHODS) {
            assertTrue("DBClient 不应保留单作用域 " + name + "(scope)",
                    this.findMethod(DBClient.class, name, String.class) == null);
        }
    }

    /**
     * 测试DialectCapabilities
     */
    @Test
    public void testDialectCapabilities() {
        // 库层级
        assertTrue(DBDialect.MYSQL.supportDatabase());
        assertTrue(DBDialect.SQLITE.supportDatabase());
        assertTrue(DBDialect.POSTGRESQL.supportDatabase());
        // 模式层级
        assertTrue(DBDialect.ORACLE.supportSchema());
        assertTrue(DBDialect.H2.supportSchema());
        assertTrue(DBDialect.POSTGRESQL.supportSchema());
        // 连接划分
        assertEquals(DBConnectionScope.DATABASE, DBDialect.MYSQL.connectionScope());
        assertEquals(DBConnectionScope.SCHEMA, DBDialect.ORACLE.connectionScope());
        assertEquals(DBConnectionScope.DATABASE_SCHEMA, DBDialect.POSTGRESQL.connectionScope());
        assertEquals(DBConnectionScope.SINGLE, DBDialect.H2.connectionScope());
        // 单作用域归属
        assertEquals("db", DBDialect.MYSQL.scopeLevel().database("db"));
        assertNotNull(DBDialect.ORACLE.scopeLevel().schema("SCOTT"));
        assertEquals("SCOTT", DBDialect.ORACLE.scopeLevel().schema("SCOTT"));
    }

    /**
     * SQL Server 连接按库划分，且不得声明按模式取连接
     * <p>
     * SQL Server 驱动 {@code SQLServerConnection#setSchema} 是空实现（只加一条“无操作”警告），
     * 服务端也没有 {@code SET SCHEMA}（{@code DEFAULT_SCHEMA} 是数据库主体的属性，不是会话状态），
     * 因此模式无法在连接层生效：连接只按库划分，模式限定由语句承担
     * （{@code ShellDdlHelper#qualifySchema}）。层级能力不变，单参入口传入的仍是模式名。
     * <p>
     * 同时守住 {@code DBConnManager#connection(String)} 的语义：它的单参是库名，
     * 若子类按模式名覆盖，降级后会连到配置库（缺失时 master）并以库名为键缓存。
     */
    @Test
    public void sqlServerConnectsByDatabase() {
        assertEquals(DBConnectionScope.DATABASE, DBDialect.SQLSERVER.connectionScope());
        assertTrue(DBDialect.SQLSERVER.connectByDatabase());
        assertFalse(DBDialect.SQLSERVER.connectByDatabaseSchema());
        assertEquals(DBScopeLevel.SCHEMA, DBDialect.SQLSERVER.scopeLevel());
        assertNull("SQL Server 不得再按模式取连接：单参语义是库名，且驱动 setSchema 无效",
                this.findMethod(ShellSqlServerConnManager.class, "connection", String.class));
    }

    /**
     * 查找方法，只匹配声明类型为 {@code String} 的入参
     *
     * @param type   类型
     * @param name   方法名
     * @param params 入参类型
     * @return 方法，未找到返回 null
     */
    private Method findMethod(Class<?> type, String name, Class<?>... params) {
        try {
            return type.getDeclaredMethod(name, params);
        } catch (NoSuchMethodException ex) {
            return null;
        }
    }

    /**
     * 查找方法，包含接口中的默认实现
     *
     * @param type   类型
     * @param name   方法名
     * @param params 入参类型
     * @return 方法，未找到返回 null
     */
    private Method findMethodRecursive(Class<?> type, String name, Class<?>... params) {
        Method method = this.findMethod(type, name, params);
        if (method != null) {
            return method;
        }
        for (Class<?> iface : type.getInterfaces()) {
            method = this.findMethodRecursive(iface, name, params);
            if (method != null) {
                return method;
            }
        }
        Class<?> superType = type.getSuperclass();
        return superType == null ? null : this.findMethodRecursive(superType, name, params);
    }

    /**
     * 事件入口：查询保留（库、模式）双入参，创建/修改只保留参数对象入口，删除只保留事件对象入口
     */
    @Test
    public void testEventEntryDeclaresDatabaseAndSchema() {
        for (Class<?> client : List.of(ShellMysqlClient.class,
                ShellMariadbClient.class)) {
            assertNotNull(client.getSimpleName() + " 缺少 selectEvents(database, schema)",
                    this.findMethodRecursive(client, "selectEvents", String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 selectEvent(DBEventSelectParam)",
                    this.findMethodRecursive(client, "selectEvent", DBEventSelectParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 createEvent(DBEventCreateParam)",
                    this.findMethodRecursive(client, "createEvent", DBEventCreateParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 alertEvent(DBEventAlertParam)",
                    this.findMethodRecursive(client, "alertEvent", DBEventAlertParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 dropEvent(event)",
                    this.findMethodRecursive(client, "dropEvent", DBEvent.class));
            assertNotNull(client.getSimpleName() + " 缺少 showCreateEvent(DBEvent)",
                    this.findMethodRecursive(client, "showCreateEvent", DBEvent.class));
            assertTrue(client.getSimpleName() + " 不应再声明 selectEvent(database, schema, eventName)",
                    this.findMethodRecursive(client, "selectEvent", String.class, String.class, String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 showCreateEvent(database, schema, eventName)",
                    this.findMethodRecursive(client, "showCreateEvent", String.class, String.class, String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 selectEvents(database)",
                    this.findMethodRecursive(client, "selectEvents", String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 selectEvent(database, eventName)",
                    this.findMethodRecursive(client, "selectEvent", String.class, String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 eventSize(database)",
                    this.findMethodRecursive(client, "eventSize", String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 showCreateEvent(database, eventName)",
                    this.findMethodRecursive(client, "showCreateEvent", String.class, String.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 createEvent(database, schema, event)",
                    this.findMethodRecursive(client, "createEvent", String.class, String.class, DBEvent.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 alertEvent(database, schema, event)",
                    this.findMethodRecursive(client, "alertEvent", String.class, String.class, DBEvent.class) == null);
            assertTrue(client.getSimpleName() + " 不应再声明 dropEvent(database, schema, event)",
                    this.findMethodRecursive(client, "dropEvent", String.class, String.class, DBEvent.class) == null);
        }
    }

    /**
     * 事件 DDL 与 MySQL 数据字典查询只由 MySQL/MariaDB 客户端实现，其他方言继承 DBClient 的不支持兜底
     */
    @Test
    public void testMysqlSpecificEventMethodsOnlyInMysqlClients() {
        List<String> methods = List.of("selectEvent", "selectEvents", "showCreateEvent", "eventSize",
                "createEvent", "alertEvent", "renameEvent", "cloneEvent", "dropEvent");
        List<String> sqlMethods = List.of("eventDefinitionSql", "eventIntervalClause", "eventStatusClause",
                "eventCreateSql", "eventAlertSql");
        for (Class<?> client : List.of(ShellMysqlClient.class,
                ShellMariadbClient.class)) {
            List<String> declared = Stream.of(client.getDeclaredMethods()).map(Method::getName).toList();
            for (String name : methods) {
                assertTrue(client.getSimpleName() + " 缺少事件实现 " + name, declared.contains(name));
            }
            for (String name : sqlMethods) {
                assertFalse(client.getSimpleName() + " 不应持有事件 SQL 生成方法 " + name,
                        declared.contains(name));
            }
        }
        for (Class<?> client : CLIENTS.subList(2, CLIENTS.size())) {
            List<String> declared = Stream.of(client.getDeclaredMethods()).map(Method::getName).toList();
            for (String name : methods) {
                assertFalse(client.getSimpleName() + " 不应实现 MySQL 专属事件方法 " + name,
                        declared.contains(name));
            }
        }
        List<String> dbClientMethods = Stream.of(DBClient.class.getDeclaredMethods())
                .map(Method::getName).toList();
        for (String name : sqlMethods) {
            assertFalse("DBClient 不应声明事件 SQL 生成方法 " + name, dbClientMethods.contains(name));
        }
    }

    /**
     * 事件 SQL 生成必须由 DBSqlGenerator 子类提供，客户端只调用生成结果执行
     */
    @Test
    public void testEventSqlGenerationLivesInGenerators() throws Exception {
        for (String className : List.of(
                "cn.oyzh.easyshell.mysql.generator.event.MysqlEventCreateSqlGenerator",
                "cn.oyzh.easyshell.mariadb.generator.event.MariadbEventCreateSqlGenerator")) {
            Class<?> generator = Class.forName(className);
            assertTrue(className + " 应继承 DBEventCreateSqlGenerator",
                    DBEventCreateSqlGenerator.class.isAssignableFrom(generator));
            List<String> declared = Stream.of(generator.getDeclaredMethods()).map(Method::getName).toList();
            for (String name : List.of("generateInner", "generateCloneSql")) {
                assertTrue(className + " 缺少 " + name, declared.contains(name));
            }
            for (String name : List.of("generateSingle", "generateSqlSingle", "generateSql")) {
                assertFalse(className + " 不应重复声明模板方法 " + name, declared.contains(name));
            }
        }
        for (String className : List.of(
                "cn.oyzh.easyshell.mysql.generator.event.MysqlEventAlertSqlGenerator",
                "cn.oyzh.easyshell.mariadb.generator.event.MariadbEventAlertSqlGenerator")) {
            Class<?> generator = Class.forName(className);
            assertTrue(className + " 应继承 DBEventAlertSqlGenerator",
                    DBEventAlertSqlGenerator.class.isAssignableFrom(generator));
            List<String> declared = Stream.of(generator.getDeclaredMethods()).map(Method::getName).toList();
            for (String name : List.of("generateInner",
                    "generateRenameSql", "generateDropSql")) {
                assertTrue(className + " 缺少 " + name, declared.contains(name));
            }
            for (String name : List.of("generateSingle", "generateSqlSingle", "generateSql")) {
                assertFalse(className + " 不应重复声明模板方法 " + name, declared.contains(name));
            }
        }
    }

    /**
     * 「不存在则跳过」删除入口：必须全部由 {@link DBClient} 提供，方言按需覆写。
     */
    @Test
    public void testDropIfExistsFamilyDeclaredOnDbClient() {
        List<Object[]> entries = List.of(
                new Object[]{"dropTableIfExists", DBTable.class},
                new Object[]{"dropViewIfExists", DBView.class},
                new Object[]{"dropIndexIfExists", DBIndex.class},
                new Object[]{"dropTriggerIfExists", DBTrigger.class},
                new Object[]{"dropSequenceIfExists", DBSequence.class},
                new Object[]{"dropEventIfExists", DBEvent.class});
        for (Object[] entry : entries) {
            String name = (String) entry[0];
            Class<?> objectType = (Class<?>) entry[1];
            assertNotNull("DBClient 缺少 " + name + "(" + objectType.getSimpleName() + ")",
                    this.findMethod(DBClient.class, name, objectType));
            assertNull("DBClient 不应保留 " + name + "(database, schema, name)",
                    this.findMethod(DBClient.class, name, String.class, String.class, String.class));
        }
        assertNotNull("DBClient 缺少 dropTypeIfExists(DBType)",
                this.findMethod(DBClient.class, "dropTypeIfExists", DBType.class));
        assertNull("DBClient 不应保留多参数 dropTypeIfExists",
                this.findMethod(DBClient.class, "dropTypeIfExists",
                        String.class, String.class, String.class, String.class, boolean.class));
        assertNotNull("DBClient 缺少 dropObjectIfExists(DBObjectParam)",
                this.findMethod(DBClient.class, "dropObjectIfExists", DBObjectParam.class));
        assertNull("DBClient 不应保留多参数 dropObjectIfExists",
                this.findMethod(DBClient.class, "dropObjectIfExists",
                        String.class, String.class, String.class, String.class, boolean.class));
        // 会话级开关与序列推进同样上提到客户端
        assertNotNull("DBClient 缺少 setForeignKeyChecks(database, enabled)",
                this.findMethod(DBClient.class, "setForeignKeyChecks", String.class, boolean.class));
        assertNotNull("DBClient 缺少 setIdentityInsert(DBTableIdentityParam)",
                this.findMethod(DBClient.class, "setIdentityInsert", DBTableIdentityParam.class));
        assertNull("DBClient 不应保留多参数 setIdentityInsert",
                this.findMethod(DBClient.class, "setIdentityInsert",
                        String.class, String.class, String.class, boolean.class));
        assertNotNull("DBClient 缺少 restartSequence(DBSequenceRestartParam)",
                this.findMethod(DBClient.class, "restartSequence", DBSequenceRestartParam.class));
        assertNull("DBClient 不应保留多参数 restartSequence",
                this.findMethod(DBClient.class, "restartSequence",
                        String.class, String.class, String.class, java.math.BigInteger.class));
        // 所有方言客户端都必须能解析到这些入口
        for (Class<?> client : CLIENTS) {
            assertNotNull(client.getSimpleName() + " 缺少 dropObjectIfExists(DBObjectParam)",
                    this.findMethodRecursive(client, "dropObjectIfExists", DBObjectParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 dropTableIfExists(DBTable)",
                    this.findMethodRecursive(client, "dropTableIfExists", DBTable.class));
        }
    }

    /**
     * 业务层禁止手写结构变更 SQL：DDL/DML 必须走客户端方法。
     * <p>
     * 允许的边界：{@code *DataDumpHandler}（输出 SQL 文本）、{@code *RunSqlFileHandler}
     * （执行用户提供的 SQL 文件）、{@code data/*}{@code /file/**}（SQL 文件生成）。
     */
    @Test
    public void testBusinessHandlersAvoidRawDdl() throws Exception {
        Path root = Paths.get("src/main/java/cn/oyzh/easyshell/data");
        assertTrue("业务处理器目录不存在: " + root.toAbsolutePath(), Files.isDirectory(root));
        List<String> forbidden = List.of("\"DROP ", "\"DELETE FROM ", "\"TRUNCATE ",
                "\"SET FOREIGN_KEY_CHECKS", "\"SET IDENTITY_INSERT", "\"ALTER SEQUENCE ");
        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                String fileName = path.getFileName().toString();
                if (!fileName.endsWith(".java") || !fileName.contains("Handler")) {
                    continue;
                }
                if (fileName.endsWith("DataDumpHandler.java") || fileName.endsWith("RunSqlFileHandler.java")) {
                    continue;
                }
                List<String> lines = Files.readAllLines(path);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    // 注释行记录的是方言语法参考，不算业务层执行型 SQL
                    String trimmed = line.trim();
                    if (trimmed.startsWith("//") || trimmed.startsWith("*")) {
                        continue;
                    }
                    for (String token : forbidden) {
                        if (line.contains(token)) {
                            violations.add(path + ":" + (i + 1) + " -> " + trimmed);
                        }
                    }
                }
            }
        }
        assertTrue("业务层仍在手写结构变更 SQL（请改用 DBClient 的对象方法）：\n" + String.join("\n", violations),
                violations.isEmpty());
    }

    /**
     * 连接入口统一走 {@link DBClient#connection()} 系列重载。
     * <p>
     * 子类直接访问连接管理器会绕开方言的 connectionScope 分派：
     * 库/模式两级参数在 PostgreSQL、SQL Server、DB2 上被错误折叠，
     * 因此主源码中不得再出现 {@code getConnManager().connection(...)}。
     * 注释掉的旧实现不算违规，校验前先剥离注释。
     *
     * @throws Exception 异常
     */
    @Test
    public void testClientsUseInheritedConnection() throws Exception {
        Path root = Paths.get("src/main/java/cn/oyzh/easyshell");
        assertTrue("主源码目录不存在: " + root.toAbsolutePath(), Files.isDirectory(root));
        int files = 0;
        List<String> violations = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java")).toList()) {
                files++;
                String source = this.stripComments(Files.readString(path));
                if (source.contains("getConnManager().connection(")) {
                    violations.add(path.toString());
                }
            }
        }
        assertTrue("源码文件数量异常，守卫可能已失效: " + files, files > 400);
        assertTrue("仍在直连连接管理器，请改用父类 this.connection(...)：\n"
                + String.join("\n", violations), violations.isEmpty());
        // 九个方言客户端必须都在扫描范围内，避免改名后守卫静默失效
        for (Class<?> client : CLIENTS) {
            Path file = root.resolve(this.dialectOf(client) + "/" + client.getSimpleName() + ".java");
            assertTrue("客户端源码不在守卫范围内: " + file, Files.isRegularFile(file));
        }
    }

    /**
     * 标识符转义统一使用当前客户端的方言，不再硬编码 {@code DBDialect.XXX}。
     * <p>
     * 静态辅助方法也不能例外：方言由实例入口以入参形式传入，
     * 这样新增方言或复制客户端时不会因为漏改常量而生成错误引号。
     *
     * @throws Exception 异常
     */
    @Test
    public void testClientsUseInheritedDialectForWrap() throws Exception {
        Path root = Paths.get("src/main/java/cn/oyzh/easyshell");
        int wrapCalls = 0;
        List<String> violations = new ArrayList<>();
        for (Class<?> client : CLIENTS) {
            Path file = root.resolve(this.dialectOf(client) + "/" + client.getSimpleName() + ".java");
            assertTrue("客户端源码不存在: " + file, Files.isRegularFile(file));
            String source = this.stripComments(Files.readString(file));
            assertTrue(client.getSimpleName() + " 未使用父类方言访问器", source.contains("this.getDialect()"));
            wrapCalls += this.wrapCalls(source);
            List<String> calls = this.wrapCallsWithDialectConstant(source);
            if (!calls.isEmpty()) {
                violations.add(client.getSimpleName() + " -> " + String.join(" | ", calls));
            }
        }
        assertTrue("守卫未扫描到任何 wrap 调用，可能已失效", wrapCalls > 100);
        assertTrue("wrap 调用仍在硬编码方言：\n" + String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 字段/条件对象的方言一律通过构造器注入，不得硬编码 {@code DBDialect.XXX}。
     * <p>
     * 这些类都通过 {@code super(DBDialect.XXX)} 把方言交给公共基类，再由基类提供
     * 继承的 getDialect()；任何 DBUtil.wrapData 或 DBColumnFieldManager 调用仍写死
     * 常量，复制/new 方言时就会漏改而生成错误 SQL。注释掉的旧实现不算违规，校验前先剥离注释。
     *
     * @throws Exception 异常
     */
    @Test
    public void testColumnsUseInheritedDialect() throws Exception {
        Path root = Paths.get("src/main/java/cn/oyzh/easyshell");
        List<String> violations = new ArrayList<>();
        List<String> columns = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith("Column.java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/object/"))
                    .toList()) {
                String source = this.stripComments(Files.readString(path));
                assertTrue(path + " 未通过构造器注入方言", source.contains("super(DBDialect."));
                columns.add(path.getFileName().toString());
                for (String marker : List.of("DBUtil.wrapData(", "DBColumnFieldManager.suggestSize(",
                        "DBColumnFieldManager.fieldNames(")) {
                    violations.addAll(this.callsWithDialectConstant(source, marker,
                            path.getFileName().toString()));
                }
            }
        }
        assertTrue("守卫未扫描到任何 Column 类，可能已失效: " + columns, columns.size() >= 9);
        assertTrue("Column 仍在硬编码方言：\n" + String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 客户端对应的方言目录名
     *
     * @param client 客户端类型
     * @return 方言目录名
     */
    private String dialectOf(Class<?> client) {
        String name = client.getSimpleName().replace("Shell", "").replace("Client", "");
        return name.toLowerCase(Locale.ROOT);
    }

    /**
     * 统计剥离注释后的 wrap 调用数
     *
     * @param source 源码
     * @return 调用数
     */
    private int wrapCalls(String source) {
        int count = 0;
        for (String marker : List.of("DBUtil.wrap(", "DBUtil.wrapString(", "DBUtil.wrapData(")) {
            int from = 0;
            while ((from = source.indexOf(marker, from)) >= 0) {
                count++;
                from += marker.length();
            }
        }
        return count;
    }

    /**
     * 找出参数中仍硬编码 DBDialect 常量的 wrap 调用
     *
     * @param source 源码
     * @return 违规片段
     */
    private List<String> wrapCallsWithDialectConstant(String source) {
        List<String> violations = new ArrayList<>();
        for (String marker : List.of("DBUtil.wrap(", "DBUtil.wrapString(", "DBUtil.wrapData(")) {
            violations.addAll(this.callsWithDialectConstant(source, marker, ""));
        }
        return violations;
    }

    /**
     * 找出指定方法调用中仍硬编码 DBDialect 常量的片段
     *
     * @param source 源码
     * @param marker 调用标记（含左括号）
     * @param prefix 违规片段前缀（类名等）
     * @return 违规片段
     */
    private List<String> callsWithDialectConstant(String source, String marker, String prefix) {
        List<String> violations = new ArrayList<>();
        int from = 0;
        while (true) {
            int start = source.indexOf(marker, from);
            if (start < 0) {
                break;
            }
            int open = start + marker.length() - 1;
            int depth = 0;
            int end = open;
            for (; end < source.length(); end++) {
                if (source.charAt(end) == '(') {
                    depth++;
                } else if (source.charAt(end) == ')' && --depth == 0) {
                    break;
                }
            }
            String args = source.substring(open + 1, Math.min(end + 1, source.length()));
            if (args.contains("DBDialect.")) {
                violations.add(prefix + " line "
                        + (source.substring(0, start).chars().filter(c -> c == '\n').count() + 1)
                        + " " + args.replaceAll("\\s+", " ").substring(0, Math.min(120, args.length())));
            }
            from = end + 1;
        }
        return violations;
    }

    /**
     * 剥离块注释与行注释，避免已注释的旧实现被误判为违规
     *
     * @param source 源码
     * @return 去掉注释后的源码
     */
    private String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        stripped = stripped.replaceAll("(?m)^\\s*//.*$", "");
        return stripped.replaceAll("\\s//.*$", "");
    }

    /**
     * 查找唯一入参为查询参数对象的方法
     *
     * @param type 类型
     * @param name 方法名
     * @return 方法，未找到返回 null
     */
    private Method findParamMethod(Class<?> type, String name) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].getSimpleName().endsWith("SelectParam")) {
                return method;
            }
        }
        return null;
    }
}
