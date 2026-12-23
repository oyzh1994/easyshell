package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTab;
import cn.oyzh.easyshell.wsl.ShellWslLLMTools;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.IpmiTimeoutException;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * IPMI LLM 工具测试。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellIpmiLLMToolsTest {

    /**
     * 校验 IPMI 工具名唯一且不与其它协议工具冲突
     */
    @Test
    public void toolNamesAreUniqueAndDoNotConflict() {
        Set<String> names = toolNames(ShellIpmiLLMTools.class);
        for (String expected : List.of(
                "ipmi_get_connection_info", "ipmi_get_device_id", "ipmi_get_chassis_status",
                "ipmi_list_sensors", "ipmi_list_fru", "ipmi_list_sel", "ipmi_get_boot_setting",
                "ipmi_get_watchdog", "ipmi_get_lan_config", "ipmi_list_users",
                "ipmi_get_dcmi_capabilities", "ipmi_get_dcmi_power_reading", "ipmi_get_dcmi_temperatures",
                "ipmi_get_poh", "ipmi_get_restart_cause", "ipmi_get_sel_time", "ipmi_self_test",
                "ipmi_chassis_control", "ipmi_set_boot_device", "ipmi_clear_sel", "ipmi_identify",
                "ipmi_cold_reset", "ipmi_warm_reset", "ipmi_set_watchdog", "ipmi_stop_watchdog",
                "ipmi_reset_watchdog", "ipmi_sync_sel_time", "ipmi_raw_command")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
        for (Class<?> type : List.of(ShellWslLLMTools.class, ShellSSHLLMTools.class, ShellLocalLLMTools.class)) {
            for (String name : toolNames(type)) {
                assertFalse("工具名冲突: " + name, names.contains(name));
            }
        }
    }

    /**
     * 校验 system 消息包含提示词、环境占位符替换结果且不泄露密码
     */
    @Test
    public void systemMessageContainsEnvironmentAndHidesPassword() {
        ShellConnect connect = connect();
        ShellIpmiOptions.apply(connect, 8, PrivilegeLevel.Operator, 5, 3500);
        FakeIpmiClient client = new FakeIpmiClient(connect);
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("IPMI 诊断与控制工具"));
            assertTrue(message.contains("ipmi_get_connection_info"));
            assertTrue(message.contains("ipmi_chassis_control"));
            assertTrue(message.contains("连接名称：bmc-test"));
            assertTrue(message.contains("192.0.2.10:623"));
            assertTrue(message.contains("登录用户：admin"));
            assertTrue(message.contains("特权级别：Operator"));
            assertTrue(message.contains("加密套件：8"));
            assertTrue(message.contains("重试次数：5"));
            assertTrue(message.contains("单条消息超时（毫秒）：3500"));
            assertTrue(message.contains("SOL 控制台可用：true"));
            assertTrue(message.contains("替我审批"));
            assertFalse("不得泄露密码", message.contains("s3cret"));
            for (String placeholder : List.of("{name}", "{type}", "{host}", "{port}", "{user}", "{state}",
                    "{cipherSuite}", "{privilege}", "{retries}", "{messageTimeoutMs}", "{solAvailable}")) {
                assertFalse("占位符未替换: " + placeholder, message.contains(placeholder));
            }
        }
    }

    /**
     * 校验 IPMI tab 实现 LLM 能力接口
     */
    @Test
    public void ipmiTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellIpmiTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellIpmiLLMTools.class));
    }

    /**
     * 校验客户端为空或未连接时返回明确提示
     */
    @Test
    public void unavailableClientReportsUnavailable() {
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            assertEquals("IPMI client is unavailable.", tools.getConnectionInfo());
            assertEquals("IPMI client is unavailable.", tools.getDeviceId());
            assertEquals("IPMI client is unavailable.", tools.chassisControl("power_on"));
            assertEquals("IPMI client is unavailable.", tools.rawCommand("06", "01", ""));
        }
        FakeIpmiClient client = new FakeIpmiClient(connect());
        client.connected = false;
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            assertEquals("IPMI connection is not active.", tools.getConnectionInfo());
            assertEquals("IPMI connection is not active.", tools.listSensors(null, 0));
        }
    }

    /**
     * 校验只读工具的格式化输出与不支持/空数据降级
     */
    @Test
    public void readOnlyToolsFormatFakeBmcData() {
        ShellConnect connect = connect();
        ShellIpmiOptions.apply(connect, 8, PrivilegeLevel.Operator, 5, 3500);
        FakeIpmiClient client = new FakeIpmiClient(connect);
        client.poh = new IpmiPohInfo(1, 127L * 60 + 36);
        client.restartCause = "Power button";
        client.selTime = Instant.parse("2026-12-23T10:15:30Z");
        client.bootSetting = new IpmiBootSetting(IpmiBootDevice.PXE, true, false);
        client.watchdog = IpmiWatchdog.parse(new byte[]{0x44, 0x13, 0x05, 0x00, 0x2C, 0x01, 0x0F, 0x00});
        client.lanConfig = IpmiLanConfig.parse(1,
                new byte[]{0x01, 0x04, 0x01, (byte) 0x81, (byte) 0xF2, 0x1B, 0x00},
                new byte[]{(byte) 192, (byte) 168, 1, 10},
                new byte[]{(byte) 255, (byte) 255, (byte) 255, 0},
                new byte[]{(byte) 192, (byte) 168, 1, 1},
                new byte[]{0x00, 0x11, 0x22, 0x33, 0x44, 0x55},
                new byte[]{0x20, 0x64});
        client.users = List.of(new IpmiUserAccount(2, "ADMIN", IpmiUserAccount.PRIVILEGE_ADMINISTRATOR,
                true, false, true));
        client.dcmiCapabilities = new IpmiDcmiCapabilities(0x0501, 0, 0x09, 0x01, 0, 0);
        client.dcmiPowerReading = new IpmiDcmiPowerReading(300, 16, 80, 32, 67108865L, 1000L, 0x40);
        client.dcmiTemperatures = List.of(new IpmiDcmiTemperature(0x41, 0, 65));
        client.selfTestResult = new IpmiSelfTestResult(0x55, 0x00);
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            String connection = tools.getConnectionInfo();
            assertTrue(connection.contains("state: CONNECTED"));
            assertTrue(connection.contains("name: bmc-test"));
            assertTrue(connection.contains("host: 192.0.2.10"));
            assertTrue(connection.contains("port: 623"));
            assertTrue(connection.contains("user: admin"));
            assertTrue(connection.contains("cipherSuite: 8"));
            assertTrue(connection.contains("privilege: Operator"));
            assertTrue(connection.contains("retries: 5"));
            assertTrue(connection.contains("messageTimeoutMs: 3500"));
            assertTrue(connection.contains("solAvailable: true"));
            assertFalse("不得泄露密码", connection.contains("s3cret"));

            assertTrue(tools.getDeviceId().contains("Device ID is unavailable"));
            assertTrue(tools.getChassisStatus().contains("Chassis status is unavailable"));

            String sensors = tools.listSensors(null, 0);
            assertTrue(sensors.contains("count: 0"));
            assertTrue(sensors.contains("No sensors found"));
            String frus = tools.listFru();
            assertTrue(frus.contains("count: 0"));
            assertTrue(frus.contains("No FRU records"));
            String sel = tools.listSel(null, null, 0);
            assertTrue(sel.contains("total: 0"));
            assertTrue(sel.contains("No SEL entries"));

            String poh = tools.getPoh();
            assertTrue(poh.contains("poh: 127h 36m"));
            assertTrue(poh.contains("totalMinutes: 7656"));
            assertTrue(poh.contains("count: 7656"));

            assertTrue(tools.getRestartCause().contains("lastRestartCause: Power button"));
            assertTrue(tools.getSelTime().contains("selTime: 2026-12-23T10:15:30Z"));
            assertTrue(tools.getSelTime().contains("epochSeconds: "
                    + Instant.parse("2026-12-23T10:15:30Z").getEpochSecond()));

            String boot = tools.getBootSetting();
            assertTrue(boot.contains("device: PXE"));
            assertTrue(boot.contains("persistent: true"));
            assertTrue(boot.contains("valid: false"));

            String watchdog = tools.getWatchdog();
            assertTrue(watchdog.contains("running: true"));
            assertTrue(watchdog.contains("timerUse: SMS/OS"));
            assertTrue(watchdog.contains("timeoutAction: Power cycle"));
            assertTrue(watchdog.contains("preTimeoutInterrupt: SMI"));
            assertTrue(watchdog.contains("preTimeoutIntervalSeconds: 5"));
            assertTrue(watchdog.contains("initialCountdownSeconds: 30.0"));
            assertTrue(watchdog.contains("presentCountdownSeconds: 1.5"));
            assertTrue(watchdog.contains("logging: true"));
            assertTrue(watchdog.contains("expirationFlags: 0x00"));

            String lan = tools.getLanConfig();
            assertTrue(lan.contains("medium: 802.3 LAN"));
            assertTrue(lan.contains("protocol: IPMB-1.0"));
            assertTrue(lan.contains("ipAddress: 192.168.1.10"));
            assertTrue(lan.contains("subnetMask: 255.255.255.0"));
            assertTrue(lan.contains("gateway: 192.168.1.1"));
            assertTrue(lan.contains("macAddress: 00:11:22:33:44:55"));
            assertTrue(lan.contains("vlanId: 100"));
            assertTrue(lan.contains("vlanPriority: 2"));

            String users = tools.listUsers();
            assertTrue(users.contains("count: 1"));
            assertTrue(users.contains("user #2 | name: ADMIN | privilege: Administrator "
                    + "| ipmiMessaging: true | linkAuth: false | callIn: true"));

            String capabilities = tools.getDcmiCapabilities();
            assertTrue(capabilities.contains("version: 1.5"));
            assertTrue(capabilities.contains("conformance: 0x0501"));
            assertTrue(capabilities.contains("mandatoryCapabilities: 0x09"));
            assertTrue(capabilities.contains("optionalCapabilities: 0x01"));
            assertTrue(capabilities.contains("powerManagementSupported: true"));
            assertTrue(capabilities.contains("temperatureSupported: true"));

            String power = tools.getDcmiPowerReading();
            assertTrue(power.contains("currentPowerW: 300"));
            assertTrue(power.contains("minimumPowerW: 16"));
            assertTrue(power.contains("maximumPowerW: 80"));
            assertTrue(power.contains("averagePowerW: 32"));
            assertTrue(power.contains("samplePeriodMs: 1000"));
            assertTrue(power.contains("state: 0x40"));
            assertTrue(power.contains("powerLimitActive: true"));

            String temperatures = tools.getDcmiTemperatures("0x41");
            assertTrue(temperatures.contains("entity: CPU | instance: 0 | temperature: 65 °C"));
            assertTrue(tools.getDcmiTemperatures("0").contains("temperature: 65 °C"));
            assertTrue(tools.getDcmiTemperatures("").contains("temperature: 65 °C"));
            assertTrue(tools.getDcmiTemperatures("xyz").contains("entityId must be"));

            String selfTest = tools.selfTest();
            assertTrue(selfTest.contains("result: passed"));
            assertTrue(selfTest.contains("resultCode: 0x55"));
            assertTrue(selfTest.contains("detail: 0x00"));
            assertTrue(selfTest.contains("problems: none"));
        }
    }

    /**
     * 校验控制工具的调用参数映射、校验与失败提示
     */
    @Test
    public void controlToolsMapArgumentsAndValidate() {
        FakeIpmiClient client = new FakeIpmiClient(connect());
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            assertTrue(tools.chassisControl("power_on").contains("power_on"));
            assertTrue(tools.chassisControl("soft_shutdown").contains("soft_shutdown"));
            assertTrue(tools.chassisControl("power_off").contains("power_off"));
            assertTrue(tools.chassisControl("power_cycle").contains("power_cycle"));
            assertTrue(tools.chassisControl("hard_reset").contains("hard_reset"));
            assertEquals(List.of(PowerCommand.PowerUp, PowerCommand.SoftShutdown, PowerCommand.PowerDown,
                    PowerCommand.PowerCycle, PowerCommand.HardReset), client.powerCommands);
            assertTrue(tools.chassisControl("reboot").contains("action must be"));
            assertEquals(5, client.powerCommands.size());

            assertTrue(tools.setBootDevice("pxe", true).contains("device=pxe, persistent=true"));
            assertEquals(IpmiBootDevice.PXE, client.bootDevice);
            assertTrue(client.bootPersistent);
            assertTrue(tools.setBootDevice("hdd", false).contains("device=hdd, persistent=false"));
            assertEquals(IpmiBootDevice.HDD, client.bootDevice);
            assertFalse(client.bootPersistent);
            assertTrue(tools.setBootDevice("floppy", true).contains("device must be"));

            assertTrue(tools.clearSel().contains("SEL cleared"));
            assertTrue(client.clearSelCalled);

            assertTrue(tools.identify(30).contains("30 seconds"));
            assertEquals(30, client.identifySeconds);
            assertTrue(tools.identify(0).contains("turned off"));
            assertEquals(0, client.identifySeconds);
            assertTrue(tools.identify(256).contains("between 0 and 255"));

            assertTrue(tools.coldReset().contains("cold reset command accepted"));
            assertTrue(tools.warmReset().contains("warm reset command accepted"));
            assertEquals(1, client.coldResets);
            assertEquals(1, client.warmResets);

            assertTrue(tools.setWatchdog("sms_os", "hard_reset", "nmi", 30, 120.0)
                    .contains("countdownSeconds=120.0"));
            assertArrayEquals(new int[]{IpmiWatchdog.USE_SMS_OS, IpmiWatchdog.ACTION_HARD_RESET, 30,
                    IpmiWatchdog.PRE_NMI}, client.watchdogIntArgs);
            assertEquals(120.0, client.watchdogCountdown, 0.001);
            assertTrue(tools.setWatchdog("bad", "none", "none", 0, 1.0).contains("use must be"));
            assertTrue(tools.setWatchdog("oem", "bad", "none", 0, 1.0).contains("action must be"));
            assertTrue(tools.setWatchdog("oem", "none", "bad", 0, 1.0).contains("preTimeoutInterrupt must be"));
            assertTrue(tools.setWatchdog("oem", "none", "none", 300, 1.0).contains("preTimeoutIntervalSeconds"));
            assertTrue(tools.setWatchdog("oem", "none", "none", 0, -1.0).contains("countdownSeconds"));
            assertTrue(tools.setWatchdog("oem", "none", "none", 0, 9999.0).contains("countdownSeconds"));

            assertTrue(tools.stopWatchdog().contains("stopped"));
            assertTrue(client.stopWatchdogCalled);
            assertTrue(tools.resetWatchdog().contains("reset"));
            assertTrue(client.resetWatchdogCalled);
            assertTrue(tools.syncSelTime().contains("synchronization completed"));
            assertTrue(client.syncSelTimeCalled);
        }
    }

    /**
     * 校验原始命令参数解析、校验与传输失败提示
     */
    @Test
    public void rawCommandParsesAndValidates() {
        FakeIpmiClient client = new FakeIpmiClient(connect());
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            String result = tools.rawCommand("0x06", "01", "0x01 0x02 ff");
            assertTrue(result.contains("Raw command returned no response"));
            assertEquals(0x06, client.rawNetfn);
            assertEquals(0x01, client.rawCommand);
            assertArrayEquals(new int[]{0x01, 0x02, 0xFF}, client.rawData);
            assertEquals(1, client.rawCalls);

            assertTrue(tools.rawCommand("ZZ", "01", "").contains("netfn must be a hexadecimal byte"));
            assertTrue(tools.rawCommand("06", "", "").contains("command is required"));
            assertTrue(tools.rawCommand("06", "01", "01 GG").contains("data byte 2 must be a hexadecimal byte"));
            assertEquals(1, client.rawCalls);

            client.rawFailure = new IllegalStateException("Raw transport failure");
            assertTrue(tools.rawCommand("06", "01", "").contains("Raw transport failure"));
        }
    }

    /**
     * 校验 completion code 与连接诊断类别的失败文案
     */
    @Test
    public void failureMessagesIncludeCompletionCodeAndDiagnosis() {
        FakeIpmiClient client = new FakeIpmiClient(connect());
        client.clearSelFailure = new IllegalStateException("Clear SEL failed, completion code 0xC1");
        client.coldResetFailure = new UnsupportedOperationException(
                "Cold Reset is not supported by the BMC (completion code 0xC1)");
        client.sensorsFailure = new IpmiTimeoutException("The IPMI request timed out");
        try (ShellIpmiLLMTools tools = new ShellIpmiLLMTools()) {
            tools.setClient(client);
            String clear = tools.clearSel();
            assertTrue(clear.contains("Clear SEL failed"));
            assertTrue(clear.contains("completion code 0xC1"));
            String cold = tools.coldReset();
            assertTrue(cold.contains("Cold reset BMC failed"));
            assertTrue(cold.contains("not supported"));
            String sensors = tools.listSensors(null, 0);
            assertTrue(sensors.contains("List sensors failed"));
            assertTrue(sensors.contains("timed out"));
            assertTrue(sensors.contains("[diagnosis: TIMEOUT]"));
        }
    }

    /**
     * 获取工具名集合
     *
     * @param type 类型
     * @return 工具名集合
     */
    private static Set<String> toolNames(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Method method : type.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue("工具名重复: " + tool.name(), names.add(tool.name()));
            }
        }
        return names;
    }

    /**
     * 构造 IPMI 连接
     *
     * @return 连接
     */
    private static ShellConnect connect() {
        ShellConnect connect = new ShellConnect();
        connect.setName("bmc-test");
        connect.setType("ipmi");
        connect.setHost("192.0.2.10:623");
        connect.setUser("admin");
        connect.setPassword("s3cret");
        return connect;
    }

    /**
     * 可控 IPMI 客户端测试替身
     */
    private static final class FakeIpmiClient extends ShellIpmiClient {

        private boolean connected = true;

        private IpmiPohInfo poh;

        private String restartCause;

        private Instant selTime;

        private IpmiBootSetting bootSetting;

        private IpmiWatchdog watchdog;

        private IpmiLanConfig lanConfig;

        private List<IpmiUserAccount> users = List.of();

        private IpmiDcmiCapabilities dcmiCapabilities;

        private IpmiDcmiPowerReading dcmiPowerReading;

        private List<IpmiDcmiTemperature> dcmiTemperatures = List.of();

        private IpmiSelfTestResult selfTestResult;

        private final List<PowerCommand> powerCommands = new ArrayList<>();

        private IpmiBootDevice bootDevice;

        private boolean bootPersistent;

        private int identifySeconds = -1;

        private int coldResets;

        private int warmResets;

        private int[] watchdogIntArgs;

        private double watchdogCountdown;

        private boolean clearSelCalled;

        private boolean stopWatchdogCalled;

        private boolean resetWatchdogCalled;

        private boolean syncSelTimeCalled;

        private int rawNetfn = -1;

        private int rawCommand = -1;

        private int[] rawData;

        private int rawCalls;

        private RuntimeException clearSelFailure;

        private RuntimeException coldResetFailure;

        private RuntimeException sensorsFailure;

        private RuntimeException rawFailure;

        private FakeIpmiClient(ShellConnect connect) {
            super(connect);
        }

        @Override
        public boolean isConnected() {
            return this.connected;
        }

        @Override
        public ShellConnState getState() {
            return this.connected ? ShellConnState.CONNECTED : ShellConnState.CLOSED;
        }

        @Override
        public boolean isSolAvailable() {
            return true;
        }

        @Override
        public IpmiPohInfo poh() {
            return this.poh;
        }

        @Override
        public DeviceId deviceId() {
            return null;
        }

        @Override
        public ChassisStatus chassisStatus() {
            return null;
        }

        @Override
        public List<Fru> frus() {
            return List.of();
        }

        @Override
        public List<SelEntry> sel() {
            return List.of();
        }

        @Override
        public String restartCause() {
            return this.restartCause;
        }

        @Override
        public Instant selTime() {
            return this.selTime;
        }

        @Override
        public IpmiBootSetting bootSetting() {
            return this.bootSetting;
        }

        @Override
        public IpmiWatchdog watchdog() {
            return this.watchdog;
        }

        @Override
        public IpmiLanConfig lanConfig() {
            return this.lanConfig;
        }

        @Override
        public List<IpmiUserAccount> users() {
            return this.users;
        }

        @Override
        public IpmiDcmiCapabilities dcmiCapabilities() {
            return this.dcmiCapabilities;
        }

        @Override
        public IpmiDcmiPowerReading dcmiPowerReading() {
            return this.dcmiPowerReading;
        }

        @Override
        public List<IpmiDcmiTemperature> dcmiTemperatureReadings(int entityId) {
            List<IpmiDcmiTemperature> result = new ArrayList<>();
            for (IpmiDcmiTemperature temperature : this.dcmiTemperatures) {
                if (entityId == 0 || temperature.getEntityId() == entityId) {
                    result.add(temperature);
                }
            }
            return result;
        }

        @Override
        public IpmiSelfTestResult selfTest() {
            return this.selfTestResult;
        }

        @Override
        public List<Sensor> sensors() {
            if (this.sensorsFailure != null) {
                throw this.sensorsFailure;
            }
            return List.of();
        }

        @Override
        public void chassisControl(PowerCommand command) {
            this.powerCommands.add(command);
        }

        @Override
        public void setBootDevice(IpmiBootDevice device, boolean persistent) {
            this.bootDevice = device;
            this.bootPersistent = persistent;
        }

        @Override
        public void clearSel() {
            if (this.clearSelFailure != null) {
                throw this.clearSelFailure;
            }
            this.clearSelCalled = true;
        }

        @Override
        public void chassisIdentify(int seconds) {
            this.identifySeconds = seconds;
        }

        @Override
        public void coldReset() {
            if (this.coldResetFailure != null) {
                throw this.coldResetFailure;
            }
            this.coldResets++;
        }

        @Override
        public void warmReset() {
            this.warmResets++;
        }

        @Override
        public void setWatchdog(int use, int action, int preTimeoutInterval, int preTimeoutInterrupt,
                                double countdownSeconds) {
            this.watchdogIntArgs = new int[]{use, action, preTimeoutInterval, preTimeoutInterrupt};
            this.watchdogCountdown = countdownSeconds;
        }

        @Override
        public void stopWatchdog() {
            this.stopWatchdogCalled = true;
        }

        @Override
        public void resetWatchdog() {
            this.resetWatchdogCalled = true;
        }

        @Override
        public void syncSelTime() {
            this.syncSelTimeCalled = true;
        }

        @Override
        public RawResponse raw(int networkFunction, int command, int... data) {
            this.rawCalls++;
            this.rawNetfn = networkFunction;
            this.rawCommand = command;
            this.rawData = data;
            if (this.rawFailure != null) {
                throw this.rawFailure;
            }
            return null;
        }
    }
}
