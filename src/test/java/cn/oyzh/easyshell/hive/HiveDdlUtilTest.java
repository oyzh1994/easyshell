package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveTable;
import org.junit.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Hive DDL 工具测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveDdlUtilTest {

    private static final String SHOW_CREATE = """
            CREATE EXTERNAL TABLE `hn_show_probe2`(
              `id` bigint,
              `status` string COMMENT '状态',
              `amount` decimal(12,2) COMMENT '金额',
              `tags` array<string> COMMENT '标签',
              `props` map<string,string>,
              `info` struct<comment:string,rely:string>)
            COMMENT '测试表'
            ROW FORMAT SERDE
              'org.apache.hadoop.hive.serde2.lazy.LazySimpleSerDe'
            STORED AS INPUTFORMAT
              'org.apache.hadoop.mapred.TextInputFormat'
            OUTPUTFORMAT
              'org.apache.hadoop.hive.ql.io.HiveIgnoreKeyTextOutputFormat'
            LOCATION
              'file:/opt/hive/data/warehouse/hn_show_probe2'
            TBLPROPERTIES (
              'TRANSLATED_TO_EXTERNAL'='TRUE',
              'external.table.purge'='TRUE')
            ALTER TABLE `hn_show_probe2`.`hn_show_probe2` CHANGE COLUMN `amount` `amount` decimal(12,2) CONSTRAINT  DEFAULT CAST(0 AS DECIMAL(12, 2)) ENABLE NOVALIDATE RELY;
            ALTER TABLE `hn_show_probe2`.`hn_show_probe2` CHANGE COLUMN `status` `status` string CONSTRAINT  DEFAULT 'NEW' ENABLE NOVALIDATE RELY;
            """;

    @Test
    public void normalizeShowCreateTableInlinesDefaults() {
        String normalized = HiveDdlUtil.normalizeShowCreateTable(SHOW_CREATE);
        assertTrue(normalized, normalized.startsWith("CREATE TABLE `hn_show_probe2`("));
        assertFalse("Hive SHOW CREATE 翻译出的 EXTERNAL 必须还原以支持默认约束", normalized.contains("EXTERNAL TABLE"));
        assertTrue(normalized, normalized.contains("`status` string DEFAULT 'NEW' COMMENT '状态'"));
        assertTrue(normalized, normalized.contains("`amount` decimal(12,2) DEFAULT CAST(0 AS DECIMAL(12, 2)) COMMENT '金额'"));
        assertTrue(normalized, normalized.contains("`tags` array<string> COMMENT '标签'"));
        assertTrue(normalized, normalized.contains("`info` struct<comment:string,rely:string>)"));
        assertFalse("不得保留 Hive 4 尾部默认约束 ALTER: " + normalized,
                normalized.toUpperCase(Locale.ROOT).contains("ALTER TABLE"));
        assertFalse(normalized, normalized.contains("CONSTRAINT"));
        assertTrue(normalized, normalized.endsWith(";"));
        assertEquals("规范化结果必须是单条语句", 1, countOccurrences(normalized, ";"));
        assertEquals("仅注入两个默认值", 2, countOccurrences(normalized.toUpperCase(Locale.ROOT), " DEFAULT "));
    }

    @Test
    public void normalizeShowCreateTableCollapsedLines() {
        String collapsed = SHOW_CREATE.replace("\n", " ");
        String normalized = HiveDdlUtil.normalizeShowCreateTable(collapsed);
        assertTrue(normalized, normalized.startsWith("CREATE TABLE `hn_show_probe2`("));
        assertTrue(normalized, normalized.contains("`status` string DEFAULT 'NEW' COMMENT '状态'"));
        assertTrue(normalized, normalized.contains("`amount` decimal(12,2) DEFAULT CAST(0 AS DECIMAL(12, 2)) COMMENT '金额'"));
        assertFalse(normalized, normalized.contains("CONSTRAINT"));
        assertEquals(2, countOccurrences(normalized.toUpperCase(Locale.ROOT), " DEFAULT "));
    }

    @Test
    public void parseDefaultExpressionsFromShowCreate() {
        Map<String, String> defaults = HiveDdlUtil.parseDefaultExpressionsFromShowCreate(SHOW_CREATE);
        assertEquals(2, defaults.size());
        assertEquals("'NEW'", defaults.get("status"));
        assertEquals("CAST(0 AS DECIMAL(12, 2))", defaults.get("amount"));
        Map<String, String> display = HiveDdlUtil.parseDefaultsFromShowCreate(SHOW_CREATE);
        assertEquals("NEW", display.get("status"));
        assertEquals("CAST(0 AS DECIMAL(12, 2))", display.get("amount"));
    }

    @Test
    public void normalizeLegacyDumpStatements() {
        String createAndFirstAlter = SHOW_CREATE.substring(0, SHOW_CREATE.indexOf("\nALTER TABLE")).replace("\n", " ");
        int firstStart = SHOW_CREATE.indexOf("ALTER TABLE");
        int firstEnd = SHOW_CREATE.indexOf("\n", firstStart);
        String firstAlter = SHOW_CREATE.substring(firstStart, firstEnd);
        String secondAlter = SHOW_CREATE.substring(firstEnd + 1).trim();
        String firstWithoutSemicolon = firstAlter.endsWith(";")
                ? firstAlter.substring(0, firstAlter.length() - 1) : firstAlter;
        String secondWithoutSemicolon = secondAlter.endsWith(";")
                ? secondAlter.substring(0, secondAlter.length() - 1) : secondAlter;
        List<String> statements = HiveDdlUtil.normalizeShowCreateStatements(List.of(
                "DROP TABLE IF EXISTS `default`.`hn_show_probe2`",
                createAndFirstAlter + " " + firstWithoutSemicolon,
                secondWithoutSemicolon,
                "INSERT INTO `default`.`hn_show_probe2` (`id`) VALUES (1)"));
        assertEquals(3, statements.size());
        String create = statements.get(1);
        assertTrue(create, create.startsWith("CREATE TABLE `hn_show_probe2`("));
        assertTrue(create, create.contains("`status` string DEFAULT 'NEW' COMMENT '状态'"));
        assertTrue(create, create.contains("`amount` decimal(12,2) DEFAULT CAST(0 AS DECIMAL(12, 2)) COMMENT '金额'"));
        assertFalse(create, create.contains("ALTER TABLE"));
        assertEquals(2, countOccurrences(create.toUpperCase(Locale.ROOT), " DEFAULT "));
        assertEquals("INSERT INTO `default`.`hn_show_probe2` (`id`) VALUES (1)", statements.get(2));
    }

    @Test
    public void createTableDowngradesTranslatedExternalWithDefaults() {
        HiveTable table = new HiveTable("hn_defaults_external");
        table.setExternal(true);
        table.setStoredAs("ORC");
        table.setTblProperties("TRANSLATED_TO_EXTERNAL=TRUE\nexternal.table.purge=TRUE\nowner=hive");
        HiveColumn id = new HiveColumn();
        id.setName("id");
        id.setType("INT");
        HiveColumn status = new HiveColumn();
        status.setName("status");
        status.setType("STRING");
        status.setDefaultValue("'NEW'");
        String sql = HiveDdlUtil.createTableSql("default", "hn_defaults_external", List.of(id, status), table);
        assertTrue(sql, sql.startsWith("CREATE TABLE "));
        assertFalse("含 DEFAULT 的翻译 EXTERNAL 表必须按托管表重建: " + sql, sql.contains("EXTERNAL"));
        assertTrue(sql, sql.contains("`status` STRING DEFAULT 'NEW'"));
        assertTrue(sql, sql.contains("'owner'='hive'"));
        assertFalse(sql, sql.toUpperCase(Locale.ROOT).contains("EXTERNAL.TABLE.PURGE"));
        assertFalse(sql, sql.toUpperCase(Locale.ROOT).contains("TRANSLATED_TO_EXTERNAL"));
    }

    private static int countOccurrences(String content, String token) {
        int count = 0;
        int index = 0;
        while ((index = content.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
