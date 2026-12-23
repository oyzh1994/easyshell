package cn.oyzh.easyshell.ipmi;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.IpmiCompletionCodeException;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * IPMI/BMC 诊断与控制 LLM 工具。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellIpmiLLMTools implements LLMTools {

    /**
     * IPMI 客户端
     */
    private ShellIpmiClient client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellIpmiClient client) {
        this.client = client;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "ipmi_get_connection_info",
            value = "Get non-sensitive metadata for the bound IPMI connection: state, BMC host/port, user, "
                    + "connection options, and SOL console availability. Passwords are never returned.")
    public String getConnectionInfo() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        Map<String, String> values = this.environmentValues();
        StringBuilder result = new StringBuilder();
        result.append("state: ").append(values.get("state")).append('\n');
        result.append("name: ").append(values.get("name")).append('\n');
        result.append("type: ").append(values.get("type")).append('\n');
        result.append("host: ").append(values.get("host")).append('\n');
        result.append("port: ").append(values.get("port")).append('\n');
        result.append("user: ").append(values.get("user")).append('\n');
        result.append("cipherSuite: ").append(values.get("cipherSuite")).append('\n');
        result.append("privilege: ").append(values.get("privilege")).append('\n');
        result.append("retries: ").append(values.get("retries")).append('\n');
        result.append("messageTimeoutMs: ").append(values.get("messageTimeoutMs")).append('\n');
        result.append("solAvailable: ").append(values.get("solAvailable"));
        return result.toString();
    }

    /**
     * 获取设备信息
     *
     * @return 设备信息
     */
    @Tool(name = "ipmi_get_device_id",
            value = "Get the BMC device identity: device ID, firmware revision, IPMI version, "
                    + "manufacturer ID, product ID, and supported functions")
    public String getDeviceId() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            DeviceId deviceId = this.client.deviceId();
            if (deviceId == null) {
                return "Device ID is unavailable from the BMC.";
            }
            return ShellIpmiFormatter.formatDevice(deviceId);
        } catch (Exception ex) {
            return this.failure("Get device ID", ex);
        }
    }

    /**
     * 获取机箱状态
     *
     * @return 机箱状态
     */
    @Tool(name = "ipmi_get_chassis_status",
            value = "Get chassis power state, restore policy, last power event, fault flags, and identify LED state")
    public String getChassisStatus() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            ChassisStatus status = this.client.chassisStatus();
            if (status == null) {
                return "Chassis status is unavailable from the BMC.";
            }
            StringBuilder result = new StringBuilder(ShellIpmiFormatter.formatChassis(status));
            result.append('\n');
            result.append("Interlock       : ").append(status.interlock()).append('\n');
            result.append("Power Control   : ").append(status.powerControlFault());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get chassis status", ex);
        }
    }

    /**
     * 列出传感器
     *
     * @param filter     过滤关键字
     * @param maxResults 最大结果数
     * @return 传感器列表
     */
    @Tool(name = "ipmi_list_sensors",
            value = "List BMC sensors with readings, thresholds, status, and problems; "
                    + "supports optional keyword filtering and a result limit")
    public String listSensors(
            @P(name = "filter",
                    value = "Optional case-insensitive text filter over sensor number, name, type, entity, "
                            + "reading, thresholds, status, or problem; empty for all sensors") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            List<Sensor> sensors = this.client.sensors();
            List<IpmiSensorRow> rows = IpmiSensorRow.from(sensors == null ? List.of() : sensors);
            int abnormal = 0;
            for (IpmiSensorRow row : rows) {
                if (isAbnormal(row)) {
                    abnormal++;
                }
            }
            String keyword = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
            List<IpmiSensorRow> matched = new ArrayList<>();
            for (IpmiSensorRow row : rows) {
                if (!keyword.isEmpty() && !containsKeyword(keyword,
                        row.getNumber(), row.getName(), row.getType(), row.getEntity(),
                        row.getReading(), row.getThreshold(), row.getStatus(), row.getProblem())) {
                    continue;
                }
                matched.add(row);
            }
            int limit = normalizeLimit(maxResults, 200, 1000);
            int shown = Math.min(matched.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(rows.size()).append('\n');
            result.append("abnormal: ").append(abnormal).append('\n');
            result.append("matched: ").append(matched.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                IpmiSensorRow row = matched.get(index);
                result.append("sensor #").append(row.getNumber())
                        .append(" | name: ").append(row.getName())
                        .append(" | type: ").append(row.getType())
                        .append(" | entity: ").append(row.getEntity())
                        .append(" | reading: ").append(row.getReading())
                        .append(" | status: ").append(row.getStatus())
                        .append(" | thresholds: ").append(row.getThreshold())
                        .append(" | problem: ").append(row.getProblem())
                        .append('\n');
            }
            if (rows.isEmpty()) {
                result.append("No sensors found or sensor data is unavailable.");
            } else if (matched.isEmpty()) {
                result.append("No sensors matched the filter.");
            }
            return result.toString().trim();
        } catch (Exception ex) {
            return this.failure("List sensors", ex);
        }
    }

    /**
     * 列出 FRU
     *
     * @return FRU 列表
     */
    @Tool(name = "ipmi_list_fru",
            value = "List inventory FRU records: name, entity, manufacturer, model, serial number, and part number")
    public String listFru() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            List<Fru> frus = this.client.frus();
            List<IpmiFruRow> rows = IpmiFruRow.from(frus == null ? List.of() : frus);
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(rows.size()).append('\n');
            for (IpmiFruRow row : rows) {
                result.append("fru #").append(row.getId())
                        .append(" | name: ").append(row.getName())
                        .append(" | entity: ").append(row.getEntity())
                        .append(" | vendor: ").append(row.getVendor())
                        .append(" | model: ").append(row.getModel())
                        .append(" | serialNumber: ").append(row.getSerialNumber())
                        .append(" | partNumber: ").append(row.getPartNumber())
                        .append('\n');
            }
            if (rows.isEmpty()) {
                result.append("No FRU records were returned by the BMC.");
            }
            return result.toString().trim();
        } catch (Exception ex) {
            return this.failure("List FRU", ex);
        }
    }

    /**
     * 列出 SEL
     *
     * @param filter     过滤关键字
     * @param direction  方向过滤
     * @param maxResults 最大结果数
     * @return SEL 列表
     */
    @Tool(name = "ipmi_list_sel",
            value = "List System Event Log (SEL) entries, newest first, with optional keyword and direction filters")
    public String listSel(
            @P(name = "filter",
                    value = "Optional case-insensitive text filter over id, time, type, sensor, direction, "
                            + "or description; empty for all entries") String filter,
            @P(name = "direction",
                    value = "Optional event direction filter: assertion, deassertion, or empty for all") String direction,
            @P(name = "maxResults", value = "Maximum results, default 100 and capped at 1000") int maxResults) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            String normalizedDirection = StringUtil.isBlank(direction)
                    ? "" : direction.trim().toLowerCase(Locale.ROOT);
            if (!normalizedDirection.isEmpty()
                    && !"assertion".equals(normalizedDirection)
                    && !"deassertion".equals(normalizedDirection)) {
                throw new IllegalArgumentException("direction must be assertion, deassertion, or empty: " + direction);
            }
            List<SelEntry> entries = this.client.sel();
            List<IpmiSelRow> rows = IpmiSelRow.from(entries == null ? List.of() : entries);
            rows.sort(Comparator.comparingInt(
                    (IpmiSelRow row) -> row.getEntry() == null ? 0 : row.getEntry().id()).reversed());
            String keyword = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
            List<IpmiSelRow> matched = new ArrayList<>();
            for (IpmiSelRow row : rows) {
                if ("assertion".equals(normalizedDirection)
                        && !"Assertion".equalsIgnoreCase(row.getDirection())) {
                    continue;
                }
                if ("deassertion".equals(normalizedDirection)
                        && !"Deassertion".equalsIgnoreCase(row.getDirection())) {
                    continue;
                }
                if (!keyword.isEmpty() && !containsKeyword(keyword,
                        row.getId(), row.getTime(), row.getType(), row.getSensor(),
                        row.getDirection(), row.getDescription())) {
                    continue;
                }
                matched.add(row);
            }
            int limit = normalizeLimit(maxResults, 100, 1000);
            int shown = Math.min(matched.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("total: ").append(rows.size()).append('\n');
            result.append("matched: ").append(matched.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                IpmiSelRow row = matched.get(index);
                result.append("id: ").append(row.getId())
                        .append(" | time: ").append(row.getTime())
                        .append(" | type: ").append(row.getType())
                        .append(" | sensor: ").append(row.getSensor())
                        .append(" | direction: ").append(row.getDirection())
                        .append(" | description: ").append(row.getDescription())
                        .append('\n');
            }
            if (rows.isEmpty()) {
                result.append("No SEL entries were returned by the BMC.");
            } else if (matched.isEmpty()) {
                result.append("No SEL entries matched the filter.");
            }
            return result.toString().trim();
        } catch (Exception ex) {
            return this.failure("List SEL", ex);
        }
    }

    /**
     * 获取启动设置
     *
     * @return 启动设置
     */
    @Tool(name = "ipmi_get_boot_setting",
            value = "Get the pending boot device option (NONE, HDD, PXE, CDROM, or BIOS) and whether it is "
                    + "persistent and valid")
    public String getBootSetting() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiBootSetting setting = this.client.bootSetting();
            if (setting == null) {
                return "Get System Boot Options is not supported by the BMC or returned no data.";
            }
            StringBuilder result = new StringBuilder();
            result.append("device: ").append(setting.getDevice()).append('\n');
            result.append("persistent: ").append(setting.isPersistent()).append('\n');
            result.append("valid: ").append(setting.isValid());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get boot setting", ex);
        }
    }

    /**
     * 获取看门狗状态
     *
     * @return 看门狗状态
     */
    @Tool(name = "ipmi_get_watchdog",
            value = "Get BMC watchdog timer state: running state, timer use, timeout action, pre-timeout interrupt, "
                    + "and countdowns")
    public String getWatchdog() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiWatchdog watchdog = this.client.watchdog();
            if (watchdog == null) {
                return "Get Watchdog Timer is not supported by the BMC (completion code 0xC1).";
            }
            StringBuilder result = new StringBuilder();
            result.append("running: ").append(watchdog.isRunning()).append('\n');
            result.append("timerUse: ").append(watchdog.getTimerUseName()).append('\n');
            result.append("timeoutAction: ").append(watchdog.getTimeoutActionName()).append('\n');
            result.append("preTimeoutInterrupt: ").append(watchdog.getPreTimeoutInterruptName()).append('\n');
            result.append("preTimeoutIntervalSeconds: ").append(watchdog.getPreTimeoutInterval()).append('\n');
            result.append("initialCountdownSeconds: ")
                    .append(String.format(Locale.ROOT, "%.1f", watchdog.getInitialCountdownSeconds())).append('\n');
            result.append("presentCountdownSeconds: ")
                    .append(String.format(Locale.ROOT, "%.1f", watchdog.getPresentCountdownSeconds())).append('\n');
            result.append("logging: ").append(watchdog.isLogging()).append('\n');
            result.append("expirationFlags: ")
                    .append(String.format(Locale.ROOT, "0x%02X", watchdog.getExpirationFlags()));
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get watchdog state", ex);
        }
    }

    /**
     * 获取 LAN 配置
     *
     * @return LAN 配置
     */
    @Tool(name = "ipmi_get_lan_config",
            value = "Get read-only BMC LAN channel network configuration: channel/protocol, IP address, "
                    + "subnet mask, gateway, MAC address, and VLAN")
    public String getLanConfig() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiLanConfig config = this.client.lanConfig();
            if (config == null) {
                return "LAN configuration is not supported or unavailable from the BMC.";
            }
            StringBuilder result = new StringBuilder();
            result.append("channel: ").append(config.getChannel()).append('\n');
            result.append("channelInfoAvailable: ").append(config.isChannelInfoAvailable()).append('\n');
            result.append("medium: ").append(config.getMediumName()).append('\n');
            result.append("protocol: ").append(config.getProtocolName()).append('\n');
            result.append("sessionSupport: ")
                    .append(String.format(Locale.ROOT, "0x%02X", config.getSessionSupport())).append('\n');
            result.append("vendorId: ");
            if (config.getVendorId() < 0) {
                result.append("-");
            } else {
                result.append(String.format(Locale.ROOT, "0x%06X", config.getVendorId()));
            }
            result.append('\n');
            result.append("ipAddress: ").append(config.getIpAddress()).append('\n');
            result.append("subnetMask: ").append(config.getSubnetMask()).append('\n');
            result.append("gateway: ").append(config.getGateway()).append('\n');
            result.append("macAddress: ").append(config.getMacAddress()).append('\n');
            result.append("vlanId: ").append(config.getVlanId() < 0 ? "-" : config.getVlanId()).append('\n');
            result.append("vlanPriority: ")
                    .append(config.getVlanPriority() < 0 ? "-" : config.getVlanPriority());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get LAN configuration", ex);
        }
    }

    /**
     * 列出用户
     *
     * @return 用户列表
     */
    @Tool(name = "ipmi_list_users",
            value = "List BMC user accounts with privilege level and IPMI messaging, link authentication, "
                    + "and callback flags; passwords are never returned")
    public String listUsers() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            List<IpmiUserAccount> accounts = this.client.users();
            List<IpmiUserAccount> list = accounts == null ? List.of() : accounts;
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(list.size()).append('\n');
            for (IpmiUserAccount account : list) {
                String privilege = IpmiUserAccount.privilegeName(account.getPrivilege());
                result.append("user #").append(account.getUserId())
                        .append(" | name: ").append(account.getName().isEmpty() ? "-" : account.getName())
                        .append(" | privilege: ").append(privilege.isEmpty() ? "-" : privilege)
                        .append(" | ipmiMessaging: ").append(account.isIpmiMessaging())
                        .append(" | linkAuth: ").append(account.isLinkAuth())
                        .append(" | callIn: ").append(account.isCallIn())
                        .append('\n');
            }
            if (list.isEmpty()) {
                result.append("No BMC user accounts were returned (the user list may be unsupported).");
            }
            return result.toString().trim();
        } catch (Exception ex) {
            return this.failure("List users", ex);
        }
    }

    /**
     * 获取 DCMI 能力
     *
     * @return DCMI 能力
     */
    @Tool(name = "ipmi_get_dcmi_capabilities",
            value = "Get DCMI capabilities, conformance version, and supported power/temperature monitoring features")
    public String getDcmiCapabilities() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiDcmiCapabilities capabilities = this.client.dcmiCapabilities();
            if (capabilities == null) {
                return "DCMI capabilities are not supported by the BMC or returned no data.";
            }
            StringBuilder result = new StringBuilder();
            result.append("version: ").append(capabilities.getVersionText()).append('\n');
            result.append("conformance: ")
                    .append(String.format(Locale.ROOT, "0x%04X", capabilities.getConformance())).append('\n');
            result.append("revision: ").append(capabilities.getRevision()).append('\n');
            result.append("mandatoryCapabilities: ")
                    .append(String.format(Locale.ROOT, "0x%02X", capabilities.getMandatoryCapabilities())).append('\n');
            result.append("optionalCapabilities: ")
                    .append(String.format(Locale.ROOT, "0x%02X", capabilities.getOptionalCapabilities())).append('\n');
            result.append("accessCapabilities: ")
                    .append(String.format(Locale.ROOT, "0x%02X", capabilities.getAccessCapabilities())).append('\n');
            result.append("powerManagementSupported: ").append(capabilities.isPowerManagementSupported()).append('\n');
            result.append("temperatureSupported: ").append(capabilities.isTemperatureSupported());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get DCMI capabilities", ex);
        }
    }

    /**
     * 获取 DCMI 功耗读数
     *
     * @return 功耗读数
     */
    @Tool(name = "ipmi_get_dcmi_power_reading",
            value = "Get DCMI power reading: current, minimum, maximum, and average power in watts with sampling state")
    public String getDcmiPowerReading() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiDcmiPowerReading reading = this.client.dcmiPowerReading();
            if (reading == null) {
                return "DCMI power reading is not supported by the BMC or returned no data.";
            }
            StringBuilder result = new StringBuilder();
            result.append("currentPowerW: ").append(reading.getCurrentPower()).append('\n');
            result.append("minimumPowerW: ").append(reading.getMinimumPower()).append('\n');
            result.append("maximumPowerW: ").append(reading.getMaximumPower()).append('\n');
            result.append("averagePowerW: ").append(reading.getAveragePower()).append('\n');
            result.append("timestamp: ").append(reading.getTimestamp()).append('\n');
            result.append("samplePeriodMs: ").append(reading.getSamplePeriodMs()).append('\n');
            result.append("state: ").append(String.format(Locale.ROOT, "0x%02X", reading.getState())).append('\n');
            result.append("powerLimitActive: ").append(reading.isPowerLimitActive());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get DCMI power reading", ex);
        }
    }

    /**
     * 获取 DCMI 温度读数
     *
     * @param entityId 实体 ID
     * @return 温度读数列表
     */
    @Tool(name = "ipmi_get_dcmi_temperatures",
            value = "Get DCMI temperature readings for all standard entities or a specific entity ID")
    public String getDcmiTemperatures(
            @P(name = "entityId",
                    value = "Entity ID in decimal or 0x hex; 0 or empty for all standard entities "
                            + "(0x40 inlet, 0x41 CPU, 0x42 baseboard)") String entityId) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            int entity = parseEntityId(entityId);
            List<IpmiDcmiTemperature> readings = new ArrayList<>();
            if (entity == 0) {
                for (int standardEntity : new int[]{0x40, 0x41, 0x42}) {
                    List<IpmiDcmiTemperature> part = this.client.dcmiTemperatureReadings(standardEntity);
                    if (part != null) {
                        readings.addAll(part);
                    }
                }
            } else {
                List<IpmiDcmiTemperature> part = this.client.dcmiTemperatureReadings(entity);
                if (part != null) {
                    readings.addAll(part);
                }
            }
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(readings.size()).append('\n');
            for (IpmiDcmiTemperature reading : readings) {
                result.append("entity: ").append(IpmiDcmiTemperature.entityName(reading.getEntityId()))
                        .append(" | instance: ").append(reading.getInstance())
                        .append(" | temperature: ").append(reading.getTemperature()).append(" °C")
                        .append('\n');
            }
            if (readings.isEmpty()) {
                result.append("No DCMI temperature readings were returned "
                        + "(DCMI temperature monitoring may be unsupported).");
            }
            return result.toString().trim();
        } catch (Exception ex) {
            return this.failure("Get DCMI temperatures", ex);
        }
    }

    /**
     * 获取开机时长
     *
     * @return 开机时长
     */
    @Tool(name = "ipmi_get_poh",
            value = "Get the BMC Power-On Hours (POH) counter and estimated total runtime")
    public String getPoh() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiPohInfo poh = this.client.poh();
            if (poh == null) {
                return "Get POH Counter is not supported by the BMC or returned no data.";
            }
            StringBuilder result = new StringBuilder();
            result.append("poh: ").append(poh.formatText()).append('\n');
            result.append("totalMinutes: ").append(poh.totalMinutes()).append('\n');
            result.append("minutesPerCount: ").append(poh.getMinutesPerCount()).append('\n');
            result.append("count: ").append(poh.getCount());
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Get POH counter", ex);
        }
    }

    /**
     * 获取重启原因
     *
     * @return 重启原因
     */
    @Tool(name = "ipmi_get_restart_cause", value = "Get the last system restart cause reported by the BMC")
    public String getRestartCause() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            String cause = this.client.restartCause();
            if (StringUtil.isBlank(cause)) {
                return "Get System Restart Cause is not supported by the BMC or returned no data.";
            }
            return "lastRestartCause: " + cause;
        } catch (Exception ex) {
            return this.failure("Get restart cause", ex);
        }
    }

    /**
     * 获取 SEL 时间
     *
     * @return SEL 时间
     */
    @Tool(name = "ipmi_get_sel_time", value = "Get the current BMC SEL clock time")
    public String getSelTime() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            Instant time = this.client.selTime();
            if (time == null) {
                return "Get SEL Time is not supported by the BMC or returned no data.";
            }
            return "selTime: " + time + "\nepochSeconds: " + time.getEpochSecond();
        } catch (Exception ex) {
            return this.failure("Get SEL time", ex);
        }
    }

    /**
     * 执行 BMC 自检
     *
     * @return 自检结果
     */
    @Tool(name = "ipmi_self_test",
            value = "Get BMC self-test results: passed, not implemented, corrupted, or fatal status with error details")
    public String selfTest() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            IpmiSelfTestResult result = this.client.selfTest();
            if (result == null) {
                return "Get Self Test Results is not supported by the BMC or returned no data.";
            }
            String status;
            if (result.isPassed()) {
                status = "passed";
            } else if (result.isNotImplemented()) {
                status = "not implemented";
            } else if (result.isCorrupted()) {
                status = "corrupted";
            } else if (result.isFatal()) {
                status = "fatal";
            } else {
                status = "unknown";
            }
            StringBuilder builder = new StringBuilder();
            builder.append("result: ").append(status).append('\n');
            builder.append("resultCode: ")
                    .append(String.format(Locale.ROOT, "0x%02X", result.getResult())).append('\n');
            builder.append("detail: ")
                    .append(String.format(Locale.ROOT, "0x%02X", result.getDetail())).append('\n');
            List<String> problems = result.problems();
            if (!problems.isEmpty()) {
                builder.append("problems: ").append(String.join("; ", problems));
            } else {
                builder.append("problems: none");
            }
            return builder.toString();
        } catch (Exception ex) {
            return this.failure("Run BMC self-test", ex);
        }
    }

    /**
     * 控制机箱电源
     *
     * @param action 电源动作
     * @return 执行结果
     */
    @Tool(name = "ipmi_chassis_control",
            value = "HIGH RISK: control physical chassis power. Actions: power_on, power_off, soft_shutdown, "
                    + "power_cycle, or hard_reset. Changes the server power state.")
    public String chassisControl(
            @P(name = "action",
                    value = "Power action: power_on, power_off, soft_shutdown, power_cycle, or hard_reset") String action) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            String normalized = action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
            PowerCommand command = switch (normalized) {
                case "power_on" -> PowerCommand.PowerUp;
                case "power_off" -> PowerCommand.PowerDown;
                case "soft_shutdown" -> PowerCommand.SoftShutdown;
                case "power_cycle" -> PowerCommand.PowerCycle;
                case "hard_reset" -> PowerCommand.HardReset;
                default -> throw new IllegalArgumentException(
                        "action must be power_on, power_off, soft_shutdown, power_cycle, or hard_reset: " + action);
            };
            this.client.chassisControl(command);
            return "Chassis control accepted by the BMC: " + normalized
                    + ". Verify the resulting power state with ipmi_get_chassis_status.";
        } catch (Exception ex) {
            return this.failure("Chassis control", ex);
        }
    }

    /**
     * 设置启动设备
     *
     * @param device     启动设备
     * @param persistent 是否永久生效
     * @return 执行结果
     */
    @Tool(name = "ipmi_set_boot_device",
            value = "HIGH RISK: set the pending boot device option (none, hdd, pxe, cdrom, or bios) and whether "
                    + "the change is persistent or next-boot-only. Writes BMC boot flags.")
    public String setBootDevice(
            @P(name = "device", value = "Boot device: none, hdd, pxe, cdrom, or bios") String device,
            @P(name = "persistent", value = "true to persist the change, false for the next boot only") boolean persistent) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            String normalized = device == null ? "" : device.trim().toLowerCase(Locale.ROOT);
            IpmiBootDevice bootDevice = switch (normalized) {
                case "none" -> IpmiBootDevice.NONE;
                case "hdd" -> IpmiBootDevice.HDD;
                case "pxe" -> IpmiBootDevice.PXE;
                case "cdrom" -> IpmiBootDevice.CDROM;
                case "bios" -> IpmiBootDevice.BIOS;
                default -> throw new IllegalArgumentException(
                        "device must be none, hdd, pxe, cdrom, or bios: " + device);
            };
            this.client.setBootDevice(bootDevice, persistent);
            return "Boot device update accepted by the BMC: device=" + normalized
                    + ", persistent=" + persistent + ".";
        } catch (Exception ex) {
            return this.failure("Set boot device", ex);
        }
    }

    /**
     * 清空 SEL
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_clear_sel",
            value = "HIGH RISK: permanently clear all System Event Log (SEL) entries on the BMC. This cannot be undone.")
    public String clearSel() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.clearSel();
            return "SEL cleared on the BMC.";
        } catch (Exception ex) {
            return this.failure("Clear SEL", ex);
        }
    }

    /**
     * 控制识别灯
     *
     * @param seconds 秒数
     * @return 执行结果
     */
    @Tool(name = "ipmi_identify",
            value = "Control the chassis identify LED on the physical server. seconds 0 turns it off; "
                    + "1-255 activates it for that many seconds.")
    public String identify(
            @P(name = "seconds", value = "Identify duration in seconds: 0 turns it off, 1-255 activates it") int seconds) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            if (seconds < 0 || seconds > 255) {
                throw new IllegalArgumentException("seconds must be between 0 and 255: " + seconds);
            }
            this.client.chassisIdentify(seconds);
            return seconds == 0
                    ? "Chassis identify LED turned off."
                    : "Chassis identify activated for " + seconds + " seconds.";
        } catch (Exception ex) {
            return this.failure("Chassis identify", ex);
        }
    }

    /**
     * 冷复位 BMC
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_cold_reset",
            value = "HIGH RISK: reset the BMC (cold reset). This interrupts BMC management access and may briefly "
                    + "disrupt the SOL console.")
    public String coldReset() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.coldReset();
            return "BMC cold reset command accepted. Management access and the SOL console may be interrupted briefly.";
        } catch (Exception ex) {
            return this.failure("Cold reset BMC", ex);
        }
    }

    /**
     * 热复位 BMC
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_warm_reset",
            value = "HIGH RISK: reset the BMC (warm reset). This interrupts BMC management access and may briefly "
                    + "disrupt the SOL console.")
    public String warmReset() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.warmReset();
            return "BMC warm reset command accepted. Management access and the SOL console may be interrupted briefly.";
        } catch (Exception ex) {
            return this.failure("Warm reset BMC", ex);
        }
    }

    /**
     * 设置看门狗
     *
     * @param use                        用途
     * @param action                     超时动作
     * @param preTimeoutInterrupt        预超时中断
     * @param preTimeoutIntervalSeconds  预超时中断间隔秒数
     * @param countdownSeconds           倒计时秒数
     * @return 执行结果
     */
    @Tool(name = "ipmi_set_watchdog",
            value = "HIGH RISK: configure or start the BMC watchdog timer. countdownSeconds 0 stops the timer; "
                    + "a positive value starts it.")
    public String setWatchdog(
            @P(name = "use", value = "Timer use: bios_frb2, bios_post, os_load, sms_os, or oem") String use,
            @P(name = "action",
                    value = "Timeout action: none, hard_reset, power_down, or power_cycle") String action,
            @P(name = "preTimeoutInterrupt",
                    value = "Pre-timeout interrupt: none, smi, nmi, or messaging") String preTimeoutInterrupt,
            @P(name = "preTimeoutIntervalSeconds",
                    value = "Pre-timeout interrupt interval in seconds (0-255)") int preTimeoutIntervalSeconds,
            @P(name = "countdownSeconds",
                    value = "Initial countdown in seconds; 0 stops the timer, positive values start it") double countdownSeconds) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            int useCode = watchdogUse(use);
            int actionCode = watchdogAction(action);
            int interruptCode = watchdogInterrupt(preTimeoutInterrupt);
            if (preTimeoutIntervalSeconds < 0 || preTimeoutIntervalSeconds > 255) {
                throw new IllegalArgumentException(
                        "preTimeoutIntervalSeconds must be between 0 and 255: " + preTimeoutIntervalSeconds);
            }
            if (Double.isNaN(countdownSeconds) || Double.isInfinite(countdownSeconds)
                    || countdownSeconds < 0 || countdownSeconds > 6553.5) {
                throw new IllegalArgumentException(
                        "countdownSeconds must be between 0 and 6553.5: " + countdownSeconds);
            }
            this.client.setWatchdog(useCode, actionCode, preTimeoutIntervalSeconds, interruptCode, countdownSeconds);
            return "Watchdog timer update accepted by the BMC: use=" + use.trim().toLowerCase(Locale.ROOT)
                    + ", action=" + action.trim().toLowerCase(Locale.ROOT)
                    + ", preTimeoutInterrupt=" + preTimeoutInterrupt.trim().toLowerCase(Locale.ROOT)
                    + ", preTimeoutIntervalSeconds=" + preTimeoutIntervalSeconds
                    + ", countdownSeconds=" + String.format(Locale.ROOT, "%.1f", countdownSeconds) + ".";
        } catch (Exception ex) {
            return this.failure("Set watchdog", ex);
        }
    }

    /**
     * 停止看门狗
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_stop_watchdog", value = "Stop the BMC watchdog timer and clear its countdown")
    public String stopWatchdog() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.stopWatchdog();
            return "Watchdog timer stopped.";
        } catch (Exception ex) {
            return this.failure("Stop watchdog", ex);
        }
    }

    /**
     * 重置看门狗
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_reset_watchdog", value = "Reset the BMC watchdog timer countdown back to its initial value")
    public String resetWatchdog() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.resetWatchdog();
            return "Watchdog timer countdown reset.";
        } catch (Exception ex) {
            return this.failure("Reset watchdog", ex);
        }
    }

    /**
     * 同步 BMC 时间
     *
     * @return 执行结果
     */
    @Tool(name = "ipmi_sync_sel_time",
            value = "Synchronize the BMC SEL clock to the current EasyShell host time (Set SEL Time)")
    public String syncSelTime() {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            this.client.syncSelTime();
            return "BMC SEL time synchronization completed.";
        } catch (Exception ex) {
            return this.failure("Synchronize BMC time", ex);
        }
    }

    /**
     * 发送原始命令
     *
     * @param netfn   网络功能码
     * @param command 命令码
     * @param data    请求数据
     * @return 响应结果
     */
    @Tool(name = "ipmi_raw_command",
            value = "Send a raw IPMI command with an explicit hexadecimal NetFn, command code, and optional request "
                    + "data bytes. HIGH RISK: raw commands can change BMC or server state.")
    public String rawCommand(
            @P(name = "netfn", value = "Network function code in hexadecimal, e.g. 0x06 or 06") String netfn,
            @P(name = "command", value = "Command code in hexadecimal, e.g. 0x01 or 01") String command,
            @P(name = "data",
                    value = "Optional request data bytes in hexadecimal separated by spaces, "
                            + "e.g. 01 02 0x03; empty for no data") String data) {
        String unavailable = this.unavailableMessage();
        if (unavailable != null) {
            return unavailable;
        }
        try {
            int netfnCode = parseHexByte(netfn, "netfn");
            int commandCode = parseHexByte(command, "command");
            int[] bytes = parseHexBytes(data, 255);
            RawResponse response = this.client.raw(netfnCode, commandCode, bytes);
            if (response == null) {
                return "Raw command returned no response from the BMC.";
            }
            StringBuilder result = new StringBuilder();
            result.append("netfn: ")
                    .append(String.format(Locale.ROOT, "0x%02X", netfnCode)).append('\n');
            result.append("command: ")
                    .append(String.format(Locale.ROOT, "0x%02X", commandCode)).append('\n');
            result.append(ShellIpmiFormatter.formatRaw(response));
            if (response.rawCompletionCode() != 0) {
                result.append("\nnote: the BMC returned a non-zero completion code; "
                        + "treat this command as failed or unsupported.");
            }
            return result.toString();
        } catch (Exception ex) {
            return this.failure("Send raw IPMI command", ex);
        }
    }

    /**
     * 获取不可用提示
     *
     * @return 可用返回 null，否则返回提示文本
     */
    private String unavailableMessage() {
        if (this.client == null) {
            return "IPMI client is unavailable.";
        }
        if (!this.client.isConnected()) {
            return "IPMI connection is not active.";
        }
        return null;
    }

    /**
     * 收集环境占位符值
     *
     * @return 环境占位符映射
     */
    private Map<String, String> environmentValues() {
        Map<String, String> values = new LinkedHashMap<>();
        ShellIpmiClient current = this.client;
        ShellConnect connect = current == null ? null : current.getShellConnect();
        String host = connect == null ? null : connect.hostIp();
        int port = connect == null ? -1 : connect.hostPort();
        values.put("name", value(connect == null ? null : connect.getName()));
        values.put("type", value(connect == null ? null : connect.getType()));
        values.put("host", value(host));
        values.put("port", StringUtil.isBlank(host)
                ? "-" : String.valueOf(port > 0 ? port : ShellIpmiClient.DEFAULT_PORT));
        values.put("user", value(connect == null ? null : connect.getUser()));
        values.put("state", current == null || current.getState() == null
                ? "-" : String.valueOf(current.getState()));
        values.put("cipherSuite", connect == null
                ? "-" : String.valueOf(ShellIpmiOptions.getCipherSuite(connect)));
        values.put("privilege", connect == null
                ? "-" : ShellIpmiOptions.getPrivilege(connect).name());
        values.put("retries", connect == null
                ? "-" : String.valueOf(ShellIpmiOptions.getRetries(connect)));
        values.put("messageTimeoutMs", connect == null
                ? "-" : String.valueOf(ShellIpmiOptions.getMessageTimeout(connect)));
        values.put("solAvailable", current == null ? "-" : String.valueOf(current.isSolAvailable()));
        return values;
    }

    /**
     * 格式化异常失败信息
     *
     * @param action 操作
     * @param ex     异常
     * @return 失败信息
     */
    private String failure(String action, Throwable ex) {
        if (ex == null) {
            return action + " failed.";
        }
        String message = ex.getMessage();
        StringBuilder result = new StringBuilder(action).append(" failed: ");
        if (ex instanceof IpmiCompletionCodeException codeException) {
            result.append("completion code 0x")
                    .append(String.format(Locale.ROOT, "%02X", codeException.rawCompletionCode()));
            if (!StringUtil.isBlank(message)) {
                result.append(" (").append(message).append(')');
            }
        } else if (StringUtil.isBlank(message)) {
            result.append(ex.getClass().getSimpleName());
        } else {
            result.append(message);
        }
        IpmiDiagnosis.Category category = IpmiDiagnosis.diagnose(ex);
        if (category != IpmiDiagnosis.Category.UNKNOWN) {
            result.append(" [diagnosis: ").append(category.name()).append(']');
        }
        return result.toString();
    }

    /**
     * 转换看门狗用途
     *
     * @param text 文本
     * @return 用途代码
     */
    private static int watchdogUse(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "bios_frb2" -> IpmiWatchdog.USE_BIOS_FRB2;
            case "bios_post" -> IpmiWatchdog.USE_BIOS_POST;
            case "os_load" -> IpmiWatchdog.USE_OS_LOAD;
            case "sms_os" -> IpmiWatchdog.USE_SMS_OS;
            case "oem" -> IpmiWatchdog.USE_OEM;
            default -> throw new IllegalArgumentException(
                    "use must be bios_frb2, bios_post, os_load, sms_os, or oem: " + text);
        };
    }

    /**
     * 转换看门狗超时动作
     *
     * @param text 文本
     * @return 动作代码
     */
    private static int watchdogAction(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "none" -> IpmiWatchdog.ACTION_NONE;
            case "hard_reset" -> IpmiWatchdog.ACTION_HARD_RESET;
            case "power_down" -> IpmiWatchdog.ACTION_POWER_DOWN;
            case "power_cycle" -> IpmiWatchdog.ACTION_POWER_CYCLE;
            default -> throw new IllegalArgumentException(
                    "action must be none, hard_reset, power_down, or power_cycle: " + text);
        };
    }

    /**
     * 转换看门狗预超时中断
     *
     * @param text 文本
     * @return 中断代码
     */
    private static int watchdogInterrupt(String text) {
        String value = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "none" -> IpmiWatchdog.PRE_NONE;
            case "smi" -> IpmiWatchdog.PRE_SMI;
            case "nmi" -> IpmiWatchdog.PRE_NMI;
            case "messaging" -> IpmiWatchdog.PRE_MESSAGING;
            default -> throw new IllegalArgumentException(
                    "preTimeoutInterrupt must be none, smi, nmi, or messaging: " + text);
        };
    }

    /**
     * 解析十六进制字节
     *
     * @param text  文本
     * @param label 字段名
     * @return 字节值
     */
    private static int parseHexByte(String text, String label) {
        if (StringUtil.isBlank(text)) {
            throw new IllegalArgumentException(label + " is required.");
        }
        String hex = text.trim();
        if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }
        if (!hex.matches("[0-9a-fA-F]{1,2}")) {
            throw new IllegalArgumentException(label + " must be a hexadecimal byte (00-FF): " + text);
        }
        return Integer.parseInt(hex, 16);
    }

    /**
     * 解析十六进制字节数组
     *
     * @param data     文本
     * @param maxBytes 最大字节数
     * @return 字节数组
     */
    private static int[] parseHexBytes(String data, int maxBytes) {
        if (StringUtil.isBlank(data)) {
            return new int[0];
        }
        String[] tokens = data.trim().split("\\s+");
        if (tokens.length > maxBytes) {
            throw new IllegalArgumentException("data must contain at most " + maxBytes + " bytes");
        }
        int[] bytes = new int[tokens.length];
        for (int index = 0; index < tokens.length; index++) {
            bytes[index] = parseHexByte(tokens[index], "data byte " + (index + 1));
        }
        return bytes;
    }

    /**
     * 解析温度实体 ID
     *
     * @param text 文本
     * @return 实体 ID，0 表示全部
     */
    private static int parseEntityId(String text) {
        if (StringUtil.isBlank(text)) {
            return 0;
        }
        String value = text.trim();
        int entity;
        try {
            entity = value.startsWith("0x") || value.startsWith("0X")
                    ? Integer.parseInt(value.substring(2), 16)
                    : Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "entityId must be a decimal or 0x hex number, 0 for all standard entities: " + text);
        }
        if (entity < 0 || entity > 255) {
            throw new IllegalArgumentException("entityId must be between 0 and 255: " + text);
        }
        return entity;
    }

    /**
     * 判断传感器是否异常
     *
     * @param row 传感器行
     * @return 异常返回 true
     */
    private static boolean isAbnormal(IpmiSensorRow row) {
        String status = row.getStatus();
        if ("CRITICAL".equals(status) || "NON_CRITICAL".equals(status)
                || "NON_RECOVERABLE".equals(status)) {
            return true;
        }
        String problem = row.getProblem();
        return problem != null && !"-".equals(problem);
    }

    /**
     * 关键字匹配
     *
     * @param keyword 小写关键字
     * @param values  候选字段
     * @return 匹配返回 true
     */
    private static boolean containsKeyword(String keyword, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 规范化结果数量限制
     *
     * @param value        传入值
     * @param defaultValue 默认值
     * @param max          最大值
     * @return 限制值
     */
    private static int normalizeLimit(int value, int defaultValue, int max) {
        if (value <= 0) {
            return defaultValue;
        }
        return Math.min(value, max);
    }

    /**
     * 空值兜底
     *
     * @param value 值
     * @return 文本
     */
    private static String value(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return text.isBlank() ? "-" : text;
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("ipmi_tool.txt");
        String environment = LLMUtil.readLlmText("ipmi_environment.txt");
        for (Map.Entry<String, String> entry : this.environmentValues().entrySet()) {
            environment = environment.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return base + "\n\n" + environment + "\n\n"
                + LLMUtil.languageSystemMessage() + "\n\n"
                + LLMUtil.executionSystemMessage(executionMode);
    }
}
