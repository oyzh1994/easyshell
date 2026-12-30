package cn.oyzh.easyshell.sync.importer;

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
 * DBX / Navicat 外部连接导入解析与解密测试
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
