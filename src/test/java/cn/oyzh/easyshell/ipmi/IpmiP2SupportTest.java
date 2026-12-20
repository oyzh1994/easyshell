package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * IPMI P2 支持类单测：网络配置与用户解析、DCMI 能力/功耗/温度解析、
 * 局域网发现目标展开与批量操作结果模型。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiP2SupportTest {

    /**
     * LAN 配置解析：通道信息、0x11 前缀规整、掩码校验、MAC/VLAN 格式化
     */
    @Test
    public void lanConfigParseFormatsAndNormalizes() {
        byte[] channelInfo = {0x01, 0x04, 0x01, (byte) 0x81, (byte) 0xF2, 0x1B, 0x00};
        byte[] ip = {0x11, (byte) 192, (byte) 168, 1, 10};
        byte[] subnet = {(byte) 255, (byte) 255, (byte) 255, 0};
        byte[] gateway = {(byte) 192, (byte) 168, 1, 1};
        byte[] mac = {0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x00};
        byte[] vlan = {0x20, 0x64};
        IpmiLanConfig config = IpmiLanConfig.parse(0x01, channelInfo, ip, subnet, gateway, mac, vlan);
        assertTrue("通道信息应可用", config.isChannelInfoAvailable());
        assertEquals(1, config.getChannel());
        assertEquals(4, config.getMedium());
        assertEquals(0x01, config.getProtocolType());
        assertEquals(0x81, config.getSessionSupport());
        assertEquals(0x1BF2, config.getVendorId());
        assertEquals("802.3 LAN", config.getMediumName());
        assertEquals("IPMB-1.0", config.getProtocolName());
        assertEquals("192.168.1.10", config.getIpAddress());
        assertEquals("255.255.255.0", config.getSubnetMask());
        assertEquals("192.168.1.1", config.getGateway());
        assertEquals("00:11:22:33:44:55", config.getMacAddress());
        assertEquals(100, config.getVlanId());
        assertEquals(2, config.getVlanPriority());
    }

    /**
     * LAN 配置缺失/非法数据回退默认值：非法掩码、短数据、缺通道信息
     */
    @Test
    public void lanConfigFallbacksOnMissingOrInvalidData() {
        // 掩码非连续：0x11 前缀剥离后 255.255.0.255 非法，应保持 -
        byte[] invalidMask = {0x11, (byte) 255, (byte) 255, 0x00, (byte) 255};
        // MAC 仅 2 字节：不足 6 字节，应保持 -
        byte[] shortMac = {0x11, 0x00};
        IpmiLanConfig config = IpmiLanConfig.parse(1, new byte[]{0x01},
                null, invalidMask, null, shortMac, null);
        assertFalse("通道信息长度不足应不可用", config.isChannelInfoAvailable());
        assertEquals("通道号保留请求值", 1, config.getChannel());
        assertEquals("-", config.getMediumName());
        assertEquals("-", config.getProtocolName());
        assertEquals("-", config.getSubnetMask());
        assertEquals("-", config.getIpAddress());
        assertEquals("-", config.getGateway());
        assertEquals("-", config.getMacAddress());
        assertEquals(-1, config.getVlanId());
        assertEquals(-1, config.getVlanPriority());

        // 等长 2 字节 VLAN 直接解析：0x11/0xFF -> 优先级 1、VLAN 511
        IpmiLanConfig vlanConfig = IpmiLanConfig.parse(1, null, null, null, null, null,
                new byte[]{0x11, (byte) 0xFF});
        assertEquals(511, vlanConfig.getVlanId());
        assertEquals(1, vlanConfig.getVlanPriority());
    }

    /**
     * 用户账号解析：权限位/开关位组合、标准与扩展长度访问字节、用户名解码
     */
    @Test
    public void userAccountParseAndRows() {
        // 0x14 = 0b0001_0100：权限 4(Administrator)、IPMI 消息位=1、链路认证=0、回调位=0(允许)
        IpmiUserAccount admin = IpmiUserAccount.parse(2,
                new byte[]{0x3F, 0x14}, "ADMIN".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(2, admin.getUserId());
        assertEquals("ADMIN", admin.getName());
        assertEquals(IpmiUserAccount.PRIVILEGE_ADMINISTRATOR, admin.getPrivilege());
        assertTrue(admin.isIpmiMessaging());
        assertFalse(admin.isLinkAuth());
        assertTrue(admin.isCallIn());
        assertTrue(admin.hasAccess());
        assertEquals("Administrator", IpmiUserAccount.privilegeName(admin.getPrivilege()));

        // 0x62 = 0b0110_0010：权限 2(User)、消息位=0、链路认证位=1、回调位=1(禁止)
        IpmiUserAccount user = IpmiUserAccount.parse(5,
                new byte[]{0x00, 0x00, 0x00, 0x62}, "operator1".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(5, user.getUserId());
        assertEquals("operator1", user.getName());
        assertEquals(IpmiUserAccount.PRIVILEGE_USER, user.getPrivilege());
        assertFalse(user.isIpmiMessaging());
        assertTrue(user.isLinkAuth());
        assertFalse(user.isCallIn());
        assertEquals("User", IpmiUserAccount.privilegeName(user.getPrivilege()));

        // 17 字节响应（首字节为保留/长度）应跳过首字节
        byte[] paddedName = new byte[17];
        paddedName[0] = 0x10;
        byte[] op = "OPERATOR".getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(op, 0, paddedName, 1, op.length);
        IpmiUserAccount padded = IpmiUserAccount.parse(3, new byte[]{0x3F, 0x03}, paddedName);
        assertEquals("OPERATOR", padded.getName());

        // 空名 + 无权限 + 无消息权限：视为未配置
        IpmiUserAccount empty = IpmiUserAccount.parse(7, new byte[]{0x3F, 0x00}, new byte[16]);
        assertEquals("", empty.getName());
        assertFalse(empty.hasAccess());
        assertEquals("", IpmiUserAccount.privilegeName(0));
        assertEquals("OEM", IpmiUserAccount.privilegeName(IpmiUserAccount.PRIVILEGE_OEM));

        // 最大用户数取首字节低 6 位
        assertEquals(63, IpmiUserAccount.maxUserIds(new byte[]{0x3F, 0x14}));
        assertEquals(42, IpmiUserAccount.maxUserIds(new byte[]{0x6A}));
        assertEquals(0, IpmiUserAccount.maxUserIds(new byte[0]));
        assertEquals(0, IpmiUserAccount.maxUserIds(null));

        // 表格行：空名/空权限显示 -，开关显示 ✓/—
        List<IpmiUserRow> rows = IpmiUserRow.from(List.of(admin, empty));
        assertEquals(2, rows.size());
        IpmiUserRow first = rows.get(0);
        assertEquals("2", first.getUserId());
        assertEquals("ADMIN", first.getName());
        assertEquals("Administrator", first.getPrivilege());
        assertEquals("\u2713", first.getIpmiMessaging());
        assertEquals("\u2014", first.getLinkAuth());
        assertEquals("\u2713", first.getCallIn());
        IpmiUserRow second = rows.get(1);
        assertEquals("7", second.getUserId());
        assertEquals("-", second.getName());
        assertEquals("-", second.getPrivilege());
        assertTrue(IpmiUserRow.from(null).isEmpty());
    }

    /**
     * DCMI 能力/功耗/温度解析：合法布局与非法数据
     */
    @Test
    public void dcmiModelsParse() {
        // 能力：一致性 0x0501（1.5），mandatory=0x09（识别+温度），optional=0x01（功耗）
        IpmiDcmiCapabilities caps = IpmiDcmiCapabilities.parse(new byte[]{
                (byte) 0xDC, 0x01, 0x05, 0x00, 0x09, 0x01, 0x00, 0x00});
        assertNotNull(caps);
        assertEquals(0x0501, caps.getConformance());
        assertEquals("1.5", caps.getVersionText());
        assertTrue(caps.isTemperatureSupported());
        assertTrue(caps.isPowerManagementSupported());
        assertNull("长度不足应返回 null", IpmiDcmiCapabilities.parse(new byte[]{(byte) 0xDC, 0x01, 0x05}));
        assertNull("组扩展不符应返回 null",
                IpmiDcmiCapabilities.parse(new byte[]{0x01, 0x01, 0x05, 0x00, 0x09, 0x01, 0x00, 0x00}));
        IpmiDcmiCapabilities v10 = IpmiDcmiCapabilities.parse(new byte[]{
                (byte) 0xDC, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00});
        assertNotNull(v10);
        assertEquals("1.0", v10.getVersionText());
        assertFalse(v10.isTemperatureSupported());
        assertFalse(v10.isPowerManagementSupported());

        // 功耗：当前 300W、最小 16W、最大 80W、平均 32W、时间戳 0x04030201、周期 1000ms、状态 0x40
        IpmiDcmiPowerReading reading = IpmiDcmiPowerReading.parse(new byte[]{
                (byte) 0xDC,
                0x2C, 0x01,
                0x10, 0x00,
                0x50, 0x00,
                0x20, 0x00,
                0x01, 0x02, 0x03, 0x04,
                (byte) 0xE8, 0x03, 0x00, 0x00,
                0x40});
        assertNotNull(reading);
        assertEquals(300, reading.getCurrentPower());
        assertEquals(16, reading.getMinimumPower());
        assertEquals(80, reading.getMaximumPower());
        assertEquals(32, reading.getAveragePower());
        assertEquals(0x04030201L, reading.getTimestamp());
        assertEquals(1000L, reading.getSamplePeriodMs());
        assertEquals(0x40, reading.getState());
        assertTrue(reading.isPowerLimitActive());
        assertNull("长度不足应返回 null", IpmiDcmiPowerReading.parse(new byte[]{(byte) 0xDC, 0x00}));
        assertNull("组扩展不符应返回 null",
                IpmiDcmiPowerReading.parse(new byte[18]));
        IpmiDcmiPowerReading inactive = IpmiDcmiPowerReading.parse(new byte[]{
                (byte) 0xDC, 0x0A, 0x00, 0x0A, 0x00, 0x0A, 0x00, 0x0A, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00});
        assertNotNull(inactive);
        assertFalse(inactive.isPowerLimitActive());

        // 温度：2 组 -> 28°C 实例 0、-5°C 实例 3
        List<IpmiDcmiTemperature> temperatures = IpmiDcmiTemperature.parse(0x40,
                new byte[]{(byte) 0xDC, 0x02, 0x02, 0x1C, 0x00, (byte) 0x85, 0x03});
        assertEquals(2, temperatures.size());
        IpmiDcmiTemperature first = temperatures.get(0);
        assertEquals(0x40, first.getEntityId());
        assertEquals("Inlet", first.getEntityName());
        assertEquals(0, first.getInstance());
        assertEquals(28, first.getTemperature());
        IpmiDcmiTemperature second = temperatures.get(1);
        assertEquals(3, second.getInstance());
        assertEquals(-5, second.getTemperature());
        assertEquals("CPU", IpmiDcmiTemperature.entityName(0x41));
        assertEquals("Baseboard", IpmiDcmiTemperature.entityName(0x42));
        assertEquals("0x50", IpmiDcmiTemperature.entityName(0x50));
        assertTrue("非法数据应返回空列表",
                IpmiDcmiTemperature.parse(0x40, new byte[]{0x01, 0x02, 0x03}).isEmpty());
        assertTrue("长度不足应返回空列表",
                IpmiDcmiTemperature.parse(0x40, new byte[]{(byte) 0xDC, 0x00}).isEmpty());
        // 截断组：声明 2 组但仅 1 组数据，只解析完整的第一组
        List<IpmiDcmiTemperature> truncated = IpmiDcmiTemperature.parse(0x41,
                new byte[]{(byte) 0xDC, 0x02, 0x02, 0x23, 0x01});
        assertEquals(1, truncated.size());
        assertEquals(35, truncated.get(0).getTemperature());
        assertEquals(1, truncated.get(0).getInstance());
    }

    /**
     * 局域网发现目标展开：CIDR 边界、去重、非法格式与数量上限
     */
    @Test
    public void discoveryTargetExpansionAndErrors() {
        assertEquals(List.of("192.168.1.1", "192.168.1.2"),
                IpmiLanDiscovery.expandTargets("192.168.1.0/30"));
        assertEquals(List.of("192.168.1.5"), IpmiLanDiscovery.expandTargets("192.168.1.5/32"));
        assertEquals(List.of("192.168.1.4", "192.168.1.5"),
                IpmiLanDiscovery.expandTargets("192.168.1.4/31"));
        assertEquals(List.of("127.0.0.1"),
                IpmiLanDiscovery.expandTargets("127.0.0.1,127.0.0.1"));
        assertEquals(List.of("127.0.0.1", "192.168.1.1", "192.168.1.2"),
                IpmiLanDiscovery.expandTargets("127.0.0.1 192.168.1.0/30"));

        assertIllegalArgument(null, "empty");
        assertIllegalArgument("   ", "empty");
        assertIllegalArgument("300.1.1.1/24", "invalid CIDR target");
        assertIllegalArgument("10.0.0.0/33", "invalid CIDR prefix");
        assertIllegalArgument("10.0.0.0/21", "too many targets");
        assertIllegalArgument("999.999.999.999", "cannot resolve host");
        assertNotNull("应推测出本地扫描目标", IpmiLanDiscovery.suggestLocalTarget());
    }

    /**
     * 批量操作模型：操作类型电源标记与结果字段/失败兜底
     */
    @Test
    public void batchActionAndServiceFailureModel() {
        assertFalse(IpmiBatchAction.REFRESH_STATUS.isPowerAction());
        assertTrue(IpmiBatchAction.POWER_ON.isPowerAction());
        assertTrue(IpmiBatchAction.SOFT_SHUTDOWN.isPowerAction());
        assertTrue(IpmiBatchAction.POWER_OFF.isPowerAction());
        assertTrue(IpmiBatchAction.POWER_CYCLE.isPowerAction());
        assertTrue(IpmiBatchAction.HARD_RESET.isPowerAction());

        ShellConnect connect = new ShellConnect();
        connect.setId("c-1");
        connect.setName("batch-unit");
        // 空 connect：execute 内部校验失败，必须返回失败结果而不是抛出异常
        IpmiBatchResult nullConnectResult = IpmiBatchService.execute(null, IpmiBatchAction.REFRESH_STATUS, 100);
        assertFalse(nullConnectResult.isSuccess());
        assertEquals("-", nullConnectResult.getName());
        assertNotNull(nullConnectResult.getMessage());
        assertEquals(IpmiBatchAction.REFRESH_STATUS, nullConnectResult.getAction());

        IpmiBatchResult nullActionResult = IpmiBatchService.execute(connect, null, 100);
        assertFalse(nullActionResult.isSuccess());
        assertEquals("c-1", nullActionResult.getConnectId());
        assertEquals("batch-unit", nullActionResult.getName());
        assertNotNull(nullActionResult.getMessage());
        assertTrue("耗时不应为负数", nullActionResult.getElapsedMs() >= 0);
    }

    /**
     * 批量顺序执行：单台失败不中断后续主机；执行中取消（如关闭工具窗口）后停止处理剩余主机
     */
    @Test
    public void batchExecuteContinuesAfterFailureAndStopsWhenCancelled() {
        ShellConnect bad1 = this.invalidEndpoint("bad-1");
        ShellConnect bad2 = this.invalidEndpoint("bad-2");
        ShellConnect bad3 = this.invalidEndpoint("bad-3");

        // 混合失败：逐台失败结果均返回，不中断后续主机
        List<IpmiBatchResult> failed = IpmiBatchService.executeBatch(List.of(bad1, bad2, bad3),
                IpmiBatchAction.POWER_ON, () -> false, null);
        assertEquals("每台失败都应返回结果，不中断后续主机", 3, failed.size());
        for (int i = 0; i < failed.size(); i++) {
            IpmiBatchResult result = failed.get(i);
            assertFalse("第 " + (i + 1) + " 台应失败", result.isSuccess());
            assertEquals("bad-" + (i + 1), result.getConnectId());
            assertEquals("bad-" + (i + 1), result.getName());
            assertNotNull(result.getMessage());
            assertFalse(result.getMessage().isBlank());
            assertEquals(IpmiBatchAction.POWER_ON, result.getAction());
            assertTrue("耗时不应为负数", result.getElapsedMs() >= 0);
        }

        // 执行中关闭窗口（取消）：已执行 1 台后停止，不再处理剩余主机
        AtomicInteger executed = new AtomicInteger();
        List<IpmiBatchResult> partial = IpmiBatchService.executeBatch(List.of(bad1, bad2, bad3),
                IpmiBatchAction.REFRESH_STATUS, () -> executed.get() > 0,
                result -> executed.incrementAndGet());
        assertEquals("取消后不应继续处理剩余主机", 1, partial.size());
        assertEquals(1, executed.get());
        assertEquals("bad-1", partial.get(0).getConnectId());
        assertEquals(IpmiBatchAction.REFRESH_STATUS, partial.get(0).getAction());

        // 未开始即取消：一台都不执行
        List<IpmiBatchResult> none = IpmiBatchService.executeBatch(List.of(bad1),
                IpmiBatchAction.REFRESH_STATUS, () -> true, null);
        assertTrue(none.isEmpty());
        // null 目标列表与 null 回调安全返回空
        assertTrue(IpmiBatchService.executeBatch(null, IpmiBatchAction.REFRESH_STATUS, null, null).isEmpty());
        assertTrue(IpmiBatchService.executeBatch(List.of(), IpmiBatchAction.POWER_ON, null, null).isEmpty());
    }

    /**
     * 构造立即失败的连接配置（空白主机地址，不依赖外部网络）
     *
     * @param name 连接名称/标识
     * @return 连接配置
     */
    private ShellConnect invalidEndpoint(String name) {
        ShellConnect connect = new ShellConnect();
        connect.setId(name);
        connect.setName(name);
        connect.setHost("");
        connect.setConnectTimeOut(1);
        return connect;
    }

    /**
     * 断言调用目标展开抛出指定消息的 IllegalArgumentException
     *
     * @param target  目标描述
     * @param message 期望异常消息子串
     */
    /**
     * LAN 通道号解析：有效响应取首字节，空/零/缺失回退 1
     */
    @Test
    public void lanChannelResolution() {
        assertEquals("有效通道信息应取响应通道号", 2,
                IpmiLanConfig.resolveChannel(new byte[]{0x02, 0x04, 0x01}));
        assertEquals("通道号为 0 应回退 1", 1,
                IpmiLanConfig.resolveChannel(new byte[]{0x00, 0x04}));
        assertEquals("空响应应回退 1", 1, IpmiLanConfig.resolveChannel(new byte[0]));
        assertEquals("null 响应应回退 1", 1, IpmiLanConfig.resolveChannel(null));
    }

    /**
     * 批量目标分组过滤：全部分组、指定分组、未分组、null 输入
     */
    @Test
    public void batchTargetGroupFilter() {
        ShellConnect grouped = new ShellConnect();
        grouped.setId("1");
        grouped.setName("A");
        grouped.setGroupId("g1");
        ShellConnect blank = new ShellConnect();
        blank.setId("2");
        blank.setName("B");
        blank.setGroupId(" ");
        ShellConnect nullGroup = new ShellConnect();
        nullGroup.setId("3");
        nullGroup.setName("C");
        List<ShellConnect> all = List.of(grouped, blank, nullGroup);

        assertEquals("全部分组应返回全部连接", 3,
                IpmiBatchService.filterTargets(all, null).size());
        List<ShellConnect> g1 = IpmiBatchService.filterTargets(all, "g1");
        assertEquals("指定分组应只返回该组连接", 1, g1.size());
        assertEquals("A", g1.get(0).getName());
        List<ShellConnect> ungrouped = IpmiBatchService.filterTargets(all,
                IpmiBatchService.GROUP_UNGROUPED);
        assertEquals("未分组应返回无 groupId 的连接", 2, ungrouped.size());
        assertTrue("不存在的分组应返回空列表",
                IpmiBatchService.filterTargets(all, "missing").isEmpty());
        assertTrue("null 列表应返回空列表",
                IpmiBatchService.filterTargets(null, null).isEmpty());
    }

    private static void assertIllegalArgument(String target, String message) {
        try {
            IpmiLanDiscovery.expandTargets(target);
            fail("应抛出 IllegalArgumentException: " + target);
        } catch (IllegalArgumentException ex) {
            assertTrue("异常消息应包含 '" + message + "'，实际: " + ex.getMessage(),
                    ex.getMessage() != null && ex.getMessage().contains(message));
        }
    }
}
