package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.util.db.ShellDBNodeUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.label.FXLabel;

import java.util.List;

/**
 * 字段列表元数据场景。
 *
 * <p>记录页的列信息来自真实树节点 {@code target.columns()}，这里同时校验目录回读结果
 * 与字段信息标签：顺序、主键、自增、生成/虚拟列、默认值、非空、可写性。
 * 重点覆盖 SQLite 的 GENERATED ALWAYS/简写 AS、H2 IDENTITY/GENERATED、PG IDENTITY/GENERATED。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ColumnMetadataScenario implements RecordScenario {

    private static final String TABLE = "QA_COLUMN_META";

    @Override
    public String name() {
        return "column-metadata";
    }

    @Override
    public void run(RecordDriver driver, CoverageMatrix matrix) {
        if (!driver.supportsGeneratedColumns() || !driver.supportsReferentialConstraints()) {
            // 夹具同时包含生成列与 CHECK 约束，服务端缺任一能力时显式 SKIP 整个场景
            for (String cell : List.of("column-order-and-position", "primary-key-and-identity",
                    "generated-and-virtual", "default-and-not-null", "field-info-tags",
                    "composite-key-and-special-names")) {
                RecordAssert.skip(driver, matrix, name(), cell, "当前服务端不支持生成列或 CHECK 约束");
            }
            return;
        }
        driver.dropTable(TABLE);
        this.createFixture(driver);

        try {
            ShellRecordTarget target = driver.tableTarget(TABLE);

            RecordAssert.check(driver, matrix, name(), "column-order-and-position", () -> {
                List<? extends DBColumn> columns = target.columns();
                RecordAssert.equals(expectedNames(driver),
                        columns.stream().map(DBColumn::getName).toList(), "字段顺序与数量");
                for (int i = 0; i < columns.size(); i++) {
                    RecordAssert.equals(i + 1, columns.get(i).getPosition(), "字段 ordinal position");
                }
            });

            RecordAssert.check(driver, matrix, name(), "primary-key-and-identity", () -> {
                DBColumn id = RecordOps.column(target, "ID");
                RecordAssert.isTrue(id.isPrimaryKey(), "ID 应标记为主键");
                RecordAssert.isTrue(id.isAutoIncrement(), "ID 应标记为自增/identity");
                // SQLite 的 INTEGER PRIMARY KEY 在 table_xinfo.notnull 中就是 0（NULL 会触发自增），
                // 不能按 H2/PG 的 NOT NULL 语义断言；显式 NOT NULL 字段在下一步单独校验。
                if (!"sqlite".equals(driver.id())) {
                    RecordAssert.isTrue(!id.isNullable(), "主键列应标记为非空");
                }
            });

            RecordAssert.check(driver, matrix, name(), "generated-and-virtual", () -> {
                if (!driver.supportsGeneratedColumn()) {
                    RecordAssert.skip(driver, matrix, name(), "generated-and-virtual",
                            "当前方言不支持生成列/计算列");
                    return;
                }
                DBColumn total = RecordOps.column(target, "TOTAL");
                RecordAssert.isTrue(total.isGenerated(), "TOTAL 应标记为生成列");
                RecordAssert.isTrue(!total.isDmlWritable(), "生成列不应参与 DML 写入");
                RecordAssert.isTrue(String.valueOf(total.getGeneratedExpression()).contains("QTY"),
                        "生成表达式应可回读: " + total.getGeneratedExpression());
                if ("sqlite".equals(driver.id())) {
                    DBColumn stored = RecordOps.column(target, "TOTAL");
                    RecordAssert.equalsIgnoreCase("STORED", stored.getGeneratedStorage(), "STORED 生成列存储方式");
                    RecordAssert.isTrue(!stored.isVirtual(), "STORED 生成列不应标记 virtual");

                    // SQLite 允许省略 GENERATED ALWAYS，只写 AS (...)，字段列表也必须识别。
                    DBColumn shortForm = RecordOps.column(target, "SHORT");
                    RecordAssert.isTrue(shortForm.isGenerated(), "简写 AS(...) 也应识别为生成列");
                    RecordAssert.equalsIgnoreCase("VIRTUAL", shortForm.getGeneratedStorage(), "简写生成列默认 virtual");
                    RecordAssert.isTrue(shortForm.isVirtual(), "VIRTUAL 生成列应标记 virtual");
                    RecordAssert.isTrue(!shortForm.isDmlWritable(), "VIRTUAL 生成列不应参与 DML 写入");
                }
            });

            RecordAssert.check(driver, matrix, name(), "default-and-not-null", () -> {
                DBColumn code = RecordOps.column(target, "CODE");
                RecordAssert.isTrue(!code.isNullable(), "CODE 应标记为非空");
                RecordAssert.isTrue(String.valueOf(code.getDefaultValue()).contains("NA"),
                        "CODE 默认值应回读: " + code.getDefaultValue());
                DBColumn qty = RecordOps.column(target, "QTY");
                RecordAssert.isTrue(String.valueOf(qty.getDefaultValue()).contains("2"),
                        "QTY 默认值应回读: " + qty.getDefaultValue());
            });

            RecordAssert.check(driver, matrix, name(), "field-info-tags", () -> {
                RecordAssert.isTrue(hasTag(RecordOps.column(target, "ID"), "tag_primaryKey"), "主键字段应带 PK 标签");
                RecordAssert.isTrue(hasTag(RecordOps.column(target, "ID"), "tag_autoIncrement"), "自增字段应带自增标签");
                if (driver.supportsGeneratedColumn()) {
                    RecordAssert.isTrue(hasTag(RecordOps.column(target, "TOTAL"), "tag_generated"), "生成列应带生成列标签");
                }
                if ("sqlite".equals(driver.id())) {
                    RecordAssert.isTrue(hasTag(RecordOps.column(target, "SHORT"), "tag_virtual"), "虚生成列应带虚拟标签");
                }
            });

            this.checkCompositeKey(driver, matrix);
        } finally {
            driver.dropTable(TABLE);
        }
    }

    /**
     * 复合主键 + 带空格列名 + 生成列共存时的字段列表正确性。
     */
    private void checkCompositeKey(RecordDriver driver, CoverageMatrix matrix) {
        String table = "QA_COLUMN_META_COMPOUND";
        driver.dropTable(table);
        // 生成列语法与字符串类型统一走方言能力，不再按 driver.id() 分支。
        String columns = "\"A\" INT NOT NULL, \"B\" INT NOT NULL, \"Select Col\" "
                + driver.stringType(32) + " DEFAULT 'x'";
        if (driver.supportsGeneratedColumn()) {
            columns += ", " + driver.generatedColumnDdl("\"C\"", "INT", "\"A\" + \"B\"");
        }
        columns += ", PRIMARY KEY (\"A\", \"B\")";
        driver.createTable(table, columns);
        try {
            ShellRecordTarget target = driver.tableTarget(table);
            RecordAssert.check(driver, matrix, name(), "composite-key-and-special-names", () -> {
                List<String> expected = driver.supportsGeneratedColumn()
                        ? List.of("A", "B", "Select Col", "C")
                        : List.of("A", "B", "Select Col");
                RecordAssert.equals(expected,
                        target.columns().stream().map(DBColumn::getName).toList(), "复合主键表字段顺序");
                DBColumn a = RecordOps.column(target, "A");
                DBColumn b = RecordOps.column(target, "B");
                RecordAssert.isTrue(a.isPrimaryKey() && b.isPrimaryKey(), "复合主键两列都应标记主键");
                RecordAssert.isTrue(!a.isAutoIncrement() && !b.isAutoIncrement(), "普通主键不应标记自增");
                if (driver.supportsGeneratedColumn()) {
                    DBColumn c = RecordOps.column(target, "C");
                    RecordAssert.isTrue(c.isGenerated(), "生成列应标记生成");
                }
                RecordAssert.isTrue(String.valueOf(RecordOps.column(target, "Select Col").getDefaultValue()).contains("x"),
                        "带空格列名的默认值回读: " + RecordOps.column(target, "Select Col").getDefaultValue());
            });
        } finally {
            driver.dropTable(table);
        }
    }

    /**
     * 按方言建字段元数据夹具。
     */
    private void createFixture(RecordDriver driver) {
        switch (driver.id()) {
            case "h2" -> driver.createTable(TABLE,
                    "\"ID\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2), "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "hsqldb" -> driver.createTable(TABLE,
                    "\"ID\" BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) DEFAULT 'NA' NOT NULL, "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2), "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "sqlite" -> {
                driver.exec("PRAGMA foreign_keys = ON");
                driver.createTable(TABLE,
                        "\"ID\" INTEGER PRIMARY KEY AUTOINCREMENT, "
                                + "\"CODE\" TEXT NOT NULL DEFAULT 'NA', "
                                + "\"QTY\" INT DEFAULT 2 CHECK (\"QTY\" >= 0), "
                                + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2) STORED, "
                                + "\"SHORT\" TEXT AS ('S-' || \"CODE\") VIRTUAL, "
                                + "\"NOTE\" TEXT");
            }
            case "derby" -> driver.createTable(TABLE,
                    "\"ID\" INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2), "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "cockroachdb-live" -> driver.createTable(TABLE,
                    "\"ID\" INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2) STORED, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "postgresql-live" -> driver.createTable(TABLE,
                    "\"ID\" INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2) STORED, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "opengauss-live" -> driver.createTable(TABLE,
                    "\"ID\" BIGSERIAL PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2) STORED, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "kingbase-live" -> driver.createTable(TABLE,
                    "\"ID\" SERIAL PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "mysql-live", "mariadb-live", "greatsql-live", "oceanbase-live" -> driver.createTable(TABLE,
                    "\"ID\" INT AUTO_INCREMENT PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2) STORED, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "sqlserver-live" -> driver.createTable(TABLE,
                    "\"ID\" INT IDENTITY(1,1) PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" AS (\"QTY\" * 2) PERSISTED, "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "db2-live" -> driver.createTable(TABLE,
                    "\"ID\" INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + driver.generatedColumnDdl("\"TOTAL\"", "INT", "\"QTY\" * 2") + ", "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "dameng-live" -> driver.createTable(TABLE,
                    "\"ID\" INT IDENTITY(1,1) PRIMARY KEY, "
                            + "\"CODE\" VARCHAR(32) NOT NULL DEFAULT 'NA', "
                            + "\"QTY\" INT DEFAULT 2, "
                            + "\"TOTAL\" INT GENERATED ALWAYS AS (\"QTY\" * 2), "
                            + "\"NOTE\" VARCHAR(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            case "oracle-live" -> driver.createTable(TABLE,
                    "\"ID\" NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                            + "\"CODE\" VARCHAR2(32) DEFAULT 'NA' NOT NULL, "
                            + "\"QTY\" NUMBER(10) DEFAULT 2, "
                            + "\"TOTAL\" NUMBER(10) GENERATED ALWAYS AS (\"QTY\" * 2) VIRTUAL, "
                            + "\"NOTE\" VARCHAR2(64), "
                            + "CONSTRAINT \"CK_QA_META_QTY\" CHECK (\"QTY\" >= 0)");
            default -> throw new AssertionError("未支持的字段元数据方言: " + driver.id());
        }
    }

    /**
     * 期望字段名顺序。
     */
    private List<String> expectedNames(RecordDriver driver) {
        if ("sqlite".equals(driver.id())) {
            return List.of("ID", "CODE", "QTY", "TOTAL", "SHORT", "NOTE");
        }
        return List.of("ID", "CODE", "QTY", "TOTAL", "NOTE");
    }

    /**
     * 读取字段信息标签。
     */
    private static boolean hasTag(DBColumn column, String tagClass) {
        return RecordFx.onFx(() -> {
            List<FXLabel> labels = ShellDBNodeUtil.generateTags(column);
            return labels.stream().anyMatch(label -> label.getStyleClass().contains(tagClass));
        });
    }
}
