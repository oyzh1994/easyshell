package cn.oyzh.easyshell.test.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ipmi.IpmiBatchAction;
import cn.oyzh.easyshell.ipmi.IpmiBatchResult;
import cn.oyzh.easyshell.ipmi.IpmiBatchService;
import cn.oyzh.easyshell.ipmi.IpmiDcmiCapabilities;
import cn.oyzh.easyshell.ipmi.IpmiDcmiPowerReading;
import cn.oyzh.easyshell.ipmi.IpmiDcmiTemperature;
import cn.oyzh.easyshell.ipmi.IpmiDiscoveredDevice;
import cn.oyzh.easyshell.ipmi.IpmiLanConfig;
import cn.oyzh.easyshell.ipmi.IpmiLanDiscovery;
import cn.oyzh.easyshell.ipmi.IpmiUserAccount;
import cn.oyzh.easyshell.ipmi.IpmiUserRow;
import cn.oyzh.easyshell.ipmi.IpmiBootDevice;
import cn.oyzh.easyshell.ipmi.IpmiBootSetting;
import cn.oyzh.easyshell.ipmi.IpmiDiagnosis;
import cn.oyzh.easyshell.ipmi.IpmiPohInfo;
import cn.oyzh.easyshell.ipmi.IpmiSelfTestResult;
import cn.oyzh.easyshell.ipmi.IpmiSensorTrend;
import cn.oyzh.easyshell.ipmi.IpmiWatchdog;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiOptions;
import cn.oyzh.easyshell.ipmi.ShellIpmiTtyConnector;
import org.junit.Assume;
import org.junit.Test;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.IpmiAuthenticationException;
import org.metricshub.ipmi.client.IpmiClient;
import org.metricshub.ipmi.client.IpmiClientException;
import org.metricshub.ipmi.client.IpmiTimeoutException;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.client.SolConsole;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * IPMI 协议冒烟测试（metricshub ipmi-java 2.2.01 同步客户端 API）。
 *
 * <p>默认连接本机 docker 模拟器 {@code 127.0.0.1:623/UDP}（账号 {@code ADMIN/ADMIN}），
 * 可通过 {@code -Dipmi.host} / {@code -Dipmi.port} / {@code -Dipmi.user} /
 * {@code -Dipmi.password} 或同名环境变量覆盖。模拟器启动方式见
 * {@code docker/ipmi/README.md}。</p>
 *
 * <p>固定使用加密套件 3（{@code cipherSuite(3)}）跳过能力发现：OpenIPMI ipmi_sim
 * 对会话建立前的能力查询以经典 RMCP 回包，ipmi-java 的能力发现流程会等待 RMCP+ 回包至超时。</p>
 *
 * @author oyzh
 * @since 2026-07-12
 */
public class IpmiTest {

    /**
     * BMC 主机
     */
    private static String host() {
        return setting("ipmi.host", "BMC_HOST", "127.0.0.1");
    }

    /**
     * BMC 端口
     */
    private static int port() {
        return Integer.parseInt(setting("ipmi.port", "BMC_PORT", "623"));
    }

    /**
     * BMC 用户
     */
    private static String user() {
        return setting("ipmi.user", "BMC_USER", "ADMIN");
    }

    /**
     * BMC 密码
     */
    private static String password() {
        return setting("ipmi.password", "BMC_PASS", "ADMIN");
    }

    /**
     * 读取系统属性或环境变量覆盖值。
     */
    private static String setting(String property, String env, String defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    /**
     * 构造同步客户端。
     */
    private static IpmiClient newClient() {
        return IpmiClient.builder(host())
                .port(port())
                .credentials(user(), password().toCharArray())
                .privilege(PrivilegeLevel.Administrator)
                .cipherSuite(3)
                .timeout(Duration.ofSeconds(10))
                .messageTimeout(Duration.ofSeconds(3))
                .retries(1)
                .build();
    }

    /**
     * 设备信息、机箱状态、传感器、FRU、SEL 与原始命令的完整读取。
     *
     * @throws Exception 异常
     */
    @Test
    public void deviceChassisSensorsFruSelAndRaw() throws Exception {
        IpmiClient client = newClient();
        try {
            DeviceId deviceId = client.deviceId();
            assertNotNull("deviceId 不应为 null", deviceId);
            assertNotNull("IPMI 版本不应为 null", deviceId.ipmiVersion());
            System.out.println("===== Device ID =====");
            System.out.println(deviceId);

            ChassisStatus chassis = client.chassisStatus();
            assertNotNull("chassisStatus 不应为 null", chassis);
            System.out.println("===== Chassis Status =====");
            System.out.println(chassis);

            List<Sensor> sensors = List.copyOf(client.sensors().execute());
            assertFalse("传感器列表不应为空", sensors.isEmpty());
            Sensor mbTemp = sensors.stream()
                    .filter(sensor -> "MBTemp".equalsIgnoreCase(sensor.name()))
                    .findFirst().orElse(null);
            assertNotNull("应包含模拟传感器 MBTemp: " + sensors, mbTemp);
            assertEquals("MBTemp 读数应为 96.0", 96.0, mbTemp.reading().orElse(Double.NaN), 0.01);
            System.out.println("===== Sensors (" + sensors.size() + ") =====");
            sensors.forEach(System.out::println);

            List<Fru> frus = List.copyOf(client.frus().execute());
            assertNotNull("FRU 列表不应为 null", frus);
            assertFalse("FRU 列表不应为空（模拟器已预置系统板 FRU）", frus.isEmpty());
            Fru systemBoard = frus.stream().filter(fru -> fru.id() == 0).findFirst().orElse(null);
            assertNotNull("应包含系统板 FRU(device id 0): " + frus, systemBoard);
            assertEquals("FRU 厂商应为 EasyShell", "EasyShell", systemBoard.manufacturer());
            assertEquals("FRU 型号应为 IPMI Simulator", "IPMI Simulator", systemBoard.model());
            assertEquals("FRU 序列号应为 ESIM-PROD-0001", "ESIM-PROD-0001", systemBoard.serialNumber());
            System.out.println("===== FRUs (" + frus.size() + ") =====");
            frus.forEach(System.out::println);

            List<SelEntry> sels = List.copyOf(client.sel().execute());
            assertNotNull("SEL 列表不应为 null", sels);
            assertTrue("SEL 列表应至少包含 2 条预置事件: " + sels.size(), sels.size() >= 2);
            SelEntry firstSel = sels.get(0);
            assertTrue("SEL 事件应带时间戳", firstSel.timestamp().isPresent());
            assertTrue("SEL 事件描述应含 Upper Critical Going High: " + firstSel.description(),
                    firstSel.description().toLowerCase().contains("upper critical going high"));
            assertTrue("SEL 第二条事件应为 Entity Presence: " + sels.get(1).description(),
                    sels.get(1).description().toLowerCase().contains("device present"));
            System.out.println("===== SEL (" + sels.size() + ") =====");
            sels.forEach(System.out::println);

            // Get Device ID：成功完成码 0x00 且返回设备字段（>= 11 字节）
            RawResponse deviceResponse = client.raw(0x06, 0x01).execute();
            assertEquals("Get Device ID 完成码应为 0", 0, deviceResponse.rawCompletionCode());
            assertTrue("Get Device ID 返回数据应至少 11 字节",
                    deviceResponse.data() != null && deviceResponse.data().length >= 11);
            System.out.println("===== Raw 06 01 =====");
            System.out.println(deviceResponse);
        } finally {
            client.close();
        }
    }

    /**
     * SOL 控制台写入并回读。
     *
     * @throws Exception 异常
     */
    @Test
    public void solConsoleWriteAndRead() throws Exception {
        IpmiClient client = newClient();
        try {
            try (SolConsole console = client.sol().timeout(Duration.ofSeconds(5)).open()) {
                assertNotNull("SOL 控制台输入流不应为 null", console.input());
                assertNotNull("SOL 控制台输出流不应为 null", console.output());
                String token = "ipmi-sol-" + System.currentTimeMillis();
                // ipmi_sim 1.0.13 在 SOL 停用后不重置重复包检测状态（last_acked_packet），
                // 新会话首包序号固定为 1，可能与上次会话末包序号相同而被当重复包丢弃；
                // 先写一个预热字节推进序号，再写入断言标记。
                console.output().write(new byte[]{'\r', '\n'});
                // SOL 对端是交互式 shell（docker/ipmi/entrypoint.sh）：发送 echo 命令并等待
                // 输入回显与命令输出两处都出现 token。
                console.output().write(("echo " + token + "\r\n").getBytes(StandardCharsets.US_ASCII));
                console.output().flush();
                String echo = readUntil(console.input(), token, 5000L);
                assertTrue("SOL 终端应回显输入，实际收到: " + echo, echo.contains("echo " + token));
                String output = readUntilCount(console.input(), token, 2, 5000L);
                assertTrue("SOL 对应执行 echo 命令并输出 token，实际收到: " + echo + output,
                        countOccurrences(echo + output, token) >= 2);
            }
        } finally {
            client.close();
        }
    }

    /**
     * 错误密码应抛出认证异常。
     */
    @Test
    public void wrongPasswordThrowsAuthenticationException() {
        IpmiClient client = IpmiClient.builder(host())
                .port(port())
                .credentials(user(), "wrong-password".toCharArray())
                .privilege(PrivilegeLevel.Administrator)
                .cipherSuite(3)
                .timeout(Duration.ofSeconds(5))
                .messageTimeout(Duration.ofSeconds(2))
                .retries(0)
                .build();
        try {
            client.deviceId();
            fail("错误密码不应通过认证");
        } catch (IpmiAuthenticationException ex) {
            // 密码错误在控制台侧校验失败时 statusCode 为 null，BMC 侧拒绝时带具体状态码
            System.out.println("认证异常: " + ex + ", statusCode=" + ex.statusCode());
        } finally {
            client.close();
        }
    }

    /**
     * 不可达端点应在超时窗口内抛出连接/超时异常。
     */
    @Test
    public void unreachableEndpointFailsWithinTimeout() {
        long begin = System.currentTimeMillis();
        IpmiClient client = IpmiClient.builder("127.0.0.1")
                .port(1)
                .credentials("ADMIN", "ADMIN".toCharArray())
                .cipherSuite(3)
                .timeout(Duration.ofMillis(1500))
                .messageTimeout(Duration.ofMillis(500))
                .retries(0)
                .build();
        try {
            client.deviceId();
            fail("不可达端点不应连接成功");
        } catch (IpmiClientException ex) {
            assertTrue("应为连接或超时异常，实际: " + ex.getClass().getName(),
                    ex instanceof org.metricshub.ipmi.client.IpmiConnectionException
                            || ex instanceof IpmiTimeoutException);
        } finally {
            client.close();
        }
        long elapsed = System.currentTimeMillis() - begin;
        assertTrue("不可达端点应快速失败，实际耗时 " + elapsed + "ms", elapsed < 10000);
    }

    /**
     * 电源控制（开机/关机/重启/强制重启）与识别灯命令（回归 0xCC 错误）。
     *
     * @throws Exception 异常
     */
    @Test
    public void chassisPowerControlAndIdentify() throws Exception {
        IpmiClient client = newClient();
        boolean initialPowerOn = true;
        try {
            initialPowerOn = client.chassisStatus().powerOn();

            // 关机并确认状态
            client.chassisControl(PowerCommand.PowerDown);
            assertTrue("PowerDown 后应关机", waitPowerState(client, false, 3000L));

            // 开机（此前 ipmi_sim 未配置 chassis_control 会返回 0xCC）
            client.chassisControl(PowerCommand.PowerUp);
            assertTrue("PowerUp 后应开机", waitPowerState(client, true, 3000L));

            // 电源循环：ipmi_sim 先下电、约 1 秒后重新上电
            client.chassisControl(PowerCommand.PowerCycle);
            Thread.sleep(1400L);
            assertTrue("PowerCycle 后应重新上电", waitPowerState(client, true, 3000L));

            // 强制重启：复位后保持上电
            client.chassisControl(PowerCommand.HardReset);
            Thread.sleep(200L);
            assertTrue("HardReset 后应保持上电", client.chassisStatus().powerOn());

            // 关机后 PowerCycle 应由客户端侧拒绝
            client.chassisControl(PowerCommand.PowerDown);
            assertTrue("PowerDown 后应关机", waitPowerState(client, false, 3000L));
            try {
                client.chassisControl(PowerCommand.PowerCycle);
                fail("关机状态下 PowerCycle 应抛出 IllegalStateException");
            } catch (IllegalStateException ex) {
                System.out.println("关机状态 PowerCycle 预期异常: " + ex.getMessage());
            }

            // 识别灯开启/关闭（此前同样返回 0xCC）
            client.chassisIdentify(255);
            client.chassisIdentify(0);
        } finally {
            try {
                client.chassisControl(initialPowerOn ? PowerCommand.PowerUp : PowerCommand.PowerDown);
                waitPowerState(client, initialPowerOn, 3000L);
            } catch (Throwable ignore) {
            }
            client.close();
        }
    }

    /**
     * 电源操作应写入新的 SEL 系统事件（强制重启 -> Hard reset，关机 -> Power off/down，开机 -> Power up）。
     *
     * @throws Exception 异常
     */
    @Test
    public void powerOperationsAppendSelEvents() throws Exception {
        IpmiClient client = newClient();
        boolean initialPowerOn = true;
        try {
            initialPowerOn = client.chassisStatus().powerOn();
            if (!initialPowerOn) {
                client.chassisControl(PowerCommand.PowerUp);
                assertTrue("PowerUp 后应开机", waitPowerState(client, true, 3000L));
            }

            // 强制重启：应追加 System Boot Initiated / Initiated by hard reset 事件
            Set<String> baseline = selSignatures(client.sel().execute());
            client.chassisControl(PowerCommand.HardReset);
            SelEntry resetEvent = waitNewSelEvent(client, baseline, "hard reset", 3000L);
            assertNotNull("强制重启后应产生 Hard reset 事件日志", resetEvent);
            assertTrue("Hard reset 事件应带时间戳", resetEvent.timestamp().isPresent());
            System.out.println("强制重启新增事件: " + resetEvent.description());

            // 关机：应追加 Power off/down 事件
            Set<String> afterReset = selSignatures(client.sel().execute());
            client.chassisControl(PowerCommand.PowerDown);
            assertTrue("PowerDown 后应关机", waitPowerState(client, false, 3000L));
            SelEntry powerOffEvent = waitNewSelEvent(client, afterReset, "power off", 3000L);
            assertNotNull("关机后应产生 Power off/down 事件日志", powerOffEvent);
            System.out.println("关机新增事件: " + powerOffEvent.description());

            // 开机：应追加 Power up 事件
            Set<String> afterOff = selSignatures(client.sel().execute());
            client.chassisControl(PowerCommand.PowerUp);
            assertTrue("PowerUp 后应开机", waitPowerState(client, true, 3000L));
            SelEntry powerUpEvent = waitNewSelEvent(client, afterOff, "power up", 3000L);
            assertNotNull("开机后应产生 Power up 事件日志", powerUpEvent);
            System.out.println("开机新增事件: " + powerUpEvent.description());
        } finally {
            try {
                client.chassisControl(initialPowerOn ? PowerCommand.PowerUp : PowerCommand.PowerDown);
                waitPowerState(client, initialPowerOn, 3000L);
            } catch (Throwable ignore) {
            }
            client.close();
        }
    }

    /**
     * 同端点旧客户端占用 SOL 负载时，新客户端应接管 SOL（回归：刷新/重连报
     * “The SOL payload is in use by another session”）。
     *
     * @throws Exception 异常
     */
    @Test
    public void solPayloadReclaimedFromSameEndpointClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("ipmi-sol-reclaim");
        connect.setType("ipmi");
        connect.setHost(host() + ":" + port());
        connect.setUser(user());
        connect.setPassword(password());
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);

        ShellIpmiClient first = new ShellIpmiClient(connect);
        ShellIpmiClient second = new ShellIpmiClient(connect);
        try {
            first.start(5000);
            assertTrue("首客户端应连接成功", first.isConnected());
            assertTrue("首客户端 SOL 应可用，错误: " + first.getSolError(), first.isSolAvailable());

            // 模拟旧客户端仍占用 SOL 负载时新客户端启动（如刷新重连/快速重连）
            second.start(5000);
            assertTrue("新客户端应连接成功", second.isConnected());
            assertTrue("新客户端应接管 SOL 负载，实际错误: " + second.getSolError(), second.isSolAvailable());
            assertFalse("旧客户端 SOL 控制台应已释放", first.isSolAvailable());
            assertTrue("旧客户端主会话应保留连接", first.isConnected());
            assertNotNull("旧客户端仍应可查询机箱状态", first.chassisStatus());
        } finally {
            second.close();
            first.close();
        }

        // 全部关闭后 SOL 负载应释放，可重新打开
        ShellIpmiClient third = new ShellIpmiClient(connect);
        try {
            third.start(5000);
            assertTrue("重新打开连接后 SOL 应可用，错误: " + third.getSolError(), third.isSolAvailable());
        } finally {
            third.close();
        }
    }

    /**
     * 空闲超过 BMC 会话超时（ipmi_sim 约 30 秒）后，客户端应通过保活保持会话可用，
     * 首次刷新/查询不再出现 PT5S 超时（回归：连接一会后点击刷新报设备 ID 超时）。
     *
     * @throws Throwable 异常
     */
    @Test
    public void idleSessionStaysAlivePastBmcTimeout() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());
            assertTrue("初始 SOL 应可用，错误: " + client.getSolError(), client.isSolAvailable());
            // 等待时间需超过 ipmi_sim 约 30 秒的空闲会话超时，验证 10 秒保活生效
            Thread.sleep(35000L);
            DeviceId deviceId = client.deviceId();
            assertNotNull("空闲后 deviceId 应可正常读取", deviceId);
            assertTrue("空闲后连接应保持已连接状态", client.isConnected());
            assertTrue("空闲后 SOL 应仍可用", client.isSolAvailable());
        } finally {
            client.close();
        }
    }

    /**
     * 关闭 SOL 终端连接器不应关闭共享 IPMI 客户端（回归：SOL 停用后设备页刷新连续报
     * “IPMI client is not connected”），设备信息仍应可查询。
     *
     * @throws Throwable 异常
     */
    @Test
    public void ttyConnectorCloseKeepsManagementSession() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());
            ShellIpmiTtyConnector connector = new ShellIpmiTtyConnector(client);
            connector.close();
            assertTrue("关闭终端连接器后客户端应仍处于连接状态", client.isConnected());
            assertFalse("关闭终端连接器应释放 SOL 控制台", client.isSolAvailable());
            DeviceId deviceId = client.deviceId();
            assertNotNull("关闭终端连接器后仍应可读取设备信息", deviceId);
        } finally {
            client.close();
        }
    }

    /**
     * 连接阶段仍应受调用方超时约束，不可达端点不应等待操作总超时。
     */
    @Test
    public void startUnreachableEndpointFailsWithinConnectTimeout() {
        ShellConnect connect = newShellConnect();
        connect.setHost("127.0.0.1:1");
        ShellIpmiClient client = new ShellIpmiClient(connect);
        long begin = System.currentTimeMillis();
        try {
            client.start(5000);
            fail("不可达端点不应连接成功");
        } catch (Throwable ex) {
            long elapsed = System.currentTimeMillis() - begin;
            assertFalse("连接失败后不应处于已连接状态", client.isConnected());
            assertTrue("连接阶段应在连接超时附近失败，实际耗时 " + elapsed + "ms", elapsed < 9000);
        } finally {
            client.close();
        }
    }

    /**
     * 维护信息查询（POH/重启原因不支持时优雅降级、SEL 时间可读可同步）与启动设备设置往返。
     *
     * @throws Throwable 异常
     */
    @Test
    public void maintenanceQueriesAndBootDeviceRoundTrip() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());

            // Get POH Counter / Get System Restart Cause：ipmi_sim 不支持（0xC1）时应返回 null 而非抛出异常
            IpmiPohInfo poh = client.poh();
            if (poh != null) {
                assertTrue("开机时长不应为负", poh.totalMinutes() >= 0);
                assertNotNull("开机时长文本不应为空", poh.formatText());
            }
            String restartCause = client.restartCause();
            if (restartCause != null) {
                assertFalse("重启原因文本不应为空", restartCause.isBlank());
            }

            // Get SEL Time（0x0A/0x48）与 Set SEL Time（0x0A/0x49）同步
            Instant selTime = client.selTime();
            assertNotNull("BMC 应返回 SEL 时间", selTime);
            long skew = Math.abs(Duration.between(selTime, Instant.now()).getSeconds());
            assertTrue("模拟器 SEL 时间应与本机时间接近，实际偏差 " + skew + "s", skew < 120);
            client.syncSelTime();
            Instant synced = client.selTime();
            assertNotNull("同步后仍应可读取 SEL 时间", synced);
            long syncSkew = Math.abs(Duration.between(synced, Instant.now()).getSeconds());
            assertTrue("同步后 SEL 时间偏差应很小，实际 " + syncSkew + "s", syncSkew < 30);

            // 启动设备设置往返（Get/Set System Boot Options 参数 5）：PXE -> 硬盘 -> 光驱 -> 恢复原值
            IpmiBootSetting original = client.bootSetting();
            assertNotNull("应可读取启动选项", original);
            try {
                client.setBootDevice(IpmiBootDevice.PXE, false);
                IpmiBootSetting pxe = client.bootSetting();
                assertNotNull("设置后应仍可读取启动选项", pxe);
                assertEquals("设置后启动设备应为 PXE", IpmiBootDevice.PXE, pxe.getDevice());
                assertFalse("仅下次启动不应标记为永久生效", pxe.isPersistent());

                client.setBootDevice(IpmiBootDevice.HDD, true);
                IpmiBootSetting hdd = client.bootSetting();
                assertNotNull(hdd);
                assertEquals("设置后启动设备应为硬盘", IpmiBootDevice.HDD, hdd.getDevice());

                client.setBootDevice(IpmiBootDevice.CDROM, false);
                IpmiBootSetting cdrom = client.bootSetting();
                assertNotNull(cdrom);
                assertEquals("设置后启动设备应为光驱", IpmiBootDevice.CDROM, cdrom.getDevice());

                client.setBootDevice(IpmiBootDevice.BIOS, false);
                IpmiBootSetting bios = client.bootSetting();
                assertNotNull(bios);
                assertEquals("设置后启动设备应为 BIOS", IpmiBootDevice.BIOS, bios.getDevice());
            } finally {
                client.setBootDevice(original.getDevice(), original.isPersistent());
            }
            assertEquals("恢复后启动设备应与原值一致", original.getDevice(), client.bootSetting().getDevice());
        } finally {
            client.close();
        }
    }

    /**
     * 软关机（chassis control soft shutdown）应关机并写入 SEL Power off/down 事件。
     *
     * @throws Exception 异常
     */
    @Test
    public void softShutdownPowersOffAndLogsSelEvent() throws Exception {
        IpmiClient client = newClient();
        boolean initialPowerOn = true;
        try {
            initialPowerOn = client.chassisStatus().powerOn();
            if (!initialPowerOn) {
                client.chassisControl(PowerCommand.PowerUp);
                assertTrue("PowerUp 后应开机", waitPowerState(client, true, 3000L));
            }
            Set<String> baseline = selSignatures(client.sel().execute());
            client.chassisControl(PowerCommand.SoftShutdown);
            assertTrue("SoftShutdown 后应关机", waitPowerState(client, false, 5000L));
            SelEntry event = waitNewSelEvent(client, baseline, "power off", 3000L);
            assertNotNull("软关机后应产生 Power off/down 事件日志", event);
            assertTrue("软关机事件应带时间戳", event.timestamp().isPresent());
            System.out.println("软关机新增事件: " + event.description());
        } finally {
            try {
                client.chassisControl(initialPowerOn ? PowerCommand.PowerUp : PowerCommand.PowerDown);
                waitPowerState(client, initialPowerOn, 3000L);
            } catch (Throwable ignore) {
            }
            client.close();
        }
    }

    /**
     * 清空 SEL（Reserve SEL + Clear SEL）应清空日志，随后可重新注入预置事件恢复模拟器状态。
     * 仅在本机模拟器上执行，避免清空真实 BMC 的事件日志。
     *
     * @throws Throwable 异常
     */
    @Test
    public void clearSelRemovesEntriesAndRestoresSeedEvents() throws Throwable {
        Assume.assumeTrue("清空 SEL 用例仅针对本机模拟器运行，避免破坏真实 BMC 日志", isLocalSimulatorHost());
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());
            assertTrue("清空前模拟器应已有事件", client.sel().size() >= 2);
            boolean cleared = false;
            try {
                client.clearSel();
                cleared = true;
                List<SelEntry> afterClear = client.sel();
                assertTrue("清空后 SEL 应为空，实际 " + afterClear.size(), afterClear.isEmpty());
            } finally {
                if (cleared) {
                    seedSimulatorSel(client);
                }
            }
            List<SelEntry> restored = client.sel();
            assertTrue("恢复预置后 SEL 应至少 2 条，实际 " + restored.size(), restored.size() >= 2);
            assertTrue("恢复后的首条事件应为温度临界事件: " + restored.get(0).description(),
                    restored.get(0).description().toLowerCase().contains("upper critical going high"));
            assertTrue("恢复后的第二条事件应为设备在位事件: " + restored.get(1).description(),
                    restored.get(1).description().toLowerCase().contains("device present"));
        } finally {
            client.close();
        }
    }

    /**
     * SOL 终端连接器应缓存会话输出，供关闭/导出日志使用。
     *
     * @throws Throwable 异常
     */
    @Test
    public void ttyConnectorCapturesSessionLog() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        ShellIpmiTtyConnector connector = null;
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());
            assertTrue("SOL 应可用，错误: " + client.getSolError(), client.isSolAvailable());
            connector = new ShellIpmiTtyConnector(client);
            connector.write("\r\n");
            String token = "ipmi-log-" + Long.toString(System.nanoTime(), 36);
            connector.write("echo " + token + "\r\n");
            char[] buf = new char[256];
            StringBuilder output = new StringBuilder();
            long deadline = System.currentTimeMillis() + 5000L;
            while (System.currentTimeMillis() < deadline && !output.toString().contains(token)) {
                if (connector.ready()) {
                    int read = connector.read(buf, 0, buf.length);
                    if (read > 0) {
                        output.append(buf, 0, read);
                    }
                } else {
                    Thread.sleep(20L);
                }
            }
            assertTrue("终端应收到命令回显与输出，实际: " + output, output.toString().contains(token));
            assertTrue("会话日志应包含 SOL 输出", connector.getSessionLog().contains(token));
        } finally {
            if (connector != null) {
                connector.close();
            }
            client.close();
        }
    }

    /**
     * 判断当前目标是否为本机模拟器
     *
     * @return 本机模拟器返回 true
     */
    /**
     * 连接高级选项（extras 存储）与连接诊断：指定加密套件 2、Operator 特权连接成功；
     * 错误密码归类为认证失败，不可达端口归类为超时/端口不可达。
     *
     * @throws Throwable 异常
     */
    @Test
    public void advancedOptionsFromExtrasAndConnectionDiagnosis() throws Throwable {
        // 1. 指定套件 2、Operator、重试 1、消息超时 800ms 经 extras 生效并连接成功
        ShellConnect connect = newShellConnect();
        ShellIpmiOptions.apply(connect, 2, PrivilegeLevel.Operator, 1, 800);
        ShellIpmiClient client = new ShellIpmiClient(connect);
        try {
            client.start(5000);
            assertTrue("按 extras 高级选项应连接成功", client.isConnected());
            assertNotNull("Operator 特权应可读取设备信息", client.deviceId());
            assertEquals(2, ShellIpmiOptions.getCipherSuite(connect));
            assertEquals(PrivilegeLevel.Operator, ShellIpmiOptions.getPrivilege(connect));
        } finally {
            client.close();
        }

        // 2. 错误密码：认证失败诊断
        ShellConnect badAuth = newShellConnect();
        badAuth.setPassword(password() + "-wrong");
        badAuth.setConnectTimeOut(5);
        ShellIpmiClient authClient = new ShellIpmiClient(badAuth);
        Throwable authError = null;
        try {
            authClient.start(5000);
        } catch (Throwable ex) {
            authError = ex;
        } finally {
            authClient.close();
        }
        assertNotNull("错误密码应连接失败", authError);
        assertEquals("错误密码应归类为认证失败", IpmiDiagnosis.Category.AUTHENTICATION_FAILED,
                IpmiDiagnosis.diagnose(authError));
        assertEquals("认证失败诊断类别应与最后错误一致", IpmiDiagnosis.Category.AUTHENTICATION_FAILED,
                authClient.getLastDiagnosis());
        assertFalse("认证失败应给出排查建议", IpmiDiagnosis.advice(authError).isBlank());

        // 3. 不可达端口：在连接超时窗口内失败并给出超时/端口不可达建议
        ShellConnect unreachable = newShellConnect();
        unreachable.setHost("127.0.0.1:1");
        ShellIpmiClient unreachableClient = new ShellIpmiClient(unreachable);
        Throwable unreachableError = null;
        long begin = System.currentTimeMillis();
        try {
            unreachableClient.start(1500);
        } catch (Throwable ex) {
            unreachableError = ex;
        } finally {
            unreachableClient.close();
        }
        long elapsed = System.currentTimeMillis() - begin;
        assertNotNull("不可达端口应连接失败", unreachableError);
        IpmiDiagnosis.Category category = IpmiDiagnosis.diagnose(unreachableError);
        assertTrue("不可达端口应归类为超时或端口不可达，实际 " + category,
                category == IpmiDiagnosis.Category.TIMEOUT
                        || category == IpmiDiagnosis.Category.PORT_UNREACHABLE);
        assertFalse("不可达端口应给出排查建议", IpmiDiagnosis.advice(unreachableError).isBlank());
        assertTrue("不可达端口应快速失败，实际耗时 " + elapsed + "ms", elapsed < 10000);
    }

    /**
     * BMC 维护：自检与冷/热复位在模拟器上优雅降级；看门狗设置/查询/重置/停止往返；
     * 同时校验传感器趋势采样缓冲可记录模拟读数。
     *
     * @throws Throwable 异常
     */
    @Test
    public void bmcMaintenanceSelfTestResetAndWatchdog() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());

            // 自检：模拟器返回 0xC1 应降级为 null；若 BMC 支持则结果码应合法
            IpmiSelfTestResult selfTest = client.selfTest();
            if (isLocalSimulatorHost()) {
                assertTrue("模拟器未实现自检应返回 null，实际 " + selfTest, selfTest == null);
            } else if (selfTest != null) {
                assertTrue("自检结果码应合法", selfTest.getResult() >= 0x55 && selfTest.getResult() <= 0x58);
            }

            // 冷/热复位：仅在本地模拟器上执行（避免真实 BMC 被复位），应抛 UnsupportedOperationException
            if (isLocalSimulatorHost()) {
                boolean coldRejected = false;
                try {
                    client.coldReset();
                } catch (UnsupportedOperationException ex) {
                    coldRejected = true;
                    assertTrue("冷复位不支持提示应说明 0xC1: " + ex.getMessage(),
                            ex.getMessage() != null && ex.getMessage().contains("0xC1"));
                }
                assertTrue("模拟器冷复位应抛出 UnsupportedOperationException", coldRejected);
                boolean warmRejected = false;
                try {
                    client.warmReset();
                } catch (UnsupportedOperationException ex) {
                    warmRejected = true;
                    assertTrue("热复位不支持提示应说明 0xC1: " + ex.getMessage(),
                            ex.getMessage() != null && ex.getMessage().contains("0xC1"));
                }
                assertTrue("模拟器热复位应抛出 UnsupportedOperationException", warmRejected);
            }

            // 看门狗：设置（无动作，30 秒）-> 查询运行态 -> 重置倒计时 -> 停止并确认
            try {
                IpmiWatchdog initial = client.watchdog();
                assertNotNull("看门狗查询应可用", initial);
                assertTrue("看门狗查询格式应包含 use=", initial.summary().contains("use="));

                client.setWatchdog(IpmiWatchdog.USE_SMS_OS, IpmiWatchdog.ACTION_NONE, 30.0);
                IpmiWatchdog running = client.watchdog();
                assertNotNull(running);
                assertEquals("用途应为 SMS/OS", IpmiWatchdog.USE_SMS_OS, running.getTimerUse());
                assertEquals("动作应为无动作", IpmiWatchdog.ACTION_NONE, running.getTimeoutAction());
                assertEquals("初始倒计时应为 30 秒", 30.0, running.getInitialCountdownSeconds(), 0.11);
                assertEquals("当前倒计时应接近 30 秒", 30.0, running.getPresentCountdownSeconds(), 1.5);
                assertTrue("设置后看门狗应处于运行中", running.isRunning());

                client.resetWatchdog();
                IpmiWatchdog afterReset = client.watchdog();
                assertNotNull(afterReset);
                assertTrue("重置倒计时后仍应运行", afterReset.isRunning());
                assertEquals("重置倒计时不应改变初始值", 30.0,
                        afterReset.getInitialCountdownSeconds(), 0.11);

                client.stopWatchdog();
                IpmiWatchdog stopped = client.watchdog();
                assertNotNull(stopped);
                assertFalse("停止后看门狗不应运行", stopped.isRunning());
                assertEquals("停止后初始倒数应为 0", 0.0, stopped.getInitialCountdownSeconds(), 0.001);
                assertEquals("停止后应保留用途", IpmiWatchdog.USE_SMS_OS, stopped.getTimerUse());

                // 参数校验
                boolean invalidUse = false;
                try {
                    client.setWatchdog(0, IpmiWatchdog.ACTION_NONE, 10.0);
                } catch (IllegalArgumentException ex) {
                    invalidUse = true;
                }
                assertTrue("非法用途(0)应被拒绝", invalidUse);
                boolean invalidAction = false;
                try {
                    client.setWatchdog(IpmiWatchdog.USE_SMS_OS, 9, 10.0);
                } catch (IllegalArgumentException ex) {
                    invalidAction = true;
                }
                assertTrue("非法动作(9)应被拒绝", invalidAction);
            } finally {
                try {
                    client.stopWatchdog();
                } catch (Throwable ignore) {
                }
            }

            // 传感器趋势采样：从真实传感器读数记录采样点
            IpmiSensorTrend trend = new IpmiSensorTrend();
            List<Sensor> sensors = client.sensors();
            long now = System.currentTimeMillis();
            int recorded = 0;
            for (Sensor sensor : sensors) {
                if (sensor.reading().isPresent()) {
                    trend.record(sensor.number(), sensor.reading().getAsDouble(), now);
                    recorded++;
                    assertEquals(1, trend.size(sensor.number()));
                    assertEquals(sensor.reading().getAsDouble(),
                            trend.samples(sensor.number()).get(0).getValue(), 0.001);
                }
            }
            assertTrue("应至少记录一个带数值读数的传感器采样", recorded > 0);
        } finally {
            client.close();
        }
    }

    /**
     * LAN 配置与用户只读查询、DCMI 降级（模拟器 0xC1 返回 null/空）与局域网发现探测。
     *
     * @throws Throwable 异常
     */
    @Test
    public void lanUsersDcmiAndDiscovery() throws Throwable {
        ShellIpmiClient client = new ShellIpmiClient(newShellConnect());
        try {
            client.start(5000);
            assertTrue("客户端应连接成功", client.isConnected());

            // LAN 配置（只读）
            IpmiLanConfig lan = client.lanConfig();
            if (isLocalSimulatorHost()) {
                assertNotNull("模拟器应返回 LAN 配置", lan);
                assertTrue("模拟器应返回可用通道信息", lan.isChannelInfoAvailable());
                assertEquals("通道号应为 1", 1, lan.getChannel());
                assertEquals("802.3 LAN", lan.getMediumName());
                assertEquals("IPMB-1.0", lan.getProtocolName());
            } else if (lan != null && lan.isChannelInfoAvailable()) {
                assertFalse("通道介质名称不应为空", lan.getMediumName().isBlank());
                assertFalse("通道协议名称不应为空", lan.getProtocolName().isBlank());
            }

            // 用户列表
            List<IpmiUserAccount> users = client.users();
            assertFalse("应至少读取到一个 BMC 用户", users.isEmpty());
            boolean hasAdmin = false;
            for (IpmiUserAccount account : users) {
                assertTrue("用户 ID 应为正数", account.getUserId() > 0);
                assertNotNull("用户名不应为 null", account.getName());
                if ("ADMIN".equalsIgnoreCase(account.getName())) {
                    hasAdmin = true;
                }
            }
            if (isLocalSimulatorHost()) {
                assertTrue("模拟器应包含 ADMIN 用户", hasAdmin);
            }
            List<IpmiUserRow> rows = IpmiUserRow.from(users);
            assertEquals("用户行数应与账号数一致", users.size(), rows.size());
            assertFalse("用户行不应为空", rows.isEmpty());
            assertNotNull("用户行权限文本不应为空", rows.get(0).getPrivilege());

            // DCMI：模拟器返回 0xC1 应降级为 null/空列表；真机支持时校验基本结构
            IpmiDcmiCapabilities capabilities = client.dcmiCapabilities();
            if (isLocalSimulatorHost()) {
                assertNull("模拟器未实现 DCMI 应返回 null", capabilities);
                assertNull("模拟器未实现 DCMI 功耗应返回 null", client.dcmiPowerReading());
                assertTrue("模拟器未实现 DCMI 温度应返回空列表",
                        client.dcmiTemperatureReadings(0x40).isEmpty());
            } else if (capabilities != null) {
                assertFalse("DCMI 版本文本不应为空", capabilities.getVersionText().isBlank());
                IpmiDcmiPowerReading power = client.dcmiPowerReading();
                if (power != null) {
                    assertTrue("当前功耗不应为负数", power.getCurrentPower() >= 0);
                }
                assertNotNull("DCMI 温度列表不应为 null", client.dcmiTemperatureReadings(0x40));
            }

            // 局域网发现：以当前端点所在主机为扫描目标，应能发现支持 IPMI 2.0 的 BMC
            List<IpmiDiscoveredDevice> devices = IpmiLanDiscovery.discover(host(), port(), 1200);
            if (isLocalSimulatorHost()) {
                assertEquals("本机模拟器应被发现", 1, devices.size());
                IpmiDiscoveredDevice device = devices.get(0);
                assertNotNull("设备主机地址不应为 null", device.getHost());
                assertEquals("设备端口应与探测端口一致", port(), device.getPort());
                assertEquals("设备通道号应为 1", 1, device.getChannel());
                assertTrue("模拟器应宣告 IPMI 2.0", device.isIpmiV20());
                assertFalse("认证方式不应为空", device.getAuthText().isBlank());
                assertFalse("认证方式不应为占位符", "-".equals(device.getAuthText()));
                assertTrue("探测耗时应为非负数", device.getElapsedMs() >= 0);
                assertEquals("IPMI 2.0", device.getVersionText());
            } else {
                assertNotNull("发现结果列表不应为 null", devices);
            }
        } finally {
            client.close();
        }
    }

    /**
     * 多主机批量服务：对当前端点执行批量刷新与开机，校验结果模型与摘要；
     * 空连接直接返回失败结果而不抛异常。
     *
     * @throws Throwable 异常
     */
    @Test
    public void batchRefreshAndPower() throws Throwable {
        ShellConnect connect = newShellConnect();
        IpmiBatchResult refresh = IpmiBatchService.execute(connect, IpmiBatchAction.REFRESH_STATUS, 5000);
        assertTrue("批量刷新状态应成功: " + refresh.getMessage(), refresh.isSuccess());
        assertEquals("结果名称应为连接名称", connect.getName(), refresh.getName());
        assertNull("连接 ID 未设置时应为 null", refresh.getConnectId());
        assertEquals(IpmiBatchAction.REFRESH_STATUS, refresh.getAction());
        assertTrue("刷新摘要应包含 power=，实际: " + refresh.getMessage(),
                refresh.getMessage().contains("power="));
        assertTrue("刷新摘要应包含 sensors=，实际: " + refresh.getMessage(),
                refresh.getMessage().contains("sensors="));
        assertTrue("刷新摘要应包含 abnormal=，实际: " + refresh.getMessage(),
                refresh.getMessage().contains("abnormal="));
        assertTrue("刷新摘要应包含 firmware=，实际: " + refresh.getMessage(),
                refresh.getMessage().contains("firmware="));
        assertTrue("批量刷新耗时应为非负数", refresh.getElapsedMs() >= 0);

        IpmiBatchResult powerOn = IpmiBatchService.execute(connect, IpmiBatchAction.POWER_ON, 5000);
        assertTrue("批量开机应成功: " + powerOn.getMessage(), powerOn.isSuccess());
        assertEquals("PowerUp", powerOn.getMessage());
        assertEquals(IpmiBatchAction.POWER_ON, powerOn.getAction());

        IpmiBatchResult failed = IpmiBatchService.execute(null, IpmiBatchAction.POWER_ON, 100);
        assertFalse("空连接应返回失败结果", failed.isSuccess());
        assertNotNull("失败结果消息不应为空", failed.getMessage());
    }

    private static boolean isLocalSimulatorHost() {
        String h = host();
        return "127.0.0.1".equals(h) || "localhost".equalsIgnoreCase(h) || "::1".equals(h);
    }

    /**
     * 通过 IPMI 原始命令恢复模拟器预置的两条 SEL 事件（与 docker/ipmi/sel_seed.sh 一致）。
     *
     * @param client 客户端
     */
    private static void seedSimulatorSel(ShellIpmiClient client) {
        // 2026-12-17 14:20:00 UTC MBTemp 超过上限临界阈值
        client.setSelTime(Instant.ofEpochSecond(1797517200L));
        client.raw(0x0A, 0x44, 0x00, 0x00, 0x02, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x00, 0x04, 0x01, 0x01, 0x01, 0x09, 0x9A, 0x90);
        // 2026-12-17 14:21:30 UTC mm1pres 实体存在断言
        client.setSelTime(Instant.ofEpochSecond(1797517290L));
        client.raw(0x0A, 0x44, 0x00, 0x00, 0x02, 0x00, 0x00, 0x00, 0x00,
                0x20, 0x00, 0x04, 0x25, 0x02, 0x6F, 0x00, 0xFF, 0xFF);
        client.syncSelTime();
    }

    /**
     * 构造 IPMI 连接配置。
     *
     * @return 连接配置
     */
    private static ShellConnect newShellConnect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("ipmi-test");
        connect.setType("ipmi");
        connect.setHost(host() + ":" + port());
        connect.setUser(user());
        connect.setPassword(password());
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        return connect;
    }

    /**
     * 计算 SEL 事件集合签名：ipmi_sim 重启后自动记录 ID 会重新从 1 计数（可能与旧事件 ID 重复），
     * 因此用「ID + 描述 + 时间戳」整体标识事件，而不是只比较 ID 大小。
     *
     * @param entries SEL 列表
     * @return 事件签名集合
     */
    private static Set<String> selSignatures(List<SelEntry> entries) {
        Set<String> signatures = new HashSet<>();
        if (entries != null) {
            for (SelEntry entry : entries) {
                if (entry != null) {
                    signatures.add(selSignature(entry));
                }
            }
        }
        return signatures;
    }

    /**
     * 单条 SEL 事件签名
     *
     * @param entry SEL 事件
     * @return 签名
     */
    private static String selSignature(SelEntry entry) {
        long timestamp = -1L;
        if (entry.timestamp() != null) {
            timestamp = entry.timestamp().map(Instant::getEpochSecond).orElse(-1L);
        }
        return entry.id() + "|" + entry.description() + "|" + timestamp;
    }

    /**
     * 轮询等待基线之外且描述包含关键字的新 SEL 事件（模拟器 chassis 脚本异步写日志）。
     *
     * <p>不按记录 ID 大小比较：{@code ipmi_sim} 重启后自动记录 ID 会重新从 1 开始，
     * 新事件 ID 可能小于重启前的旧事件最大 ID。</p>
     *
     * @param client    IPMI 客户端
     * @param baseline  操作前 SEL 事件签名集合
     * @param keyword   事件描述关键字（小写匹配）
     * @param timeoutMs 超时毫秒
     * @return 新事件，超时或异常返回 null
     */
    private static SelEntry waitNewSelEvent(IpmiClient client, Set<String> baseline, String keyword, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        do {
            try {
                for (SelEntry entry : client.sel().execute()) {
                    if (entry != null && !baseline.contains(selSignature(entry))) {
                        String description = entry.description();
                        if (description != null && description.toLowerCase().contains(keyword)) {
                            return entry;
                        }
                    }
                }
            } catch (Throwable ignore) {
            }
            try {
                Thread.sleep(150L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return null;
            }
        } while (System.currentTimeMillis() < deadline);
        return null;
    }

    /**
     * 轮询等待电源状态到达期望值。
     *
     * @param client     IPMI 客户端
     * @param expected   期望电源状态
     * @param timeoutMs  超时毫秒
     * @return 到达期望状态返回 true
     */
    private static boolean waitPowerState(IpmiClient client, boolean expected, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        do {
            try {
                if (client.chassisStatus().powerOn() == expected) {
                    return true;
                }
            } catch (Throwable ignore) {
            }
            try {
                Thread.sleep(150L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return false;
            }
        } while (System.currentTimeMillis() < deadline);
        return false;
    }

    /**
     * 统计子串出现次数。
     */
    private static int countOccurrences(String text, String sub) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(sub, index)) >= 0) {
            count++;
            index += sub.length();
        }
        return count;
    }

    /**
     * 轮询读取 SOL 输出直到期望子串出现指定次数或超时。
     */
    private static String readUntilCount(InputStream input, String expected, int count, long timeoutMs) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[256];
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            int available = input.available();
            if (available > 0) {
                int read = input.read(buffer, 0, Math.min(buffer.length, available));
                if (read < 0) {
                    break;
                }
                out.write(buffer, 0, read);
                String text = out.toString(StandardCharsets.ISO_8859_1);
                if (countOccurrences(text, expected) >= count) {
                    return text;
                }
            } else {
                Thread.sleep(20L);
            }
        }
        return out.toString(StandardCharsets.ISO_8859_1);
    }

    /**
     * 轮询读取 SOL 输出直到出现期望内容或超时。
     */
    private static String readUntil(InputStream input, String expected, long timeoutMs) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[256];
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            int available = input.available();
            if (available > 0) {
                int read = input.read(buffer, 0, Math.min(buffer.length, available));
                if (read < 0) {
                    break;
                }
                out.write(buffer, 0, read);
                String text = out.toString(StandardCharsets.ISO_8859_1);
                if (text.contains(expected)) {
                    return text;
                }
            } else {
                Thread.sleep(20L);
            }
        }
        return out.toString(StandardCharsets.ISO_8859_1);
    }
}
