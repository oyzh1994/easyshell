package cn.oyzh.easyshell.sync.importer;

import cn.oyzh.easyshell.data.internal.ShellConfigImportException;
import cn.oyzh.easyshell.data.internal.ShellExternalConnectImporter;
import cn.oyzh.easyshell.data.internal.ShellExternalImportResult;
import cn.oyzh.easyshell.data.internal.importer.ShellFinalShellCrypto;
import cn.oyzh.easyshell.data.internal.ShellImportSource;
import cn.oyzh.easyshell.data.internal.importer.ShellMobaXtermCrypto;
import cn.oyzh.easyshell.data.internal.importer.ShellNavicatCrypto;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * DBX / Navicat / FinalShell / MobaXterm 外部连接导入解析与解密测试
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellExternalConnectImporterTest {

    private static final String DBX_PASSPHRASE = "DbxPass!2026";

    private static final String DBX_ENCRYPTED_ENVELOPE = """
            {
              "format": "dbx-encrypted",
              "version": 1,
              "salt": "oqABzhSUpETqh3Jqx+gUYA==",
              "iv": "paLNkHcFRFnNT7AH",
              "data": "9yG0UQZkYeWI7EmtIyo3B2GgGKdPsxSd3Pcix+SkAYGLtOuLWmF3hGflB8ewTcDF1cq7B7Wpc7IiswQDRLfYLcFRiTdWjA+WaSdJ9qySHBdyYR8ajEWGSr7dUrEQ0g+/zo1WA4RBvtGIdk0iJJ8Uhey+mqgN+vggqY/HbrG6hLzdoc6WGspdiKs0vAXBNWan7/s9eNljFglxl3fIIaJosL9TxJ43JA8jm2AJW85erMAX4dxPfabhae1ftKNft/ubx2EDD73od7MtWjNrXeL/x2wEMNBVP69irIl0"
            }
            """;

    @Test
    public void sourceExtensionMatching() throws Exception {
        Path dir = Files.createTempDirectory("es-import-source");
        try {
            Path json = Files.writeString(dir.resolve("a.json"), "[]");
            Path dbx = Files.writeString(dir.resolve("b.dbx"), "[]");
            Path ncx = Files.writeString(dir.resolve("c.NCX"), "<Connections/>");
            assertTrue(ShellImportSource.EASYSHELL.accept(json.toFile()));
            assertFalse(ShellImportSource.EASYSHELL.accept(dbx.toFile()));
            assertTrue(ShellImportSource.DBX.accept(dbx.toFile()));
            assertTrue(ShellImportSource.DBX.accept(json.toFile()));
            assertFalse(ShellImportSource.DBX.accept(ncx.toFile()));
            assertTrue(ShellImportSource.NAVICAT.accept(ncx.toFile()));
            assertEquals("EasyShell", ShellImportSource.EASYSHELL.toString());
            assertEquals("DBX", ShellImportSource.DBX.toString());
        } finally {
            try (Stream<Path> stream = Files.walk(dir)) {
                stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    @Test
    public void decryptsDotNetDbxEnvelopeAndHandlesPassphraseErrors() throws Exception {
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                DBX_ENCRYPTED_ENVELOPE, ShellImportSource.DBX, DBX_PASSPHRASE);
        assertEquals(1, result.getConnects().size());
        ShellConnect connect = result.getConnects().get(0);
        assertEquals(ShellPrototype.POSTGRESQL, connect.getType());
        assertEquals("db.example.com:5433", connect.getHost());
        assertEquals("app", connect.getUser());
        assertEquals("pg-pass-123", connect.getPassword());
        assertEquals("appdb", connect.getDatabase());
        assertEquals("加密库", connect.getName());

        ShellConfigImportException wrong = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(
                        DBX_ENCRYPTED_ENVELOPE, ShellImportSource.DBX, "wrong-password"));
        assertEquals(ShellConfigImportException.Reason.WRONG_PASSPHRASE, wrong.getReason());

        ShellConfigImportException missing = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(
                        DBX_ENCRYPTED_ENVELOPE, ShellImportSource.DBX, null));
        assertEquals(ShellConfigImportException.Reason.PASSPHRASE_REQUIRED, missing.getReason());

        ShellConfigImportException badVersion = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(
                        DBX_ENCRYPTED_ENVELOPE.replace("\"version\": 1", "\"version\": 2"),
                        ShellImportSource.DBX, DBX_PASSPHRASE));
        assertEquals(ShellConfigImportException.Reason.INVALID_FORMAT, badVersion.getReason());
    }

    @Test
    public void parseEncryptedDbxFile() throws Exception {
        Path dir = Files.createTempDirectory("es-dbx-encrypted");
        Path file = dir.resolve("export.dbx");
        Files.writeString(file, DBX_ENCRYPTED_ENVELOPE);
        try {
            ShellExternalImportResult parsed = ShellExternalConnectImporter.parse(
                    file.toFile(), ShellImportSource.DBX, DBX_PASSPHRASE);
            assertEquals(1, parsed.getConnects().size());
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }

    @Test
    public void parsesPlainDbxBundleWithLayoutGroupsProfilesAndSpecialTypes() throws Exception {
        String json = """
                {
                  "format": "dbx-config",
                  "version": 1,
                  "tunnelProfiles": [
                    {"type": "ssh", "id": "p-ssh", "host": "jump.example.com", "port": 2222, "user": "ops", "connect_timeout_secs": 8}
                  ],
                  "layout": {
                    "groups": [
                      {"id": "g-dev", "name": "Dev", "collapsed": false},
                      {"id": "g-unused", "name": "Unused", "collapsed": false}
                    ],
                    "order": [
                      {"type": "group", "id": "g-dev", "connectionIds": ["c1"],
                       "children": [{"type": "connection", "id": "c3"}]}
                    ]
                  },
                  "connections": [
                    {
                      "id": "c1", "name": "MySQL主库", "db_type": "mysql", "host": "10.1.1.5", "port": 3307,
                      "username": "root", "password": "secret", "database": "shop",
                      "ssl": true, "ca_cert_path": "/ca.pem", "read_only": true, "note": "核心", "connect_timeout_secs": 15,
                      "transport_layers": [
                        {"type": "ssh", "profile_id": "p-ssh", "auth_method": "key", "key_path": "/id_ed25519", "key_passphrase": "kp"},
                        {"type": "proxy", "proxy_type": "http", "host": "proxy.local", "port": 3128, "username": "pu", "password": "pp"},
                        {"type": "ssh", "host": "disabled-host", "user": "x", "enabled": false}
                      ]
                    },
                    {
                      "id": "c2", "name": "Mongo", "db_type": "mongodb", "host": "mongodb://m1.example.com:27018,m2.example.com:27017/admin",
                      "username": "mu", "password": "mp", "database": "mdb", "url_params": "authSource=authdb",
                      "visible_databases": ["mdb", "logs"]
                    },
                    {
                      "id": "c3", "name": "OracleSID", "db_type": "oracle", "host": "ora.local", "database": "ORCL",
                      "oracle_connection_type": "sid", "username": "system", "password": "op"
                    },
                    {"id": "c4", "name": "Unsupported", "db_type": "dynamodb", "host": "dyn.local", "port": 8000},
                    {"id": "c5", "name": "OB Oracle", "db_type": "oceanbase-oracle", "host": "ob.local", "port": 2883}
                  ]
                }
                """;
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(json, ShellImportSource.DBX, null);
        assertEquals(3, result.getConnects().size());
        assertEquals(2, result.getSkippedCount());
        assertEquals(1, result.getGroups().size());
        ShellGroup group = result.getGroups().get(0);
        assertEquals("Dev", group.getName());

        ShellConnect mysql = findByName(result.getConnects(), "MySQL主库");
        assertEquals("10.1.1.5:3307", mysql.getHost());
        assertEquals(group.getGid(), mysql.getGroupId());
        assertTrue(mysql.isSSLMode());
        assertNotNull(mysql.getSslConfig());
        assertEquals("/ca.pem", mysql.getSslConfig().getCaCrt());
        assertTrue(mysql.isReadonly());
        assertEquals("核心", mysql.getRemark());
        assertEquals(Integer.valueOf(15), mysql.getConnectTimeOut());
        assertTrue(mysql.isEnableProxy());
        assertEquals("HTTP", mysql.getProxyConfig().getProtocol());
        assertEquals(3128, mysql.getProxyConfig().getPort());
        assertEquals("password", mysql.getProxyConfig().getAuthType());
        assertEquals("pu", mysql.getProxyConfig().getUser());
        assertEquals(1, mysql.getJumpConfigs().size());
        ShellJumpConfig jump = mysql.getJumpConfigs().get(0);
        assertEquals("jump.example.com", jump.getHost());
        assertEquals(2222, jump.getPort());
        assertEquals("ops", jump.getUser());
        assertEquals("certificate", jump.getAuthMethod());
        assertEquals("/id_ed25519", jump.getCertificatePath());
        assertEquals("kp", jump.getCertificatePwd());
        assertEquals(8000, jump.getTimeout());

        ShellConnect mongo = findByName(result.getConnects(), "Mongo");
        assertEquals(ShellPrototype.MONGO, mongo.getType());
        assertEquals("m1.example.com:27018", mongo.getHost());
        assertEquals("authdb", mongo.getMongoAuthDatabase());
        assertEquals("mdb,logs", mongo.getMongoSpecifiedDatabase());
        assertNull(mongo.getGroupId());

        ShellConnect oracle = findByName(result.getConnects(), "OracleSID");
        assertEquals("ora.local:1521", oracle.getHost());
        assertEquals("sid:ORCL", oracle.getDatabase());
        assertEquals(group.getGid(), oracle.getGroupId());

        for (ShellConnect c : result.getConnects()) {
            assertNotNull(c.getId());
            assertFalse(c.getId().equals("c1"));
        }
    }

    @Test
    public void supportsBareDbxArrayAndFileTypeValidation() throws Exception {
        String bareArray = """
                [
                  {"name": "localSqlite", "db_type": "sqlite", "host": "", "database": "/data/test.db"},
                  {"name": "customPort", "db_type": "postgres", "host": "pg-host:55432"}
                ]
                """;
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                bareArray, ShellImportSource.DBX, null);
        assertEquals(2, result.getConnects().size());
        assertEquals("/data/test.db", findByName(result.getConnects(), "localSqlite").getHost());
        assertEquals("pg-host:55432", findByName(result.getConnects(), "customPort").getHost());

        Path dir = Files.createTempDirectory("es-dbx-source-check");
        Path jsonFile = Files.writeString(dir.resolve("plain.json"), bareArray);
        try {
            ShellConfigImportException mismatch = expectImportFailure(() -> ShellExternalConnectImporter.parse(
                    jsonFile.toFile(), ShellImportSource.NAVICAT, null));
            assertEquals(ShellConfigImportException.Reason.INVALID_FORMAT, mismatch.getReason());

            ShellConfigImportException unsupportedOnly = expectImportFailure(
                    () -> ShellExternalConnectImporter.parseText(
                            "[{\"name\":\"x\",\"db_type\":\"elasticsearch\"}]", ShellImportSource.DBX, null));
            assertEquals(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT, unsupportedOnly.getReason());
        } finally {
            Files.deleteIfExists(jsonFile);
            Files.deleteIfExists(dir);
        }
    }

    @Test
    public void parsesNavicatNcxWithDecryptedPasswordsSshMembersAndTypes() throws Exception {
        String ncx = """
                <?xml version="1.0" encoding="UTF-8"?>
                <Connections>
                  <Connection ConnType="MYSQL" ConnectionName="NavMysql" Host="mysql.local" Port="3306"
                              UserName="root" Password="FDBFF14D2EBE9F30E09991856FF2DB3B" Group="Production"
                              SSH="1" SSH_Host="bastion.example.com" SSH_Port="2222" SSH_UserName="tunnelUser"
                              SSH_AuthenMethod="publickey" SSH_PrivateKey="/keys/id_ed25519"
                              SSH_Passphrase="F46DC51F3DC37AC08475333469C48F40" SSL="true"/>
                  <Connection ConnType="ORACLE" ConnectionName="Ora" Host="ora.local" Port="1521"
                              SID="ORCLSID" UserName="system" Password=""/>
                  <Connection ConnType="7" ConnectionName="Mssql" Host="ms.local" Port="0" UserName="sa"/>
                  <Connection ConnType="Redis" ConnectionName="RedisBadPwd" Host="redis.local" Password="NOT_HEX"/>
                  <Connection ConnType="SQLite" ConnectionName="SqliteFile" DatabaseFile="C:\\db\\local.db" Host="localhost"/>
                  <Connection ConnType="MongoDB" ConnectionName="MongoReplica" Host="localhost" UserName="muser"
                              AuthSource="admin" Database="appdb" Password="FDBFF14D2EBE9F30E09991856FF2DB3B">
                    <Member HostName="m10.local" Port="27019"/>
                    <Member HostName="m11.local" Port="27020"/>
                  </Connection>
                  <Connection ConnType="MYSQL" ServiceProvider="AliyunOceanBase" ConnectionName="ObMysql" Host="ob.local" Port="2883"/>
                  <Connection ConnType="ORACLE" ServiceProvider="AliyunOceanBase" ConnectionName="ObOra" Host="obora.local" Port="2883"/>
                  <Connection ConnType="http" ConnectionName="Web" Host="web.local"/>
                </Connections>
                """;
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                ncx, ShellImportSource.NAVICAT, null);
        assertEquals(7, result.getConnects().size());
        assertEquals(2, result.getSkippedCount());
        assertEquals(1, result.getGroups().size());
        assertEquals("Production", result.getGroups().get(0).getName());

        ShellConnect mysql = findByName(result.getConnects(), "NavMysql");
        assertEquals("mysql.local:3306", mysql.getHost());
        assertEquals("NavPass#99", mysql.getPassword());
        assertTrue(mysql.isSSLMode());
        assertEquals(result.getGroups().get(0).getGid(), mysql.getGroupId());
        assertEquals(1, mysql.getJumpConfigs().size());
        ShellJumpConfig jump = mysql.getJumpConfigs().get(0);
        assertEquals("bastion.example.com", jump.getHost());
        assertEquals(2222, jump.getPort());
        assertEquals("tunnelUser", jump.getUser());
        assertEquals("certificate", jump.getAuthMethod());
        assertEquals("/keys/id_ed25519", jump.getCertificatePath());
        assertEquals("SshKeyPass!7", jump.getCertificatePwd());

        assertEquals("sid:ORCLSID", findByName(result.getConnects(), "Ora").getDatabase());
        assertEquals("ms.local:1433", findByName(result.getConnects(), "Mssql").getHost());
        assertEquals(ShellPrototype.SQLSERVER, findByName(result.getConnects(), "Mssql").getType());
        assertEquals("", findByName(result.getConnects(), "RedisBadPwd").getPassword());
        assertEquals("C:\\db\\local.db", findByName(result.getConnects(), "SqliteFile").getHost());
        assertEquals(ShellPrototype.OCEANBASE, findByName(result.getConnects(), "ObMysql").getType());

        ShellConnect mongo = findByName(result.getConnects(), "MongoReplica");
        assertEquals("m10.local:27019", mongo.getHost());
        assertEquals("admin", mongo.getMongoAuthDatabase());
        assertEquals("appdb", mongo.getMongoSpecifiedDatabase());
        assertEquals("NavPass#99", mongo.getPassword());
    }

    @Test
    public void navicatBlowfishLegacyAndXmlSecurity() throws Exception {
        String legacyHex = encryptBlowfish11("LegacyPwd8!");
        assertEquals("LegacyPwd8!", ShellNavicatCrypto.decryptPassword(legacyHex));
        assertEquals("LegacyPwd8!", ShellNavicatCrypto.decryptPassword("D059D79F7C3D167ED05460"));
        String exactBlock = encryptBlowfish11("ExactBlk");
        assertEquals("ExactBlk", ShellNavicatCrypto.decryptPassword(exactBlock));
        assertEquals("NavPass#99", ShellNavicatCrypto.decryptPassword("FDBFF14D2EBE9F30E09991856FF2DB3B"));
        assertEquals("", ShellNavicatCrypto.decryptPassword("not-a-hex-value"));

        String xxe = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE Connections [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
                <Connections><Connection ConnType="MYSQL" Host="h" ConnectionName="&xxe;"/></Connections>
                """;
        ShellConfigImportException xxeError = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(xxe, ShellImportSource.NAVICAT, null));
        assertEquals(ShellConfigImportException.Reason.INVALID_FORMAT, xxeError.getReason());

        ShellConfigImportException brokenXml = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText("<Connections><broken>",
                        ShellImportSource.NAVICAT, null));
        assertEquals(ShellConfigImportException.Reason.INVALID_FORMAT, brokenXml.getReason());
    }

    @Test
    public void parsesNavicat15MalformedDeclarationHeaderAndSelfClosingTags() throws Exception {
        String ncx = "< version=\"1.0\" encoding=\"UTF-8\"/>\n<Connections Ver=\"1.4\">\n"
                + "<Connection ConnectionName=\"2.19_dev\" ConnType=\"MYSQL\" Host=\"192.168.2.19\" Port=\"23306\" "
                + "Database=\"\" UserName=\"asr_dev\" Password=\"06F0BF4CFC4F439CA3EA02C9E33B465E\" SavePassword=\"true\" SSL=\"false\"/>\n"
                + "<Connection ConnectionName=\"本地 _oracle11g_11521\" ConnType=\"ORACLE\" OraConnType=\"BASIC\" "
                + "Host=\"127.0.0.1\" Port=\"11521\" Database=\"helowin\" OraServiceNameType=\"SID\" "
                + "UserName=\"system\" Password=\"CAC84CA85D78D274EE961F0D3B361892\"/>\n"
                + "<Connection ConnectionName=\"本地_postgres_15432\" ConnType=\"POSTGRESQL\" Host=\"localhost\" "
                + "Port=\"15432\" Database=\"postgres\" OraServiceNameType=\"SERVICE_NAME\" UserName=\"postgres\"/>\n"
                + "</Connections>\n";
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(ncx, ShellImportSource.NAVICAT, null);
        assertEquals(3, result.getConnects().size());
        assertEquals(0, result.getSkippedCount());
        ShellConnect mysql = findByName(result.getConnects(), "2.19_dev");
        assertEquals("192.168.2.19:23306", mysql.getHost());
        assertEquals("asr123456", mysql.getPassword());
        ShellConnect oracle = findByName(result.getConnects(), "本地 _oracle11g_11521");
        assertEquals("sid:helowin", oracle.getDatabase());
        assertEquals("system", oracle.getPassword());
        assertEquals("postgres", findByName(result.getConnects(), "本地_postgres_15432").getDatabase());
    }

    @Test
    public void finalShellCryptoDecryptsOfficialVectorAndRoundTrips() throws Exception {
        assertEquals("beac3d85988e", ShellFinalShellCrypto.decryptPassword("UU8hWV51DmVNgmX/pUd0LlaEo53VTa6s"));
        assertEquals("", ShellFinalShellCrypto.decryptPassword(""));
        assertEquals("", ShellFinalShellCrypto.decryptPassword(null));
        assertEquals("", ShellFinalShellCrypto.decryptPassword("not-base64!!"));

        byte[] head = new byte[]{2, 15, 1, 4, 9, 6, 3, 8};
        String cipher = ShellFinalShellCrypto.encryptPassword("P@ss中文123", head);
        assertEquals("P@ss中文123", ShellFinalShellCrypto.decryptPassword(cipher));
    }

    @Test
    public void parsesFinalShellExportJsonWithFoldersAndSkippedItems() throws Exception {
        byte[] head = new byte[]{2, 15, 1, 4, 9, 6, 3, 8};
        String sshCipher = ShellFinalShellCrypto.encryptPassword("Fin@Pass1", head);
        String json = """
                {
                  "folders": [
                    {
                      "name": "Production",
                      "children": [
                        {
                          "id": "abc", "name": "WebServer", "host": "120.24.176.61", "port": 22,
                          "user_name": "root", "password": "%s", "description": "生产环境",
                          "parent_id": "f1", "conection_type": 100, "authentication_type": 1,
                          "terminal_encoding": "UTF-8"
                        }
                      ]
                    }
                  ],
                  "items": [
                    {"id": "rdp1", "name": "Win桌面", "host": "192.168.2.10", "port": 3389,
                     "user_name": "administrator", "password": "", "conection_type": 101, "parent_id": "root"},
                    {"id": "bad1", "name": "VNC", "host": "10.0.0.2", "port": 5900, "conection_type": 105},
                    {"id": "bad2", "name": "NoHost", "host": "", "conection_type": 100}
                  ]
                }
                """.formatted(sshCipher);
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                json, ShellImportSource.FINALSHELL, null);
        assertEquals(2, result.getConnects().size());
        assertEquals(2, result.getSkippedCount());
        assertEquals(1, result.getGroups().size());
        assertEquals("Production", result.getGroups().get(0).getName());

        ShellConnect ssh = findByName(result.getConnects(), "WebServer");
        assertEquals("ssh", ssh.getType());
        assertEquals("120.24.176.61:22", ssh.getHost());
        assertEquals("root", ssh.getUser());
        assertEquals("Fin@Pass1", ssh.getPassword());
        assertEquals("生产环境", ssh.getRemark());
        assertEquals("UTF-8", ssh.getCharset());
        assertEquals(result.getGroups().get(0).getGid(), ssh.getGroupId());

        ShellConnect rdp = findByName(result.getConnects(), "Win桌面");
        assertEquals("rdp", rdp.getType());
        assertEquals("192.168.2.10:3389", rdp.getHost());
        assertEquals("administrator", rdp.getUser());
        assertEquals("", rdp.getPassword());
        assertNull(rdp.getGroupId());
    }

    @Test
    public void parsesFinalShellConnDirectoryWithNestedFolders() throws Exception {
        Path root = Files.createTempDirectory("es-finalshell-dir");
        try {
            byte[] head = new byte[]{2, 15, 1, 4, 9, 6, 3, 8};
            String cipher = ShellFinalShellCrypto.encryptPassword("DirPass!9", head);
            Path conn = Files.createDirectories(root.resolve("conn"));
            Path folder1 = Files.createDirectories(conn.resolve("f1"));
            Files.writeString(folder1.resolve("folder.json"),
                    "{\"id\":\"f1\",\"name\":\"Dev\",\"parent_id\":\"root\"}");
            Path folder2 = Files.createDirectories(conn.resolve("f2"));
            Files.writeString(folder2.resolve("folder.json"),
                    "{\"id\":\"f2\",\"name\":\"Ops\",\"parent_id\":\"f1\"}");
            Path conn1 = Files.createDirectories(folder1.resolve("c1"));
            Files.writeString(conn1.resolve("c1_connect_config.json"),
                    ("{\"id\":\"c1\",\"name\":\"Box1\",\"host\":\"10.0.0.1\",\"port\":2222,\"user_name\":\"u1\","
                            + "\"password\":\"%s\",\"conection_type\":100,\"parent_id\":\"f1\"}").formatted(cipher));
            Path conn2 = Files.createDirectories(folder2.resolve("c2"));
            Files.writeString(conn2.resolve("c2_connect_config.json"),
                    "{\"id\":\"c2\",\"name\":\"Box2\",\"host\":\"10.0.0.2\",\"port\":22,\"user_name\":\"u2\","
                            + "\"password\":\"\",\"conection_type\":100,\"parent_id\":\"f2\"}");
            Path conn3 = Files.createDirectories(conn.resolve("c3"));
            Files.writeString(conn3.resolve("c3_connect_config.json"),
                    "{\"id\":\"c3\",\"name\":\"RootBox\",\"host\":\"10.0.0.3\",\"port\":22,"
                            + "\"conection_type\":100,\"parent_id\":\"root\"}");
            Path backup = Files.createDirectories(root.resolve("backup"));
            Files.writeString(backup.resolve("b_connect_config.json"),
                    "{\"id\":\"b\",\"name\":\"Old\",\"host\":\"10.0.0.9\",\"conection_type\":100,\"parent_id\":\"root\"}");

            assertTrue(ShellImportSource.FINALSHELL.accept(root.toFile()));
            assertFalse(ShellImportSource.MOBAXTERM.accept(root.toFile()));

            ShellExternalImportResult result = ShellExternalConnectImporter.parse(
                    root.toFile(), ShellImportSource.FINALSHELL, null);
            assertEquals(3, result.getConnects().size());
            ShellConnect box1 = findByName(result.getConnects(), "Box1");
            assertEquals("10.0.0.1:2222", box1.getHost());
            assertEquals("DirPass!9", box1.getPassword());
            assertEquals("Dev", groupNameByConnect(result, box1));
            assertEquals("Dev/Ops", groupNameByConnect(result, findByName(result.getConnects(), "Box2")));
            assertNull(findByName(result.getConnects(), "RootBox").getGroupId());
        } finally {
            deleteTree(root);
        }
    }

    @Test
    public void mobaXtermCryptoMatchesKnownVectorsAndAesRoundTrip() throws Exception {
        byte[] sessionKey = ShellMobaXtermCrypto.obfuscationKey("ignored", "ignored",
                "165821882556840", null, null);
        assertEquals("HyperSine", ShellMobaXtermCrypto.decryptObfuscated(
                "bSj4VWbHezNH3tTY9Nil2RzJX57p7/S6KqMw8VsiT/WH+I8p03pqnInAu", sessionKey));

        byte[] connKey = ShellMobaXtermCrypto.obfuscationKey("DoubleSine", "ShadowSurface",
                null, "root", "45.32.110.171");
        assertEquals("Lw3+cZ2s.w@U@f]U", ShellMobaXtermCrypto.decryptObfuscated(
                "F0+wuBvbe9qPW6ypiOeYHTHhKdShRc/nXaM1Ky1jeTfw46TzQoSesX9buGm0WW36yP4lhH70ZCHZpEo4wLJhIl1",
                connKey));

        byte[] masterKey = ShellMobaXtermCrypto.masterKeyFromPassword("Master#123");
        assertNotNull(masterKey);
        String cipher = ShellMobaXtermCrypto.encryptAes(masterKey, "moba-secret");
        assertEquals("moba-secret", ShellMobaXtermCrypto.decryptAes(masterKey, cipher));
        assertNull(ShellMobaXtermCrypto.decryptAes(
                ShellMobaXtermCrypto.masterKeyFromPassword("wrong"), cipher));
    }

    @Test
    public void parsesMobaXtermIniSessionsGroupsAndObfuscatedPasswords() throws Exception {
        String ini = """
                [Misc]
                SessionP=165821882556840

                [Bookmarks]
                SubRep=
                ImgNum=42
                Web=#109#0%web.example.com%22%root%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1

                [Bookmarks_1]
                SubRep=Ops\\Inner
                RdpBox=#110#4%10.0.0.9%3389%administrator%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1
                TelBox=#98#1%tel.example.com%23%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1
                VncBox=#111#5%vnc.example.com%5900%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1

                [Passwords]
                ssh22:root@web.example.com=bSj4VWbHezNH3tTY9Nil2RzJX57p7/S6KqMw8VsiT/WH+I8p03pqnInAu
                """;
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                ini, ShellImportSource.MOBAXTERM, null);
        assertEquals(3, result.getConnects().size());
        assertEquals(1, result.getSkippedCount());
        assertEquals(1, result.getGroups().size());
        assertEquals("Ops/Inner", result.getGroups().get(0).getName());

        ShellConnect web = findByName(result.getConnects(), "Web");
        assertEquals("ssh", web.getType());
        assertEquals("web.example.com:22", web.getHost());
        assertEquals("root", web.getUser());
        assertEquals("HyperSine", web.getPassword());
        assertNull(web.getGroupId());

        ShellConnect rdp = findByName(result.getConnects(), "RdpBox");
        assertEquals("rdp", rdp.getType());
        assertEquals("10.0.0.9:3389", rdp.getHost());
        assertEquals("administrator", rdp.getUser());
        assertEquals("Ops/Inner", groupNameByConnect(result, rdp));

        ShellConnect tel = findByName(result.getConnects(), "TelBox");
        assertEquals("telnet", tel.getType());
        assertEquals("tel.example.com:23", tel.getHost());
    }

    @Test
    public void parsesMobaXtermMasterPasswordIniAndReportsPassphraseErrors() throws Exception {
        byte[] key = ShellMobaXtermCrypto.masterKeyFromPassword("Master#123");
        String pwdCipher = ShellMobaXtermCrypto.encryptAes(key, "web-secret");
        String ini = """
                [Misc]
                SessionP=330402133778

                [Sesspass]
                pcuser@MYPC=AQAAABAAAAAQAAAA

                [Bookmarks]
                Web=#109#0%web.example.com%22%root%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1

                [Passwords]
                ssh22:root@web.example.com=$CIPHER$
                """.replace("$CIPHER$", pwdCipher);
        ShellExternalImportResult result = ShellExternalConnectImporter.parseText(
                ini, ShellImportSource.MOBAXTERM, "Master#123");
        assertEquals(1, result.getConnects().size());
        assertEquals("web-secret", result.getConnects().get(0).getPassword());

        ShellConfigImportException missing = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(ini, ShellImportSource.MOBAXTERM, null));
        assertEquals(ShellConfigImportException.Reason.PASSPHRASE_REQUIRED, missing.getReason());

        ShellConfigImportException wrong = expectImportFailure(
                () -> ShellExternalConnectImporter.parseText(ini, ShellImportSource.MOBAXTERM, "Bad#Pass"));
        assertEquals(ShellConfigImportException.Reason.WRONG_PASSPHRASE, wrong.getReason());
    }

    @Test
    public void parsesMobaXtermSessionFileAndAcceptsExtensions() throws Exception {
        Path dir = Files.createTempDirectory("es-moba-file");
        try {
            String ini = "[Bookmarks]\n"
                    + "Box=#109#0%10.1.1.1%22%admin%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1\n";
            Path file = Files.writeString(dir.resolve("MySessions.mxtsessions"), ini);
            ShellExternalImportResult result = ShellExternalConnectImporter.parse(
                    file.toFile(), ShellImportSource.MOBAXTERM, null);
            assertEquals(1, result.getConnects().size());
            assertEquals("10.1.1.1:22", result.getConnects().get(0).getHost());
            assertTrue(ShellImportSource.MOBAXTERM.accept(
                    Files.writeString(dir.resolve("single.moba"), "Box=#109#0%h%22%u%%").toFile()));
            Path bare = Files.writeString(dir.resolve("bare.moba"),
                    "#109#0%bare.example.com%2222%ops%%-1%-1%%%%%0%0%0%%%-1%0%0%0%%1080%%0%0%1%#MobaFont%10%0%0%-1%1\n");
            ShellExternalImportResult bareResult = ShellExternalConnectImporter.parse(
                    bare.toFile(), ShellImportSource.MOBAXTERM, null);
            assertEquals(1, bareResult.getConnects().size());
            assertEquals("bare.example.com:2222", bareResult.getConnects().get(0).getHost());
            assertEquals("ops", bareResult.getConnects().get(0).getUser());
            assertFalse(ShellImportSource.MOBAXTERM.accept(
                    Files.writeString(dir.resolve("x.json"), "{}").toFile()));
        } finally {
            deleteTree(dir);
        }
    }

    private static String encryptBlowfish11(String plain) throws Exception {
        byte[] sha1 = MessageDigest.getInstance("SHA-1")
                .digest("3DC5CA39".getBytes(StandardCharsets.US_ASCII));
        Cipher cipher = Cipher.getInstance("Blowfish/ECB/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(sha1, "Blowfish"));
        byte[] iv = new byte[8];
        Arrays.fill(iv, (byte) 0xFF);
        byte[] cv = cipher.doFinal(iv);
        byte[] input = plain.getBytes(StandardCharsets.US_ASCII);
        byte[] out = new byte[input.length];
        int full = input.length / 8;
        for (int i = 0; i < full; i++) {
            byte[] block = new byte[8];
            for (int j = 0; j < 8; j++) {
                block[j] = (byte) (input[i * 8 + j] ^ cv[j]);
            }
            byte[] encrypted = cipher.doFinal(block);
            byte[] nextCv = new byte[8];
            for (int j = 0; j < 8; j++) {
                out[i * 8 + j] = encrypted[j];
                nextCv[j] = (byte) (cv[j] ^ encrypted[j]);
            }
            cv = nextCv;
        }
        int tail = input.length % 8;
        if (tail > 0) {
            byte[] stream = cipher.doFinal(cv);
            for (int i = 0; i < tail; i++) {
                out[full * 8 + i] = (byte) (input[full * 8 + i] ^ stream[i]);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : out) {
            hex.append(String.format("%02X", b));
        }
        return hex.toString();
    }

    private static String groupNameByConnect(ShellExternalImportResult result, ShellConnect connect) {
        if (connect.getGroupId() == null) {
            return null;
        }
        for (ShellGroup group : result.getGroups()) {
            if (connect.getGroupId().equals(group.getGid())) {
                return group.getName();
            }
        }
        fail("Group not found: " + connect.getGroupId());
        return null;
    }

    private static void deleteTree(Path dir) throws Exception {
        try (Stream<Path> stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            });
        }
    }

    private static ShellConnect findByName(List<ShellConnect> connects, String name) {
        for (ShellConnect connect : connects) {
            if (name.equals(connect.getName())) {
                return connect;
            }
        }
        fail("Connection not found: " + name);
        return null;
    }

    private static ShellConfigImportException expectImportFailure(ThrowingAction action) throws Exception {
        try {
            action.run();
        } catch (ShellConfigImportException ex) {
            return ex;
        }
        fail("Expected ShellConfigImportException");
        return null;
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }
}
