package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.record.H2RecordSqlGenerator;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.view.H2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.data.h2.util.H2SqlSchemaRewriter;
import org.junit.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import cn.oyzh.easyshell.util.h2.ShellH2DataUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * H2 SQL 生成器测试：标识符、字面量、建表、视图、记录语句。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class H2GeneratorSqlTest {

    /**
     * 测试QuoteUnquote
     */
    @Test
    public void testQuoteAndUnquote() {
        // quote 原样加引号，避免标识符大小写歧义；名称大小写由调用方（INFORMATION_SCHEMA）保证
        assertEquals("\"item\"", H2GeneratorUtil.quote("item"));
        assertEquals("\"ITEM\"", H2GeneratorUtil.quote("ITEM"));
        assertEquals("\"item_view\"", H2GeneratorUtil.quote("\"item_view\""));
        assertEquals("\"Name\"", H2GeneratorUtil.quote("\"Name\""));
        assertEquals("item", H2GeneratorUtil.unquote("\"item\""));
        assertEquals("ITEM", H2GeneratorUtil.unquote("ITEM"));
    }

    /**
     * 测试Literal
     */
    @Test
    public void testLiteral() {
        assertEquals("NULL", H2GeneratorUtil.literal(null));
        assertEquals("'one'", H2GeneratorUtil.literal("one"));
        // 单引号按 SQL 标准转义
        assertEquals("'it''s'", H2GeneratorUtil.literal("it's"));
        assertEquals("10", H2GeneratorUtil.literal(10));
        assertEquals("1.5", H2GeneratorUtil.literal(1.5));
        assertEquals("true", H2GeneratorUtil.literal(Boolean.TRUE));
    }

    /**
     * 测试StripSemicolonRequire名称
     */
    @Test
    public void testStripSemicolonAndRequireName() {
        assertEquals("SELECT 1", H2GeneratorUtil.stripSemicolon("SELECT 1;"));
        assertEquals("SELECT 1", H2GeneratorUtil.stripSemicolon("SELECT 1"));
        assertThrows(IllegalArgumentException.class, () -> H2GeneratorUtil.requireName(null));
        assertThrows(IllegalArgumentException.class, () -> H2GeneratorUtil.requireName("  "));
        H2GeneratorUtil.requireName("ok");
    }

    /**
     * 测试创建表GeneratesQuotedDefinitions
     */
    @Test
    public void testCreateTableGeneratesQuotedDefinitions() {
        // 列名来自 INFORMATION_SCHEMA.COLUMNS，均为大写
        H2Column id = new H2Column();
        id.setName("ID");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        H2Column name = new H2Column();
        name.setName("NAME");
        name.setType("VARCHAR");
        name.setSize(20);
        name.setDefaultValue("'anon'");

        String sql = H2TableCreateSqlGenerator.createTable("ITEM", List.of(id, name), null);
        assertTrue(sql, sql.contains("CREATE TABLE \"ITEM\""));
        assertTrue(sql, sql.contains("\"ID\" INTEGER PRIMARY KEY"));
        assertTrue(sql, sql.contains("\"NAME\" VARCHAR"));
        assertTrue(sql, sql.contains("DEFAULT 'anon'"));
    }

    /**
     * 测试创建表RejectsInvalid输入
     */
    @Test
    public void testCreateTableRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> H2TableCreateSqlGenerator.createTable(null, List.of(new H2Column()), null));
        assertThrows(IllegalArgumentException.class,
                () -> H2TableCreateSqlGenerator.createTable("t", List.of(), null));
    }

    /**
     * 测试创建视图RoundTrip
     */
    @Test
    public void testCreateViewRoundTrip() {
        String sql = H2ViewCreateSqlGenerator.createView("item_view",
                "SELECT \"ID\" FROM item");
        assertTrue(sql, sql.contains("CREATE VIEW"));
        assertTrue(sql, sql.contains("\"item_view\""));
        // createSql 中的定义可反解析
        String definition = H2ViewCreateSqlGenerator.viewDefinition(sql);
        assertTrue(definition, definition.contains("SELECT"));
        String preview = H2ViewCreateSqlGenerator.createViewPreview("item_view",
                "SELECT 1");
        assertTrue(preview.contains("CREATE VIEW"));
    }

    /**
     * 测试记录插入SQL
     */
    @Test
    public void testRecordInsertSql() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("ID", 1);
        values.put("NAME", "one");
        values.put("NOTE", null);
        String sql = H2RecordSqlGenerator.insert("item", values.keySet(), values);
        assertEquals("INSERT INTO \"item\" (\"ID\", \"NAME\", \"NOTE\") VALUES (1, 'one', NULL);", sql);

        // 值缺失时按 NULL 处理
        Map<String, Object> partial = new HashMap<>();
        partial.put("ID", 2);
        String partialSql = H2RecordSqlGenerator.insert("item", List.of("ID", "NAME"), partial);
        assertTrue(partialSql, partialSql.contains("NULL"));

        assertThrows(IllegalArgumentException.class,
                () -> H2RecordSqlGenerator.insert("t", List.of(), Map.of()));
        assertThrows(IllegalArgumentException.class,
                () -> H2RecordSqlGenerator.insert(null, List.of("ID"), Map.of()));
    }

    /**
     * 测试Generated列ExcludedInExport写入器Flow
     */
    @Test
    public void testGeneratedColumnExcludedInExportWriterFlow() {
        // H2DataFileWriter 导出时排除生成列，生成器侧保证定义不参与 insert 列名
        H2Column id = new H2Column();
        id.setName("id");
        id.setType("INTEGER");
        H2Column computed = new H2Column();
        computed.setName("computed");
        computed.setType("INTEGER");
        computed.setGenerated(true);
        computed.setGeneratedExpression("ID * 2");

        assertFalse(id.isGenerated());
        assertTrue(computed.isGenerated());
        assertEquals("ID * 2", computed.getGeneratedExpression());
    }

    /**
     * 测试H2数据TypesPreservePrecisionStrongTyping
     */
    @Test
    public void testH2DataTypesPreservePrecisionAndStrongTyping() {
        H2Column amount = new H2Column("amount");
        amount.setType("NUMERIC");
        amount.setSize(12);
        amount.setDigits(2);
        assertEquals("\"amount\" NUMERIC(12,2)", H2TableCreateSqlGenerator.columnDefinition(amount));

        H2Column id = new H2Column("id");
        id.setType("INTEGER");
        id.setSize(32);
        assertEquals("\"id\" INTEGER", H2TableCreateSqlGenerator.columnDefinition(id));

        H2Column name = new H2Column("name");
        name.setType("CHARACTER VARYING");
        name.setSize(40);
        assertEquals("\"name\" CHARACTER VARYING(40)",
                H2TableCreateSqlGenerator.columnDefinition(name));

        H2Column generated = new H2Column("calculated");
        generated.setType("NUMERIC");
        generated.setSize(12);
        generated.setDigits(2);
        generated.setGenerated(true);
        generated.setGeneratedExpression("amount * 2");
        String sql = H2TableCreateSqlGenerator.columnDefinition(generated);
        assertTrue(sql, sql.contains("GENERATED ALWAYS AS"));
        assertFalse(sql, sql.contains("STORED"));
        assertFalse(sql, sql.contains("VIRTUAL"));
    }

    /**
     * 测试NullableSemanticsAreNotInverted
     */
    @Test
    public void testNullableSemanticsAreNotInverted() {
        H2Column required = H2ColumnDefinitionParser.parseColumn("ID INTEGER NOT NULL");
        assertFalse(required.isNullable());

        H2Column optional = H2ColumnDefinitionParser.parseColumn("NAME VARCHAR(20)");
        assertTrue(optional.isNullable());

        H2Column notNull = new H2Column("ID");
        notNull.setType("INTEGER");
        notNull.setNullable(false);
        assertTrue(H2TableCreateSqlGenerator.columnDefinition(notNull).contains("NOT NULL"));
    }

    /**
     * 测试索引UniqueCheckboxRebuildsDefinition
     */
    @Test
    public void testIndexUniqueCheckboxRebuildsDefinition() {
        H2Index index = new H2Index();
        index.setName("idx_name");
        index.setTableName("T1");
        index.setDefinition("CREATE INDEX \"idx_name\" ON \"T1\" (\"NAME\");");

        assertFalse(index.isUnique());
        index.setUnique(true);
        assertTrue(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE UNIQUE INDEX"));

        index.setIndexType("HASH");
        assertEquals("HASH", index.getIndexType());
        assertTrue(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE UNIQUE HASH INDEX"));

        index.setIndexType("SPATIAL");
        assertEquals("SPATIAL", index.getIndexType());
        assertTrue(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE UNIQUE SPATIAL INDEX"));

        index.setIndexType("NORMAL");
        assertEquals("NORMAL", index.getIndexType());
        index.setUnique(false);
        assertFalse(index.isUnique());
        assertTrue(index.getDefinition().startsWith("CREATE INDEX"));
    }

    /**
     * 测试Sequence缓存属性Validation
     */
    @Test
    public void testSequenceCacheAndAttributeValidation() {
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema("PUBLIC");
        sequence.setName("SEQ_ORDER");
        sequence.setCurrentVal(BigInteger.valueOf(14));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(999));
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setCacheSize(BigInteger.valueOf(7));

        String sql = H2SequenceSqlGenerator.create(sequence);
        assertTrue(sql, sql.contains("START WITH 14"));
        assertTrue(sql, sql.contains("CACHE 7"));

        sequence.setMinVal(BigInteger.valueOf(121));
        assertThrows(IllegalArgumentException.class,
                () -> H2SequenceSqlGenerator.create(sequence));
    }

    /**
     * 测试SQLSchemaRewriteKeeps字符串Literals
     */
    @Test
    public void testSqlSchemaRewriteKeepsStringLiterals() {
        String sql = "CREATE TABLE \"PUBLIC\".\"ITEM\"("
                + "\"NAME\" VARCHAR DEFAULT '\"PUBLIC\".\"PROPERTY\"')";
        String rewritten = H2SqlSchemaRewriter.rewriteStatement(sql, "PUBLIC", "TEST2");
        assertTrue(rewritten, rewritten.contains("\"TEST2\".\"ITEM\""));
        assertTrue(rewritten, rewritten.contains("'\"PUBLIC\".\"PROPERTY\"'"));
        assertFalse(rewritten, rewritten.contains("CREATE TABLE \"PUBLIC\""));
    }

    /**
     * 测试TransportRewritesSchemaWithoutChangingAliases
     */
    @Test
    public void testTransportRewritesSchemaWithoutChangingAliases() {
        String sql = "CREATE FORCE TRIGGER \"test1\".\"trigger_2e188\" "
                + "BEFORE INSERT ON \"test1\".\"t2\" "
                + "AS U&'statement.execute(\"insert into \\\"t1\\\"\")'";
        String rewritten = H2SqlSchemaRewriter.rewriteStatement(sql, "TEST1", "test2");
        assertTrue(rewritten, rewritten.contains(
                "CREATE FORCE TRIGGER \"test2\".\"trigger_2e188\""));
        assertTrue(rewritten, rewritten.contains("ON \"test2\".\"t2\""));
        assertTrue(rewritten, rewritten.contains("\\\"t1\\\""));
        assertFalse(rewritten, rewritten.contains(
                "CREATE FORCE TRIGGER \"test1\""));

        String view = "SELECT \"E\".\"ID\", \"E\".\"NAME\" "
                + "FROM \"test1\".\"EMPLOYEE\" \"E\"";
        String viewRewritten = H2SqlSchemaRewriter.rewriteStatement(
                view, "test1", "test7");
        assertTrue(viewRewritten, viewRewritten.contains("\"E\".\"ID\""));
        assertTrue(viewRewritten, viewRewritten.contains("\"test7\".\"EMPLOYEE\""));
        assertFalse(viewRewritten, viewRewritten.contains("\"test7\".\"ID\""));
    }

    /**
     * 测试插入Normalizes日期时间Strings
     */
    @Test
    public void testInsertNormalizesDateAndTimeStrings() {
        H2Column date = new H2Column("D");
        date.setType("DATE");
        H2Column time = new H2Column("T");
        time.setType("TIME");
        java.util.Map<String, Object> record = new java.util.HashMap<>();
        record.put("D", "2026-01-15 00:00:00");
        record.put("T", "1970-01-01 09:30:00");

        String sql = ShellH2DataUtil.toInsertSql(
                "DATETIME_TEST", List.of(date, time), List.of(record)).getFirst();
        assertTrue(sql, sql.contains("'2026-01-15'"));
        assertTrue(sql, sql.contains("'09:30:00'"));
        assertFalse(sql, sql.contains("'2026-01-15 00:00:00'"));
    }

    /**
     * 测试插入NormalizesEmptyJSONBooleanStrings
     */
    @Test
    public void testInsertNormalizesEmptyJsonAndBooleanStrings() {
        H2Column enabled = new H2Column("ENABLED");
        enabled.setType("BOOLEAN");
        H2Column json = new H2Column("JSON_DATA");
        json.setType("JSON");
        java.util.Map<String, Object> record = new java.util.HashMap<>();
        record.put("ENABLED", "true");
        record.put("JSON_DATA", "");

        String sql = ShellH2DataUtil.toInsertSql(
                "TYPED_TEST", List.of(enabled, json), List.of(record)).getFirst();
        assertTrue(sql, sql.contains("true"));
        assertFalse(sql, sql.contains("'true'"));
        assertTrue(sql, sql.contains("NULL"));
        assertFalse(sql, sql.contains("JSON ''"));
    }

    /**
     * 测试Replace创建对象名称KeepsNoSchema前缀
     */
    @Test
    public void testReplaceCreateObjectNameKeepsNoSchemaPrefix() {
        // 定义语句由元数据重建时会带「模式.」限定名，替换对象名时必须丢弃模式前缀
        assertEquals("CREATE INDEX \"IDX_X\" ON \"PUBLIC\".\"T1\" (\"A\");",
                H2GeneratorUtil.replaceCreateObjectName(
                        "CREATE INDEX \"PUBLIC\".\"IDX_A\" ON \"PUBLIC\".\"T1\" (\"A\");", "IDX_X"));
        // 未限定名保持原行为
        assertEquals("CREATE INDEX \"IDX_X\" ON \"T1\" (\"A\");",
                H2GeneratorUtil.replaceCreateObjectName("CREATE INDEX IDX_A ON \"T1\" (\"A\");", "IDX_X"));
        // 反引号限定名
        assertEquals("CREATE UNIQUE INDEX \"IDX_X\" ON `T1` (`A`);",
                H2GeneratorUtil.replaceCreateObjectName(
                        "CREATE UNIQUE INDEX `PUBLIC`.`IDX_A` ON `T1` (`A`);", "IDX_X"));
    }

    /**
     * 测试Replace表ReferenceSchema前缀
     */
    @Test
    public void testReplaceTableReferenceWithSchemaPrefix() {
        assertEquals("CREATE INDEX \"PUBLIC\".\"IDX_X\" ON \"PUBLIC\".\"DST\" (\"A\");",
                H2GeneratorUtil.replaceTableReference(
                        "CREATE INDEX \"PUBLIC\".\"IDX_X\" ON \"PUBLIC\".\"SRC\" (\"A\");", "SRC", "DST"));
        assertEquals("SELECT * FROM PUBLIC.DST",
                H2GeneratorUtil.replaceTableReference("SELECT * FROM PUBLIC.SRC", "SRC", "DST"));
        assertEquals("SELECT * FROM \"DST\"",
                H2GeneratorUtil.replaceTableReference("SELECT * FROM \"SRC\"", "SRC", "DST"));
    }

    /**
     * 表设计页加载的 H2 索引不应一打开就被标为「已变更」。
     *
     * <p>H2 索引从 definition 解析字段，列控件渲染时会把解析出的字段回填；
     * 若原始快照为空，回填就会被误判成变更。</p>
     */
    @Test
    public void testCopiedIndexNotMarkedChangedAfterColumnBackfill() {
        H2Index source = new H2Index();
        source.setName("IDX_A");
        source.setTableName("T1");
        source.setDefinition("CREATE INDEX \"IDX_A\" ON \"T1\" (\"A\");");

        H2Index copy = new H2Index();
        copy.copy(source);
        assertFalse("复制后不应为已变更", copy.isChanged());

        copy.setColumns(copy.getIndexColumns());
        assertFalse("列控件回填解析字段不应把索引标为已变更", copy.isChanged());
    }

    /**
     * 表设计：索引变更打包进 alterTableParam 后，生成器应在同一脚本里输出 DROP 与 CREATE。
     */
    @Test
    public void testAlterSqlPacksIndexDropAndCreate() {
        H2Table source = new H2Table();
        source.setName("t");
        source.setSchema("PUBLIC");
        source.setOriginalName("t");

        H2Index index = new H2Index();
        index.setName("idx_name");
        index.setOriginalName("idx_name");
        index.setOriginalDefinition("CREATE INDEX idx_name ON t(name)");
        index.setDefinition("CREATE UNIQUE INDEX idx_name ON t(name)");

        DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setTableName("t");
        param.setColumns(DBColumns.of(List.of()));
        param.setIndexes(DBIndexs.of(List.of(index)));

        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
        // H2 单连接下索引名与所属表必须限定模式，否则会落到会话默认模式。
        assertTrue("应生成限定模式的 DROP INDEX：\n" + sql, sql.contains("DROP INDEX \"PUBLIC\".\"idx_name\""));
        assertTrue("应生成限定模式的 CREATE INDEX：\n" + sql,
                sql.contains("CREATE UNIQUE INDEX \"PUBLIC\".\"idx_name\" ON \"PUBLIC\".\"t\"(name)"));
    }
}
