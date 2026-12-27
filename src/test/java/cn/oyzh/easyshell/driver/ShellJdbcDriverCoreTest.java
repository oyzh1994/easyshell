package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverArtifactResolver;
import cn.oyzh.common.driver.DriverClassLoader;
import cn.oyzh.common.driver.DriverCoordinate;
import cn.oyzh.common.driver.DriverMirror;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBDriverNotFoundException;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverClassLoaderPool;
import cn.oyzh.fx.db.driver.JdbcDriverConnection;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.driver.ManagedDriverClassLoader;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverPropertyInfo;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 驱动管理核心测试。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellJdbcDriverCoreTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    /**
     * 执行mavenCoordinateParsing处理
     */
    @Test
    public void mavenCoordinateParsing() {
        DriverCoordinate.Parsed parsed = DriverCoordinate.parse("com.mysql:mysql-connector-j:9.7.0");
        assertNotNull(parsed);
        assertEquals("com.mysql", parsed.groupId());
        assertEquals("mysql-connector-j-9.7.0.jar", parsed.jarFileName());
        assertEquals("https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/9.7.0/mysql-connector-j-9.7.0.jar",
                DriverCoordinate.downloadUrl(null, "com.mysql:mysql-connector-j:9.7.0"));
        assertEquals("com.h2database:h2:2.5.252",
                DriverCoordinate.withVersion("com.h2database:h2:2.4.240", "2.5.252"));

        assertEquals("clickhouse-jdbc-0.9.8-all.jar",
                DriverCoordinate.jarFileName("com.clickhouse:clickhouse-jdbc:0.9.8@all"));
        assertNull(DriverCoordinate.parse("../evil:artifact:1.0"));
        assertNull(DriverCoordinate.downloadUrl("http://repo1.maven.org/maven2", "g:a:1"));
        assertEquals("DM", JdbcDriverUtil.inferType("DmJdbcDriver8.jar", "dm.jdbc.driver.DmDriver"));
        assertEquals("MYSQL", JdbcDriverUtil.inferType("mysql-connector-j-9.7.0.jar", "com.mysql.cj.jdbc.Driver"));
    }

    /**
     * 执行seedCoversSupportedDatabasesH2Lines处理
     *
     * @throws Exception 异常
     */
    @Test
    public void seedCoversSupportedDatabasesAndH2Lines() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        List<JdbcDriver> drivers = registry.load();

        Set<String> types = new java.util.HashSet<>();
        for (JdbcDriver driver : drivers) {
            types.add(driver.getType());
            assertEquals(List.of(JdbcDriver.PROTOCOL_JDBC), driver.getProtocols());
            assertFalse("seed drivers should not be installed by default", driver.isInstalled());
            assertNull("seed drivers should not declare notes", driver.getNotes());
        }
        assertTrue(types.containsAll(Set.of(
                "MYSQL", "MARIADB", "ORACLE", "DM", "POSTGRESQL", "SQLITE", "H2", "SQLSERVER")));

        JdbcDriver mysql = JdbcDriverRegistry.findById(drivers, "mysql-6-or-later");
        assertNotNull(mysql);
        assertEquals("MYSQL", mysql.getType());
        assertEquals("26.10.0", mysql.getLatestVersion());
        assertEquals("6.0.0", mysql.getMinVersion());
        assertTrue(mysql.isDefault());
        assertTrue(mysql.getAliases().contains("mysql"));
        assertEquals(List.of("jdbc:mysql://{host}:{port}/{database}"), mysql.getUrlPatterns());

        JdbcDriver mysql5 = JdbcDriverRegistry.findById(drivers, "mysql-5.x");
        assertNotNull(mysql5);
        assertFalse(mysql5.isDefault());
        assertEquals("MySQL 5.x", mysql5.getName());
        assertEquals("com.mysql.jdbc.Driver", mysql5.getDriverClass());
        assertEquals("mysql:mysql-connector-java:5.1.49", mysql5.getMaven());
        assertEquals("com.mysql.cj.jdbc.Driver", mysql.getDriverClass());

        JdbcDriver h2 = JdbcDriverRegistry.findById(drivers, "h2-2.5-or-later");
        assertNotNull(h2);
        assertEquals("H2 2.5 or later", h2.getName());
        assertEquals("2.5.252", h2.getLatestVersion());
        assertEquals("2.5.0", h2.getMinVersion());
        JdbcDriver h2Legacy2 = JdbcDriverRegistry.findById(drivers, "h2-2-to-2.4");
        assertNotNull(h2Legacy2);
        assertEquals("H2 2.0 to 2.4", h2Legacy2.getName());
        assertEquals("2.4.240", h2Legacy2.getLatestVersion());
        assertEquals("2.5.0", h2Legacy2.getMaxVersionExclusive());
        assertEquals("H2 1.x", JdbcDriverRegistry.findById(drivers, "h2-1.x").getName());
        assertEquals("MariaDB 3.x", JdbcDriverRegistry.findById(drivers, "mariadb-3.x").getName());
        assertEquals("MariaDB", JdbcDriverRegistry.findById(drivers, "mariadb-latest").getName());
        assertEquals("PostgreSQL", JdbcDriverRegistry.findById(drivers, "postgresql-42").getName());
        assertEquals("SQLite", JdbcDriverRegistry.findById(drivers, "sqlite-3").getName());
        assertEquals("Oracle", JdbcDriverRegistry.findById(drivers, "oracle-23").getName());
        assertEquals("SQL Server", JdbcDriverRegistry.findById(drivers, "sqlserver-13").getName());
        JdbcDriver oracle = JdbcDriverRegistry.findById(drivers, "oracle-23");
        assertTrue(oracle.isAutoDownload());
        assertTrue(oracle.isDefault());
        assertEquals(List.of("jdbc:oracle:thin:@"), oracle.getUrlPatterns());
        assertEquals("com.oracle.database.jdbc:ojdbc11-production:{version}",
                oracle.getDependencyPom());
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@tcp://localhost:1521/FREEPDB1"));
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@localhost:1521:ORCL"));
        assertTrue(JdbcDriverUtil.matchesUrl(oracle,
                "jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(HOST=localhost)(PORT=1521)))"));

        // 项目 JDK 17+，清单只保留 jre11 一条达梦声明，jre8 已移除
        assertNull(JdbcDriverRegistry.findById(drivers, "dm-8"));
        JdbcDriver dm11 = JdbcDriverRegistry.findById(drivers, "dm-8-jre11");
        assertNotNull(dm11);
        assertEquals("DM", dm11.getName());
        assertEquals("DM", dm11.getType());
        assertEquals("com.dameng:DmJdbcDriver11:8.1.5.45", dm11.getMaven());
        assertEquals("8.1.5.45", dm11.getLatestVersion());
        assertEquals("11", dm11.getJdkTarget());
        assertTrue(dm11.isDefault());
        assertTrue(dm11.isAutoDownload());

        List<JdbcDriver> reloaded = registry.load();
        assertNotNull(JdbcDriverRegistry.findById(reloaded, "mysql-6-or-later"));
    }

    /**
     * 执行installed状态RequiresMainJarDependencies处理
     *
     * @throws Exception 异常
     */
    @Test
    public void installedStateRequiresMainJarAndDependencies() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-state").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver pg = JdbcDriverRegistry.findById(registry.load(), "postgresql-42");
        assertNotNull(pg);

        Path versionDir = registry.versionDir(
                pg, JdbcDriverVersion.SOURCE_REMOTE, "42.7.3");
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("postgresql-42.7.3.jar"), "fake");
        Files.writeString(versionDir.resolve("checker-qual-3.42.0.jar"), "fake");
        writeRemoteMetadata(registry, pg, "42.7.3",
                List.of("postgresql-42.7.3.jar", "checker-qual-3.42.0.jar"));
        assertTrue(registry.load().stream()
                .filter(item -> "postgresql-42".equals(item.getId()))
                .findFirst().orElseThrow().isInstalled());
    }

    /**
     * 执行installed版本RequiresRecordedCompanionJars处理
     *
     * @throws Exception 异常
     */
    @Test
    public void installedVersionRequiresRecordedCompanionJars() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-oracle-state").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver oracle = JdbcDriverRegistry.findById(registry.load(), "oracle-23");
        assertNotNull(oracle);
        Path versionDir = registry.versionDir(
                oracle, JdbcDriverVersion.SOURCE_REMOTE, oracle.getLatestVersion());
        Files.createDirectories(versionDir);
        Files.writeString(versionDir.resolve("ojdbc11-23.26.4.0.0.jar"), "fake");
        assertFalse(JdbcDriverRegistry.findById(registry.load(), "oracle-23").isInstalled());

        String companion = "xdb-23.26.4.0.0.jar";
        writeRemoteMetadata(registry, oracle, oracle.getLatestVersion(),
                List.of("ojdbc11-23.26.4.0.0.jar", companion));
        assertFalse(JdbcDriverRegistry.findById(registry.load(), "oracle-23").isInstalled());
        Files.writeString(versionDir.resolve(companion), "fake");
        oracle = JdbcDriverRegistry.findById(registry.load(), "oracle-23");
        assertTrue(oracle.isInstalled());
        assertEquals(1, oracle.getVersions().size());
        assertEquals(2, registry.jarPaths(oracle.getVersions().get(0)).size());
    }

    /**
     * 执行probeDriverClassesFromService文件处理
     *
     * @throws Exception 异常
     */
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

    /**
     * 执行probeUsesServiceJarAsMainDriverInMultiJar目录处理
     *
     * @throws Exception 异常
     */
    @Test
    public void probeUsesServiceJarAsMainDriverInMultiJarDirectory() throws Exception {
        Path dir = temporaryFolder.newFolder("probe-multi-jar").toPath();
        Path dependency = dir.resolve("a-dependency-1.0.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(dependency))) {
            zip.putNextEntry(new ZipEntry("dependency/data.txt"));
            zip.write("dependency".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        Path driverJar = dir.resolve("zz-driver-2.3.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(driverJar))) {
            zip.putNextEntry(new ZipEntry("META-INF/services/java.sql.Driver"));
            zip.write("example.MyDriver\n".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                temporaryFolder.newFolder("probe-multi-jar-registry").toPath(),
                ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriverManager.ProbeResult result = manager.probe(dir, "example.MyDriver");
        assertEquals(driverJar, result.mainJar());
        assertEquals("2.3", result.version());
        assertEquals(List.of("example.MyDriver"), result.driverClasses());

        JdbcDriver driver = manager.importCustom(
                "Multi jar driver", dir, "example.MyDriver", "MYSQL");
        assertEquals("2.3", driver.getCurrentVersion());
        Path versionDir = registry.versionDir(
                "MYSQL", JdbcDriverVersion.SOURCE_LOCAL, "2.3");
        JSONObject metadata = JSON.parseObject(Files.readString(
                versionDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
        assertEquals("zz-driver-2.3.jar", metadata.getString("jarFile"));
        assertEquals(List.of("a-dependency-1.0.jar"),
                metadata.getJSONArray("depFiles").toList(String.class));
    }

    /**
     * 执行declaredDependency模式ResolvesClassifierOptionalArtifacts处理
     *
     * @throws Exception 异常
     */
    @Test
    public void declaredDependencyModeResolvesClassifierAndOptionalArtifacts() throws Exception {
        JdbcDriver driver = JSON.parseObject("""
                {
                  "id": "declared-driver",
                  "dependencyMode": "declared",
                  "artifacts": [
                    {
                      "maven": "com.example:extra:{version}",
                      "classifier": "all",
                      "type": "jar",
                      "required": true
                    },
                    {
                      "maven": "com.example:optional:{version}",
                      "required": false
                    }
                  ]
                }
                """, JdbcDriver.class);
        assertNotNull(driver);
        assertEquals("declared", driver.getDependencyMode());
        List<DriverArtifactResolver.ResolvedArtifact> artifacts =
                DriverArtifactResolver.resolve(null, driver, "1.2.3",
                        "com.example:driver:1.2.3", "driver-1.2.3.jar", List.of());
        assertEquals(List.of(
                new DriverArtifactResolver.ResolvedArtifact(
                        "com.example:extra:1.2.3@all", true),
                new DriverArtifactResolver.ResolvedArtifact(
                        "com.example:optional:1.2.3", false)
        ), artifacts);
    }

    /**
     * 执行importCustomDriverStoresActualDriver类处理
     *
     * @throws Exception 异常
     */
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
        assertEquals(List.of(JdbcDriver.PROTOCOL_JDBC), driver.getProtocols());
        assertNull(driver.getJdkTarget());
        assertEquals("example.MyDriver", driver.getDriverClass());
        assertEquals("1.2.3", driver.getCurrentVersion());
        assertEquals("", driver.getStatusText());
        assertEquals(List.of("jdbc:mysql://{host}:{port}/{database}"),
                driver.getUrlPatterns());
        Path versionDir = registry.versionDir("MYSQL", JdbcDriverVersion.SOURCE_LOCAL, "1.2.3");
        assertEquals("MYSQL-local-1.2.3", versionDir.getFileName().toString());
        assertTrue(Files.isRegularFile(versionDir.resolve("my-driver-1.2.3.jar")));
        assertTrue(Files.isRegularFile(versionDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
        assertEquals(List.of(JdbcDriver.PROTOCOL_JDBC), JSON.parseObject(Files.readString(
                versionDir.resolve(JdbcDriverRegistry.METADATA_FILE))).getList("protocols", String.class));
        assertNotNull(JdbcDriverRegistry.findById(manager.list(), driver.getId()));
    }

    /**
     * 执行importCustomDriverUsesUnknown版本Fallback处理
     *
     * @throws Exception 异常
     */
    @Test
    public void importCustomDriverUsesUnknownVersionFallback() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-unknown-version").toPath();
        Path source = temporaryFolder.newFile("custom-driver.jar").toPath();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(source))) {
            zip.putNextEntry(new ZipEntry("META-INF/services/java.sql.Driver"));
            zip.write("example.UnknownVersionDriver\n".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = manager.importCustom(
                "Unknown Version", source, "example.UnknownVersionDriver", "MYSQL");

        assertEquals(JdbcDriverVersion.UNKNOWN_VERSION, driver.getCurrentVersion());
        assertEquals(JdbcDriverVersion.UNKNOWN_VERSION,
                driver.getVersions().getFirst().getVersion());
        assertEquals("custom-mysql-unknown", driver.getId());
        Path versionDir = registry.versionDir(
                "MYSQL", JdbcDriverVersion.SOURCE_LOCAL, JdbcDriverVersion.UNKNOWN_VERSION);
        assertEquals("MYSQL-local-unknown", versionDir.getFileName().toString());
        assertTrue(Files.isRegularFile(versionDir.resolve("custom-driver.jar")));
        assertEquals(JdbcDriverVersion.UNKNOWN_VERSION,
                JdbcDriverRegistry.findById(manager.list(), driver.getId())
                        .getVersions().getFirst().getVersion());
    }

    /**
     * 执行类LoaderKeepsJdkInterfacesIn父级处理
     *
     * @throws Exception 异常
     */
    @Test
    public void classLoaderKeepsJdkInterfacesInParent() throws Exception {
        DriverClassLoader loader = new DriverClassLoader(new java.net.URL[0]);
        assertEquals(DriverClassLoader.class.getClassLoader().loadClass("java.sql.Driver"),
                Class.forName("java.sql.Driver", false, loader));
        assertFalse(java.sql.Driver.class.getClassLoader() == loader);
        assertEquals(DriverClassLoader.class.getClassLoader().loadClass("com.mysql.cj.jdbc.Driver"),
                Class.forName("com.mysql.cj.jdbc.Driver", false, loader));
        try {
            Class.forName("com.example.NotExistsDriver", false, loader);
            org.junit.Assert.fail("unknown class should not be loadable");
        } catch (ClassNotFoundException expected) {
            // 隔离生效
        }
        loader.close();
    }

    /**
     * 执行mirrors加载FromDriverManifest处理
     *
     * @throws Exception 异常
     */
    @Test
    public void mirrorsLoadFromDriverManifest() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-mirrors").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        List<DriverMirror> mirrors = registry.mirrors();
        assertEquals(11, mirrors.size());
        assertEquals(6, mirrors.stream().filter(DriverMirror::domestic).count());
        assertTrue(mirrors.stream().anyMatch(mirror ->
                "aliyun-public".equals(mirror.name())));
        assertTrue(mirrors.stream().anyMatch(mirror ->
                "google-central-asia".equals(mirror.name())));
        assertTrue(mirrors.stream().anyMatch(mirror ->
                DriverCoordinate.DEFAULT_REGISTRY_BASE.equals(mirror.baseUrl())));
    }

    /**
     * 执行版本ComparatorHandlesNumericSuffixes处理
     */
    @Test
    public void versionComparatorHandlesNumericSuffixes() {
        assertTrue(JdbcDriverUtil.versionComparator().compare("2.5.252", "2.5.9") > 0);
        assertTrue(JdbcDriverUtil.versionComparator().compare("2.5.252", "2.4.240") > 0);
    }

    /**
     * 执行URLPatternsAliasesSupportMultiple数据库Families处理
     */
    @Test
    public void urlPatternsAndAliasesSupportMultipleDatabaseFamilies() {
        JdbcDriver driver = testDriver("compatible-db", "COMPATIBLE",
                "jdbc:compatible:one:", "jdbc:compatible:two:");
        driver.setAliases(List.of("compatible", "compatdb"));
        assertTrue(JdbcDriverUtil.matchesUrl(driver, "jdbc:compatible:one://localhost/test"));
        assertTrue(JdbcDriverUtil.matchesUrl(driver, "jdbc:compatible:two://localhost/test"));
        assertFalse(JdbcDriverUtil.matchesUrl(driver, "jdbc:other://localhost/test"));
        assertEquals("COMPATIBLE",
                JdbcDriverUtil.inferType("compatdb-driver.jar", "", List.of(driver)));
    }

    /**
     * 执行multipleInstalledVersionsCoexistUninstallIndependently处理
     *
     * @throws Exception 异常
     */
    @Test
    public void multipleInstalledVersionsCoexistAndUninstallIndependently() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-multi").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        Path firstDir = registry.versionDir(seed, JdbcDriverVersion.SOURCE_REMOTE, "2.5.220");
        Path secondDir = registry.versionDir(seed, JdbcDriverVersion.SOURCE_REMOTE, "2.5.252");
        Files.createDirectories(firstDir);
        Files.createDirectories(secondDir);
        Files.writeString(firstDir.resolve("h2-2.5.220.jar"), "fake");
        Files.writeString(secondDir.resolve("h2-2.5.252.jar"), "fake");
        writeRemoteMetadata(registry, seed, "2.5.220", List.of("h2-2.5.220.jar"));
        writeRemoteMetadata(registry, seed, "2.5.252", List.of("h2-2.5.252.jar"));
        JdbcDriver h2 = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        assertEquals(2, h2.getVersions().size());
        assertTrue(h2.isInstalled());
        assertEquals("2.5.252", h2.activeVersion().getVersion());

        assertTrue(manager.removeVersion(h2, "2.5.252", JdbcDriverVersion.SOURCE_REMOTE));
        assertFalse(Files.exists(secondDir));
        assertTrue(Files.isRegularFile(firstDir.resolve("h2-2.5.220.jar")));
        h2 = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        assertEquals(1, h2.getVersions().size());
        assertEquals("2.5.220", h2.activeVersion().getVersion());
    }

    /**
     * 执行localRemoteSame版本UseDifferentDirectories处理
     *
     * @throws Exception 异常
     */
    @Test
    public void localAndRemoteSameVersionUseDifferentDirectories() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-sources").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver h2 = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");

        Path remoteDir = registry.versionDir(h2, JdbcDriverVersion.SOURCE_REMOTE, "2.5.252");
        Path localDir = registry.versionDir("H2", JdbcDriverVersion.SOURCE_LOCAL, "2.5.252");
        Files.createDirectories(remoteDir);
        Files.createDirectories(localDir);
        Files.writeString(remoteDir.resolve("h2-2.5.252.jar"), "remote");
        Files.writeString(localDir.resolve("h2-2.5.252.jar"), "local");
        writeRemoteMetadata(registry, h2, "2.5.252", List.of("h2-2.5.252.jar"));

        JdbcDriver local = new JdbcDriver();
        local.setId("custom-h2-2.5.252");
        local.setName("Local H2");
        local.setType("H2");
        local.setDriverClass("org.h2.Driver");
        local.setCustom(true);
        JdbcDriverVersion localVersion = new JdbcDriverVersion();
        localVersion.setVersion("2.5.252");
        localVersion.setSource(JdbcDriverVersion.SOURCE_LOCAL);
        localVersion.setDriverClass("org.h2.Driver");
        localVersion.setJarFile("h2-2.5.252.jar");
        registry.writeMetadata(localDir, local, localVersion);

        List<JdbcDriver> loaded = registry.load();
        assertEquals(1, JdbcDriverRegistry.findById(loaded, "h2-2.5-or-later").getVersions().size());
        assertEquals(JdbcDriverVersion.SOURCE_REMOTE,
                JdbcDriverRegistry.findById(loaded, "h2-2.5-or-later").getVersions().get(0).getSource());
        assertEquals(1, JdbcDriverRegistry.findById(loaded, "custom-h2-2.5.252").getVersions().size());
        assertEquals(JdbcDriverVersion.SOURCE_LOCAL,
                JdbcDriverRegistry.findById(loaded, "custom-h2-2.5.252").getVersions().get(0).getSource());
        assertTrue(Files.isRegularFile(remoteDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
        assertTrue(Files.isRegularFile(localDir.resolve(JdbcDriverRegistry.METADATA_FILE)));
    }

    /**
     * 执行remarkUsesLicenseForRemoteNotesForLocal处理
     */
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

    /**
     * 执行连接ManagerSelectsConfiguredProvider版本来源处理
     *
     * @throws Exception 异常
     */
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
            config.setType("H2");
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

    /**
     * 执行连接ManagerPrefers默认值Driver行处理
     *
     * @throws Exception 异常
     */
    @Test
    public void connectionManagerPrefersDefaultDriverLine() throws Exception {
        JdbcDriver defaultDriver = testDriver("h2-default", "H2", "jdbc:h2:");
        JdbcDriver alternateDriver = testDriver("h2-alternate", "H2", "jdbc:h2:");
        defaultDriver.setDefault(true);
        JdbcDriverVersion defaultVersion = testVersion(
                "2.5.100", JdbcDriverVersion.SOURCE_REMOTE);
        defaultVersion.setInstalledAt(100);
        defaultDriver.getVersions().add(defaultVersion);
        JdbcDriverVersion alternateVersion = testVersion(
                "2.5.252", JdbcDriverVersion.SOURCE_REMOTE);
        alternateVersion.setInstalledAt(200);
        alternateDriver.getVersions().add(alternateVersion);

        RecordingDriverManager provider =
                new RecordingDriverManager(List.of(alternateDriver, defaultDriver));
        DBConnManager.configureProvider(provider, ignored -> {
        });
        try {
            TestConnManager connManager = new TestConnManager();
            DBConnConfig config = new DBConnConfig();
            config.setType("H2");
            connManager.setConfig(config);
            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("h2-default", provider.driverId.get());
            assertEquals("2.5.100", provider.version.get());

            defaultDriver.setJdkTarget("99");
            alternateDriver.setJdkTarget("11");
            RecordingDriverManager compatibleProvider =
                    new RecordingDriverManager(List.of(alternateDriver, defaultDriver));
            DBConnManager.configureProvider(compatibleProvider, ignored -> {
            });
            assertNull(connManager.open("jdbc:h2:tcp://localhost/test", new Properties()));
            assertEquals("h2-alternate", compatibleProvider.driverId.get());
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    /**
     * 执行连接ManagerReportsUnknownConfiguredProviderWithoutNullPointer处理
     *
     * @throws Exception 异常
     */
    @Test
    public void connectionManagerReportsUnknownConfiguredProviderWithoutNullPointer() throws Exception {
        RecordingDriverManager provider = new RecordingDriverManager(List.of());
        AtomicReference<DBDriverNotFoundException> missing = new AtomicReference<>();
        DBConnManager.configureProvider(provider, missing::set);
        try {
            TestConnManager connManager = new TestConnManager();
            DBConnConfig config = new DBConnConfig();
            config.setType("ORACLE");
            config.setDriverId("removed-oracle-driver");
            config.setDriverVersion("23.26.4.0.0");
            config.setDriverSource(JdbcDriverVersion.SOURCE_REMOTE);
            connManager.setConfig(config);

            try {
                connManager.open("jdbc:oracle:thin:@//localhost:1521/FREEPDB1", new Properties());
                org.junit.Assert.fail("missing provider should fail");
            } catch (DBDriverNotFoundException expected) {
                assertEquals("removed-oracle-driver", expected.getDriverId());
                assertEquals("ORACLE", expected.getType());
            }
            assertNotNull(missing.get());
            assertEquals("removed-oracle-driver", missing.get().getDriverId());
            assertEquals("ORACLE", missing.get().getType());
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    /**
     * 执行连接CarriesProviderSelectionThrough复制连接配置处理
     */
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
        assertEquals("MYSQL", config.getType());
        assertEquals("mysql5", config.getDriverId());
        assertEquals("5.1.49", config.getDriverVersion());
        assertEquals(JdbcDriverVersion.SOURCE_REMOTE, config.getDriverSource());
    }

    /**
     * 旧版 PolarDB-X 驱动 ID 应兼容映射到新驱动 ID。
     */
    @Test
    public void legacyPolardbxDriverIdResolvesToNewDriverId() {
        ShellConnect connect = new ShellConnect();
        ShellDBProviderConfig.select(connect, "polardbx-jdbc", "26.10.0", JdbcDriverVersion.SOURCE_REMOTE);
        connect.putExtra(ShellDBProviderConfig.EXTRA_DRIVER_ID, "polardb-mysql");
        assertEquals("polardbx-jdbc", ShellDBProviderConfig.driverId(connect));

        DBConnConfig config = new DBConnConfig();
        ShellDBProviderConfig.apply(config, connect, "POLARDBX");
        assertEquals("polardbx-jdbc", config.getDriverId());
        assertNull(config.getDriverVersion());
        assertNull(config.getDriverSource());
    }

    /**
     * 执行providerLoadsEachInstalledH2版本InItsOwn类Loader处理
     *
     * @throws Exception 异常
     */
    @Test
    public void providerLoadsEachInstalledH2VersionInItsOwnClassLoader() throws Exception {
        Path sourceJar = Path.of(Class.forName("org.h2.Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        String baseVersion = JdbcDriverRegistry.normalizeVersion(JdbcDriverUtil.readVersion(sourceJar));
        assertFalse(baseVersion.isBlank());
        String secondVersion = baseVersion + "-copy";
        Path dir = temporaryFolder.newFolder("drivers-h2-runtime").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2-to-2.4");
        assertNotNull(seed);
        for (String version : List.of(baseVersion, secondVersion)) {
            Path versionDir = registry.versionDir(
                    seed, JdbcDriverVersion.SOURCE_REMOTE, version);
            Files.createDirectories(versionDir);
            String jarName = "h2-" + version + ".jar";
            Files.copy(sourceJar, versionDir.resolve(jarName), StandardCopyOption.REPLACE_EXISTING);
            writeRemoteMetadata(registry, seed, version, List.of(jarName));
        }

        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver h2 = JdbcDriverRegistry.findById(manager.list(), "h2-2-to-2.4");
        Properties props = new Properties();
        props.setProperty("user", "sa");
        try (Connection first = manager.connect(h2, baseVersion,
                JdbcDriverVersion.SOURCE_REMOTE, "jdbc:h2:mem:provider_a;DB_CLOSE_DELAY=-1", props);
             Connection second = manager.connect(h2, secondVersion,
                     JdbcDriverVersion.SOURCE_REMOTE, "jdbc:h2:mem:provider_b;DB_CLOSE_DELAY=-1", props)) {
            assertNotSame(first.getMetaData().getConnection().getClass().getClassLoader(),
                    second.getMetaData().getConnection().getClass().getClassLoader());
            try (Statement statement = first.createStatement();
                 ResultSet resultSet = statement.executeQuery("SELECT 1")) {
                assertTrue(resultSet.next());
                assertEquals(1, resultSet.getInt(1));
            }
        }
    }

    /**
     * 执行driverLoadingConnectUseDriver上下文类Loader处理
     *
     * @throws Exception 异常
     */
    @Test
    public void driverLoadingAndConnectUseDriverContextClassLoader() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-tccl").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        assertNotNull(seed);
        String version = "2.5.999";
        Path versionDir = registry.versionDir(seed, JdbcDriverVersion.SOURCE_REMOTE, version);
        Files.createDirectories(versionDir);
        String jarName = "h2-" + version + ".jar";
        Files.writeString(versionDir.resolve(jarName), "fake");

        JdbcDriverVersion metadata = new JdbcDriverVersion();
        metadata.setVersion(version);
        metadata.setCoordinate(DriverCoordinate.withVersion(seed.getMaven(), version));
        metadata.setDriverClass(ContextAwareDriver.class.getName());
        metadata.setSource(JdbcDriverVersion.SOURCE_REMOTE);
        metadata.setJarFile(jarName);
        registry.writeMetadata(versionDir, seed, metadata);

        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = JdbcDriverRegistry.findById(manager.list(), seed.getId());
        assertNotNull(driver);
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();

        ContextAwareDriver.CONSTRUCTOR_CONTEXT.set(null);
        assertTrue(manager.verify(driver, version, JdbcDriverVersion.SOURCE_REMOTE).success());
        assertTrue(ContextAwareDriver.CONSTRUCTOR_CONTEXT.get() instanceof DriverClassLoader);
        assertSame(original, thread.getContextClassLoader());

        ContextAwareDriver.CONNECT_CONTEXT.set(null);
        assertNull(manager.connect(driver, version, JdbcDriverVersion.SOURCE_REMOTE,
                "jdbc:context-aware:test", new Properties()));
        assertTrue(ContextAwareDriver.CONNECT_CONTEXT.get() instanceof DriverClassLoader);
        assertSame(original, thread.getContextClassLoader());

        try {
            manager.connect(driver, version, JdbcDriverVersion.SOURCE_REMOTE,
                    "jdbc:unsupported:test", new Properties());
            org.junit.Assert.fail("unsupported URL should fail");
        } catch (java.io.IOException expected) {
            // 异常路径同样必须恢复 TCCL
        }
        assertSame(original, thread.getContextClassLoader());
    }

    /**
     * 执行driverLifecycleJdk服务端版本AreEnforced处理
     *
     * @throws Exception 异常
     */
    @Test
    public void driverLifecycleJdkAndServerVersionAreEnforced() throws Exception {
        Path sourceJar = Path.of(Class.forName("org.h2.Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        String version = JdbcDriverRegistry.normalizeVersion(JdbcDriverUtil.readVersion(sourceJar));
        assertFalse(version.isBlank());
        Path dir = temporaryFolder.newFolder("drivers-lifecycle").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        assertNotNull(seed);
        Path versionDir = registry.versionDir(seed, JdbcDriverVersion.SOURCE_REMOTE, version);
        Files.createDirectories(versionDir);
        String jarName = "h2-" + version + ".jar";
        Files.copy(sourceJar, versionDir.resolve(jarName), StandardCopyOption.REPLACE_EXISTING);
        writeRemoteMetadata(registry, seed, version, List.of(jarName));

        JdbcDriverManager manager = new JdbcDriverManager(registry);
        JdbcDriver driver = JdbcDriverRegistry.findById(manager.list(), seed.getId());
        assertNotNull(driver);
        driver.setJdkTarget("99");
        JdbcDriverManager.VerifyResult verify = manager.verify(
                driver, version, JdbcDriverVersion.SOURCE_REMOTE);
        assertFalse(verify.success());
        assertTrue(verify.message().contains("JDK 99"));
        try {
            manager.connect(driver, version, JdbcDriverVersion.SOURCE_REMOTE,
                    "jdbc:h2:mem:jdk_incompatible", new Properties());
            org.junit.Assert.fail("incompatible JDK target should fail before connecting");
        } catch (java.io.IOException ex) {
            assertTrue(ex.getMessage().contains("JDK 99"));
        }
        assertEquals(0, manager.activeConnectionCount(
                driver.getId(), JdbcDriverVersion.SOURCE_REMOTE, version));

        driver.setJdkTarget(null);
        driver.setServerVersionMin("3.0");
        Properties properties = new Properties();
        properties.setProperty("user", "sa");
        Connection connection = manager.connect(driver, version,
                JdbcDriverVersion.SOURCE_REMOTE,
                "jdbc:h2:mem:driver_lifecycle;DB_CLOSE_DELAY=-1", properties);
        assertTrue(connection instanceof JdbcDriverConnection);
        JdbcDriverConnection managed = (JdbcDriverConnection) connection;
        assertEquals("H2", managed.getConnectionInfo().productName());
        assertFalse(managed.getConnectionInfo().serverVersionCompatible());
        assertTrue(managed.getConnectionInfo().warning().contains("required minimum 3.0"));
        assertEquals(managed.getConnectionInfo(),
                JdbcDriverManager.connectionInfo(connection));
        assertEquals(1, manager.activeConnectionCount(
                driver.getId(), JdbcDriverVersion.SOURCE_REMOTE, version));
        assertFalse(manager.removeVersion(driver, version, JdbcDriverVersion.SOURCE_REMOTE));
        assertTrue(Files.exists(versionDir));
        connection.close();
        assertEquals(0, manager.activeConnectionCount(
                driver.getId(), JdbcDriverVersion.SOURCE_REMOTE, version));
        assertTrue(manager.removeVersion(driver, version, JdbcDriverVersion.SOURCE_REMOTE));
        assertFalse(Files.exists(versionDir));
    }

    /**
     * 清单只保留 jre11 一条达梦声明，版本目录与元数据都带 jdk11 后缀。
     *
     * @throws Exception 异常
     */
    @Test
    public void damengJre11DriverUsesJdk11Dir() throws Exception {
        Path dir = temporaryFolder.newFolder("drivers-dm-artifacts").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        List<JdbcDriver> seed = registry.load();
        assertNull(JdbcDriverRegistry.findById(seed, "dm-8"));
        JdbcDriver jre11 = JdbcDriverRegistry.findById(seed, "dm-8-jre11");
        assertNotNull(jre11);

        String version = jre11.getLatestVersion();
        Path jre11Dir = registry.versionDir(jre11, JdbcDriverVersion.SOURCE_REMOTE, version);
        assertEquals("dm-8-jre11-remote-" + version + "-jdk11", jre11Dir.getFileName().toString());

        Files.createDirectories(jre11Dir);
        Files.writeString(jre11Dir.resolve("DmJdbcDriver11-" + version + ".jar"), "jre11");
        writeRemoteMetadata(registry, jre11, version,
                List.of("DmJdbcDriver11-" + version + ".jar"));

        List<JdbcDriver> loaded = registry.load();
        JdbcDriver loadedJre11 = JdbcDriverRegistry.findById(loaded, "dm-8-jre11");
        assertNotNull(loadedJre11);
        assertEquals(1, loadedJre11.getVersions().size());
        assertEquals("11", loadedJre11.getJdkTarget());
        assertEquals("11", JSON.parseObject(Files.readString(
                jre11Dir.resolve(JdbcDriverRegistry.METADATA_FILE))).getString("jdkTarget"));
        assertEquals("com.dameng:DmJdbcDriver11:" + version,
                loadedJre11.getVersions().getFirst().getCoordinate());
    }

    /**
     * 真实 H2 连接关闭后按即时策略回收受管加载器，类元数据可被 GC 卸载。
     *
     * @throws Exception 异常
     */
    @Test
    public void idleH2DriverClassLoaderIsReclaimedAfterConnectionClose() throws Exception {
        Path sourceJar = Path.of(Class.forName("org.h2.Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        String version = JdbcDriverRegistry.normalizeVersion(JdbcDriverUtil.readVersion(sourceJar));
        assertFalse(version.isBlank());
        Path dir = temporaryFolder.newFolder("drivers-h2-unload").toPath();
        JdbcDriverRegistry registry = new JdbcDriverRegistry(dir, ShellJdbcDriverContext.SEED_RESOURCE);
        JdbcDriver seed = JdbcDriverRegistry.findById(registry.load(), "h2-2.5-or-later");
        assertNotNull(seed);
        Path versionDir = registry.versionDir(
                seed, JdbcDriverVersion.SOURCE_REMOTE, version);
        Files.createDirectories(versionDir);
        String jarName = "h2-" + version + ".jar";
        Files.copy(sourceJar, versionDir.resolve(jarName), StandardCopyOption.REPLACE_EXISTING);
        writeRemoteMetadata(registry, seed, version, List.of(jarName));

        JdbcDriverClassLoaderPool pool = new JdbcDriverClassLoaderPool(
                JdbcDriverClassLoaderPool.ReclaimPolicy.IMMEDIATE, 0L, 60_000L);
        JdbcDriverManager manager = new JdbcDriverManager(registry, pool);
        JdbcDriver driver = JdbcDriverRegistry.findById(manager.list(), seed.getId());
        assertNotNull(driver);

        WeakReference<ClassLoader> loaderRef = openAndCloseH2(manager, driver, version);
        assertEquals(0, pool.loaderCount());
        assertEquals(0, manager.activeConnectionCount(
                driver.getId(), JdbcDriverVersion.SOURCE_REMOTE, version));

        awaitReclaimed(loaderRef);
        assertNull("连接释放并退役后驱动加载器应可被 GC 回收", loaderRef.get());
    }

    /**
     * 在独立栈帧中打开并关闭 H2 连接，返回驱动加载器弱引用。
     *
     * @param manager 驱动管理器
     * @param driver  驱动
     * @param version 版本
     * @return 加载器弱引用
     * @throws Exception 异常
     */
    private static WeakReference<ClassLoader> openAndCloseH2(JdbcDriverManager manager,
                                                             JdbcDriver driver,
                                                             String version) throws Exception {
        WeakReference<ClassLoader> ref;
        Properties properties = new Properties();
        properties.setProperty("user", "sa");
        try (Connection connection = manager.connect(driver, version,
                JdbcDriverVersion.SOURCE_REMOTE,
                "jdbc:h2:mem:jdbc_loader_unload_" + System.nanoTime(), properties)) {
            assertNotNull(connection);
            ClassLoader loader = connection.getMetaData().getConnection().getClass().getClassLoader();
            assertTrue(loader instanceof ManagedDriverClassLoader);
            ref = new WeakReference<>(loader);
            try (Statement statement = connection.createStatement();
                 ResultSet resultSet = statement.executeQuery("SELECT 1")) {
                assertTrue(resultSet.next());
                assertEquals(1, resultSet.getInt(1));
            }
        }
        return ref;
    }

    /**
     * 循环触发 GC 等待弱引用被清除。
     *
     * @param ref 弱引用
     * @throws InterruptedException 中断
     */
    private static void awaitReclaimed(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 100 && ref.get() != null; i++) {
            System.gc();
            System.runFinalization();
            Thread.sleep(30L);
        }
    }

    /**
     * 写入RemoteMetadata
     *
     * @param registry 参数
     * @param driver 参数
     * @param version 版本
     * @param jars 参数
     */
    private static void writeRemoteMetadata(JdbcDriverRegistry registry, JdbcDriver driver,
                                            String version, List<String> jars) {
        Path dir = registry.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, version);
        JdbcDriverVersion metadata = new JdbcDriverVersion();
        metadata.setVersion(version);
        metadata.setCoordinate(driver.getMaven() == null ? null
                : DriverCoordinate.withVersion(driver.getMaven(), version));
        metadata.setDriverClass(driver.getDriverClass());
        metadata.setSource(JdbcDriverVersion.SOURCE_REMOTE);
        metadata.setJarFile(jars.get(0));
        metadata.setDepFiles(jars.stream().skip(1).toList());
        registry.writeMetadata(dir, driver, metadata);
    }

    /**
     * 测试Driver
     *
     * @param id 标识
     * @param type 类型
     * @param urlPatterns URLPatterns
     * @return 处理结果
     */
    private static JdbcDriver testDriver(String id, String type, String... urlPatterns) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setName(type);
        driver.setType(type);
        driver.setDriverClass("example.Driver");
        driver.setUrlPatterns(List.of(urlPatterns));
        return driver;
    }

    /**
     * 测试版本
     *
     * @param version 版本
     * @param source 来源
     * @return 处理结果
     */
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

        /**
         * 构造RecordingDriverManager实例
         *
         * @param drivers 参数
         */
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

        /**
         * 打开
         *
         * @param url URL
         * @param properties 参数
         * @return 处理结果
         * @throws Exception 异常
         */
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

    public static final class ContextAwareDriver implements Driver {

        static final AtomicReference<ClassLoader> CONSTRUCTOR_CONTEXT = new AtomicReference<>();

        static final AtomicReference<ClassLoader> CONNECT_CONTEXT = new AtomicReference<>();

        /**
         * 构造ContextAwareDriver实例
         */
        public ContextAwareDriver() {
            CONSTRUCTOR_CONTEXT.set(Thread.currentThread().getContextClassLoader());
        }

        @Override
        public Connection connect(String url, Properties info) {
            CONNECT_CONTEXT.set(Thread.currentThread().getContextClassLoader());
            return null;
        }

        @Override
        public boolean acceptsURL(String url) {
            return url != null && url.startsWith("jdbc:context-aware:");
        }

        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) {
            return new DriverPropertyInfo[0];
        }

        @Override
        public int getMajorVersion() {
            return 1;
        }

        @Override
        public int getMinorVersion() {
            return 0;
        }

        @Override
        public boolean jdbcCompliant() {
            return true;
        }

        @Override
        public Logger getParentLogger() {
            return Logger.getLogger(ContextAwareDriver.class.getName());
        }
    }

}
