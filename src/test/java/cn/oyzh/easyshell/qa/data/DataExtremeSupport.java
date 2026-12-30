package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * 数据转储 / 运行 SQL 极端矩阵共用夹具。
 *
 * <p>只使用所有关系型方言都具备的通用列类型，方言特有对象由各 lane 自行构造。
 * 所有断言都落在真实数据库回读值上，不把「文件里出现过字符串」当成通过。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class DataExtremeSupport {

    /** 单引号、双引号、分号、逗号、反斜杠、控制字符、中文与 4 字节 emoji 混合值。 */
    public static final String EXTREME_TEXT =
            "前缀'O'\"Q\";分号,逗号\\反斜杠\n\r\t中文😀尾";

    /** 超过普通 VARCHAR(1000) 的长文本，仍放在 VARCHAR(4000) 内以兼容全部方言。 */
    public static final String LONG_TEXT = "长😀".repeat(500);

    /** 分隔符与引号本身就是数据，用于 csv/txt/json/xml 导出回环。 */
    public static final String DELIMITER_TEXT = "a;b,c\"d'e\\f";

    /** 高精度数值文本，避免二进制浮点误差。 */
    public static final String NUMERIC_TEXT = "12345678901234567890.1234567890";
    private static final String IRIS_NUMERIC_TEXT = "123456.1234567890";

    /** IRIS NUMERIC/DECIMAL 有效总精度为 16 位，超出会被引擎拒收或舍入。 */
    public static String numericText(DbDriver driver) {
        return driver != null && driver.dialect() == DBDialect.IRIS ? IRIS_NUMERIC_TEXT : NUMERIC_TEXT;
    }

    /** 极端值表的名称。 */
    public static final String TABLE = "qa_extreme_data";

    /** 验证单表隔离时使用的旁表。 */
    public static final String OTHER_TABLE = "qa_extreme_other";

    private DataExtremeSupport() {
    }

    /**
     * 生成 SQL 字符串字面量。MySQL/MariaDB 默认 sql_mode 需要转义反斜杠。
     */
    public static String literal(String value, boolean escapeBackslash) {
        if (value == null) {
            return "NULL";
        }
        String escaped = value.replace("'", "''");
        if (escapeBackslash) {
            escaped = escaped.replace("\\", "\\\\");
        }
        return "'" + escaped + "'";
    }

    /**
     * 生成方言安全的字符串字面量。SQLServer 必须用 N 前缀保留 Unicode 字符。
     */
    public static String sqlLiteral(DbDriver driver, String value, boolean escapeBackslash) {
        String result = literal(value, escapeBackslash);
        return driver != null && driver.dialect() == DBDialect.SQLSERVER ? "N" + result : result;
    }

    /**
     * 生成方言安全的时间字面量。Oracle 不按固定格式隐式转换裸字符串。
     */
    public static String sqlTimestampLiteral(DbDriver driver, String value) {
        if (driver != null && driver.dialect() == DBDialect.ORACLE) {
            return "TIMESTAMP '" + value + "'";
        }
        return "'" + value + "'";
    }

    /**
     * 生成限定对象名。schema 为空时（SQLite）只写对象名。
     */
    public static String qname(DbDriver driver, String schema, String name) {
        return schema == null || schema.isBlank()
                ? driver.quote(name)
                : driver.quote(schema) + "." + driver.quote(name);
    }

    /**
     * 生成只含主键的辅助表 DDL。显式命名主键，避免数据库生成名在转储恢复后撞名。
     */
    public static String simpleTableDdl(DbDriver driver, String schema, String table) {
        String primaryKey = "pk_" + table;
        return "CREATE TABLE " + qname(driver, schema, table) + " ("
                + driver.quote("ID") + " INTEGER NOT NULL, "
                + "CONSTRAINT " + driver.quote(primaryKey) + " PRIMARY KEY ("
                + driver.quote("ID") + "))";
    }

    /**
     * 建极端值表。使用通用类型以保证九种方言都能执行。
     */
    public static void createTable(DbDriver driver, String schema, String table, boolean escapeBackslash) {
        createTable(driver, schema, table, escapeBackslash, true);
    }

    /**
     * 建极端值表。真库 lane 使用全局唯一表名时可跳过 DROP，避免方言的 IF EXISTS 差异。
     */
    public static void createTable(DbDriver driver, String schema, String table,
                                   boolean escapeBackslash, boolean dropFirst) {
        String name = qname(driver, schema, table);
        if (dropFirst) {
            driver.execute("DROP TABLE IF EXISTS " + name);
        }
        boolean db2 = driver.dialect() == DBDialect.DB2;
        boolean sqlServer = driver.dialect() == DBDialect.SQLSERVER;
        String textType = sqlServer ? "NVARCHAR(4000)" : "VARCHAR(4000)";
        String numberType = driver.dialect() == DBDialect.IRIS ? "NUMERIC(16,10)" : db2 ? "DECIMAL(31,10)" : "DECIMAL(38,10)";
        String timestampType = sqlServer ? "DATETIME2"
                : driver.dialect() == DBDialect.KINGBASE ? "DATETIME" : "TIMESTAMP";
        String primaryKey = "pk_" + table;
        driver.execute("CREATE TABLE " + name + " ("
                + driver.quote("ID") + " INTEGER NOT NULL, "
                + driver.quote("C_TEXT") + " " + textType + ", "
                + driver.quote("C_LONG") + " " + textType + ", "
                + driver.quote("C_NUM") + " " + numberType + ", "
                + driver.quote("C_TS") + " " + timestampType + ", "
                + "CONSTRAINT " + driver.quote(primaryKey) + " PRIMARY KEY ("
                + driver.quote("ID") + "))");
        insertRows(driver, schema, table, escapeBackslash);
    }

    /**
     * 写入三行极端数据，分页转储时会跨页。
     */
    public static void insertRows(DbDriver driver, String schema, String table, boolean escapeBackslash) {
        String name = qname(driver, schema, table);
        driver.execute("INSERT INTO " + name + " ("
                + driver.quote("ID") + "," + driver.quote("C_TEXT") + ","
                + driver.quote("C_LONG") + "," + driver.quote("C_NUM") + ","
                + driver.quote("C_TS") + ") VALUES (1,"
                + sqlLiteral(driver, EXTREME_TEXT, escapeBackslash) + ","
                + sqlLiteral(driver, LONG_TEXT, escapeBackslash) + ","
                + numericText(driver) + "," + sqlTimestampLiteral(driver, "2026-12-12 23:59:59") + ")");
        driver.execute("INSERT INTO " + name + " ("
                + driver.quote("ID") + "," + driver.quote("C_TEXT") + ","
                + driver.quote("C_LONG") + "," + driver.quote("C_NUM") + ","
                + driver.quote("C_TS") + ") VALUES (2,NULL,"
                + sqlLiteral(driver, "", escapeBackslash) + ",-0.0000000001,"
                // 避开 1970-01-01 00:00:01 在 +08:00 等非 UTC 时区被 TIMESTAMP 判定越界
                + sqlTimestampLiteral(driver, "1970-01-02 00:00:00") + ")");
        driver.execute("INSERT INTO " + name + " ("
                + driver.quote("ID") + "," + driver.quote("C_TEXT") + ","
                + driver.quote("C_LONG") + "," + driver.quote("C_NUM") + ","
                + driver.quote("C_TS") + ") VALUES (3,"
                + sqlLiteral(driver, "   ", escapeBackslash) + ","
                + sqlLiteral(driver, DELIMITER_TEXT, escapeBackslash) + ",0,NULL)");
    }

    /**
     * 执行转储，分页大小刻意设小以触发多页读取与批量插入。
     */
    public static void dump(DbDriver driver, ShellDataAdapter adapter, String scope,
                            Path file, String tableName, byte dumpType, byte dataType,
                            int queryLimit) throws Exception {
        DBDataDumpHandler handler = (DBDataDumpHandler) adapter.createDumpHandler(driver.client(), scope);
        handler.dumpFile(file.toFile());
        handler.setTableName(tableName);
        handler.setDumpType(dumpType);
        handler.setDataType(dataType);
        handler.setQueryLimit(queryLimit);
        handler.doAction();
    }

    /**
     * 执行 SQL 文件。
     */
    public static void run(DbDriver driver, ShellDataAdapter adapter, String scope,
                           Path file, boolean continueWithErrors) throws Exception {
        DBDataRunFileHandler<String> handler =
                (DBDataRunFileHandler<String>) adapter.createRunFileHandler(driver.client(), scope);
        handler.file(file.toFile());
        handler.setContinueWithErrors(continueWithErrors);
        handler.doAction();
    }

    /**
     * 读取单行单列字符串。
     */
    public static String scalar(DbDriver driver, String sql) {
        return ScenarioAssert.queryString(driver, sql);
    }

    /**
     * 断言极端值逐项回读一致。数值和时间按类型语义比较，避免驱动格式差异误报。
     */
    public static void assertExtremeValues(DbDriver driver, String schema, String table,
                                           boolean exactDecimal) {
        String name = qname(driver, schema, table);
        ScenarioAssert.equals(EXTREME_TEXT,
                scalar(driver, "SELECT " + driver.quote("C_TEXT") + " AS V FROM " + name
                        + " WHERE " + driver.quote("ID") + " = 1"), "极端文本必须逐字回读");
        ScenarioAssert.equals(LONG_TEXT,
                scalar(driver, "SELECT " + driver.quote("C_LONG") + " AS V FROM " + name
                        + " WHERE " + driver.quote("ID") + " = 1"), "长文本必须完整回读");
        if (exactDecimal) {
            BigDecimal number = new BigDecimal(Objects.toString(scalar(driver,
                    "SELECT " + driver.quote("C_NUM") + " AS V FROM " + name
                            + " WHERE " + driver.quote("ID") + " = 1"), "0"));
            ScenarioAssert.equals(new BigDecimal(numericText(driver)).stripTrailingZeros(),
                    number.stripTrailingZeros(), "高精度数值必须回读一致");
        }
        String timestamp = scalar(driver, "SELECT " + driver.quote("C_TS") + " AS V FROM " + name
                + " WHERE " + driver.quote("ID") + " = 1");
        ScenarioAssert.isTrue(timestamp != null && timestamp.startsWith("2026-12-12 23:59:59"),
                "时间值必须回读一致: " + timestamp);
        ScenarioAssert.equals("3",
                scalar(driver, "SELECT COUNT(*) AS V FROM " + name), "行数必须一致");
    }

    /**
     * 写入 UTF-8 BOM 与混合换行的 SQL 文件，验证解析入口不被文件外形干扰。
     */
    public static void writeAdversarialScript(Path file, DbDriver driver, String schema,
                                              String table, boolean escapeBackslash) throws Exception {
        String name = qname(driver, schema, table);
        String text = sqlLiteral(driver, "字符串里的分号;与引号'和\"以及反斜杠\\", escapeBackslash);
        String script = "\uFEFF-- BOM + 注释里的分号 ;\r\n"
                + "/* 块注释里的分号 ; 和换行\n仍然 Comments */\n"
                + "CREATE TABLE " + name + " (\r\n"
                + "  " + driver.quote("ID") + " INTEGER NOT NULL,\r\n"
                + "  " + driver.quote("C_TEXT")
                + (driver.dialect() == DBDialect.SQLSERVER ? " NVARCHAR(500)" : " VARCHAR(500)") + ",\r\n"
                + "  CONSTRAINT " + driver.quote("pk_" + table) + " PRIMARY KEY ("
                + driver.quote("ID") + ")\r\n"
                + ");\n"
                + "INSERT INTO " + name + " (" + driver.quote("ID") + ","
                + driver.quote("C_TEXT") + ") VALUES (10," + text + ");\r\n"
                + "INSERT INTO " + name + " (" + driver.quote("ID") + ","
                + driver.quote("C_TEXT") + ") VALUES (11,'正常');\n";
        Files.writeString(file, script, StandardCharsets.UTF_8);
    }

    /**
     * 写入「有效语句 → 非法语句 → 有效语句」脚本，用于停止/续跑语义验证。
     */
    public static void writeErrorScript(Path file, DbDriver driver, String schema,
                                        String table) throws Exception {
        String name = qname(driver, schema, table);
        Files.writeString(file,
                simpleTableDdl(driver, schema, table) + ";\n"
                        + "INSERT INTO " + name + " (" + driver.quote("ID") + ") VALUES (10);\n"
                        + "THIS IS NOT VALID SQL;\n"
                        + "INSERT INTO " + name + " (" + driver.quote("ID") + ") VALUES (11);\n",
                StandardCharsets.UTF_8);
    }

    /**
     * 写入千级批量 INSERT 脚本。
     */
    public static void writeLargeScript(Path file, DbDriver driver, String schema,
                                        String table, int count) throws Exception {
        String name = qname(driver, schema, table);
        StringBuilder sb = new StringBuilder(simpleTableDdl(driver, schema, table)).append(";\n");
        for (int i = 1; i <= count; i++) {
            sb.append("INSERT INTO ").append(name).append(" (")
                    .append(driver.quote("ID")).append(") VALUES (").append(i).append(");\n");
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }
}
