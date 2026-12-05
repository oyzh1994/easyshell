package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBConnectionScope;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBEvent;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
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
            cn.oyzh.easyshell.mysql.ShellMysqlClient.class,
            cn.oyzh.easyshell.mariadb.ShellMariadbClient.class,
            cn.oyzh.easyshell.oracle.ShellOracleClient.class,
            cn.oyzh.easyshell.dameng.ShellDamengClient.class,
            cn.oyzh.easyshell.db2.ShellDb2Client.class,
            cn.oyzh.easyshell.postgresql.ShellPostgresqlClient.class,
            cn.oyzh.easyshell.sqlserver.ShellSqlServerClient.class,
            cn.oyzh.easyshell.h2.ShellH2Client.class,
            cn.oyzh.easyshell.sqlite.ShellSqliteClient.class
    );

    /**
     * 支持函数设计的客户端
     */
    private static final List<Class<?>> FUNCTION_CLIENTS = List.of(
            cn.oyzh.easyshell.mysql.ShellMysqlClient.class,
            cn.oyzh.easyshell.mariadb.ShellMariadbClient.class,
            cn.oyzh.easyshell.oracle.ShellOracleClient.class,
            cn.oyzh.easyshell.dameng.ShellDamengClient.class,
            cn.oyzh.easyshell.db2.ShellDb2Client.class,
            cn.oyzh.easyshell.postgresql.ShellPostgresqlClient.class,
            cn.oyzh.easyshell.sqlserver.ShellSqlServerClient.class,
            cn.oyzh.easyshell.sqlite.ShellSqliteClient.class
    );

    /**
     * 支持过程设计的客户端
     */
    private static final List<Class<?>> PROCEDURE_CLIENTS = List.of(
            cn.oyzh.easyshell.mysql.ShellMysqlClient.class,
            cn.oyzh.easyshell.mariadb.ShellMariadbClient.class,
            cn.oyzh.easyshell.oracle.ShellOracleClient.class,
            cn.oyzh.easyshell.dameng.ShellDamengClient.class,
            cn.oyzh.easyshell.db2.ShellDb2Client.class,
            cn.oyzh.easyshell.postgresql.ShellPostgresqlClient.class,
            cn.oyzh.easyshell.sqlserver.ShellSqlServerClient.class
    );

    /**
     * 支持序列设计的客户端
     */
    private static final List<Class<?>> SEQUENCE_CLIENTS = List.of(
            cn.oyzh.easyshell.oracle.ShellOracleClient.class,
            cn.oyzh.easyshell.dameng.ShellDamengClient.class,
            cn.oyzh.easyshell.db2.ShellDb2Client.class,
            cn.oyzh.easyshell.postgresql.ShellPostgresqlClient.class,
            cn.oyzh.easyshell.sqlserver.ShellSqlServerClient.class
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
            for (String name : OBJECT_SCOPE_METHODS) {
                assertNotNull(client.getSimpleName() + " 缺少 " + name + "(database, schema, objectName)",
                        this.findMethodRecursive(client, name, String.class, String.class, String.class));
            }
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
    public void testExistIndexInheritsDbClientTemplate() throws NoSuchMethodException {        for (Class<?> client : CLIENTS) {
            Method method = client.getMethod("existIndex", String.class, String.class, String.class);
            assertEquals(client.getSimpleName() + " 不应覆盖 existIndex",
                    DBClient.class, method.getDeclaringClass());
        }
    }

    /**
     * 测试客户端Declares对象级别Overloads
     */
    @Test
    public void testClientDeclaresObjectLevelOverloads() {
        for (Class<?> client : CLIENTS) {
            assertNotNull(client.getSimpleName() + " 缺少 selectTable(database, schema, tableName)",
                    this.findMethodRecursive(client, "selectTable", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 showCreateTable(DBTable)",
                    this.findMethod(client, "showCreateTable", cn.oyzh.fx.db.DBTable.class));
            assertNull(client.getSimpleName() + " 不应再声明 showCreateTable(database, schema, tableName)",
                    this.findMethod(client, "showCreateTable", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 renameTable(database, schema, old, new)",
                    this.findMethod(client, "renameTable", String.class, String.class,
                            String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 clearTable(database, schema, table)",
                    this.findMethod(client, "clearTable", String.class, String.class, String.class));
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
        // 对象级：库 + 模式 + 对象名
        assertNotNull(this.findMethod(DBClient.class, "selectColumns", DBColumnSelectParam.class));
        for (String name : OBJECT_SCOPE_METHODS) {
            assertNotNull("DBClient 缺少 " + name + "(database, schema, objectName)",
                    this.findMethod(DBClient.class, name, String.class, String.class, String.class));
        }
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
        for (Class<?> client : List.of(cn.oyzh.easyshell.mysql.ShellMysqlClient.class,
                cn.oyzh.easyshell.mariadb.ShellMariadbClient.class)) {
            assertNotNull(client.getSimpleName() + " 缺少 selectEvents(database, schema)",
                    this.findMethodRecursive(client, "selectEvents", String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 selectEvent(database, schema, eventName)",
                    this.findMethodRecursive(client, "selectEvent", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 createEvent(DBEventCreateParam)",
                    this.findMethodRecursive(client, "createEvent", DBEventCreateParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 alertEvent(DBEventAlertParam)",
                    this.findMethodRecursive(client, "alertEvent", DBEventAlertParam.class));
            assertNotNull(client.getSimpleName() + " 缺少 dropEvent(event)",
                    this.findMethodRecursive(client, "dropEvent", DBEvent.class));
            assertNotNull(client.getSimpleName() + " 缺少 showCreateEvent(database, schema, eventName)",
                    this.findMethodRecursive(client, "showCreateEvent", String.class, String.class, String.class));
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
     * 「不存在则跳过」删除入口：必须全部由 {@link DBClient} 提供，方言按需覆写。
     */
    @Test
    public void testDropIfExistsFamilyDeclaredOnDbClient() {
        for (String name : List.of("dropTableIfExists", "dropViewIfExists", "dropIndexIfExists",
                "dropTriggerIfExists", "dropSequenceIfExists", "dropEventIfExists")) {
            assertNotNull("DBClient 缺少 " + name + "(database, schema, name)",
                    this.findMethod(DBClient.class, name, String.class, String.class, String.class));
        }
        assertNotNull("DBClient 缺少 dropTypeIfExists(database, schema, typeName, objectType)",
                this.findMethod(DBClient.class, "dropTypeIfExists",
                        String.class, String.class, String.class, String.class));
        assertNotNull("DBClient 缺少级联删除类型入口",
                this.findMethod(DBClient.class, "dropTypeIfExists",
                        String.class, String.class, String.class, String.class, boolean.class));
        assertNotNull("DBClient 缺少 dropObjectIfExists(database, schema, name, objectType)",
                this.findMethod(DBClient.class, "dropObjectIfExists",
                        String.class, String.class, String.class, String.class));
        assertNotNull("DBClient 缺少级联删除对象入口",
                this.findMethod(DBClient.class, "dropObjectIfExists",
                        String.class, String.class, String.class, String.class, boolean.class));
        // 会话级开关与序列推进同样上提到客户端
        assertNotNull("DBClient 缺少 setForeignKeyChecks(database, enabled)",
                this.findMethod(DBClient.class, "setForeignKeyChecks", String.class, boolean.class));
        assertNotNull("DBClient 缺少 setIdentityInsert(database, schema, table, enabled)",
                this.findMethod(DBClient.class, "setIdentityInsert",
                        String.class, String.class, String.class, boolean.class));
        assertNotNull("DBClient 缺少 restartSequence(database, schema, sequenceName, nextValue)",
                this.findMethod(DBClient.class, "restartSequence",
                        String.class, String.class, String.class, java.math.BigInteger.class));
        // 所有方言客户端都必须能解析到这些入口
        for (Class<?> client : CLIENTS) {
            assertNotNull(client.getSimpleName() + " 缺少 dropObjectIfExists",
                    this.findMethodRecursive(client, "dropObjectIfExists",
                            String.class, String.class, String.class, String.class));
            assertNotNull(client.getSimpleName() + " 缺少 dropTableIfExists",
                    this.findMethodRecursive(client, "dropTableIfExists",
                            String.class, String.class, String.class));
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
