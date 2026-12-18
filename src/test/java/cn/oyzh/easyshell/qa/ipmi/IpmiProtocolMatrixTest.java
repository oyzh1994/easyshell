package cn.oyzh.easyshell.qa.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.ipmi.IpmiBatchAction;
import cn.oyzh.easyshell.ipmi.IpmiBatchResult;
import cn.oyzh.easyshell.ipmi.IpmiBatchService;
import cn.oyzh.easyshell.ipmi.IpmiDcmiCapabilities;
import cn.oyzh.easyshell.ipmi.IpmiDcmiPowerReading;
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
import cn.oyzh.easyshell.ipmi.IpmiWatchdog;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiFormatter;
import cn.oyzh.easyshell.ipmi.ShellIpmiOptions;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import org.junit.AfterClass;
import org.junit.Test;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.IpmiAuthenticationException;
import org.metricshub.ipmi.client.IpmiClient;
import org.metricshub.ipmi.client.IpmiClientException;
import org.metricshub.ipmi.client.IpmiConnectionException;
import org.metricshub.ipmi.client.IpmiTimeoutException;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * IPMI 协议真服务矩阵：经外置模块客户端 {@link ShellIpmiClient} 覆盖 OpenIPMI
 * {@code ipmi_sim} 模拟 BMC（{@code docker/ipmi}），记录「场景 × 协议」覆盖情况。
 *
 * <p>端点默认取 {@link QaDefaults#endpoint(String)} 的 {@code IPMI} 项
 * （{@code 127.0.0.1:623/UDP}，{@code ADMIN/ADMIN}），支持 {@code -Dipmi.host} /
 * {@code -Dipmi.port} / {@code -Dipmi.user} / {@code -Dipmi.password} 覆盖。
 * UDP 无法像 TCP 那样探测连通性：会话建立阶段抛出连接/超时异常时对全部场景显式记录
 * SKIP（明细含端点与原因），认证失败等其它错误按 FAIL 记录。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class IpmiProtocolMatrixTest {

    /**
     * 协议标识
     */
    private static final String ID = "ipmi";

    /**
     * 场景列表
     */
    private static final String[] SCENARIOS = {
            "conn-metadata", "chassis-status", "chassis-power-identify", "sensors", "fru", "sel",
            "maintenance-query", "boot-option-roundtrip",
            "advanced-options", "watchdog-roundtrip", "bmc-maintenance", "diagnosis-classify",
            "lan-users-readonly", "dcmi-fallback", "discovery-rmcp", "batch-refresh", "batch-power-on",
            "raw-get-device-id", "raw-error-completion", "sol-open-write-echo",
            "auth-fail", "unreachable-fail", "close-session"
    };

    /**
     * 覆盖矩阵
     */
    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    /**
     * 汇总矩阵并断言无失败
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("IPMI protocol QA coverage matrix"));
        assertFalse("IPMI 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * IPMI 协议场景矩阵
     *
     * @throws Exception 异常
     */
    @Test
    public void ipmiProtocolMatrix() throws Exception {
        QaDefaults.Endpoint ep = QaDefaults.endpoint("IPMI");
        String host = System.getProperty("ipmi.host", ep.host());
        int port = Integer.parseInt(System.getProperty("ipmi.port", String.valueOf(ep.port())));
        String user = System.getProperty("ipmi.user", ep.user());
        String password = System.getProperty("ipmi.password", ep.password());
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-ipmi");
        connect.setType(ID);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);

        ShellIpmiClient client = new ShellIpmiClient(connect);
        try {
            try {
                client.start(5000);
                if (!client.isConnected()) {
                    throw new IllegalStateException("start 完成但客户端未处于连接状态");
                }
                MATRIX.record("connect", ID, CoverageMatrix.Status.PASS, host + ":" + port);
            } catch (Throwable ex) {
                if (isEndpointUnavailable(ex)) {
                    skipAll("IPMI 端点不可达 " + host + ":" + port + ": " + ex);
                    return;
                }
                MATRIX.record("connect", ID, CoverageMatrix.Status.FAIL, "start -> " + ex);
                throw new AssertionError("IPMI 连接失败: " + ex, ex);
            }

            ScenarioAssert.checkThrows(ID, MATRIX, "conn-metadata", "isConnected/deviceId/formatDevice", () -> {
                ScenarioAssert.isTrue(client.isConnected(), "应处于已连接状态");
                DeviceId deviceId = client.deviceId();
                ScenarioAssert.isTrue(deviceId != null, "deviceId 不应为 null");
                ScenarioAssert.isTrue(deviceId.ipmiVersion() != null, "IPMI 版本不应为 null");
                String text = ShellIpmiFormatter.formatDevice(deviceId);
                ScenarioAssert.isTrue(text.contains("Device ID"), "设备信息应含 Device ID 标题: " + text);
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "chassis-status", "chassisStatus/formatChassis", () -> {
                ChassisStatus status = client.chassisStatus();
                ScenarioAssert.isTrue(status != null, "chassisStatus 不应为 null");
                String text = ShellIpmiFormatter.formatChassis(status);
                ScenarioAssert.isTrue(text.contains("Power On"), "机箱状态应含 Power On: " + text);
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "chassis-power-identify", "chassisControl/chassisIdentify", () -> {
                boolean initialPowerOn = client.chassisStatus().powerOn();
                try {
                    client.chassisControl(PowerCommand.PowerDown);
                    ScenarioAssert.isTrue(waitPowerState(client, false, 3000L), "PowerDown 后应关机");
                    client.chassisControl(PowerCommand.PowerUp);
                    ScenarioAssert.isTrue(waitPowerState(client, true, 3000L), "PowerUp 后应开机");
                    client.chassisIdentify(255);
                    client.chassisIdentify(0);
                    ScenarioAssert.isTrue(client.chassisStatus().powerOn(), "识别灯命令后应保持开机");
                } finally {
                    try {
                        client.chassisControl(initialPowerOn ? PowerCommand.PowerUp : PowerCommand.PowerDown);
                        waitPowerState(client, initialPowerOn, 3000L);
                    } catch (Throwable ignore) {
                    }
                }
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "sensors", "sensors/formatSensors", () -> {
                List<Sensor> sensors = client.sensors();
                ScenarioAssert.isTrue(sensors != null && !sensors.isEmpty(), "传感器列表不应为空");
                Sensor mbTemp = sensors.stream()
                        .filter(sensor -> "MBTemp".equalsIgnoreCase(sensor.name()))
                        .findFirst().orElse(null);
                ScenarioAssert.isTrue(mbTemp != null, "应含模拟传感器 MBTemp: " + sensors);
                ScenarioAssert.isTrue(mbTemp.reading().isPresent(), "MBTemp 应有模拟读数");
                ScenarioAssert.isTrue(Math.abs(mbTemp.reading().getAsDouble() - 96.0) < 0.01,
                        "MBTemp 读数应为 96.0，实际 " + mbTemp.reading().getAsDouble());
                ScenarioAssert.isTrue(ShellIpmiFormatter.formatSensors(sensors).contains("MBTemp"),
                        "传感器格式化结果应含 MBTemp");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "fru", "frus/formatFrus", () -> {
                List<Fru> frus = client.frus();
                ScenarioAssert.isTrue(frus != null && !frus.isEmpty(),
                        "FRU 列表不应为空（模拟器已预置系统板 FRU）");
                String formatted = ShellIpmiFormatter.formatFrus(frus);
                ScenarioAssert.isTrue(formatted != null && formatted.contains("EasyShell IPMI Sim Board"),
                        "FRU 格式化应含系统板信息，实际 " + formatted);
                ScenarioAssert.isTrue(formatted.contains("ESIM-PROD-0001"),
                        "FRU 格式化应含序列号，实际 " + formatted);
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "sel", "sel/formatSel", () -> {
                List<SelEntry> sel = client.sel();
                ScenarioAssert.isTrue(sel != null && sel.size() >= 2,
                        "SEL 列表应至少含 2 条预置事件，实际 " + (sel == null ? "null" : sel.size()));
                String formatted = ShellIpmiFormatter.formatSel(sel);
                ScenarioAssert.isTrue(formatted != null && formatted.contains("Upper Critical Going High"),
                        "SEL 格式化应含温度临界事件，实际 " + formatted);
                ScenarioAssert.isTrue(formatted.contains("Device Present"),
                        "SEL 格式化应含设备在位事件，实际 " + formatted);
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "maintenance-query",
                    "poh/restartCause/selTime/bootSetting 查询降级与读取", () -> {
                        IpmiPohInfo poh = client.poh();
                        if (poh != null) {
                            ScenarioAssert.isTrue(poh.totalMinutes() >= 0, "开机时长不应为负");
                        }
                        String cause = client.restartCause();
                        if (cause != null) {
                            ScenarioAssert.isTrue(!cause.isBlank(), "重启原因文本不应为空");
                        }
                        Instant selTime = client.selTime();
                        ScenarioAssert.isTrue(selTime != null, "SEL 时间不应为 null");
                        long skew = Math.abs(Duration.between(selTime, Instant.now()).getSeconds());
                        ScenarioAssert.isTrue(skew < 120, "SEL 时间应与本机时间接近，偏差 " + skew + "s");
                        ScenarioAssert.isTrue(client.bootSetting() != null, "启动选项不应为 null");
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "boot-option-roundtrip",
                    "setBootDevice(0x00/0x08 参数 5)/bootSetting 往返", () -> {
                        IpmiBootSetting original = client.bootSetting();
                        ScenarioAssert.isTrue(original != null, "应读取到原始启动选项");
                        try {
                            client.setBootDevice(IpmiBootDevice.PXE, false);
                            ScenarioAssert.equals(IpmiBootDevice.PXE, client.bootSetting().getDevice(),
                                    "设置 PXE 后应可回读");
                            client.setBootDevice(IpmiBootDevice.CDROM, false);
                            ScenarioAssert.equals(IpmiBootDevice.CDROM, client.bootSetting().getDevice(),
                                    "设置 CDROM 后应可回读");
                        } finally {
                            client.setBootDevice(original.getDevice(), original.isPersistent());
                        }
                        ScenarioAssert.equals(original.getDevice(), client.bootSetting().getDevice(),
                                "恢复原启动设备后应一致");
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "advanced-options",
                    "ShellIpmiOptions.extras -> 套件/特权/重试/超时连接", () -> {
                        ShellConnect probe = new ShellConnect();
                        probe.setName("qa-ipmi-options");
                        probe.setType(ID);
                        probe.setHost(host + ":" + port);
                        probe.setUser(user);
                        probe.setPassword(password);
                        probe.setCharset("UTF-8");
                        probe.setConnectTimeOut(5);
                        probe.setExecuteTimeOut(5);
                        boolean local = isLocalHost(host);
                        int suite = local ? 2 : 3;
                        PrivilegeLevel privilege = local ? PrivilegeLevel.Operator : PrivilegeLevel.Administrator;
                        ShellIpmiOptions.apply(probe, suite, privilege, 1, 1200);
                        ScenarioAssert.equals(suite, ShellIpmiOptions.getCipherSuite(probe),
                                "extras 应回读加密套件");
                        ScenarioAssert.equals(privilege.name(), ShellIpmiOptions.getPrivilege(probe).name(),
                                "extras 应回读特权级别");
                        ScenarioAssert.equals(1, ShellIpmiOptions.getRetries(probe), "extras 应回读重试次数");
                        ScenarioAssert.equals(1200, ShellIpmiOptions.getMessageTimeout(probe),
                                "extras 应回读消息超时");
                        ShellIpmiClient probeClient = new ShellIpmiClient(probe);
                        try {
                            probeClient.start(5000);
                            ScenarioAssert.isTrue(probeClient.isConnected(), "按 extras 高级选项应可连接");
                            ScenarioAssert.isTrue(probeClient.deviceId() != null,
                                    "高级选项连接应可读取设备信息");
                        } finally {
                            probeClient.close();
                        }
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "watchdog-roundtrip",
                    "Get/Set/Reset/Stop Watchdog Timer (0x06/0x25/0x24/0x22)", () -> {
                        IpmiWatchdog initial = client.watchdog();
                        ScenarioAssert.isTrue(initial != null, "Get Watchdog Timer 应可用");
                        try {
                            client.setWatchdog(IpmiWatchdog.USE_SMS_OS, IpmiWatchdog.ACTION_NONE, 25.0);
                            IpmiWatchdog running = client.watchdog();
                            ScenarioAssert.isTrue(running != null && running.isRunning(), "设置后看门狗应运行");
                            ScenarioAssert.equals(IpmiWatchdog.USE_SMS_OS, running.getTimerUse(),
                                    "用途应为 SMS/OS");
                            ScenarioAssert.equals(IpmiWatchdog.ACTION_NONE, running.getTimeoutAction(),
                                    "动作应为无动作");
                            ScenarioAssert.isTrue(Math.abs(running.getInitialCountdownSeconds() - 25.0) < 0.11,
                                    "初始倒计时应为 25 秒，实际 " + running.getInitialCountdownSeconds());
                            ScenarioAssert.isTrue(running.getPresentCountdownSeconds() > 0,
                                    "运行中当前倒计时应大于 0");
                            client.resetWatchdog();
                            IpmiWatchdog reset = client.watchdog();
                            ScenarioAssert.isTrue(reset != null && reset.isRunning(), "重置倒计时后应保持运行");
                        } finally {
                            client.stopWatchdog();
                        }
                        IpmiWatchdog stopped = client.watchdog();
                        ScenarioAssert.isTrue(stopped != null && !stopped.isRunning(), "停止后看门狗应停止");
                        ScenarioAssert.isTrue(stopped.getInitialCountdownSeconds() == 0.0,
                                "停止后初始倒数应为 0");
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "bmc-maintenance",
                    "selfTest/coldReset/warmReset 不支持时优雅降级", () -> {
                        IpmiSelfTestResult result = client.selfTest();
                        if (result != null) {
                            ScenarioAssert.isTrue(result.getResult() >= 0x55 && result.getResult() <= 0x58,
                                    "自检结果码应合法: 0x" + Integer.toHexString(result.getResult()));
                        } else if (isLocalHost(host)) {
                            boolean coldRejected = false;
                            try {
                                client.coldReset();
                            } catch (UnsupportedOperationException ex) {
                                coldRejected = true;
                            }
                            ScenarioAssert.isTrue(coldRejected,
                                    "不支持时冷复位应抛出 UnsupportedOperationException");
                            boolean warmRejected = false;
                            try {
                                client.warmReset();
                            } catch (UnsupportedOperationException ex) {
                                warmRejected = true;
                            }
                            ScenarioAssert.isTrue(warmRejected,
                                    "不支持时热复位应抛出 UnsupportedOperationException");
                        }
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "diagnosis-classify",
                    "IpmiDiagnosis 认证/套件/超时/不可达分类", () -> {
                        ScenarioAssert.equals(IpmiDiagnosis.Category.AUTHENTICATION_FAILED,
                                IpmiDiagnosis.diagnose(new IpmiAuthenticationException(
                                        "The BMC refused the login: wrong password or BMC key",
                                        new Exception("Authentication check failed"))),
                                "认证异常应归类认证失败");
                        ScenarioAssert.equals(IpmiDiagnosis.Category.CIPHER_SUITE_MISMATCH,
                                IpmiDiagnosis.diagnose(new IpmiClientException(
                                        "The BMC lists no cipher suite and refused each of [3]")),
                                "套件协商异常应归类加密套件不匹配");
                        ScenarioAssert.equals(IpmiDiagnosis.Category.TIMEOUT,
                                IpmiDiagnosis.diagnose(new IpmiTimeoutException(
                                        "The IPMI connection did not complete within PT2S")),
                                "超时异常应归类超时");
                        ScenarioAssert.equals(IpmiDiagnosis.Category.PORT_UNREACHABLE,
                                IpmiDiagnosis.diagnose(new IpmiConnectionException(
                                        "No reply from host:623 to the session setup",
                                        new Exception("Message timed out"))),
                                "连接异常应归类端口不可达");
                        ShellConnect bad = new ShellConnect();
                        bad.setName("qa-ipmi-diag");
                        bad.setType(ID);
                        bad.setHost(host + ":" + port);
                        bad.setUser(user);
                        bad.setPassword(password + "-wrong");
                        bad.setCharset("UTF-8");
                        bad.setConnectTimeOut(5);
                        bad.setExecuteTimeOut(5);
                        ShellIpmiClient badClient = new ShellIpmiClient(bad);
                        Throwable error = null;
                        try {
                            badClient.start(5000);
                        } catch (Throwable ex) {
                            error = ex;
                        } finally {
                            badClient.close();
                        }
                        ScenarioAssert.isTrue(error != null, "错误密码应连接失败");
                        ScenarioAssert.equals(IpmiDiagnosis.Category.AUTHENTICATION_FAILED,
                                IpmiDiagnosis.diagnose(error), "错误密码连接失败应归类认证失败");
                        ScenarioAssert.isTrue(!IpmiDiagnosis.advice(error).isBlank(), "诊断建议不应为空");
                    });

            ScenarioAssert.checkThrows(ID, MATRIX, "raw-get-device-id", "raw(0x06,0x01)/formatRaw", () -> {
                RawResponse response = client.raw(0x06, 0x01);
                ScenarioAssert.equals(0, response.rawCompletionCode(), "Get Device ID 完成码应为 0");
                ScenarioAssert.isTrue(response.data() != null && response.data().length >= 11,
                        "Get Device ID 返回数据应至少 11 字节，实际 "
                                + (response.data() == null ? 0 : response.data().length));
                ScenarioAssert.isTrue(ShellIpmiFormatter.formatRaw(response).contains("Completion Code"),
                        "原始响应格式化应含 Completion Code");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "raw-error-completion", "raw(0x04,0x2d) 缺参应得非 0 完成码", () -> {
                RawResponse response = client.raw(0x04, 0x2d);
                ScenarioAssert.isTrue(response.rawCompletionCode() != 0,
                        "缺参 Get Sensor Reading 应返回非 0 完成码，实际 0x"
                                + String.format("%02X", response.rawCompletionCode()));
                ScenarioAssert.isTrue(ShellIpmiFormatter.formatRaw(response).contains("Completion Code"),
                        "错误完成码格式化应含 Completion Code");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "sol-open-write-echo", "SOL 写入并执行 shell 命令", () -> {
                ScenarioAssert.isTrue(client.isSolAvailable(), "SOL 控制台应可用"
                        + (client.getSolError() == null ? "" : "，打开错误: " + client.getSolError()));
                String token = "ipmi-qa-" + Long.toString(System.nanoTime(), 36);
                // ipmi_sim 1.0.13 在 SOL 停用后不重置重复包检测状态（last_acked_packet），
                // 新会话首包序号固定为 1，可能与上次会话末包序号相同而被当重复包丢弃；
                // 先写一个预热字节推进序号，再写入断言标记。
                client.write("\r\n");
                // SOL 对端是交互式 shell（docker/ipmi/entrypoint.sh）：发送 echo 命令并等待
                // 输入回显与命令输出两处都出现 token。
                client.write("echo " + token + "\r\n");
                InputStream input = client.getSolInputStream();
                ScenarioAssert.isTrue(input != null, "SOL 输入流不应为 null");
                String echo = readUntil(input, token, 5000L);
                ScenarioAssert.isTrue(echo.contains("echo " + token), "SOL 应回显输入命令，实际: " + echo);
                String output = readUntilCount(input, token, 2, 5000L);
                ScenarioAssert.isTrue(countOccurrences(echo + output, token) >= 2,
                        "SOL 对应执行 echo 命令并输出 token，实际: " + echo + output);
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "lan-users-readonly", "LAN 配置与用户只读查询", () -> {
                IpmiLanConfig lan = client.lanConfig();
                ScenarioAssert.isTrue(lan != null, "lanConfig 不应为 null");
                ScenarioAssert.isTrue(lan.getChannel() >= 1, "通道号应合法");
                ScenarioAssert.isTrue(lan.isChannelInfoAvailable(), "通道信息应可用");
                ScenarioAssert.equals("802.3 LAN", lan.getMediumName(), "模拟器通道介质应为 802.3 LAN");
                ScenarioAssert.equals("IPMB-1.0", lan.getProtocolName(), "模拟器通道协议应为 IPMB-1.0");
                List<IpmiUserAccount> users = client.users();
                ScenarioAssert.isTrue(users != null && !users.isEmpty(), "应读取到至少一个 BMC 用户");
                boolean hasAdmin = users.stream()
                        .anyMatch(account -> "ADMIN".equalsIgnoreCase(account.getName()));
                ScenarioAssert.isTrue(hasAdmin, "用户列表应包含 ADMIN");
                List<IpmiUserRow> rows = IpmiUserRow.from(users);
                ScenarioAssert.equals(users.size(), rows.size(), "用户行数应与账号数一致");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "dcmi-fallback", "DCMI 不支持时优雅降级", () -> {
                IpmiDcmiCapabilities capabilities = client.dcmiCapabilities();
                if (capabilities == null) {
                    ScenarioAssert.isTrue(client.dcmiPowerReading() == null,
                            "无 DCMI 能力时功耗读数应为 null");
                    ScenarioAssert.isTrue(client.dcmiTemperatureReadings(0x40).isEmpty(),
                            "无 DCMI 温度应为空列表");
                } else {
                    ScenarioAssert.isTrue(!capabilities.getVersionText().isBlank(),
                            "DCMI 版本文本不应为空");
                    IpmiDcmiPowerReading reading = client.dcmiPowerReading();
                    if (reading != null) {
                        ScenarioAssert.isTrue(reading.getCurrentPower() >= 0, "功耗不应为负数");
                    }
                }
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "discovery-rmcp", "RMCP 认证能力探测发现设备", () -> {
                List<IpmiDiscoveredDevice> devices = IpmiLanDiscovery.discover(host, port, 1000);
                ScenarioAssert.isTrue(devices != null && devices.size() == 1,
                        "本机应恰好发现 1 台 IPMI 设备，实际 " + (devices == null ? "null" : devices.size()));
                IpmiDiscoveredDevice device = devices.get(0);
                ScenarioAssert.equals(port, device.getPort(), "发现端口应一致");
                ScenarioAssert.isTrue(device.getChannel() == 1, "发现通道应为 1");
                ScenarioAssert.isTrue(device.isIpmiV20(), "应宣告支持 IPMI 2.0");
                ScenarioAssert.isTrue(!device.getAuthText().isBlank() && !"-".equals(device.getAuthText()),
                        "认证方式应非空");
                ScenarioAssert.isTrue(device.getElapsedMs() >= 0, "探测耗时应为非负数");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "batch-refresh", "多主机批量刷新状态", () -> {
                IpmiBatchResult result = IpmiBatchService.execute(connect, IpmiBatchAction.REFRESH_STATUS, 5000);
                ScenarioAssert.isTrue(result.isSuccess(), "批量刷新应成功: " + result.getMessage());
                ScenarioAssert.isTrue(result.getMessage().contains("power="),
                        "摘要应包含 power=: " + result.getMessage());
                ScenarioAssert.isTrue(result.getMessage().contains("sensors="),
                        "摘要应包含 sensors=: " + result.getMessage());
                ScenarioAssert.isTrue(result.getMessage().contains("firmware="),
                        "摘要应包含 firmware=: " + result.getMessage());
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "batch-power-on", "多主机批量开机操作", () -> {
                IpmiBatchResult result = IpmiBatchService.execute(connect, IpmiBatchAction.POWER_ON, 5000);
                ScenarioAssert.isTrue(result.isSuccess(), "批量开机应成功: " + result.getMessage());
                ScenarioAssert.equals("PowerUp", result.getMessage(), "批量开机摘要应为 PowerUp");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "auth-fail", "错误密码应抛出 IpmiAuthenticationException", () -> {
                IpmiClient bad = IpmiClient.builder(host)
                        .port(port)
                        .credentials(user, (password + "-wrong").toCharArray())
                        .privilege(PrivilegeLevel.Administrator)
                        .cipherSuite(ShellIpmiClient.DEFAULT_CIPHER_SUITE)
                        .timeout(Duration.ofSeconds(5))
                        .messageTimeout(Duration.ofSeconds(2))
                        .retries(0)
                        .build();
                try {
                    boolean rejected = false;
                    try {
                        bad.deviceId();
                    } catch (IpmiAuthenticationException ex) {
                        rejected = true;
                    }
                    ScenarioAssert.isTrue(rejected, "错误密码应抛出 IpmiAuthenticationException");
                } finally {
                    bad.close();
                }
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "unreachable-fail", "不可达端口应快速失败", () -> {
                long begin = System.currentTimeMillis();
                IpmiClient bad = IpmiClient.builder("127.0.0.1")
                        .port(1)
                        .credentials(user, password.toCharArray())
                        .cipherSuite(ShellIpmiClient.DEFAULT_CIPHER_SUITE)
                        .timeout(Duration.ofMillis(1500))
                        .messageTimeout(Duration.ofMillis(500))
                        .retries(0)
                        .build();
                try {
                    boolean rejected = false;
                    try {
                        bad.deviceId();
                    } catch (IpmiClientException ex) {
                        rejected = true;
                    }
                    ScenarioAssert.isTrue(rejected, "不可达端口应抛出 IpmiClientException");
                } finally {
                    bad.close();
                }
                long elapsed = System.currentTimeMillis() - begin;
                ScenarioAssert.isTrue(elapsed < 10000, "不可达端点应快速失败，实际耗时 " + elapsed + "ms");
            });

            ScenarioAssert.checkThrows(ID, MATRIX, "close-session", "close 释放会话与状态", () -> {
                client.close();
                ScenarioAssert.isTrue(!client.isConnected(), "关闭后 isConnected 应为 false");
                ScenarioAssert.equals(ShellConnState.CLOSED, client.stateProperty().get(), "关闭后状态应为 CLOSED");
                ScenarioAssert.isTrue(!client.isSolAvailable(), "关闭后 SOL 应不可用");
                boolean rejected = false;
                try {
                    client.deviceId();
                } catch (IllegalStateException ex) {
                    rejected = true;
                }
                ScenarioAssert.isTrue(rejected, "关闭后查询应抛出 IllegalStateException");
            });
        } finally {
            client.close();
        }
    }

    /**
     * 判断主机是否为本机回环地址
     *
     * @param host 主机
     * @return 本机返回 true
     */
    private static boolean isLocalHost(String host) {
        return "127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host) || "::1".equals(host);
    }

    /**
     * 判断启动失败是否属于端点不可达（而非协议或认证缺陷）。
     *
     * @param error 启动异常
     * @return 端点不可达返回 true
     */
    private static boolean isEndpointUnavailable(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof IpmiAuthenticationException) {
                return false;
            }
            if (current instanceof IpmiConnectionException || current instanceof IpmiTimeoutException) {
                return true;
            }
        }
        return false;
    }

    /**
     * 对全部场景记录跳过。
     *
     * @param reason 跳过原因
     */
    private static void skipAll(String reason) {
        for (String scenario : SCENARIOS) {
            ScenarioAssert.skip(ID, MATRIX, scenario, "connection", reason);
        }
    }

    /**
     * 轮询等待电源状态到达期望值。
     *
     * @param client    IPMI 客户端
     * @param expected  期望电源状态
     * @param timeoutMs 超时毫秒
     * @return 到达期望状态返回 true
     */
    private static boolean waitPowerState(ShellIpmiClient client, boolean expected, long timeoutMs) {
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
     *
     * @param text 文本
     * @param sub  子串
     * @return 出现次数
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
     *
     * @param input     输入流
     * @param expected  期望文本
     * @param count     最少出现次数
     * @param timeoutMs 超时毫秒
     * @return 已读取文本
     * @throws Exception 异常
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
     *
     * @param input     输入流
     * @param expected  期望文本
     * @param timeoutMs 超时毫秒
     * @return 已读取文本
     * @throws Exception 异常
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
