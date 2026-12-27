package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.fx.db.conn.DBConnConfig;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * DB2 集成测试
 * <p>
 * 连接本地 Docker 中的 DB2 实例（见 {@code docker/db2}），校验本项目中实际使用的
 * DB2 LUW 语法与 SYSCAT 元数据查询可以正常执行。
 * <p>
 * 未启动 DB2 时自动跳过，不会导致构建失败。可通过系统属性覆盖连接参数：
 * <pre>
 * -Ddb2.url=jdbc:db2://127.0.0.1:15000/TESTDB -Ddb2.user=db2inst1 -Ddb2.password=easyshell
 * </pre>
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2IntegrationTest {

    private static String url;

    private static String user;

    private static String password;

    private static boolean available;

    /**
     * 检查Environment
     */
    @BeforeClass
    public static void checkEnvironment() {
        url = System.getProperty("db2.url", "jdbc:db2://127.0.0.1:15000/TESTDB");
        user = System.getProperty("db2.user", "db2inst1");
        password = System.getProperty("db2.password", "easyshell");
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("DB2");
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            available = connection.isValid(5);
        } catch (Exception ex) {
            available = false;
        }
    }

    /**
     * 连接
     *
     * @return 处理结果
     * @throws Exception 异常
     */
    private Connection connect() throws Exception {
        Assume.assumeTrue("本地未启动 DB2，跳过集成测试", available);
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("DB2");
        Connection connection = DriverManager.getConnection(url, user, password);
        // 与 ShellDb2ConnManager.useSchema 保持一致
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET CURRENT SCHEMA \"DEMO\"");
        }
        return connection;
    }

    /**
     * URL 构造结果应与约定一致
     */
    @Test
    public void testBuildConnectionString() {
        DBConnConfig config = new DBConnConfig();
        config.setHost("127.0.0.1");
        config.setPort(15000);
        config.setDatabase("TESTDB");
        assertEquals("jdbc:db2://127.0.0.1:15000/TESTDB",
                ShellDb2ConnManager.buildConnectionString(config));

        // 直接粘贴完整 URL 时原样返回
        config.setDatabase("jdbc:db2://10.0.0.1:50000/SAMPLE:sslConnection=true;");
        assertEquals("jdbc:db2://10.0.0.1:50000/SAMPLE:sslConnection=true;",
                ShellDb2ConnManager.buildConnectionString(config));
    }

    /**
     * SET CURRENT SCHEMA 生效，且 VALUES CURRENT SCHEMA 可读取
     */
    @Test
    public void testCurrentSchema() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("VALUES CURRENT SCHEMA")) {
            assertTrue(resultSet.next());
            // CURRENT SCHEMA 为定长字符串，需要去空格
            assertEquals("DEMO", resultSet.getString(1).strip());
        }
    }

    /**
     * 单行虚拟表为 SYSIBM.SYSDUMMY1，不是 Oracle 的 DUAL
     */
    @Test
    public void testSysdummy1() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT 1 FROM SYSIBM.SYSDUMMY1")) {
            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt(1));
        }
    }

    /**
     * OFFSET/FETCH 分页
     */
    @Test
    public void testPagination() throws Exception {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT CODE FROM DEMO.OBJECT_TEST ORDER BY ID OFFSET ? ROWS FETCH NEXT ? ROWS ONLY")) {
            statement.setLong(1, 1);
            statement.setLong(2, 2);
            List<String> codes = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    codes.add(resultSet.getString(1));
                }
            }
            assertEquals(2, codes.size());
            assertEquals(List.of("ROOT-2", "CHILD-1"), codes);
        }
    }

    /**
     * 建表时的自增列、约束与注释可被 SYSCAT 正确读取
     */
    @Test
    public void testTableMetadata() throws Exception {
        try (Connection connection = connect();
             PreparedStatement tables = connection.prepareStatement(
                     "SELECT TABNAME FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'T' ORDER BY TABNAME")) {
            tables.setString(1, "DEMO");
            List<String> names = new ArrayList<>();
            try (ResultSet resultSet = tables.executeQuery()) {
                while (resultSet.next()) {
                    names.add(resultSet.getString(1));
                }
            }
            assertTrue(names.toString(), names.contains("OBJECT_TEST"));
            assertTrue(names.toString(), names.contains("TRIGGER_TARGET"));
            assertTrue(names.toString(), names.contains("COMPLEX_TYPES"));
        }
        // 中文注释
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT REMARKS FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TABNAME = ?")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "OBJECT_TEST");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertEquals("数据库对象测试表", resultSet.getString(1));
            }
        }
        // IDENTITY 列
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COLNAME, TYPENAME, IDENTITY FROM SYSCAT.COLUMNS "
                             + "WHERE TABSCHEMA = ? AND TABNAME = ? AND COLNAME = ?")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "OBJECT_TEST");
            statement.setString(3, "ID");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertEquals("INTEGER", resultSet.getString(2));
                assertEquals("Y", resultSet.getString(3));
            }
        }
    }

    /**
     * 主键/索引/外键元数据
     */
    @Test
    public void testConstraintAndIndexMetadata() throws Exception {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT K.COLNAME FROM SYSCAT.TABCONST C JOIN SYSCAT.KEYCOLUSE K "
                             + "ON C.CONSTNAME = K.CONSTNAME AND C.TABSCHEMA = K.TABSCHEMA AND C.TABNAME = K.TABNAME "
                             + "WHERE C.TABSCHEMA = ? AND C.TABNAME = ? AND C.TYPE = 'P' ORDER BY K.COLSEQ")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "OBJECT_TEST");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertEquals("ID", resultSet.getString(1));
            }
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT I.INDNAME, C.COLNAME, I.UNIQUERULE FROM SYSCAT.INDEXES I "
                             + "JOIN SYSCAT.INDEXCOLUSE C ON I.INDSCHEMA = C.INDSCHEMA AND I.INDNAME = C.INDNAME "
                             + "WHERE I.TABSCHEMA = ? AND I.TABNAME = ? ORDER BY I.INDNAME, C.COLSEQ")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "OBJECT_TEST");
            List<String> indexes = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    indexes.add(resultSet.getString(1));
                }
            }
            assertTrue(indexes.toString(), indexes.contains("IDX_OBJECT_TEST_NAME"));
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT CONSTNAME, DELETERULE FROM SYSCAT.REFERENCES WHERE TABSCHEMA = ? AND TABNAME = ? ORDER BY CONSTNAME")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "OBJECT_TEST");
            List<String> fks = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    if ("FK_OBJECT_TEST_PARENT".equals(resultSet.getString(1))) {
                        fks.add(resultSet.getString(1) + ":" + resultSet.getString(2));
                    }
                }
            }
            assertTrue(fks.toString(), fks.contains("FK_OBJECT_TEST_PARENT:N"));
        }
    }

    /**
     * 视图、触发器、例程元数据
     */
    @Test
    public void testViewTriggerRoutineMetadata() throws Exception {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT TEXT FROM SYSCAT.VIEWS WHERE VIEWSCHEMA = ? AND VIEWNAME = ?")) {
            statement.setString(1, "DEMO");
            statement.setString(2, "V_OBJECT_TEST");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertNotNull(resultSet.getString(1));
            }
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT TRIGNAME, TRIGEVENT FROM SYSCAT.TRIGGERS WHERE TRIGSCHEMA = ? ORDER BY TRIGNAME")) {
            statement.setString(1, "DEMO");
            List<String> triggers = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    triggers.add(resultSet.getString(1) + ":" + resultSet.getString(2));
                }
            }
            assertTrue(triggers.toString(), triggers.contains("TRG_OBJECT_TEST_INSERT:I"));
            assertTrue(triggers.toString(), triggers.contains("TRG_OBJECT_TEST_UPDATE:U"));
        }
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT ROUTINENAME, ROUTINETYPE FROM SYSCAT.ROUTINES WHERE ROUTINESCHEMA = ? ORDER BY ROUTINENAME")) {
            statement.setString(1, "DEMO");
            List<String> routines = new ArrayList<>();
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    routines.add(resultSet.getString(1) + ":" + resultSet.getString(2));
                }
            }
            assertTrue(routines.toString(), routines.contains("F_ADD:F"));
            assertTrue(routines.toString(), routines.contains("P_RESET_STATUS:P"));
        }
    }

    /**
     * 序列取值：DB2 使用 NEXT VALUE FOR / PREVIOUS VALUE FOR
     */
    @Test
    public void testSequenceValues() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            long next = queryLong(statement, "VALUES NEXT VALUE FOR DEMO.SEQ_OBJECT");
            // 序列的起点为 1000，多次运行后当前值会递增，这里只校验语义正确性
            assertTrue("序列当前值应不小于起始值，实际：" + next, next >= 1000L);
            long previous = queryLong(statement, "VALUES PREVIOUS VALUE FOR DEMO.SEQ_OBJECT");
            assertEquals("PREVIOUS VALUE FOR 应等于刚取到的 NEXT VALUE", next, previous);
            long nextAgain = queryLong(statement, "VALUES NEXT VALUE FOR DEMO.SEQ_OBJECT");
            assertTrue("NEXT VALUE FOR 应递增", nextAgain > next);
        }
    }

    /**
     * IDENTITY 当前值
     */
    @Test
    public void testIdentityLocal() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            long value = queryLong(statement, "VALUES IDENTITY_VAL_LOCAL()");
            assertTrue("IDENTITY_VAL_LOCAL 应返回非负值，实际：" + value, value >= 0);
        }
    }

    /**
     * DB2 中空字符串与 NULL 语义不同
     */
    @Test
    public void testEmptyStringIsNotNull() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT CASE WHEN '' IS NULL THEN 1 ELSE 0 END FROM SYSIBM.SYSDUMMY1")) {
                assertTrue(resultSet.next());
                assertEquals("DB2 中空字符串不等于 NULL", 0, resultSet.getInt(1));
            }
        }
    }

    /**
     * CLOB/BLOB/XML 大字段可正常写入与读取
     */
    @Test
    public void testLobRoundTrip() throws Exception {
        String marker = "LOB-" + System.nanoTime();
        byte[] binary = new byte[]{1, 2, 3, 4};
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO DEMO.COMPLEX_TYPES (VARCHAR_VALUE, CLOB_VALUE, BLOB_VALUE, XML_VALUE) "
                            + "VALUES (?, ?, ?, ?)")) {
                insert.setString(1, marker);
                insert.setString(2, "简历内容");
                insert.setBytes(3, binary);
                insert.setString(4, "<profile><a>1</a></profile>");
                assertEquals(1, insert.executeUpdate());
            }
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT CLOB_VALUE, BLOB_VALUE, XML_VALUE FROM DEMO.COMPLEX_TYPES WHERE VARCHAR_VALUE = ?")) {
                select.setString(1, marker);
                try (ResultSet resultSet = select.executeQuery()) {
                    assertTrue(resultSet.next());
                    assertEquals("简历内容", resultSet.getString(1));
                    assertEquals(4, resultSet.getBytes(2).length);
                    assertTrue(resultSet.getString(3).contains("<profile>"));
                }
            }
            connection.rollback();
        }
    }

    /**
     * 查询前声明参数类型可避免 DB2 对 NULL 参数的类型推断报错
     */
    @Test
    public void testNullParameterWithType() throws Exception {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM DEMO.OBJECT_TEST WHERE ID = ?")) {
            statement.setNull(1, Types.INTEGER);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertTrue(resultSet.getInt(1) >= 0);
            }
        }
    }

    /**
     * 大字段必须在结果集关闭前物化，否则 JCC 返回的 Lob 会失效。
     */
    @Test
    public void testComplexTypesAreMaterializedBeforeResultSetClose() throws Exception {
        List<Object> values = new ArrayList<>();
        DBColumns<Db2Column> columns;
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM DEMO.COMPLEX_TYPES WHERE CLOB_VALUE IS NOT NULL "
                             + "ORDER BY ID FETCH FIRST 1 ROW ONLY");
             ResultSet resultSet = statement.executeQuery()) {
            assertTrue(resultSet.next());
            columns = ShellDb2Helper.parseColumns(resultSet);
            assertEquals(Integer.valueOf(Types.CLOB), columns.column("CLOB_VALUE").getJdbcType());
            assertEquals(Integer.valueOf(Types.BLOB), columns.column("BLOB_VALUE").getJdbcType());
            for (Db2Column column : columns) {
                values.add(ShellDb2DataUtil.materialize(resultSet, column));
            }
        }

        int clobIndex = columns.index("CLOB_VALUE");
        int blobIndex = columns.index("BLOB_VALUE");
        int xmlIndex = columns.index("XML_VALUE");
        assertFalse("CLOB 不应继续持有结果集对象", values.get(clobIndex) instanceof Clob);
        assertFalse("BLOB 不应继续持有结果集对象", values.get(blobIndex) instanceof Blob);
        assertTrue(values.get(clobIndex).toString().contains("EasyShell DB2"));
        assertArrayEquals(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A},
                (byte[]) values.get(blobIndex));
        assertTrue(values.get(xmlIndex).toString().contains("<record>"));
        // 结果集关闭后再次规整也不应依赖 JDBC Lob
        assertEquals(values.get(clobIndex), ShellDb2DataUtil.valueStandardization(values.get(clobIndex)));
        assertArrayEquals((byte[]) values.get(blobIndex),
                (byte[]) ShellDb2DataUtil.valueStandardization(values.get(blobIndex)));
    }

    /**
     * DB2 JCC 不接受 Types.NULL，空值应使用字段真实 JDBC 类型。
     */
    @Test
    public void testNullValuesCanBeInsertedWithJdbcType() throws Exception {
        String marker = "NULL-" + System.nanoTime();
        try (Connection connection = connect()) {
            DBColumns<Db2Column> columns;
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT * FROM DEMO.COMPLEX_TYPES WHERE 1 = 0");
                 ResultSet resultSet = statement.executeQuery()) {
                columns = ShellDb2Helper.parseColumns(resultSet);
            }
            List<Db2Column> insertColumns = columns.stream()
                    .filter(column -> !column.isAutoIncrement())
                    .filter(column -> !"CREATED_AT".equalsIgnoreCase(column.getName()))
                    .filter(column -> !"VIRTUAL_TEXT".equalsIgnoreCase(column.getName()))
                    .toList();
            for (Db2Column column : insertColumns) {
                assertTrue(column.getName() + " 缺少 JDBC 类型",
                        column.getJdbcType() != null && column.getJdbcType() != Types.NULL);
            }
            String fallbackMarker = marker + "-catalog";
            try {
                insertNullRow(connection, insertColumns, marker);

                // UI 新建记录通常使用 SYSCAT 字段元数据，此时没有 JDBC 类型，应回退为 setObject(null)
                List<Db2Column> catalogColumns = insertColumns.stream().map(column -> {
                    Db2Column copy = new Db2Column();
                    copy.copy(column);
                    copy.setJdbcType(null);
                    return copy;
                }).toList();
                insertNullRow(connection, catalogColumns, fallbackMarker);
            } finally {
                // 断言失败时也清理测试行，避免残留数据把 identity 序列拖入冲突导致后续运行假失败
                try (PreparedStatement cleanup = connection.prepareStatement(
                        "DELETE FROM DEMO.COMPLEX_TYPES WHERE VARCHAR_VALUE IN (?, ?)")) {
                    cleanup.setString(1, marker);
                    cleanup.setString(2, fallbackMarker);
                    cleanup.executeUpdate();
                }
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM DEMO.COMPLEX_TYPES WHERE VARCHAR_VALUE IN (?, ?)")) {
                statement.setString(1, marker);
                statement.setString(2, fallbackMarker);
                try (ResultSet resultSet = statement.executeQuery()) {
                    assertTrue(resultSet.next());
                    assertEquals(0, resultSet.getInt(1));
                }
            }
        }
    }

    /**
     * 插入Null行
     *
     * @param connection 连接
     * @param insertColumns 插入Columns
     * @param marker 参数
     * @throws Exception 异常
     */
    private void insertNullRow(Connection connection, List<Db2Column> insertColumns, String marker)
            throws Exception {
            String names = insertColumns.stream()
                    .map(column -> "\"" + column.getName() + "\"")
                    .collect(java.util.stream.Collectors.joining(", "));
            String placeholders = String.join(", ", java.util.Collections.nCopies(insertColumns.size(), "?"));
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO DEMO.COMPLEX_TYPES (" + names + ") VALUES (" + placeholders + ")")) {
                int index = 1;
                for (Db2Column column : insertColumns) {
                    if ("VARCHAR_VALUE".equalsIgnoreCase(column.getName())) {
                        statement.setString(index, marker);
                    } else {
                        ShellDb2Client.bindNullValue(statement, column, index);
                    }
                    index++;
                }
                assertEquals(1, statement.executeUpdate());
            }
    }

    /**
     * DB2 执行计划：EXPLAIN PLAN FOR + EXPLAIN_OPERATOR，不使用 Oracle 的 PLAN_TABLE
     */
    @Test
    public void testExplainPlan() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            String explainSql = "EXPLAIN PLAN FOR SELECT ID, CODE FROM DEMO.OBJECT_TEST WHERE ID = 1";
            try {
                statement.execute(explainSql);
            } catch (java.sql.SQLException ex) {
                // 解释表不存在时先创建再重试；建到 DB2 默认读取的 SYSTOOLS 模式，
                // 参数顺序为 (toolname, action, tablespace, objectschema)
                Assume.assumeTrue("无法创建解释表：" + ex, ShellDb2Helper.isObjectNotExists(ex));
                try (java.sql.CallableStatement call = connection.prepareCall(
                        "CALL SYSPROC.SYSINSTALLOBJECTS('EXPLAIN', 'C', "
                                + "CAST(NULL AS VARCHAR(128)), 'SYSTOOLS')")) {
                    call.execute();
                } catch (Exception ignored) {
                    // 已存在时忽略
                }
                statement.execute(explainSql);
            }
            // 解释数据可能落在当前模式，也可能落在 SYSTOOLS（DB2 11.5 默认解释表模式），
            // 因此按最新 EXPLAIN_TIME 定位实际写入的解释表所在模式
            java.sql.Timestamp latest = null;
            String explainSchema = null;
            for (String candidate : new String[]{"DEMO", "SYSTOOLS"}) {
                try (ResultSet resultSet = statement.executeQuery(
                        "SELECT MAX(EXPLAIN_TIME) AS T FROM " + candidate + ".EXPLAIN_INSTANCE")) {
                    if (resultSet.next()) {
                        java.sql.Timestamp time = resultSet.getTimestamp("T");
                        if (time != null && (latest == null || time.after(latest))) {
                            latest = time;
                            explainSchema = candidate;
                        }
                    }
                } catch (java.sql.SQLException ignored) {
                    // 该模式下没有解释表
                }
            }
            assertNotNull("未找到任何解释表", explainSchema);
            int operators = 0;
            try (ResultSet resultSet = statement.executeQuery("""
                    SELECT OPERATOR_ID, OPERATOR_TYPE, TOTAL_COST
                    FROM %s.EXPLAIN_OPERATOR
                    WHERE EXPLAIN_TIME = (SELECT MAX(EXPLAIN_TIME) FROM %s.EXPLAIN_INSTANCE)
                    ORDER BY OPERATOR_ID
                    """.formatted(explainSchema, explainSchema))) {
                while (resultSet.next()) {
                    operators++;
                }
            }
            assertTrue("执行计划应至少包含一个算子，模式：" + explainSchema, operators > 0);
        }
    }

    /**
     * 模式列表不隐藏默认模式：用户模式与系统模式都应可见
     */
    @Test
    public void testSchemaListKeepsDefaultSchemas() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT SCHEMANAME FROM SYSCAT.SCHEMATA ORDER BY SCHEMANAME")) {
            List<String> names = new ArrayList<>();
            while (resultSet.next()) {
                names.add(resultSet.getString(1).strip());
            }
            assertTrue("模式列表应包含用户模式 DEMO：" + names, names.contains("DEMO"));
            assertTrue("模式列表不应隐藏默认系统模式：" + names,
                    names.stream().anyMatch(name -> name.startsWith("SYS")));
        }
    }

    /**
     * 模式查询语句不应带 SYS 前缀过滤
     */
    @Test
    public void testSchemaQueryHasNoSystemFilter() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Paths.get(
                "src/main/java/cn/oyzh/easyshell/db2/ShellDb2Client.java"));
        assertTrue(source.contains("FROM SYSCAT.SCHEMATA"));
        assertFalse("模式查询不应过滤 SYS 前缀模式", source.contains("NOT LIKE 'SYS%'"));
    }

    /**
     * 自增列的起始值与步长来自 SYSCAT.COLIDENTATTRIBUTES，表 DDL 应保留 IDENTITY
     */
    @Test
    public void testTableDefinitionKeepsIdentity() throws Exception {
        try (Connection connection = connect()) {
            String ddl = ShellDb2Helper.getTableDefinition(connection, "DEMO", "OBJECT_TEST");
            assertNotNull(ddl);
            assertTrue(ddl, ddl.startsWith("CREATE TABLE \"DEMO\".\"OBJECT_TEST\""));
            assertTrue(ddl, ddl.contains("GENERATED BY DEFAULT AS IDENTITY"));
            assertTrue(ddl, ddl.contains("PRIMARY KEY"));
            assertTrue(ddl, ddl.contains("\"CODE\""));
            // 目录值带定长补白，生成的标识符不能残留空格
            java.util.regex.Matcher quoted = java.util.regex.Pattern.compile("\"([^\"]*)\"").matcher(ddl);
            while (quoted.find()) {
                assertEquals("标识符含补白：" + quoted.group(1), quoted.group(1).strip(), quoted.group(1));
            }
        }
    }

    /**
     * 序列类型名称需要关联 SYSCAT.DATATYPES 才能取到
     */
    @Test
    public void testSequenceDefinitionKeepsDataType() throws Exception {
        try (Connection connection = connect()) {
            String ddl = ShellDb2Helper.getSequenceDefinition(connection, "DEMO", "SEQ_OBJECT");
            assertNotNull(ddl);
            assertTrue(ddl, ddl.startsWith("CREATE SEQUENCE"));
            assertTrue(ddl, ddl.contains("AS BIGINT"));
            assertTrue(ddl, ddl.contains("START WITH"));
        }
    }

    /**
     * 过程参数查询：SYSCAT.ROUTINEPARMS 通过 SPECIFICNAME 关联 SYSCAT.ROUTINES 过滤例程类型
     */
    @Test
    public void testRoutineParamsQuery() throws Exception {
        try (Connection connection = connect();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("""
                     SELECT P.ORDINAL, P.PARMNAME, P.TYPENAME
                     FROM SYSCAT.ROUTINEPARMS P
                     JOIN SYSCAT.ROUTINES R
                       ON R.ROUTINESCHEMA = P.ROUTINESCHEMA
                      AND R.ROUTINENAME = P.ROUTINENAME
                      AND R.SPECIFICNAME = P.SPECIFICNAME
                     WHERE P.ROUTINESCHEMA = 'DEMO'
                       AND P.ROUTINENAME = 'P_RESET_STATUS'
                       AND R.ROUTINETYPE = 'P'
                       AND P.ORDINAL > 0
                     ORDER BY P.ORDINAL
                     """)) {
            List<String> names = new ArrayList<>();
            while (resultSet.next()) {
                names.add(resultSet.getString("PARMNAME").strip());
            }
            assertEquals("过程参数数量不符：" + names, 1, names.size());
            assertTrue(names.toString(), names.contains("P_CODE"));
        }
    }

    /**
     * 查询Long
     *
     * @param statement 参数
     * @param sql SQL
     * @return 处理结果
     * @throws Exception 异常
     */
    private long queryLong(Statement statement, String sql) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            return resultSet.getLong(1);
        }
    }
}
