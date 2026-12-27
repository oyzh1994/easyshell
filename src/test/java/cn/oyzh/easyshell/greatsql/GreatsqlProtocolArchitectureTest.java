package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.driver.JdbcDriverUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 专用协议接入的静态契约测试。
 *
 * <p>覆盖方言能力、驱动清单默认值、专用适配器/原型注册、图标与原型常量等接入点，
 * 保证 GreatSQL 作为独立协议存在，而不是退化为通用 JDBC。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlProtocolArchitectureTest {

    /**
     * 方言能力与协议路由。
     */
    @Test
    public void dialectCapabilitiesAndRouting() {
        DBDialect dialect = DBDialect.GREATSQL;
        assertEquals("GREATSQL", dialect.name());
        assertTrue("GreatSQL 应支持数据库层级连接", dialect.supportDatabase());
        assertFalse("GreatSQL 不应有独立模式层级", dialect.supportSchema());

        ShellDataCapabilities capabilities = ShellDataCapabilitiesRegistry.of(dialect);
        assertNotNull("GreatSQL 数据能力必须注册", capabilities);
        assertTrue(capabilities.supportExportFormat("sql"));
        assertTrue(capabilities.supportImportFormat("json"));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.TABLE));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.VIEW));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.FUNCTION));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.PROCEDURE));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.TRIGGER));
        assertTrue(capabilities.supportTransportObject(ShellDataObjectType.EVENT));
        assertFalse("GreatSQL 不支持序列对象", capabilities.supportTransportObject(ShellDataObjectType.SEQUENCE));

        assertNotNull("GreatSQL 数据工作流适配器必须注册", ShellDataAdapters.of(dialect));
        assertEquals(dialect, ShellDataAdapters.of(dialect).getDialect());
        assertEquals(ShellPrototype.GREATSQL, ShellDataAdapters.prototypeOf(dialect));
        assertEquals("Greatsql", ShellPrototype.GREATSQL);
        assertTrue("GreatSQL 必须进入 JDBC 驱动上下文支持列表",
                ShellJdbcDriverContext.SUPPORTED_TYPES.contains("GREATSQL"));
        assertEquals(64, ShellDdlHelper.maxIdentifierLength(dialect));
    }

    /**
     * 驱动清单中的 GreatSQL 条目与默认连接参数。
     */
    @Test
    public void driverManifestDefaults() throws Exception {
        JSONObject root;
        try (InputStream stream = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("drivers.json 资源缺失", stream);
            root = JSON.parseObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
        JSONArray drivers = root.getJSONArray("drivers");
        assertNotNull(drivers);
        JSONObject greatsql = null;
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject item = drivers.getJSONObject(i);
            if ("greatsql-jdbc".equals(item.getString("id"))) {
                greatsql = item;
                break;
            }
        }
        assertNotNull("drivers.json 缺少 greatsql-jdbc 条目", greatsql);
        assertEquals("GreatSQL", greatsql.getString("name"));
        assertEquals("GREATSQL", greatsql.getString("type"));
        assertEquals(Integer.valueOf(3306), greatsql.getInteger("defaultPort"));
        assertTrue("GreatSQL 驱动应为默认推荐", Boolean.TRUE.equals(greatsql.getBoolean("default")));
        assertEquals("com.mysql.cj.jdbc.Driver", greatsql.getString("driverClass"));
        List<String> urlPatterns = greatsql.getList("urlPatterns", String.class);
        assertEquals(List.of("jdbc:mysql://{host}:{port}/{database}"), urlPatterns);
        List<String> tags = greatsql.getList("tags", String.class);
        assertEquals(List.of("standard"), tags);
        List<String> protocols = greatsql.getList("protocols", String.class);
        assertEquals(List.of("jdbc"), protocols);
        List<String> aliases = greatsql.getList("aliases", String.class);
        assertTrue(aliases.contains("greatsql"));
        assertEquals(List.of("jdbc:mysql://{host}:{port}/{database}"), JdbcDriverUtil.guessUrlPatterns("GREATSQL"));
    }

    /**
     * 连接原型常量。
     */
    @Test
    public void connectPrototypeConstant() {
        assertEquals("Greatsql", ShellPrototype.GREATSQL);
        assertTrue(ShellPrototype.GREATSQL.equalsIgnoreCase("greatsql"));
    }
}