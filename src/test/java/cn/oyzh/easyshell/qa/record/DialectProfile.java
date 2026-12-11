package cn.oyzh.easyshell.qa.record;

/**
 * 真库方言的 DDL 与字面量能力配置。
 *
 * <p>把 SQLServer/DB2/达梦/Oracle 与通用方言的语法差异收敛到一处，场景只调用
 * {@link RecordDriver} 的能力方法，不再用 {@code driver.id()} 散落判断。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class DialectProfile {

    private final String stringTypeName;
    private final String booleanTypeName;
    private final String timestampTypeName;
    private final String generatedSuffix;
    private final boolean computedColumnWithoutType;
    private final boolean explicitIdentityInsert;
    private final boolean oracleDateLiteral;
    private final boolean primaryKeyRequiresNotNull;

    private DialectProfile(String stringTypeName, String booleanTypeName,
                           String timestampTypeName, String generatedSuffix,
                           boolean computedColumnWithoutType, boolean explicitIdentityInsert,
                           boolean oracleDateLiteral, boolean primaryKeyRequiresNotNull) {
        this.stringTypeName = stringTypeName;
        this.booleanTypeName = booleanTypeName;
        this.timestampTypeName = timestampTypeName;
        this.generatedSuffix = generatedSuffix;
        this.computedColumnWithoutType = computedColumnWithoutType;
        this.explicitIdentityInsert = explicitIdentityInsert;
        this.oracleDateLiteral = oracleDateLiteral;
        this.primaryKeyRequiresNotNull = primaryKeyRequiresNotNull;
    }

    /** SQLServer：计算列无类型 + PERSISTED；IDENTITY 需 IDENTITY_INSERT；中文需 NVARCHAR。 */
    public static DialectProfile sqlServer() {
        return new DialectProfile("NVARCHAR", "BIT", "DATETIME2", " PERSISTED",
                true, false, false, false);
    }

    /** DB2：生成列无 STORED 关键字；GENERATED ALWAYS IDENTITY 禁止显式值；主键列需显式 NOT NULL。 */
    public static DialectProfile db2() {
        return new DialectProfile("VARCHAR", "SMALLINT", "TIMESTAMP", "",
                false, false, false, true);
    }

    /** 达梦：IDENTITY 需 SET IDENTITY_INSERT；无 BOOLEAN 原生类型。 */
    public static DialectProfile dameng() {
        return new DialectProfile("VARCHAR", "SMALLINT", "TIMESTAMP", "",
                false, false, false, false);
    }

    /** Oracle：VARCHAR2/NUMBER(1)；DATE 字面量需 TO_DATE；生成列 VIRTUAL。 */
    public static DialectProfile oracle() {
        return new DialectProfile("VARCHAR2", "NUMBER(1)", "TIMESTAMP", " VIRTUAL",
                false, true, true, false);
    }

    public String stringType(int length) {
        return this.stringTypeName + "(" + length + ")";
    }

    public String booleanType() {
        return this.booleanTypeName;
    }

    public String timestampType() {
        return this.timestampTypeName;
    }

    public String bigIntType() {
        return this.oracleDateLiteral ? "NUMBER(19)" : "BIGINT";
    }

    public String primaryKeyColumnDdl() {
        return this.primaryKeyRequiresNotNull
                ? "\"ID\" INT NOT NULL PRIMARY KEY"
                : "\"ID\" INT PRIMARY KEY";
    }

    public String dateLiteral(String value) {
        String quoted = "'" + value.replace("'", "''") + "'";
        return this.oracleDateLiteral
                ? "TO_DATE(" + quoted + ",'YYYY-MM-DD HH24:MI:SS')"
                : quoted;
    }

    public String generatedColumnDdl(String name, String type, String expression) {
        if (this.computedColumnWithoutType) {
            return name + " AS (" + expression + ")" + this.generatedSuffix;
        }
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ")"
                + this.generatedSuffix;
    }

    public Object timestampValue(String text) {
        // Oracle 的 TIMESTAMP 列不接受字符串形式的时间绑定，必须传 Timestamp 对象。
        return this.oracleDateLiteral ? java.sql.Timestamp.valueOf(text) : text;
    }

    public boolean supportsExplicitIdentityInsert() {
        return this.explicitIdentityInsert;
    }
}
