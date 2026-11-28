package cn.oyzh.easyshell.driver;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBConnConfig;
import cn.oyzh.fx.db.DBConnManager;
import cn.oyzh.fx.db.DBDriverNotFoundException;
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
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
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
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@tcp://localhost:1521/FREEPDB1"));
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@localhost:1521:ORCL"));
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(HOST=localhost)(PORT=1521)))"));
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
    }

    @Test
    public void installedStateRequiresMainJarAndDependencies() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-state").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver pg = JdbcDriverRegistry.findById(registry.load(), "postgresql-42");
        assertNotNull(pg);

        Path versionDir = registry.versionDir(
                "POSTGRESQL", JdbcDriverVersion.SOURCE_REMOTE, "42.7.3");
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("postgresql-42.7.3.jar"), "fake");
        Files.writeString(versionDir.resolve("checker-qual-3.42.0.jar"), "fake");
        writeRemoteMetadata(registry, pg, "42.7.3",
                List.of("postgresql-42.7.3.jar", "checker-qual-3.42.0.jar"));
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
        Path versionDir = registry.versionDir(
                "ORACLE", JdbcDriverVersion.SOURCE_REMOTE, oracle.getLatestVersion());
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("ojdbc11-23.26.4.0.0.jar"), "fake");
        assertFalse(JdbcDriverRegistry.findById(registry.load(), "oracle-23").isInstalled());

        for (String dependency : oracle.dependencyCoordinates(oracle.getLatestVersion())) {
            Files.writeString(versionDir.resolve(JdbcDriverCoordinate.jarFileName(dependency)), "fake");
        }
        writeRemoteMetadata(registry, oracle, oracle.getLatestVersion(),
                Files.list(versionDir).map(file -> file.getFileName().toString()).toList());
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
        Path versionDir = registry.versionDir("MYSQL", JdbcDriverVersion.SOURCE_LOCAL, "1.2.3");
        assertEquals("MYSQL-local-1.2.3", versionDir.getFileName().toString());
        assertTrue(Files.isRegularFile(versionDir.resolve("my-driver-1.2.3.jar")));
        assertTrue(Files.isRegularFile(versionDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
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
        Path firstDir = registry.versionDir("H2", JdbcDriverVersion.SOURCE_REMOTE, "2.5.220");
        Path secondDir = registry.versionDir("H2", JdbcDriverVersion.SOURCE_REMOTE, "2.5.252");
        Files.createDirectories(firstDir);
        Files.createDirectories(secondDir);
        Files.writeString(firstDir.resolve("h2-2.5.220.jar"), "fake");
        Files.writeString(secondDir.resolve("h2-2.5.252.jar"), "fake");
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-25");
        writeRemoteMetadata(registry, seed, "2.5.220", List.of("h2-2.5.220.jar"));
        writeRemoteMetadata(registry, seed, "2.5.252", List.of("h2-2.5.252.jar"));
        JdbcDriver h2 = JdbcDriverRegistry.findById(registry.load(), "h2-25");
        assertEquals(2, h2.getVersions().size());
        assertTrue(h2.isInstalled());
        assertEquals("2.5.252", h2.activeVersion().getVersion());

        assertTrue(manager.removeVersion(h2, "2.5.252", JdbcDriverVersion.SOURCE_REMOTE));
        assertFalse(Files.exists(secondDir));
        assertTrue(Files.isRegularFile(firstDir.resolve("h2-2.5.220.jar")));
        h2 = JdbcDriverRegistry.findById(registry.load(), "h2-25");
        assertEquals(1, h2.getVersions().size());
        assertEquals("2.5.220", h2.activeVersion().getVersion());
    }

    @Test
    public void localAndRemoteSameVersionUseDifferentDirectories() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-sources").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver h2 = JdbcDriverRegistry.findById(registry.load(), "h2-25");

        Path remoteDir = registry.versionDir("H2", JdbcDriverVersion.SOURCE_REMOTE, "2.5.252");
        Path localDir = registry.versionDir("H2", JdbcDriverVersion.SOURCE_LOCAL, "2.5.252");
        Files.createDirectories(remoteDir);
        Files.createDirectories(localDir);
        Files.writeString(remoteDir.resolve("h2-2.5.252.jar"), "remote");
        Files.writeString(localDir.resolve("h2-2.5.252.jar"), "local");
        writeRemoteMetadata(registry, h2, "2.5.252", List.of("h2-2.5.252.jar"));

        JdbcDriver local = new JdbcDriver();
        local.setId("custom-h2-2.5.252");
        local.setName("Local H2");
        local.setDbType("H2");
        local.setDriverClass("org.h2.Driver");
        local.setCustom(true);
        JdbcDriverVersion localVersion = new JdbcDriverVersion();
        localVersion.setVersion("2.5.252");
        localVersion.setSource(JdbcDriverVersion.SOURCE_LOCAL);
        localVersion.setDriverClass("org.h2.Driver");
        localVersion.setJarFile("h2-2.5.252.jar");
        registry.writeMetadata(localDir, local, localVersion);

        List<JdbcDriver> loaded = registry.load();
        assertEquals(1, JdbcDriverRegistry.findById(loaded, "h2-25").getVersions().size());
        assertEquals(JdbcDriverVersion.SOURCE_REMOTE,
                JdbcDriverRegistry.findById(loaded, "h2-25").getVersions().get(0).getSource());
        assertEquals(1, JdbcDriverRegistry.findById(loaded, "custom-h2-2.5.252").getVersions().size());
        assertEquals(JdbcDriverVersion.SOURCE_LOCAL,
                JdbcDriverRegistry.findById(loaded, "custom-h2-2.5.252").getVersions().get(0).getSource());
        assertTrue(Files.isRegularFile(remoteDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
        assertTrue(Files.isRegularFile(localDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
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

    @Test
    public void connectionManagerSelectsConfiguredProviderVersionAndSource() throws Exception {
        JdbcDriver driver = testDriver("h2-25", "H2", "jdbc:h2:{mode}");
        driver.getVersions().add(testVersion("2.5.252", JdbcDriverVersion.SOURCE_REMOTE));
        driver.getVersions().add(testVersion("2.5.252", JdbcDriverVersion.SOURCE_LOCAL));
        driver.getVersions().add(testVersion("2.5.220", JdbcDriverVersion.SOURCE_REMOTE));

        RecordingDriverManager provider = new RecordingDriverManager(List.of(driver));
        AtomicReference<DBDriverNotFoundException> missing = new AtomicReference<>();
        DBConnManager.configureProvider(provider, missing::set);
        try {
            TestConnManager connManager = new TestConnManager();
            DBConnConfig config = new DBConnConfig();
            config.setDbType("H2");
            config.setDriverId("h2-25");
            config.setDriverVersion("2.5.252");
            config.setDriverSource(JdbcDriverVersion.SOURCE_LOCAL);
            connManager.setConfig(config);

            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("h2-25", provider.driverId.get());
            assertEquals("2.5.252", provider.version.get());
            assertEquals(JdbcDriverVersion.SOURCE_LOCAL, provider.source.get());

            config.setDriverVersion(null);
            config.setDriverSource(JdbcDriverVersion.SOURCE_REMOTE);
            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("2.5.252", provider.version.get());
            assertEquals(JdbcDriverVersion.SOURCE_REMOTE, provider.source.get());

            config.setDriverId(null);
            config.setDriverSource(null);
            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("2.5.252", provider.version.get());
            assertNull(missing.get());

            driver.getVersions().get(2).setInstalledAt(System.currentTimeMillis());
            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("2.5.220", provider.version.get());
            assertEquals(JdbcDriverVersion.SOURCE_REMOTE, provider.source.get());
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    @Test
    public void connectionManagerReportsUnknownConfiguredProviderWithoutNullPointer() throws Exception {
        RecordingDriverManager provider = new RecordingDriverManager(List.of());
        AtomicReference<DBDriverNotFoundException> missing = new AtomicReference<>();
        DBConnManager.configureProvider(provider, missing::set);
        try {
            TestConnManager connManager = new TestConnManager();
            DBConnConfig config = new DBConnConfig();
            config.setDbType("ORACLE");
            config.setDriverId("removed-oracle-driver");
            config.setDriverVersion("23.26.4.0.0");
            config.setDriverSource(JdbcDriverVersion.SOURCE_REMOTE);
            connManager.setConfig(config);

            try {
                connManager.open("jdbc:oracle:thin:@//localhost:1521/FREEPDB1", new Properties());
                org.junit.Assert.fail("missing provider should fail");
            } catch (DBDriverNotFoundException expected) {
                assertEquals("removed-oracle-driver", expected.getDriverId());
                assertEquals("ORACLE", expected.getDbType());
            }
            assertNotNull(missing.get());
            assertEquals("removed-oracle-driver", missing.get().getDriverId());
            assertEquals("ORACLE", missing.get().getDbType());
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    @Test
    public void connectionCarriesProviderSelectionThroughCopyAndConnConfig() {
        ShellConnect source = new ShellConnect();
        ShellDBProviderConfig.select(source, "mysql5", "5.1.49", JdbcDriverVersion.SOURCE_REMOTE);

        ShellConnect copy = new ShellConnect();
        copy.copy(source);
        assertEquals("mysql5", ShellDBProviderConfig.driverId(copy));
        assertEquals("5.1.49", ShellDBProviderConfig.driverVersion(copy));
        assertEquals(JdbcDriverVersion.SOURCE_REMOTE, ShellDBProviderConfig.driverSource(copy));

        DBConnConfig config = new DBConnConfig();
        ShellDBProviderConfig.apply(config, copy, "MYSQL");
        assertEquals("MYSQL", config.getDbType());
        assertEquals("mysql5", config.getDriverId());
        assertEquals("5.1.49", config.getDriverVersion());
        assertEquals(JdbcDriverVersion.SOURCE_REMOTE, config.getDriverSource());
    }

    @Test
    public void providerLoadsEachInstalledH2VersionInItsOwnClassLoader() throws Exception {
        Path sourceJar = Path.of(Class.forName("org.h2.Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        String baseVersion = JdbcDriverRegistry.normalizeVersion(JdbcDriverUtil.readVersion(sourceJar));
        assertFalse(baseVersion.isBlank());
        String secondVersion = baseVersion + "-copy";
        Path dir = temporaryFolder.newFolder("drivers-h2-runtime").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2");
        assertNotNull(seed);
        for (String version : List.of(baseVersion, secondVersion)) {
            Path versionDir = registry.versionDir(
                    "H2", JdbcDriverVersion.SOURCE_REMOTE, version);
            Files.createDirectories(versionDir);
            String jarName = "h2-" + version + ".jar";
            Files.copy(sourceJar, versionDir.resolve(jarName), StandardCopyOption.REPLACE_EXISTING);
            writeRemoteMetadata(registry, seed, version, List.of(jarName));
        }

        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver h2 = JdbcDriverRegistry.findById(manager.list(), "h2-2");
        Properties props = new Properties();
        props.setProperty("user", "sa");
        try (Connection first = manager.connect(h2, baseVersion,
                JdbcDriverVersion.SOURCE_REMOTE, "jdbc:h2:mem:provider_a;DB_CLOSE_DELAY=-1", props);
             Connection second = manager.connect(h2, secondVersion,
                     JdbcDriverVersion.SOURCE_REMOTE, "jdbc:h2:mem:provider_b;DB_CLOSE_DELAY=-1", props)) {
            assertNotSame(first.getClass().getClassLoader(), second.getClass().getClassLoader());
            try (Statement statement = first.createStatement();
                 ResultSet resultSet = statement.executeQuery("SELECT 1")) {
                assertTrue(resultSet.next());
                assertEquals(1, resultSet.getInt(1));
            }
        }
    }

    private static void writeRemoteMetadata(JdbcDriverRegistry registry, JdbcDriver driver,
                                            String version, List<String> jars) {
        Path dir = registry.versionDir(driver.getDbType(), JdbcDriverVersion.SOURCE_REMOTE, version);
        JdbcDriverVersion metadata = new JdbcDriverVersion();
        metadata.setVersion(version);
        metadata.setCoordinate(driver.getMaven() == null ? null
                : JdbcDriverCoordinate.withVersion(driver.getMaven(), version));
        metadata.setDriverClass(driver.getDriverClass());
        metadata.setSource(JdbcDriverVersion.SOURCE_REMOTE);
        metadata.setJarFile(jars.get(0));
        metadata.setDepFiles(jars.stream().skip(1).toList());
        registry.writeMetadata(dir, driver, metadata);
    }

    private static JdbcDriver testDriver(String id, String dbType, String urlPattern) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setName(dbType);
        driver.setDbType(dbType);
        driver.setDriverClass("example.Driver");
        driver.setUrlPattern(urlPattern);
        return driver;
    }

    private static JdbcDriverVersion testVersion(String version, String source) {
        JdbcDriverVersion item = new JdbcDriverVersion();
        item.setVersion(version);
        item.setSource(source);
        item.setInstalled(true);
        return item;
    }

    private static final class RecordingDriverManager extends JdbcDriverManager {

        private final List<JdbcDriver> drivers;

        private final AtomicReference<String> driverId = new AtomicReference<>();

        private final AtomicReference<String> version = new AtomicReference<>();

        private final AtomicReference<String> source = new AtomicReference<>();

        private RecordingDriverManager(List<JdbcDriver> drivers) {
            super(new JdbcDriverRegistry(
                    Path.of(System.getProperty("java.io.tmpdir"), "easyshell-provider-manager-test"),
                    ShellJdbcDriverContext.SEED_RESOURCE));
            this.drivers = new ArrayList<>(drivers);
        }

        @Override
        public List<JdbcDriver> list() {
            return this.drivers;
        }

        @Override
        public Connection connect(JdbcDriver driver, String version, String source,
                                  String url, Properties props) {
            this.driverId.set(driver.getId());
            this.version.set(version);
            this.source.set(source);
            return null;
        }
    }

    private static final class TestConnManager extends DBConnManager {

        private Connection open(String url, Properties properties) throws Exception {
            return super.openConnection(url, properties);
        }

        @Override
        public Connection initConnection(String name, String user, String password) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String getConnectionString() {
            return "";
        }
    }

}
