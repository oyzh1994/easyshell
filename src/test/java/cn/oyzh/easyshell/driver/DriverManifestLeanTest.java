package cn.oyzh.easyshell.driver;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Assert;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 驱动清单的精简约定测试。
 *
 * <p>清单经过多轮迭代容易堆积与模型默认值重复、或代码根本不读的字段。
 * 这些字段不产生任何行为，却让「哪个值是真正生效的」变得难判断，
 * 所以统一不在清单里写：默认值交给模型，说明文案交给界面 i18n。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class DriverManifestLeanTest {

    /**
     * 读取内置清单。
     *
     * @return 清单根节点
     * @throws Exception 资源读取失败
     */
    private JSONObject manifest() throws Exception {
        try (InputStream stream = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            Assert.assertNotNull("missing drivers.json", stream);
            return JSON.parseObject(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    /**
     * 顶层只保留 mirrors / drivers / protocols：版本快照与 schema 编号无人读取。
     */
    @Test
    public void topLevelHasNoUnusedMetadata() throws Exception {
        JSONObject root = this.manifest();
        Assert.assertEquals("unexpected top-level keys", List.of("mirrors", "drivers", "protocols"),
                new java.util.ArrayList<>(root.keySet()));
    }

    /**
     * JDBC 驱动不写与模型默认值相同的字段。
     */
    @Test
    public void jdbcEntriesDoNotRepeatDefaults() throws Exception {
        JSONArray drivers = this.manifest().getJSONArray("drivers");
        for (int i = 0; i < drivers.size(); i++) {
            JSONObject driver = drivers.getJSONObject(i);
            String id = driver.getString("id");
            Assert.assertFalse(id, driver.containsKey("versionVerified"));
            // default=false 是模型默认值，只有选为非默认的驱动才显式写 true
            Assert.assertFalse("default=false is redundant: " + id,
                    driver.containsKey("default") && !driver.getBoolean("default"));
            Assert.assertFalse(id, driver.containsKey("exclusions"));
        }
    }

    /**
     * 协议驱动不写默认值、重复的单元素版本列表、以及无展示出口的说明文案。
     */
    @Test
    public void protocolEntriesAreLean() throws Exception {
        JSONArray protocols = this.manifest().getJSONArray("protocols");
        for (int i = 0; i < protocols.size(); i++) {
            JSONObject pkg = protocols.getJSONObject(i);
            String id = pkg.getString("id");
            Assert.assertFalse(id + " strict=false is the default", pkg.containsKey("strict"));
            // mongodb 的 policy=none 与多版本并列有关，必须保留
            if (!"mongodb".equals(id)) {
                Assert.assertFalse(id + " policy=exact is the default", pkg.containsKey("policy"));
            }
            Assert.assertFalse(id + " dependencyMode=declared is the default",
                    pkg.containsKey("dependencyMode")
                            && "declared".equals(pkg.getString("dependencyMode")));
            if (pkg.containsKey("versions")) {
                Assert.assertFalse(id + " single versions duplicates version",
                        pkg.getJSONArray("versions").size() == 1
                                && pkg.getString("version").equals(pkg.getJSONArray("versions").getString(0)));
            }
            Assert.assertFalse(id + " exclusions is never read", pkg.containsKey("exclusions"));
            Assert.assertFalse(id + " notes belongs to i18n, not the manifest", pkg.containsKey("notes"));
        }
    }
}
