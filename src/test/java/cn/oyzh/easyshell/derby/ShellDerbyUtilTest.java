package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBColumnUtil;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Properties;

/**
 * Derby 工具与连接配置测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellDerbyUtilTest {

    private Path tempDir;

    @Before
    public void setUp() throws Exception {
        this.tempDir = Files.createTempDirectory("easyshell-derby-util-test-");
    }

    @After
    public void tearDown() throws Exception {
        if (this.tempDir != null && Files.exists(this.tempDir)) {
            Files.walk(this.tempDir).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    private ShellConnect connect(String host, String env) {
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-test");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(host);
        connect.setUser("APP");
        connect.setConnectTimeOut(5);
        connect.setEnvironment(env);
        return connect;
    }

    @Test
    public void testDialectAndQuote() {
        Assert.assertEquals("\"order\"", ShellDerbyHelper.quote("order"));
        Assert.assertEquals("\"a\"\"b\"", ShellDerbyHelper.quote("a\"b"));
        Assert.assertEquals("NULL", ShellDerbyHelper.displayValue(null));
        Assert.assertTrue(ShellDerbyHelper.displayValue(new byte[]{0x01, 0x02}).startsWith("X'0102"));
    }

    @Test
    public void testEnvironment() {
        String env = ShellDerbyHelper.defaultEnvironment();
        Assert.assertTrue(env.contains("urlMode=file"));
        Assert.assertTrue(env.contains("createIfMissing=false"));
        Assert.assertFalse(env.contains("schema="));
        Properties parsed = ShellDerbyHelper.parseEnvironment(env);
        Assert.assertEquals("file", parsed.getProperty("urlMode"));
        String updated = ShellDerbyHelper.setEnvironmentValue(env, "urlMode", "tcp");
        Assert.assertTrue(updated.contains("urlMode=tcp"));
        String removed = ShellDerbyHelper.removeEnvironmentValue(
                "urlMode=tcp\ncreateIfMissing=true\n", "createIfMissing");
        Assert.assertFalse(removed.contains("createIfMissing="));
        Assert.assertTrue(removed.contains("urlMode=tcp"));
        String appended = ShellDerbyHelper.setEnvironmentValue(env, "ssl", "true");
        Assert.assertTrue(appended.contains("ssl=true"));
        Properties withComment = ShellDerbyHelper.parseEnvironment("# comment\nurlMode=mem\n\n");
        Assert.assertEquals("mem", withComment.getProperty("urlMode"));
        Assert.assertTrue(ShellDerbyHelper.environmentBoolean("createIfMissing=yes\n", "createIfMissing", false));
        Assert.assertFalse(ShellDerbyHelper.environmentBoolean(null, "createIfMissing", false));
    }

    @Test
    public void testTransactionControlAndSavepoints() {
        Assert.assertTrue(ShellDerbyHelper.isTransactionControl("BEGIN"));
        Assert.assertTrue(ShellDerbyHelper.isTransactionControl("COMMIT;"));
        Assert.assertTrue(ShellDerbyHelper.isTransactionControl("-- comment\nROLLBACK"));
        Assert.assertEquals("ROLLBACK_TO", ShellDerbyHelper.transactionCommand("ROLLBACK TO sp1"));
        Assert.assertEquals("SAVEPOINT", ShellDerbyHelper.transactionCommand("SAVEPOINT sp1"));
        Assert.assertFalse(ShellDerbyHelper.isTransactionControl("SELECT 1"));
        Assert.assertFalse(ShellDerbyHelper.isTransactionControl("INSERT INTO t VALUES('BEGIN')"));

        // Derby 不支持 SQL 层保存点，必须解析名称后走 JDBC Savepoint API
        Assert.assertEquals("sp1", ShellDerbyHelper.savepointName("SAVEPOINT sp1"));
        Assert.assertEquals("sp2", ShellDerbyHelper.savepointName("RELEASE SAVEPOINT sp2;"));
        Assert.assertEquals("sp3", ShellDerbyHelper.savepointName("ROLLBACK TO SAVEPOINT sp3"));
        Assert.assertEquals("sp4", ShellDerbyHelper.savepointName("SAVEPOINT \"sp4\""));
        Assert.assertNull(ShellDerbyHelper.savepointName("SELECT 1"));
    }

    @Test
    public void testFileConnConfig() throws Exception {
        Path directory = this.tempDir.resolve("db1");
        Files.createDirectories(directory);
        ShellDerbyConnConfig config = ShellDerbyHelper.connConfig(
                this.connect(directory.toString(), "urlMode=file\ncreateIfMissing=false\n"));
        Assert.assertEquals(directory.toAbsolutePath().normalize(), config.resolveFilePath());
        Assert.assertEquals(directory.toAbsolutePath().normalize(), config.actualFilePath());
        Assert.assertTrue(config.isFileMode());
        Assert.assertFalse(config.isTcpMode());
        Assert.assertFalse(config.isMemMode());
        Assert.assertFalse(config.isCreateIfMissing());
        Assert.assertFalse(config.isReadOnly());
        Assert.assertEquals("APP", config.getUser());
    }

    @Test
    public void testConnectionStrings() throws Exception {
        // 文件模式：已存在的 Derby 数据库目录直接打开，不带 create=true
        Path directory = this.tempDir.resolve("filedb");
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(ShellDerbyHelper.SERVICE_PROPERTIES), "# Derby\n");
        ShellDerbyConnManager manager = new ShellDerbyConnManager();
        manager.setConfig(ShellDerbyHelper.connConfig(
                this.connect(directory.toString(), "urlMode=file\ncreateIfMissing=false\n")));
        Assert.assertEquals("jdbc:derby:" + directory.toAbsolutePath().normalize(),
                manager.getConnectionString());
        // 已存在数据库目录且开启创建时仍直接打开，不追加 create=true
        ShellDerbyConnManager managerExisting = new ShellDerbyConnManager();
        managerExisting.setConfig(ShellDerbyHelper.connConfig(
                this.connect(directory.toString(), "urlMode=file\ncreateIfMissing=true\n")));
        Assert.assertEquals("jdbc:derby:" + directory.toAbsolutePath().normalize(),
                managerExisting.getConnectionString());

        // 已存在空目录但未开启创建：明确报错（不是 Derby 数据库）
        Path empty = this.tempDir.resolve("emptydb");
        Files.createDirectories(empty);
        ShellDerbyConnManager managerEmpty = new ShellDerbyConnManager();
        managerEmpty.setConfig(ShellDerbyHelper.connConfig(
                this.connect(empty.toString(), "urlMode=file\ncreateIfMissing=false\n")));
        try {
            managerEmpty.getConnectionString();
            Assert.fail("should reject existing empty directory without createIfMissing");
        } catch (IllegalArgumentException ex) {
            Assert.assertTrue(ex.getMessage().contains("not a Derby database"));
        }

        // 已存在空目录且开启创建：移除空目录后由 Derby 重建，附加 create=true
        ShellDerbyConnManager managerEmptyCreate = new ShellDerbyConnManager();
        managerEmptyCreate.setConfig(ShellDerbyHelper.connConfig(
                this.connect(empty.toString(), "urlMode=file\ncreateIfMissing=true\n")));
        Assert.assertEquals("jdbc:derby:" + empty.toAbsolutePath().normalize() + ";create=true",
                managerEmptyCreate.getConnectionString());
        Assert.assertFalse("空目录应被移除以便 Derby 创建数据库", Files.exists(empty));

        // 已存在非空且非数据库目录：即使开启创建也明确拒绝
        Path nonDb = this.tempDir.resolve("non-distdb");
        Files.createDirectories(nonDb);
        Files.writeString(nonDb.resolve("readme.txt"), "not a derby database");
        ShellDerbyConnManager managerNonDb = new ShellDerbyConnManager();
        managerNonDb.setConfig(ShellDerbyHelper.connConfig(
                this.connect(nonDb.toString(), "urlMode=file\ncreateIfMissing=true\n")));
        try {
            managerNonDb.getConnectionString();
            Assert.fail("should reject existing non-empty non-derby directory");
        } catch (IllegalArgumentException ex) {
            Assert.assertTrue(ex.getMessage().contains("not a Derby database"));
        }
        Assert.assertTrue("非空目录不应被修改", Files.exists(nonDb.resolve("readme.txt")));

        // 文件不存在且未开启创建时报错
        Path missing = this.tempDir.resolve("missingdb");
        ShellDerbyConnManager manager2 = new ShellDerbyConnManager();
        manager2.setConfig(ShellDerbyHelper.connConfig(
                this.connect(missing.toString(), "urlMode=file\ncreateIfMissing=false\n")));
        try {
            manager2.getConnectionString();
            Assert.fail("should reject missing directory");
        } catch (IllegalArgumentException ignore) {
        }

        // 文件不存在且开启创建时附加 create=true
        ShellDerbyConnManager manager3 = new ShellDerbyConnManager();
        manager3.setConfig(ShellDerbyHelper.connConfig(
                this.connect(missing.toString(), "urlMode=file\ncreateIfMissing=true\n")));
        Assert.assertEquals("jdbc:derby:" + missing.toAbsolutePath().normalize() + ";create=true",
                manager3.getConnectionString());

        // 内存模式
        ShellDerbyConnManager manager4 = new ShellDerbyConnManager();
        manager4.setConfig(ShellDerbyHelper.connConfig(
                this.connect("memdb", "urlMode=mem\ncreateIfMissing=true\n")));
        Assert.assertEquals("jdbc:derby:memory:memdb;create=true", manager4.getConnectionString());

        // 网络模式：host 支持 host:port 合并格式
        ShellConnect tcp = this.connect("127.0.0.1:1527", "urlMode=tcp\ncreateIfMissing=true\n");
        tcp.setDatabase("testdb");
        ShellDerbyConnManager manager5 = new ShellDerbyConnManager();
        manager5.setConfig(ShellDerbyHelper.connConfig(tcp));
        Assert.assertEquals("jdbc:derby://127.0.0.1:1527/testdb;create=true", manager5.getConnectionString());
    }

    @Test
    public void testDatabaseDirectoryHelpers() throws Exception {
        Path dir = this.tempDir.resolve("helpers");
        Assert.assertFalse(ShellDerbyHelper.isDatabaseDirectory(dir));
        Files.createDirectories(dir);
        Assert.assertFalse(ShellDerbyHelper.isDatabaseDirectory(dir));
        Assert.assertTrue(ShellDerbyHelper.isEmptyDirectory(dir));
        Files.writeString(dir.resolve(ShellDerbyHelper.SERVICE_PROPERTIES), "# Derby\n");
        Assert.assertTrue(ShellDerbyHelper.isDatabaseDirectory(dir));
        Assert.assertFalse(ShellDerbyHelper.isEmptyDirectory(dir));
        Path file = this.tempDir.resolve("plain.txt");
        Files.writeString(file, "x");
        Assert.assertFalse(ShellDerbyHelper.isDatabaseDirectory(file));
        Assert.assertFalse(ShellDerbyHelper.isEmptyDirectory(file));
        Assert.assertFalse(ShellDerbyHelper.isDatabaseDirectory(null));
        Assert.assertFalse(ShellDerbyHelper.isEmptyDirectory(null));
    }

    @Test
    public void testStrongTypeCapabilities() {
        ShellDerbyColumnUtil.init();

        Assert.assertTrue(DBColumnFieldManager.supportInteger(DBDialect.DERBY, "INTEGER"));
        Assert.assertTrue(DBColumnFieldManager.supportAutoIncrement(DBDialect.DERBY, "INT"));
        Assert.assertFalse(DBColumnFieldManager.supportSize(DBDialect.DERBY, "INTEGER"));
        Assert.assertFalse(DBColumnFieldManager.supportString(DBDialect.DERBY, "INTEGER"));
        Assert.assertFalse(DBColumnFieldManager.supportText(DBDialect.DERBY, "BIGINT"));

        Assert.assertTrue(DBColumnFieldManager.supportString(DBDialect.DERBY, "VARCHAR"));
        Assert.assertTrue(DBColumnFieldManager.supportSize(DBDialect.DERBY, "VARCHAR"));
        Assert.assertFalse(DBColumnFieldManager.supportInteger(DBDialect.DERBY, "VARCHAR"));

        Assert.assertTrue(DBColumnFieldManager.supportSize(DBDialect.DERBY, "NUMERIC"));
        Assert.assertTrue(DBColumnFieldManager.supportDigits(DBDialect.DERBY, "DECIMAL"));
        Assert.assertFalse(DBColumnFieldManager.supportString(DBDialect.DERBY, "NUMERIC"));

        Assert.assertTrue(DBColumnFieldManager.supportBoolean(DBDialect.DERBY, "BOOL"));
        Assert.assertTrue(DBColumnFieldManager.supportText(DBDialect.DERBY, "CLOB"));
        Assert.assertTrue(DBColumnFieldManager.supportBinary(DBDialect.DERBY, "BLOB"));
        Assert.assertFalse(DBColumnFieldManager.supportText(DBDialect.DERBY, "JSON"));

        Assert.assertTrue(ShellDerbyColumnUtil.isIntegerType("INTEGER"));
        Assert.assertTrue(ShellDerbyColumnUtil.isDecimalType("DECIMAL(10,2)"));
        Assert.assertTrue(ShellDerbyColumnUtil.isTextType("VARCHAR"));
        Assert.assertFalse(ShellDerbyColumnUtil.isIntegerType("VARCHAR"));
        Assert.assertTrue(DBColumnFieldManager.supportGeometry(DBDialect.DERBY, "GEOMETRY"));
        Assert.assertEquals(Integer.valueOf(12), ShellDerbyColumnUtil.parseSize("NUMERIC(12, 3)"));
        Assert.assertEquals(Integer.valueOf(3), ShellDerbyColumnUtil.parseDigits("NUMERIC(12, 3)"));
    }
}
