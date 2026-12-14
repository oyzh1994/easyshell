package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.view.DBView;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * H2 视图设计页在自定义模式下的回归测试。
 *
 * <p>覆盖两处用户实测错误：新建视图切换预览页时空定义抛
 * {@code H2 view definition is empty}；在 DEMO 模式下保存
 * {@code CREATE VIEW "DEMO"."v1" AS SELECT * FROM COMPLEX_TYPES} 报 42102。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ViewDesignSchemaTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    /**
     * 新建视图定义为空时，预览应使用占位定义而不是抛异常
     */
    @Test
    public void createPreviewToleratesEmptyDefinition() {
        ShellViewTarget<ShellH2Client> target = target();
        H2View view = new H2View("V_PREVIEW");
        view.setSchema("DEMO");
        DBViewCreateParam<H2View> param = new DBViewCreateParam<>(view);
        String sql = target.createViewSql(param);
        assertTrue("预览应保留视图模式：" + sql,
                sql.contains("CREATE VIEW \"DEMO\".\"V_PREVIEW\" AS"));
        assertTrue("空定义预览应使用占位 SELECT 1：" + sql, sql.contains("SELECT 1;"));
    }

    /**
     * 修改视图定义为空时，预览同样不应抛异常
     */
    @Test
    public void alertPreviewToleratesEmptyDefinition() {
        ShellViewTarget<ShellH2Client> target = target();
        H2View view = new H2View("V_PREVIEW");
        view.setSchema("DEMO");
        view.setOriginalName("V_PREVIEW");
        DBViewAlertParam<H2View> param = new DBViewAlertParam<>(view);
        String sql = target.alertViewSql(param);
        assertTrue("修改预览应保留 DROP 与模式：" + sql,
                sql.contains("DROP VIEW IF EXISTS \"DEMO\".\"V_PREVIEW\""));
        assertTrue("空定义预览应使用占位 SELECT 1：" + sql, sql.contains("SELECT 1;"));
    }

    /**
     * 视图在自定义模式下创建/修改时，定义里的非限定表名按视图模式解析
     */
    @Test
    public void createAndAlertViewResolveUnqualifiedTableInViewSchema() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-view-schema-");
        Path file = directory.resolve("schema");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-view-schema-" + UUID.randomUUID());
        connect.setName("schema");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            String schema = "DEMO";
            String table = "COMPLEX_TYPES";
            String viewName = "V_DESIGN";
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA IF NOT EXISTS " + schema);
            client.executeSqlSimple(null, client.schema(), "DROP VIEW IF EXISTS " + schema + "." + viewName);
            client.executeSqlSimple(null, client.schema(), "DROP TABLE IF EXISTS " + schema + "." + table);
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE " + schema + "." + table + " (ID INT PRIMARY KEY)");

            H2View created = new H2View(viewName);
            created.setDbName(schema);
            created.setDefinition("SELECT * FROM " + table);
            client.createView(new DBViewCreateParam<>(created));

            H2View loaded = client.selectView(client.viewParam(null, schema, viewName));
            assertNotNull("自定义模式下的视图应创建成功", loaded);
            assertTrue("视图定义应保持非限定表名：" + loaded.getDefinition(),
                    loaded.getDefinition().contains(table));

            H2View altered = new H2View(viewName);
            altered.setDbName(schema);
            altered.setOriginalName(viewName);
            altered.setDefinition("SELECT ID FROM " + table);
            client.alertView(new DBViewAlertParam<>(altered));

            H2View updated = client.selectView(client.viewParam(null, schema, viewName));
            assertNotNull("自定义模式下的视图应仍存在", updated);
            assertTrue("修改后的定义应按视图模式解析非限定表名：" + updated.getDefinition(),
                    updated.getDefinition().contains("\"DEMO\".\"" + table + "\""));

            client.executeSqlSimple(null, client.schema(), "DROP VIEW IF EXISTS " + schema + "." + viewName);
            client.executeSqlSimple(null, client.schema(), "DROP TABLE IF EXISTS " + schema + "." + table);
        } finally {
            client.close();
            Files.walk(directory).sorted(Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 构造最小的 H2 视图设计目标，仅提供预览分派所需的方言
     */
    private static ShellViewTarget<ShellH2Client> target() {
        return new ShellViewTarget<>() {
            @Override
            public ShellH2Client client() {
                return null;
            }

            @Override
            public String dbName() {
                return "db";
            }

            @Override
            public String schema() {
                return "DEMO";
            }

            @Override
            public String connectName() {
                return "h2-view-schema-test";
            }

            @Override
            public ShellDBViewsTreeItem<?> getViewTypeChild() {
                return null;
            }

            @Override
            public DBView newView() {
                return new H2View();
            }

            @Override
            public DBDialect getDialect() {
                return DBDialect.H2;
            }
        };
    }
}
