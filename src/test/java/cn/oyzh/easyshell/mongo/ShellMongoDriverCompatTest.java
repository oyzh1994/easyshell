package cn.oyzh.easyshell.mongo;

import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.easyshell.exception.ShellException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.mongodb.MongoIncompatibleDriverException;
import com.mongodb.connection.ClusterConnectionMode;
import com.mongodb.connection.ClusterDescription;
import com.mongodb.connection.ClusterType;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MongoDB 驱动版本线与清单/编译目标的一致性守卫。
 *
 * <p>三处必须对上，否则会出现「装的驱动和代码不是一个东西」：</p>
 * <ol>
 *     <li>{@code pom.xml} 的 {@code mongodb.version}（开发态与编译期实际用的版本，当前为 4.11.5；
 *         老服务端线由运行期兼容层支持，不再要求编译目标取最低版本）</li>
 *     <li>{@code drivers.json} 的 {@code mongodb.version}（驱动页默认安装、清单校验基准）</li>
 *     <li>{@link ShellMongoDriverCompat#LEGACY_VERSION}（出错时提示用户去装的老服务端版本）</li>
 * </ol>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellMongoDriverCompatTest {

    /**
     * 项目根下的 pom。
     */
    private static final Path POM = Path.of("pom.xml");

    /**
     * 驱动清单。
     */
    private static final Path DRIVERS = Path.of("src/main/resources/driver/drivers.json");

    /**
     * 运行期驱动版本与编译目标一致。
     */
    @Test
    public void runtimeDriverMatchesCompileTarget() throws Exception {
        String version = ShellMongoDriverCompat.driverVersion();
        Assert.assertNotNull("读不到 mongodb 驱动版本，说明驱动不在类路径上", version);
        // 验证另一条版本线时会用 -Dmongodb.version 覆盖构建，此时比对覆盖值
        String override = System.getProperty("mongodb.version");
        if (override != null && !override.isBlank()) {
            Assert.assertEquals("运行期驱动版本应与构建覆盖值一致", override.trim(), version);
            return;
        }
        Assert.assertEquals("运行期驱动版本应与 pom 的 mongodb.version 一致", pomVersion(), version);
    }

    /**
     * 兼容版的提示文案能正确生成，且能沿 cause 链识别。
     */
    @Test
    public void translatesIncompatibleDriverException() {
        // 真实的异常由驱动抛出，这里只造一个同类型的实例来验证翻译链路
        ClusterDescription cluster = new ClusterDescription(ClusterConnectionMode.SINGLE,
                ClusterType.STANDALONE, List.of());
        MongoIncompatibleDriverException origin =
                new MongoIncompatibleDriverException("Server reports wire version 6", cluster);
        Assert.assertTrue(ShellMongoDriverCompat.isIncompatible(origin));
        Assert.assertTrue(ShellMongoDriverCompat.isIncompatible(new ShellException(origin)));
        Assert.assertTrue(ShellMongoDriverCompat.isIncompatible(
                new ShellException(new RuntimeException(origin))));

        // 服务端 wire 6（MongoDB 3.6）落在 4.8.0 的驱动下限上，换 4.11.5 即可
        String message = ShellMongoDriverCompat.incompatibleMessage(new ShellException(origin));
        Assert.assertNotNull(message);
        Assert.assertTrue(message, message.contains(ShellMongoDriverCompat.COMPAT_VERSION));
        Assert.assertTrue(message, message.contains(ShellMongoDriverCompat.driverVersion()));
    }

    /**
     * 更老的服务端（wire 3~5，MongoDB 3.0~3.4）只能靠 4.7.2，提示必须指向老服务端线。
     */
    @Test
    public void suggestsLegacyDriverForOldServers() {
        ClusterDescription cluster = new ClusterDescription(ClusterConnectionMode.SINGLE,
                ClusterType.STANDALONE, List.of());
        for (int wire : new int[]{2, 3, 4, 5}) {
            MongoIncompatibleDriverException origin = new MongoIncompatibleDriverException(
                    "Server at 127.0.0.1:27017 reports wire version " + wire
                            + ", but this version of the driver requires at least 6 (MongoDB 3.6).", cluster);
            Assert.assertEquals("wire " + wire + " 应推荐老服务端线",
                    ShellMongoDriverCompat.LEGACY_VERSION, ShellMongoDriverCompat.suggestedVersion(wire));
            String message = ShellMongoDriverCompat.incompatibleMessage(origin);
            Assert.assertNotNull(message);
            Assert.assertTrue(message, message.contains(ShellMongoDriverCompat.LEGACY_VERSION));
            // 当前驱动本身可能就是 4.11.5，关键是解药不能指向它，必须指向老服务端线
            Assert.assertFalse("不能把 4.11.5 当解药: " + message,
                    message.contains("换成 " + ShellMongoDriverCompat.COMPAT_VERSION));
        }
    }

    /**
     * 普通异常不当作版本不兼容。
     */
    @Test
    public void keepsOtherExceptionsUntouched() {
        ShellException exception = new ShellException(new IllegalStateException("boom"));
        Assert.assertFalse(ShellMongoDriverCompat.isIncompatible(exception));
        Assert.assertNull(ShellMongoDriverCompat.incompatibleMessage(exception));
        Assert.assertNull(ShellMongoDriverCompat.incompatibleMessage(null));
    }

    /**
     * 清单同时声明三条版本线，且默认版本与编译目标一致。
     */
    @Test
    public void manifestDeclaresAllDriverLines() throws Exception {
        JSONObject mongodb = this.mongodbEntry();
        Assert.assertEquals("清单默认版本应与编译目标一致", pomVersion(), mongodb.getString("version"));
        Assert.assertEquals(ShellMongoDriverCompat.COMPAT_VERSION, mongodb.getString("version"));

        List<String> versions = new ArrayList<>();
        JSONArray array = mongodb.getJSONArray("versions");
        for (int i = 0; i < array.size(); i++) {
            versions.add(array.getString(i));
        }
        Assert.assertTrue("老服务端线必须在声明版本里: " + versions,
                versions.contains(ShellMongoDriverCompat.LEGACY_VERSION));
        Assert.assertTrue("有官方代理的中间线必须在声明版本里: " + versions,
                versions.contains(ShellMongoDriverCompat.COMPAT_VERSION));
        Assert.assertTrue("新线必须在声明版本里: " + versions,
                versions.contains(ShellMongoDriverCompat.MODERN_VERSION));

        // 两条版本线都不做强制比对：mongodb 是「按服务端版本选驱动」，没有一个能通吃的版本
        Assert.assertEquals("none", mongodb.getString("policy"));
        Assert.assertFalse("两条版本线都是合法安装，不能阻断", mongodb.getBooleanValue("strict"));

        // 类库声明必须覆盖两条版本线都要用的制品
        String libraries = mongodb.getJSONArray("libraries").toJSONString();
        for (String artifact : List.of("mongodb-driver-sync", "mongodb-driver-core", "bson")) {
            Assert.assertTrue("清单类库缺少 " + artifact + ": " + libraries,
                    libraries.contains("org.mongodb:" + artifact + ":{version}"));
        }

        // 三条线互不兼容，必须逐条声明服务端范围，否则用户不知道该装哪个去连手头的服务端
        JSONObject targets = mongodb.getJSONObject("targets");
        Assert.assertNotNull("清单缺少 targets，版本行与安装页都无从展示服务端范围", targets);
        Assert.assertEquals("每条版本线都要有范围声明", versions.size(), targets.size());
        String previous = null;
        for (String line : versions) {
            JSONObject target = targets.getJSONObject(line);
            Assert.assertNotNull("版本线缺少服务端范围声明: " + line, target);
            String min = target.getString("serverMin");
            Assert.assertFalse("版本线缺少最低服务端版本: " + line, min == null || min.isBlank());
            // 范围本身就把「能连哪个服务端」说清楚了，不再往清单里塞说明文案：
            // drivers.json 是静态资源，写进去的文案没法跟着界面语言走
            // 驱动越新，能连的最老服务端越高：下限必须随版本递增
            if (previous != null) {
                Assert.assertTrue("服务端下限必须随驱动版本递增: " + previous + " -> " + line,
                        DriverVersions.compare(min, previous) > 0);
            }
            previous = min;
        }
    }

    /**
     * 换驱动的提示要带上目标版本支持的服务端范围。
     *
     * <p>只给版本号用户会问「为什么是这个版本」，带上范围才能自己判断换过去连不连得上。</p>
     */
    @Test
    public void mentionsServerRangeOfSuggestedDriver() {
        ClusterDescription cluster = new ClusterDescription(ClusterConnectionMode.SINGLE,
                ClusterType.STANDALONE, List.of());
        // wire 3 是 MongoDB 3.0，只有 4.7.2 能连
        MongoIncompatibleDriverException old = new MongoIncompatibleDriverException(
                "Server at 127.0.0.1:27017 reports wire version 3, but this version of the driver"
                        + " requires at least 6 (MongoDB 3.6).", cluster);
        String oldMessage = ShellMongoDriverCompat.incompatibleMessage(old);
        Assert.assertNotNull(oldMessage);
        Assert.assertTrue("提示里应带老服务端线的范围: " + oldMessage,
                oldMessage.contains(ShellMongoDriverCompat.withServerRange(ShellMongoDriverCompat.LEGACY_VERSION)));
        Assert.assertTrue(oldMessage, oldMessage.contains("2.6+"));

        // wire 6 是 MongoDB 3.6，4.8 以后都能连，换有官方代理的 4.11.5
        MongoIncompatibleDriverException modern = new MongoIncompatibleDriverException(
                "Server at 127.0.0.1:27017 reports wire version 6, but this version of the driver"
                        + " requires at least 8 (MongoDB 4.2).", cluster);
        String modernMessage = ShellMongoDriverCompat.incompatibleMessage(modern);
        Assert.assertNotNull(modernMessage);
        Assert.assertTrue("提示里应带中间线的范围: " + modernMessage,
                modernMessage.contains(ShellMongoDriverCompat.withServerRange(ShellMongoDriverCompat.COMPAT_VERSION)));
        Assert.assertTrue(modernMessage, modernMessage.contains("3.6+"));
    }

    /**
     * 读取清单里的 mongodb 条目。
     *
     * @return 条目
     * @throws Exception 异常
     */
    private JSONObject mongodbEntry() throws Exception {
        JSONObject root = JSON.parseObject(Files.readString(DRIVERS, StandardCharsets.UTF_8));
        JSONArray protocols = root.getJSONArray("protocols");
        for (int i = 0; i < protocols.size(); i++) {
            JSONObject entry = protocols.getJSONObject(i);
            if ("mongodb".equals(entry.getString("id"))) {
                return entry;
            }
        }
        Assert.fail("drivers.json 缺少 mongodb 条目");
        return null;
    }

    /**
     * pom 里的 mongodb 版本属性。
     *
     * @return 版本
     * @throws Exception 异常
     */
    private String pomVersion() throws Exception {
        String pom = Files.readString(POM, StandardCharsets.UTF_8);
        // 旧版本以注释形式保留在 pom 里，必须只认真正生效的那一行
        Matcher matcher = Pattern.compile("^\\s*<mongodb\\.version>([^<]+)</mongodb\\.version>",
                Pattern.MULTILINE).matcher(pom);
        Assert.assertTrue("pom 缺少 mongodb.version 属性", matcher.find());
        return matcher.group(1).trim();
    }
}
