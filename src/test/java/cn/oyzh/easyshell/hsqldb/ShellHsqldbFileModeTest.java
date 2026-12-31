package cn.oyzh.easyshell.hsqldb;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Hsqldb 文件模式脚本校验测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbFileModeTest {

    @Test
    public void invalidScriptDetection() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path empty = dir.resolve("empty.script");
        Files.writeString(empty, "");
        assertTrue(ShellHsqldbHelper.isInvalidScript(empty));
        Path blank = dir.resolve("blank.script");
        Files.writeString(blank, " \r\n\t\r\n");
        assertTrue(ShellHsqldbHelper.isInvalidScript(blank));
        // 空脚本被 Hsqldb 打开后回写的残缺内容：库唯一名为空
        Path corrupted = dir.resolve("corrupted.script");
        Files.writeString(corrupted, "SET DATABASE UNIQUE NAME \nSET DATABASE DEFAULT RESULT MEMORY ROWS 0\n",
                StandardCharsets.ISO_8859_1);
        assertTrue(ShellHsqldbHelper.isInvalidScript(corrupted));
        Path valid = dir.resolve("valid.script");
        Files.writeString(valid, "SET DATABASE UNIQUE NAME HSQLDBA2CC58B477\nSET DATABASE SQL NAMES FALSE\n",
                StandardCharsets.ISO_8859_1);
        assertFalse(ShellHsqldbHelper.isInvalidScript(valid));
        assertFalse(ShellHsqldbHelper.isInvalidScript(dir.resolve("missing.script")));
    }

    @Test
    public void rejectsEmptyScriptWithoutCreateIfMissing() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Path script = Files.writeString(dir.resolve("hsql.script"), "");
        ShellHsqldbConnManager manager = manager(base.toString() + ".script", false, false);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, manager::getConnectionString);
        assertTrue(error.getMessage().contains("not an initialized Hsqldb database"));
        assertEquals(0L, Files.size(script));
        assertTrue(Files.exists(script));
    }

    @Test
    public void reinitializesUninitializedScriptWhenCreateIfMissing() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Files.writeString(dir.resolve("hsql.script"), "SET DATABASE UNIQUE NAME \nSET DATABASE SQL NAMES FALSE\n",
                StandardCharsets.ISO_8859_1);
        Files.writeString(dir.resolve("hsql.properties"), "version=2.7.4\n");
        Files.writeString(dir.resolve("hsql.log"), "SET SCHEMA SYSTEM_LOBS\n");
        Files.writeString(dir.resolve("hsql.lck"), "hsql");
        ShellHsqldbConnManager manager = manager(base.toString(), true, false);
        String url = manager.getConnectionString();
        assertEquals("jdbc:hsqldb:file:" + base, url);
        assertFalse(Files.exists(dir.resolve("hsql.script")));
        assertFalse(Files.exists(dir.resolve("hsql.properties")));
        assertFalse(Files.exists(dir.resolve("hsql.log")));
        assertFalse(Files.exists(dir.resolve("hsql.lck")));
    }

    @Test
    public void keepsInvalidScriptWhenDataFileExists() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Path script = Files.writeString(dir.resolve("hsql.script"), "");
        Files.writeString(dir.resolve("hsql.data"), "data");
        ShellHsqldbConnManager manager = manager(base.toString(), true, false);
        assertThrows(IllegalArgumentException.class, manager::getConnectionString);
        assertTrue(Files.exists(script));
        assertTrue(Files.exists(dir.resolve("hsql.data")));
    }

    @Test
    public void reinitializesOrphanFilesWhenScriptMissing() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Files.writeString(dir.resolve("hsql.properties"), "version=2.7.4\n");
        Files.writeString(dir.resolve("hsql.log"), "SET SCHEMA SYSTEM_LOBS\n");
        Files.writeString(dir.resolve("hsql.tmp"), "");
        ShellHsqldbConnManager manager = manager(base.toString(), true, false);
        assertEquals("jdbc:hsqldb:file:" + base, manager.getConnectionString());
        assertFalse(Files.exists(dir.resolve("hsql.properties")));
        assertFalse(Files.exists(dir.resolve("hsql.log")));
        assertFalse(Files.exists(dir.resolve("hsql.tmp")));
    }

    @Test
    public void rejectsOrphanFilesWithoutCreateIfMissing() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Files.writeString(dir.resolve("hsql.properties"), "version=2.7.4\n");
        ShellHsqldbConnManager manager = manager(base.toString(), false, false);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, manager::getConnectionString);
        assertTrue(error.getMessage().contains("script file is missing"));
        assertTrue(Files.exists(dir.resolve("hsql.properties")));
    }

    @Test
    public void keepsOrphanFilesWhenDataFileExists() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Files.writeString(dir.resolve("hsql.properties"), "version=2.7.4\n");
        Files.writeString(dir.resolve("hsql.data"), "data");
        ShellHsqldbConnManager manager = manager(base.toString(), true, false);
        assertThrows(IllegalArgumentException.class, manager::getConnectionString);
        assertTrue(Files.exists(dir.resolve("hsql.properties")));
        assertTrue(Files.exists(dir.resolve("hsql.data")));
    }

    @Test
    public void existingValidScriptUrl() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("hsql");
        Files.writeString(dir.resolve("hsql.script"), "SET DATABASE UNIQUE NAME HSQLDB_TEST\n",
                StandardCharsets.ISO_8859_1);
        ShellHsqldbConnManager manager = manager(base.toString() + ".script", false, false);
        assertEquals("jdbc:hsqldb:file:" + base + ";ifexists=true", manager.getConnectionString());
        ShellHsqldbConnManager createManager = manager(base.toString(), true, false);
        assertEquals("jdbc:hsqldb:file:" + base, createManager.getConnectionString());
    }

    @Test
    public void createsMissingDirectoryWhenCreateIfMissing() throws Exception {
        Path dir = Files.createTempDirectory("hsqldb-file-mode-");
        Path base = dir.resolve("nested").resolve("child").resolve("hsql");
        ShellHsqldbConnManager manager = manager(base.toString(), true, false);
        assertEquals("jdbc:hsqldb:file:" + base, manager.getConnectionString());
        assertTrue(Files.isDirectory(base.getParent()));
    }

    private ShellHsqldbConnManager manager(String host, boolean createIfMissing, boolean readOnly) {
        ShellHsqldbConnConfig config = new ShellHsqldbConnConfig();
        config.setUrlMode("file");
        config.setHost(host);
        config.setCreateIfMissing(createIfMissing);
        config.setReadOnly(readOnly);
        ShellHsqldbConnManager manager = new ShellHsqldbConnManager();
        manager.setConfig(config);
        return manager;
    }
}
