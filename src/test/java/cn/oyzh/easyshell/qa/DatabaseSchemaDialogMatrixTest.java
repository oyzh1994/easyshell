package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBClient;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据库/模式新增、编辑统一页面矩阵测试。
 *
 * <p>覆盖所有已接入数据库方言的 {@link DBClient} 能力声明与四个统一页面的接线，
 * 防止后续新增方言或修改页面时退回按方言复制 FXML/控制器。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class DatabaseSchemaDialogMatrixTest {

    /**
     * 统一页面路径
     */
    private static final List<String> UNIFIED_FXMLS = List.of(
            "src/main/resources/fxml/db/database/shellDBDatabaseAdd.fxml",
            "src/main/resources/fxml/db/database/shellDBDatabaseUpdate.fxml",
            "src/main/resources/fxml/db/schema/shellDBSchemaAdd.fxml",
            "src/main/resources/fxml/db/schema/shellDBSchemaUpdate.fxml"
    );

    /**
     * 方言客户端类名
     */
    private static final List<String> CLIENT_CLASSES = List.of(
            "cn.oyzh.easyshell.mysql.ShellMysqlClient",
            "cn.oyzh.easyshell.mariadb.ShellMariadbClient",
            "cn.oyzh.easyshell.greatsql.ShellGreatsqlClient",
            "cn.oyzh.easyshell.tidb.ShellTidbClient",
            "cn.oyzh.easyshell.dolt.ShellDoltClient",
            "cn.oyzh.easyshell.iris.ShellIrisClient",
            "cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient",
            "cn.oyzh.easyshell.polardbx.ShellPolardbxClient",
            "cn.oyzh.easyshell.postgresql.ShellPostgresqlClient",
            "cn.oyzh.easyshell.kingbase.ShellKingbaseClient",
            "cn.oyzh.easyshell.opengauss.ShellOpenGaussClient",
            "cn.oyzh.easyshell.sqlserver.ShellSqlServerClient",
            "cn.oyzh.easyshell.db2.ShellDb2Client",
            "cn.oyzh.easyshell.oracle.ShellOracleClient",
            "cn.oyzh.easyshell.dameng.ShellDamengClient",
            "cn.oyzh.easyshell.h2.ShellH2Client",
            "cn.oyzh.easyshell.duckdb.ShellDuckdbClient"
    );

    /**
     * 四个统一页面存在，动态差异区块默认隐藏且不占位。
     */
    @Test
    public void unifiedPagesDeclareDynamicAttributeBlocks() throws Exception {
        Map<String, List<String>> blocks = new LinkedHashMap<>();
        blocks.put(UNIFIED_FXMLS.get(0), List.of("charsetBox", "collationBox", "ownerBox", "encodingBox", "commentBox"));
        blocks.put(UNIFIED_FXMLS.get(1), List.of("charsetBox", "collationBox", "ownerBox", "encodingBox", "commentBox"));
        blocks.put(UNIFIED_FXMLS.get(2), List.of("passwordBox", "ownerBox"));
        blocks.put(UNIFIED_FXMLS.get(3), List.of("passwordBox", "ownerBox"));
        for (Map.Entry<String, List<String>> entry : blocks.entrySet()) {
            Path path = Path.of(entry.getKey());
            assertTrue("缺少统一页面: " + path, Files.exists(path));
            String content = Files.readString(path);
            for (String block : entry.getValue()) {
                String marker = "fx:id=\"" + block + "\"";
                int index = content.indexOf(marker);
                assertTrue(path + " 缺少动态区块 " + block, index >= 0);
                String tag = content.substring(content.lastIndexOf('<', index), content.indexOf('>', index) + 1);
                assertTrue(path + " 的 " + block + " 必须默认 visible=false", tag.contains("visible=\"false\""));
                assertTrue(path + " 的 " + block + " 必须默认 managed=false", tag.contains("managed=\"false\""));
            }
        }
    }

    /**
     * 所有 ViewFactory 与旧页面：新入口指向统一页面，旧页面整文件注释保留。
     */
    @Test
    public void viewFactoriesUseUnifiedPagesAndLegacyPagesAreCommented() throws Exception {
        for (String clientClass : CLIENT_CLASSES) {
            String simple = clientClass.substring(clientClass.lastIndexOf('.') + 1);
            String dialect = simple.substring("Shell".length(), simple.length() - "Client".length()).toLowerCase();
            Path dir = Path.of("src/main/java/cn/oyzh/easyshell/util/" + dialect);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            for (Path file : Files.list(dir).toList()) {
                if (!file.getFileName().toString().endsWith("ViewFactory.java")) {
                    continue;
                }
                String source = Files.readString(file);
                assertFalse(file + " 仍引用旧的数据库列表页", source.contains("/fxml/" + dialect + "/database/"));
                assertFalse(file + " 仍引用旧的模式列表页", source.contains("/fxml/" + dialect + "/schema/"));
                assertFalse(file + " 仍引用旧的数据库控制器", source.contains("controller." + dialect + ".database."));
                assertFalse(file + " 仍引用旧的模式控制器", source.contains("controller." + dialect + ".schema."));
            }
        }
        Path controllerRoot = Path.of("legacy/src/main/java/cn/oyzh/easyshell/controller");
        List<Path> legacy = Files.walk(controllerRoot)
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".java"))
                .filter(path -> !path.toString().contains("controller\\db\\")
                        && !path.toString().contains("controller/db/"))
                .filter(path -> path.getParent().getFileName().toString().equals("database")
                        || path.getParent().getFileName().toString().equals("schema"))
                .toList();
        assertFalse("未找到旧数据库/模式控制器", legacy.isEmpty());
        for (Path file : legacy) {
            List<String> lines = Files.readAllLines(file);
            List<String> content = lines.stream().filter(line -> !line.isBlank()).toList();
            assertFalse(file + " 必须整文件注释保留", content.isEmpty());
            assertTrue(file + " 首行必须已注释", content.get(0).startsWith("//"));
        }
        Path fxmlRoot = Path.of("legacy/src/main/resources/fxml");
        List<Path> legacyFxml = Files.walk(fxmlRoot)
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".fxml"))
                .filter(path -> !path.toString().contains("fxml\\db\\")
                        && !path.toString().contains("fxml/db/"))
                .filter(path -> path.getParent().getFileName().toString().equals("database")
                        || path.getParent().getFileName().toString().equals("schema"))
                .toList();
        assertFalse("未找到旧数据库/模式 FXML", legacyFxml.isEmpty());
        for (Path file : legacyFxml) {
            String text = Files.readString(file).trim();
            assertTrue(file + " 必须全文 XML 注释保留", text.startsWith("<!--") && text.endsWith("-->"));
            assertEquals(file + " 注释外不得保留 XML 声明或根节点", text.length() - 3, text.indexOf("-->"));
        }
    }

    /**
     * 所有方言的能力声明与统一页面动态区块一致。
     */
    @Test
    public void dialectCapabilitiesMatchUnifiedDialogMatrix() throws Exception {
        for (String className : CLIENT_CLASSES) {
            Class<?> clz = Class.forName(className);
            Constructor<?> constructor = clz.getConstructor(ShellConnect.class);
            ShellConnect connect = new ShellConnect();
            connect.setUser("tester");
            DBClient client = (DBClient) constructor.newInstance(connect);
            String dialect = clz.getSimpleName().replace("Shell", "").replace("Client", "");
            boolean mysqlFamily = List.of("Mysql", "Mariadb", "Greatsql", "Tidb", "Dolt", "Oceanbase", "Polardbx").contains(dialect);
            boolean pgFamily = List.of("Postgresql", "Kingbase", "OpenGauss").contains(dialect);
            boolean db2 = "Db2".equals(dialect);
            boolean oracle = "Oracle".equals(dialect);
            boolean sqlserver = "SqlServer".equals(dialect);
            boolean dameng = "Dameng".equals(dialect);
            boolean h2 = "H2".equals(dialect);
            boolean duckdb = "Duckdb".equals(dialect);
            boolean iris = "Iris".equals(dialect);

            boolean database = mysqlFamily || pgFamily || sqlserver || db2 || iris;
            boolean schema = pgFamily || sqlserver || db2 || oracle || dameng || h2 || duckdb || iris;
            if (database) {
                assertNotNull(dialect + " 应提供 newDatabase()", client.newDatabase());
            } else {
                assertNull(dialect + " 不应提供 newDatabase()", client.newDatabase());
            }
            if (schema) {
                assertNotNull(dialect + " 应提供 newSchema()", client.newSchema());
            } else {
                assertNull(dialect + " 不应提供 newSchema()", client.newSchema());
            }
            assertTrue(dialect + " 至少支持数据库或模式", database || schema);
            assertTrue(dialect + " > 0 个数据库能力", !database || iris || hasDatabaseCapability(client));
            assertTrue(dialect + " 模式能力与页面一致", !schema || dameng || sqlserver || iris || hasSchemaCapability(client));

            assertTrue(dialect + " supportDatabaseCharset", client.supportDatabaseCharset() == mysqlFamily);
            assertTrue(dialect + " supportDatabaseCollation", client.supportDatabaseCollation() == (mysqlFamily || sqlserver));
            assertTrue(dialect + " supportDatabaseOwner", client.supportDatabaseOwner() == (pgFamily || sqlserver));
            assertTrue(dialect + " supportDatabaseEncoding", client.supportDatabaseEncoding() == pgFamily);
            assertTrue(dialect + " supportDatabaseComment", client.supportDatabaseComment() == (pgFamily || db2));
            assertTrue(dialect + " supportDatabaseCommentUpdate", client.supportDatabaseCommentUpdate() == pgFamily);
            assertTrue(dialect + " supportSchemaPassword", client.supportSchemaPassword() == (db2 || oracle));
            assertTrue(dialect + " supportSchemaOwner", client.supportSchemaOwner() == h2);
            assertTrue(dialect + " supportSchemaRename", client.supportSchemaRename() == (pgFamily || h2 || duckdb));
            if (h2) {
                assertNotNull("H2 schemaDefaultOwner 应返回默认用户", client.schemaDefaultOwner());
            } else {
                assertNull(dialect + " 不应声明默认所有者", client.schemaDefaultOwner());
            }
        }
    }

    /**
     * 是否声明了数据库属性能力。
     *
     * @param client 客户端
     * @return 声明返回 true
     */
    private static boolean hasDatabaseCapability(DBClient client) {
        return client.supportDatabaseCharset() || client.supportDatabaseCollation()
                || client.supportDatabaseOwner() || client.supportDatabaseEncoding()
                || client.supportDatabaseComment();
    }

    /**
     * 是否声明了模式属性能力。
     *
     * @param client 客户端
     * @return 声明返回 true
     */
    private static boolean hasSchemaCapability(DBClient client) {
        return client.supportSchemaPassword() || client.supportSchemaOwner() || client.supportSchemaRename();
    }
}
