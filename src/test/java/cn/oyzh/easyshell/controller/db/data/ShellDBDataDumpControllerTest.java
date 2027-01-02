package cn.oyzh.easyshell.controller.db.data;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * 数据库转储文件名测试。
 *
 * @since 2026-12-10
 *
 * @author oyzh
 */
public class ShellDBDataDumpControllerTest {

    /**
     * PostgreSQL 转储默认文件名必须带 .sql，不能只显示 postgres.demo_full
     */
    @Test
    public void appendsSqlExtensionToDefaultName() {
        assertEquals("postgres.demo_full.sql",
                ShellDBDataDumpController.appendDumpExtension("postgres.demo_full", "sql"));
    }

    /**
     * 已有扩展名时不重复追加，大小写也不敏感
     */
    @Test
    public void doesNotDuplicateExistingExtension() {
        assertEquals("postgres.demo_full.sql",
                ShellDBDataDumpController.appendDumpExtension("postgres.demo_full.sql", "sql"));
        assertEquals("postgres.demo_full.SQL",
                ShellDBDataDumpController.appendDumpExtension("postgres.demo_full.SQL", "sql"));
    }

    /**
     * MongoDB 转储仍使用 .js 扩展名
     */
    @Test
    public void appendsConfiguredExtension() {
        assertEquals("demo_full.js", ShellDBDataDumpController.appendDumpExtension("demo_full", "js"));
    }

    /**
     * 空文件名有兜底名称，扩展名缺省按 sql 处理
     */
    @Test
    public void fallsBackToDumpName() {
        assertEquals("dump.sql", ShellDBDataDumpController.appendDumpExtension(null, null));
        assertEquals("dump.sql", ShellDBDataDumpController.appendDumpExtension("  ", "  "));
    }

    /**
     * SQLite 无库节点，库名为空时默认文件名不能出现 null 字样
     */
    @Test
    public void nullDatabaseDoesNotLeakIntoFileName() {
        assertEquals("dump_full.sql",
                ShellDBDataDumpController.defaultDumpFileName(null, null, 1, true, "sql"));
        assertEquals("dump_structure.sql",
                ShellDBDataDumpController.defaultDumpFileName("", null, 1, false, "sql"));
    }

    /**
     * Trino 的 catalog/schema 作用域含路径分隔符时必须转换为下划线，
     * 否则保存对话框会把 memory/default 当作子目录导致无法保存
     */
    @Test
    public void scopeSlashIsReplacedWithUnderscoreInDefaultName() {
        assertEquals("memory_default_full.sql",
                ShellDBDataDumpController.defaultDumpFileName("memory/default", null, 1, true, "sql"));
        assertEquals("memory_default_structure.sql",
                ShellDBDataDumpController.defaultDumpFileName("memory/default", null, 1, false, "sql"));
        assertEquals("a_b_full.sql",
                ShellDBDataDumpController.defaultDumpFileName("a\\b", null, 1, true, "sql"));
        assertEquals("bad_name_full.sql",
                ShellDBDataDumpController.defaultDumpFileName("demo", "bad/name", 2, true, "sql"));
    }

    /**
     * 表级转储正常取表名，表名空时同样兜底
     */
    @Test
    public void tableDumpUsesTableNameWithFallback() {
        assertEquals("t_order_full.sql",
                ShellDBDataDumpController.defaultDumpFileName("demo", "t_order", 2, true, "sql"));
        assertEquals("dump_full.sql",
                ShellDBDataDumpController.defaultDumpFileName("demo", null, 2, true, "sql"));
    }
}
