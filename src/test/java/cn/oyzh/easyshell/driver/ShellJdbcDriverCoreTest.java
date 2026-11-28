package cn.oyzh.easyshell.driver;

import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverClassLoader;
import cn.oyzh.fx.db.driver.JdbcDriverCoordinate;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverMirror;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 驱动管理核心测试。
 */
public class ShellJdbcDriverCoreTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void mavenCoordinateParsing() {
        JdbcDriverCoordinate.Parsed parsed = JdbcDriverCoordinate.parse("com.mysql:mysql-connector-j:9.7.0");
        assertNotNull(parsed);
        assertEquals("com.mysql", parsed.groupId());
        assertEquals("mysql-connector-j-9.7.0.jar", parsed.jarFileName());
        assertEquals("https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/9.7.0/mysql-connector-j-9.7.0.jar",
                JdbcDriverCoordinate.downloadUrl(null, "com.mysql:mysql-connector-j:9.7.0"));
        assertEquals("com.h2database:h2:2.5.252",
                JdbcDriverCoordinate.withVersion("com.h2database:h2:2.4.240", "2.5.252"));

        assertEquals("clickhouse-jdbc-0.9.8-all.jar",
                JdbcDriverCoordinate.jarFileName("com.clickhouse:clickhouse-jdbc:0.9.8@all"));
        assertNull(JdbcDriverCoordinate.parse("../evil:artifact:1.0"));
        assertNull(JdbcDriverCoordinate.downloadUrl("http://repo1.maven.org/maven2", "g:a:1"));
        assertEquals("DM", JdbcDriverCoordinate.inferDbType("DmJdbcDriver18.jar", "dm.jdbc.driver.DmDriver"));
        assertEquals("MYSQL", JdbcDriverCoordinate.inferDbType("mysql-connector-j-9.7.0.jar", "com.mysql.cj.jdbc.Driver"));
    }

    @Test
    public void seedCoversSupportedDatabasesAndH2Lines() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        List<JdbcDriver> drivers = registry.load();

        Set<String> dbTypes = new java.util.HashSet<>();
        for (JdbcDriver driver : drivers) {
            dbTypes.add(driver.getDbType());
            assertFalse("seed drivers should not be installed by default", driver.isInstalled());
            assertNull("seed drivers should not declare notes", driver.getNotes());
        }
        assertTrue(dbTypes.containsAll(Set.of(
                "MYSQL", "MARIADB", "ORACLE", "DM", "POSTGRESQL", "SQLITE", "H2", "SQLSERVER")));

        JdbcDriver mysql = JdbcDriverRegistry.findById(drivers, "mysql-9");
        assertNotNull(mysql);
        assertEquals("MYSQL", mysql.getDbType());
        assertEquals("9.7.0", mysql.getLatestVersion());
        assertTrue(mysql.getDeps().contains("com.google.protobuf:protobuf-java:4.31.1"));
        assertFalse("runtime driver registry file should not be created", Files.exists(registry.registryFile()));

        JdbcDriver mysql5 = JdbcDriverRegistry.findById(drivers, "mysql5");
        assertNotNull(mysql5);
        assertEquals("MySQL 5.x", mysql5.getName());
        assertEquals("com.mysql.jdbc.Driver", mysql5.getDriverClass());
        assertEquals("mysql:mysql-connector-java:5.1.49", mysql5.getMaven());
        assertEquals("com.mysql.cj.jdbc.Driver", mysql.getDriverClass());

        JdbcDriver h2 = JdbcDriverRegistry.findById(drivers, "h2-25");
        assertNotNull(h2);
        assertEquals("H2 2.5.x", h2.getName());
        assertEquals("2.5.252", h2.getLatestVersion());
        assertEquals("2.5.", h2.getVersionPrefix());
        assertEquals("H2 2.4.x", JdbcDriverRegistry.findById(drivers, "h2-2").getName());
        assertEquals("H2 1.x", JdbcDriverRegistry.findById(drivers, "h2-14").getName());
        assertEquals("MariaDB", JdbcDriverRegistry.findById(drivers, "mariadb-3").getName());
        assertEquals("PostgreSQL", JdbcDriverRegistry.findById(drivers, "postgresql-42").getName());
        assertEquals("SQLite", JdbcDriverRegistry.findById(drivers, "sqlite-3").getName());
        assertEquals("Oracle", JdbcDriverRegistry.findById(drivers, "oracle-23").getName());
        assertEquals("SQL Server", JdbcDriverRegistry.findById(drivers, "sqlserver-13").getName());
        JdbcDriver oracle = JdbcDriverRegistry.findById(drivers, "oracle-23");
        assertTrue(oracle.isAutoDownload());
        assertEquals(8, oracle.getDeps().size());
        assertTrue(oracle.getDeps().contains("com.oracle.database.xml:xdb:{version}"));
        assertTrue(oracle.dependencyCoordinates("23.26.2.0.0")
                .contains("com.oracle.database.xml:xmlparserv2:23.26.2.0.0"));

        JdbcDriver dm = JdbcDriverRegistry.findById(drivers, "dm-8");
        assertNotNull(dm);
        assertEquals("达梦", dm.getName());
        assertEquals("com.dameng:DmJdbcDriver18:8.1.3.140", dm.getMaven());
        assertTrue(dm.isAutoDownload());
        assertNull(dm.getNotes());

        List<JdbcDriver> reloaded = registry.load();
        assertNotNull(JdbcDriverRegistry.findById(reloaded, "mysql-9"));
        assertFalse(Files.exists(registry.registryFile()));
    }

    @Test
    public void installedStateRequiresMainJarAndDependencies() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-state").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver pg = JdbcDriverRegistry.findById(registry.load(), "postgresql-42");
        assertNotNull(pg);

        Path versionDir = registry.versionDir("POSTGRESQL", "42.7.3");
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("postgresql-42.7.3.jar"), "fake");
        Files.writeString(versionDir.resolve("checker-qual-3.42.0.jar"), "fake");
        assertTrue(registry.load().stream()
                .filter(item -> "postgresql-42".equals(item.getId()))
                .findFirst().orElseThrow().isInstalled());
    }

    @Test
    public void oracleInstallRequiresCompanionJars() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-oracle-state").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver oracle = JdbcDriverRegistry.findById(registry.load(), "oracle-23");
        assertNotNull(oracle);
        Path versionDir = registry.versionDir("ORACLE", oracle.getLatestVersion());
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("ojdbc11-23.26.4.0.0.jar"), "fake");
        assertFalse(JdbcDriverRegistry.findById(registry.load(), "oracle-23").isInstalled());

        for (String dependency : oracle.dependencyCoordinates(oracle.getLatestVersion())) {
            Files.writeString(versionDir.resolve(JdbcDriverCoordinate.jarFileName(dependency)), "fake");
        }
        oracle = JdbcDriverRegistry.findById(registry.load(), "oracle-23");
        assertTrue(oracle.isInstalled());
        assertEquals(1, oracle.getVersions().size());
        assertEquals(9, registry.jarPaths(oracle.getVersions().get(0)).size());
    }

    @Test
    public void probeDriverClassesFromServiceFile() throws Exception {
        Path jar = temporaryFolder.newFile("probe.jar").toPath();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry("META-INF/services/java.sql.Driver"));
            String content = "# comment\ncom.example.Driver\n\n com.example.OtherDriver # tail\n";
            zip.write(content.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        assertEquals(List.of("com.example.Driver", "com.example.OtherDriver"),
                JdbcDriverUtil.probeDriverClasses(jar));
    }

    @Test
    public void importCustomDriverStoresActualDriverClass() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-import").toPath();
        Path source = temporaryFolder.newFile("my-driver-1.2.3.jar").toPath();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(source))) {
            zip.putNextEntry(new ZipEntry("META-INF/services/java.sql.Driver"));
            zip.write("example.MyDriver\n".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = manager.importCustom("My Driver", source, "example.MyDriver", "MYSQL");

        assertTrue(driver.isCustom());
        assertEquals("example.MyDriver", driver.getDriverClass());
        assertEquals("1.2.3", driver.getCurrentVersion());
        assertEquals("", driver.getStatusText());
        assertEquals("jdbc:mysql://{host}:{port}/{database}", driver.getUrlPattern());
        Path versionDir = registry.versionDir("MYSQL", "1.2.3");
        assertEquals("MYSQL-1.2.3", versionDir.getFileName().toString());
        assertTrue(Files.isRegularFile(versionDir.resolve("my-driver-1.2.3.jar")));
        assertTrue(Files.isRegularFile(versionDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
        assertFalse(Files.exists(registry.registryFile()));
        assertNotNull(JdbcDriverRegistry.findById(manager.list(), driver.getId()));
    }

    @Test
    public void classLoaderKeepsJdkInterfacesInParent() throws Exception {
        JdbcDriverClassLoader loader = new JdbcDriverClassLoader(new java.net.URL[0]);
        assertEquals(JdbcDriverClassLoader.class.getClassLoader().loadClass("java.sql.Driver"),
                Class.forName("java.sql.Driver", false, loader));
        assertFalse(java.sql.Driver.class.getClassLoader() == loader);
        assertEquals(JdbcDriverClassLoader.class.getClassLoader().loadClass("com.mysql.cj.jdbc.Driver"),
                Class.forName("com.mysql.cj.jdbc.Driver", false, loader));
        try {
            Class.forName("com.example.NotExistsDriver", false, loader);
            org.junit.Assert.fail("unknown class should not be loadable");
        } catch (ClassNotFoundException expected) {
            // 隔离生效
        }
        loader.close();
    }

    @Test
    public void mirrorsLoadFromDriverManifest() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-mirrors").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        List<JdbcDriverMirror> mirrors = registry.mirrors();
        assertEquals(7, mirrors.size());
        assertEquals(4, mirrors.stream().filter(JdbcDriverMirror::domestic).count());
        assertTrue(mirrors.stream().anyMatch(mirror ->
                "aliyun-public".equals(mirror.name())));
        assertTrue(mirrors.stream().anyMatch(mirror ->
                JdbcDriverCoordinate.DEFAULT_REGISTRY_BASE.equals(mirror.baseUrl())));
    }

    @Test
    public void versionComparatorHandlesNumericSuffixes() {
        assertTrue(JdbcDriverUtil.versionComparator().compare("2.5.252", "2.5.9") > 0);
        assertTrue(JdbcDriverUtil.versionComparator().compare("2.5.252", "2.4.240") > 0);
    }

    @Test
    public void multipleInstalledVersionsCoexistAndUninstallIndependently() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-multi").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        Path firstDir = registry.versionDir("H2", "2.5.220");
        Path secondDir = registry.versionDir("H2", "2.5.252");
        Files.createDirectories(firstDir);
        Files.createDirectories(secondDir);
        Files.writeString(firstDir.resolve("h2-2.5.220.jar"), "fake");
        Files.writeString(secondDir.resolve("h2-2.5.252.jar"), "fake");
        JdbcDriver h2 = JdbcDriverRegistry.findById(registry.load(), "h2-25");
        assertEquals(2, h2.getVersions().size());
        assertTrue(h2.isInstalled());
        assertEquals("2.5.252", h2.activeVersion().getVersion());

        assertTrue(manager.removeVersion(h2, "2.5.252"));
        assertFalse(Files.exists(secondDir));
        assertTrue(Files.isRegularFile(firstDir.resolve("h2-2.5.220.jar")));
        h2 = JdbcDriverRegistry.findById(registry.load(), "h2-25");
        assertEquals(1, h2.getVersions().size());
        assertEquals("2.5.220", h2.activeVersion().getVersion());
    }

    @Test
    public void legacyFlatJarMigratesToSingleVersionDirectory() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-legacy").toPath();
        Files.writeString(dir.resolve("DmJdbcDriver18-8.1.3.140.jar"), "fake");
        Files.writeString(dir.resolve("drivers.json"), """
                {
                  "schemaVersion": 3,
                  "drivers": [{
                    "id": "dm-8",
                    "name": "达梦 8.x",
                    "dbType": "DM",
                    "maven": "com.dameng:DmJdbcDriver18:8.1.3.140",
                    "latestVersion": "8.1.3.140",
                    "driverClass": "dm.jdbc.driver.DmDriver",
                    "autoDownload": true,
                    "versions": [
                      {
                        "version": "- 8.1.3.140 - Production",
                        "coordinate": "com.dameng:DmJdbcDriver18:8.1.3.140",
                        "jarFile": "DmJdbcDriver18-8.1.3.140.jar",
                        "source": "remote"
                      },
                      {
                        "version": "8.1.3.140",
                        "coordinate": "com.dameng:DmJdbcDriver18:8.1.3.140",
                        "jarFile": "DmJdbcDriver18-8.1.3.140.jar",
                        "source": "remote"
                      }
                    ]
                  }]
                }
                """);
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver dm = JdbcDriverRegistry.findById(registry.load(), "dm-8");
        assertNotNull(dm);
        assertEquals(1, dm.getVersions().size());
        assertEquals("8.1.3.140", dm.getVersions().get(0).getVersion());
        assertTrue(Files.isRegularFile(dir.resolve("DM-8.1.3.140")
                .resolve("DmJdbcDriver18-8.1.3.140.jar")));
        assertFalse(Files.exists(dir.resolve("drivers.json")));
    }

    @Test
    public void remarkUsesLicenseForRemoteAndNotesForLocal() {
        JdbcDriver remote = new JdbcDriver();
        remote.setLicense("GPL-2.0");
        remote.setNotes("ignored");
        assertEquals("GPL-2.0", remote.remark());

        JdbcDriver local = new JdbcDriver();
        local.setCustom(true);
        local.setLicense("GPL-2.0");
        local.setNotes("my custom h2");
        assertEquals("my custom h2", local.remark());
    }

}
