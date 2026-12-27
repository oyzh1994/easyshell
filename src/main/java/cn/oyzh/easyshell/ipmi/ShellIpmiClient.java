package cn.oyzh.easyshell.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.FruList;
import org.metricshub.ipmi.client.IpmiClient;
import org.metricshub.ipmi.client.IpmiCompletionCodeException;
import org.metricshub.ipmi.client.IpmiTimeoutException;
import org.metricshub.ipmi.client.RawRequest;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.SelEntryList;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.client.SensorList;
import org.metricshub.ipmi.client.SolConsole;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * IPMI 客户端（外置协议模块实现）。
 *
 * <p>基于 ipmi-java 的同步 {@link IpmiClient} 封装连接生命周期：启动时校验设备信息并尝试
 * 激活 Serial over LAN 控制台，终端标签页读写 SOL 控制台流，同时提供传感器、SEL、FRU、
 * 机箱状态与原始命令查询。客户端实现 {@link ModuleManaged}，关闭时归还模块租约。</p>
 *
 * <p>默认使用固定加密套件 3 建立会话，跳过 Get Channel Cipher Suites / Get Channel
 * Authentication Capabilities 能力发现：部分 BMC（例如 OpenIPMI 的 ipmi_sim）对会话建立前
 * 的 RMCP+ 能力查询以经典 RMCP 封包回复，ipmi-java 的能力发现流程会一直等待 RMCP+ 回包
 * 直至超时；固定套件直接进入 Open Session 可避免该问题。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiClient implements ShellBaseClient, ModuleManaged {

    /**
     * 默认 IPMI 端口
     */
    public static final int DEFAULT_PORT = 623;

    /**
     * 默认加密套件（RAKP-HMAC-SHA1 / 无加密）
     */
    public static final int DEFAULT_CIPHER_SUITE = 3;

    /**
     * 会话保活周期：部分 BMC（含 ipmi_sim）会话空闲约 30 秒即过期，ipmi-java 默认 30 秒保活
     * 刚好落在过期边界，空闲后首次操作会超时并丢弃会话；缩短到 10 秒确保空闲连接持续可用。
     */
    private static final Duration KEEP_ALIVE_INTERVAL = Duration.ofSeconds(10);

    /**
     * 单条消息等待应答超时上限（毫秒）
     */
    private static final long MAX_MESSAGE_TIMEOUT_MS = 2000L;

    /**
     * 消息无应答重发次数
     */
    private static final int MESSAGE_RETRIES = 2;

    /**
     * 连接建立后的常规操作总超时下限（毫秒），需覆盖重试与会话重建
     */
    private static final long MIN_OPERATION_TIMEOUT_MS = 20000L;

    /**
     * 完成码：命令不支持/非法命令
     */
    private static final int COMPLETION_CODE_INVALID_COMMAND = 0xC1;

    /**
     * 当前进程内活跃的 IPMI 客户端（用于 SOL 负载被同端点旧会话占用时的接管释放）
     */
    private static final Set<ShellIpmiClient> ACTIVE_CLIENTS = ConcurrentHashMap.newKeySet();

    /**
     * 连接
     */
    private final ShellConnect shellConnect;

    /**
     * ipmi-java 客户端
     */
    private IpmiClient ipmiClient;

    /**
     * SOL 控制台，BMC 不支持或端口不可达时为空
     */
    private SolConsole solConsole;

    /**
     * 最近一次错误
     */
    private Throwable lastError;

    /**
     * SOL 控制台打开失败的错误
     */
    private Throwable solError;

    /**
     * 模块租约：客户端存活期间保持 IPMI 模块加载器存活
     */
    private ModuleLease moduleLease;

    /**
     * 是否已关闭
     */
    private volatile boolean closed;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    /**
     * 构造 IPMI 客户端
     *
     * @param shellConnect 连接配置
     */
    public ShellIpmiClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected() || this.isConnecting()) {
            return;
        }
        try {
            this.state.set(ShellConnState.CONNECTING);
            this.solError = null;
            this.lastError = null;
            int timeoutMs = timeout > 0 ? timeout : this.connectTimeout();
            if (timeoutMs <= 0) {
                timeoutMs = 5000;
            }
            Duration deadline = Duration.ofMillis(timeoutMs);
            String user = this.shellConnect.getUser();
            String password = this.shellConnect.getPassword();
            // 取代说明：原固定使用 Administrator 特权、套件 3、重试 MESSAGE_RETRIES 与
            // min(2000, 连接超时/2) 的消息超时；现从 ShellConnect.extras 读取高级选项
            // （ShellIpmiOptions），缺省值保持与原行为一致（套件 3、Administrator、重试 2、
            // 消息超时 2000ms），且消息超时不超过连接超时以避免校验阶段被外层提前中断。
            int cipherSuite = ShellIpmiOptions.getCipherSuite(this.shellConnect);
            PrivilegeLevel privilege = ShellIpmiOptions.getPrivilege(this.shellConnect);
            int retries = ShellIpmiOptions.getRetries(this.shellConnect);
            long messageTimeoutMs = Math.max(ShellIpmiOptions.MIN_MESSAGE_TIMEOUT_MS,
                    Math.min(ShellIpmiOptions.getMessageTimeout(this.shellConnect), Math.min(timeoutMs, ShellIpmiOptions.MAX_MESSAGE_TIMEOUT_MS)));
            long operationTimeoutMs = Math.max(timeoutMs, MIN_OPERATION_TIMEOUT_MS);
            int port = this.shellConnect.hostPort();
            if (port <= 0) {
                port = DEFAULT_PORT;
            }
            IpmiClient client = IpmiClient.builder(this.shellConnect.hostIp())
                    .port(port)
                    .credentials(user == null ? "" : user,
                            password == null ? new char[0] : password.toCharArray())
                    .privilege(privilege)
                    .cipherSuite(cipherSuite)
                    .timeout(Duration.ofMillis(operationTimeoutMs))
                    .messageTimeout(Duration.ofMillis(messageTimeoutMs))
                    .retries(retries)
                    .keepAlive(KEEP_ALIVE_INTERVAL)
                    .build();
            this.ipmiClient = client;
            // 读取设备信息，验证认证、权限与 RMCP+ 会话；连接阶段仍受调用方给出的 timeout 约束
            validateConnection(client, timeoutMs);
            // 取代说明：原直接调用 client.deviceId()，且客户端 timeout/messageTimeout 同为连接超时，
            // 单次丢包或重试即触发外层超时并丢弃会话；现使用操作总超时 + 短消息超时重试 + 保活，
            // 首次校验经 validateConnection 在连接超时窗口内执行。原代码如下：
            // IpmiClient client = IpmiClient.builder(this.shellConnect.hostIp())
            //         .port(port)
            //         .credentials(user == null ? "" : user,
            //                 password == null ? new char[0] : password.toCharArray())
            //         .privilege(PrivilegeLevel.Administrator)
            //         .cipherSuite(DEFAULT_CIPHER_SUITE)
            //         .timeout(deadline)
            //         .messageTimeout(messageTimeout)
            //         .build();
            // client.deviceId();
            // 激活 SOL 控制台；不支持 SOL 的 BMC 或 623/UDP 不可达时仍保留管理能力，仅终端不可用
            try {
                this.solConsole = this.openSolConsole(client, deadline);
            } catch (Throwable ex) {
                this.solConsole = null;
                this.solError = ex;
                JulLog.warn("IPMI SOL console unavailable: {}", ex.getMessage());
                JulLog.debug("IPMI SOL open failed", ex);
            }
            this.state.set(ShellConnState.CONNECTED);
            ACTIVE_CLIENTS.add(this);
            // 添加到状态监听器队列
            ShellClientChecker.push(this);
        } catch (Throwable ex) {
            this.lastError = ex;
            this.state.set(ShellConnState.FAILED);
            ACTIVE_CLIENTS.remove(this);
            this.releaseResources();
            throw ex;
        } finally {
            // 执行一次gc，快速回收内存
            SystemUtil.gc();
        }
    }

    /**
     * 按调用方给出的连接超时校验会话（执行 Get Device ID）。
     *
     * <p>ipmi-java 的操作超时在构建客户端时固定；为避免持久客户端后续操作被连接超时限制，
     * 客户端使用较长的操作总超时，而首次校验单独在连接超时窗口内执行。</p>
     *
     * @param client     ipmi-java 客户端
     * @param timeoutMs  连接超时毫秒
     * @throws Throwable 校验失败异常
     */
    private static void validateConnection(IpmiClient client, int timeoutMs) throws Throwable {
        ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "ipmi-connect-check");
            thread.setDaemon(true);
            return thread;
        });
        try {
            Future<?> future = executor.submit(client::deviceId);
            try {
                future.get(timeoutMs, TimeUnit.MILLISECONDS);
            } catch (TimeoutException ex) {
                future.cancel(true);
                throw new IpmiTimeoutException("The IPMI connection to " + client.host()
                        + " did not complete within " + Duration.ofMillis(timeoutMs));
            } catch (ExecutionException ex) {
                throw ex.getCause() == null ? ex : ex.getCause();
            } catch (InterruptedException ex) {
                future.cancel(true);
                Thread.currentThread().interrupt();
                throw ex;
            }
        } finally {
            executor.shutdownNow();
        }
    }

    /**
     * 打开 SOL 控制台。
     *
     * <p>SOL 负载实例在 BMC 侧为独占资源：当同端点的旧客户端（例如刷新重连时尚未完全关闭的
     * 旧会话、快速关闭后异步释放中的客户端或重复打开的同一连接标签页）仍持有 SOL 负载时，
     * BMC 会返回 “The SOL payload is in use by another session”。此时先释放同端点其它客户端的
     * SOL 控制台并重试，仍失败则关闭这些旧客户端后再重试一次，避免旧会话泄漏导致 SOL 永久不可用。</p>
     *
     * @param client   ipmi-java 客户端
     * @param deadline 超时时间
     * @return SOL 控制台
     * @throws Throwable 打开失败异常
     */
    private SolConsole openSolConsole(IpmiClient client, Duration deadline) throws Throwable {
        try {
            return client.sol().timeout(deadline).open();
        } catch (Throwable first) {
            if (!isSolInUse(first)) {
                throw first;
            }
            List<ShellIpmiClient> peers = this.sameEndpointClients();
            if (peers.isEmpty()) {
                throw first;
            }
            // 先只释放同端点旧客户端的 SOL 控制台（保留其管理会话），再重试
            for (ShellIpmiClient peer : peers) {
                peer.releaseSolConsole();
            }
            try {
                return client.sol().timeout(deadline).open();
            } catch (Throwable second) {
                // 旧客户端 SOL 未释放成功，关闭旧客户端（释放会话）后再重试一次
                for (ShellIpmiClient peer : peers) {
                    IOUtil.close(peer);
                }
                try {
                    return client.sol().timeout(deadline).open();
                } catch (Throwable third) {
                    third.addSuppressed(first);
                    throw third;
                }
            }
        }
    }

    /**
     * 判断 SOL 打开失败是否由 SOL 负载被其它会话占用导致。
     *
     * @param error 错误
     * @return 是返回 true
     */
    private static boolean isSolInUse(Throwable error) {
        Throwable current = error;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && (message.contains("in use by another session")
                    || message.contains("held by a console this client already opened"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 获取同端点的其它活跃 IPMI 客户端。
     *
     * @return 同端点其它客户端列表
     */
    private List<ShellIpmiClient> sameEndpointClients() {
        List<ShellIpmiClient> peers = new ArrayList<>();
        String host = this.shellConnect.hostIp();
        int port = this.shellConnect.hostPort();
        if (port <= 0) {
            port = DEFAULT_PORT;
        }
        for (ShellIpmiClient client : ACTIVE_CLIENTS) {
            if (client == this || !client.isConnected()) {
                continue;
            }
            // 仅接管同一连接的旧会话（刷新重连/快速重连），避免测试连接或其它连接标签页
            // 抢占已有终端正在使用的 SOL 负载；不同连接共用同一 BMC 时 SOL 占用由 BMC 仲裁
            if (!sameConnection(client.shellConnect, this.shellConnect)) {
                continue;
            }
            String otherHost = client.shellConnect.hostIp();
            int otherPort = client.shellConnect.hostPort();
            if (otherPort <= 0) {
                otherPort = DEFAULT_PORT;
            }
            boolean sameHost = host == null ? otherHost == null : host.equalsIgnoreCase(otherHost);
            if (sameHost && port == otherPort) {
                peers.add(client);
            }
        }
        return peers;
    }

    /**
     * 判断两个连接配置是否指向同一连接记录（同一对象或相同非空 ID）。
     *
     * @param first  连接1
     * @param second 连接2
     * @return 同一连接返回 true
     */
    private static boolean sameConnection(ShellConnect first, ShellConnect second) {
        if (first == second) {
            return true;
        }
        if (first == null || second == null) {
            return false;
        }
        String firstId = first.getId();
        String secondId = second.getId();
        return firstId != null && !firstId.isBlank()
                && firstId.equals(secondId);
    }

    /**
     * 释放 SOL 控制台（停用 BMC 侧 SOL 负载），保持主会话与管理能力。
     */
    public synchronized void releaseSolConsole() {
        SolConsole console = this.solConsole;
        this.solConsole = null;
        if (console != null) {
            IOUtil.close(console);
        }
    }

    /**
     * 写入数据到 SOL 控制台
     *
     * @param data 数据
     */
    public void write(byte[] data) {
        SolConsole console = this.solConsole;
        if (data == null || console == null || console.deactivated()) {
            return;
        }
        try {
            console.output().write(data);
        } catch (IOException ex) {
            this.lastError = ex;
            JulLog.warn("IPMI SOL write error: {}", ex.getMessage());
        }
    }

    /**
     * 写入数据到 SOL 控制台
     *
     * @param str 字符串
     */
    public void write(String str) {
        if (str != null) {
            this.write(str.getBytes(this.getCharset()));
        }
    }

    /**
     * 获取 SOL 输入流
     *
     * @return SOL 控制台输入流，未激活返回 null
     */
    public InputStream getSolInputStream() {
        SolConsole console = this.solConsole;
        return console == null || console.deactivated() ? null : console.input();
    }

    /**
     * SOL 控制台是否可用
     *
     * @return 可用返回 true
     */
    public boolean isSolAvailable() {
        SolConsole console = this.solConsole;
        return console != null && !console.deactivated();
    }

    /**
     * 获取设备信息
     *
     * @return 设备信息
     */
    public DeviceId deviceId() {
        return this.requireClient().deviceId();
    }

    /**
     * 获取机箱状态
     *
     * @return 机箱状态
     */
    public ChassisStatus chassisStatus() {
        return this.requireClient().chassisStatus();
    }

    /**
     * 获取全部传感器
     *
     * @return 传感器列表
     */
    public List<Sensor> sensors() {
        SensorList list = this.requireClient().sensors().execute();
        return new ArrayList<>(list);
    }

    /**
     * 获取全部 FRU
     *
     * @return FRU 列表
     */
    public List<Fru> frus() {
        FruList list = this.requireClient().frus().execute();
        return new ArrayList<>(list);
    }

    /**
     * 获取全部 SEL 记录
     *
     * @return SEL 列表
     */
    public List<SelEntry> sel() {
        SelEntryList list = this.requireClient().sel().execute();
        return new ArrayList<>(list);
    }

    /**
     * 控制机箱电源
     *
     * @param command 电源指令
     */
    public void chassisControl(PowerCommand command) {
        this.requireClient().chassisControl(command);
    }

    /**
     * 机箱识别灯闪烁指定秒数（0 关闭）
     *
     * @param seconds 秒数 0-255
     */
    public void chassisIdentify(int seconds) {
        this.requireClient().chassisIdentify(seconds);
    }

    /**
     * 机箱识别灯持续开启
     */
    public void chassisIdentifyForever() {
        this.requireClient().chassisIdentifyForever();
    }

    /**
     * 获取开机时长（Get POH Counter 0x06/0x0F）。
     *
     * @return 开机时长，BMC 不支持（Invalid Command 0xC1）时返回 null
     */
    public IpmiPohInfo poh() {
        try {
            RawResponse response = this.raw(0x06, 0x0F);
            byte[] data = response.data();
            if (data == null || data.length < 5) {
                return null;
            }
            int minutesPerCount = data[0] & 0xFF;
            long count = ((long) (data[1] & 0xFF))
                    | ((long) (data[2] & 0xFF) << 8)
                    | ((long) (data[3] & 0xFF) << 16)
                    | ((long) (data[4] & 0xFF) << 24);
            return new IpmiPohInfo(minutesPerCount, count);
        } catch (IpmiCompletionCodeException ex) {
            // 部分 BMC 不支持 Get POH Counter，优雅降级
            return null;
        }
    }

    /**
     * 获取上次重启原因（Get System Restart Cause 0x06/0x07）。
     *
     * @return 重启原因文本，BMC 不支持时返回 null
     */
    public String restartCause() {
        try {
            RawResponse response = this.raw(0x06, 0x07);
            byte[] data = response.data();
            if (data == null || data.length == 0) {
                return null;
            }
            return restartCauseName(data[0] & 0xFF);
        } catch (IpmiCompletionCodeException ex) {
            // 部分 BMC 不支持 Get System Restart Cause，优雅降级
            return null;
        }
    }

    /**
     * 解析重启原因代码。
     *
     * @param cause IPMI 2.0 表 22-16 重启原因代码
     * @return 原因名称
     */
    private static String restartCauseName(int cause) {
        return switch (cause) {
            case 0x01 -> "Unknown";
            case 0x02 -> "Chassis control command";
            case 0x03 -> "Power button";
            case 0x04 -> "Watchdog";
            case 0x05 -> "Hard reset";
            case 0x06 -> "Power cycle";
            case 0x07 -> "Warm reset";
            case 0x08 -> "Push button reset";
            case 0x09 -> "AC power restored";
            default -> String.format("Cause 0x%02X", cause);
        };
    }

    /**
     * 获取 SEL 时间（Get SEL Time 0x0A/0x48）。
     *
     * @return SEL 时间，不可用时返回 null
     */
    public Instant selTime() {
        try {
            return this.requireClient().selTime().orElse(null);
        } catch (IpmiCompletionCodeException ex) {
            return null;
        }
    }

    /**
     * 将 BMC SEL 时钟同步为当前系统时间（Set SEL Time 0x0A/0x49）。
     */
    public void syncSelTime() {
        this.setSelTime(Instant.now());
    }

    /**
     * 设置 BMC SEL 时钟。
     *
     * @param time 目标时间
     */
    public void setSelTime(Instant time) {
        long seconds = (time == null ? Instant.now() : time).getEpochSecond();
        RawResponse response = this.raw(0x0A, 0x49,
                (int) (seconds & 0xFF),
                (int) ((seconds >> 8) & 0xFF),
                (int) ((seconds >> 16) & 0xFF),
                (int) ((seconds >> 24) & 0xFF));
        if (response.rawCompletionCode() != 0) {
            throw new IllegalStateException(String.format(
                    "Set SEL Time failed, completion code 0x%02X", response.rawCompletionCode()));
        }
    }

    /**
     * 清空 SEL（Reserve SEL 0x0A/0x42 + Clear SEL 0x0A/0x47）。
     *
     * <p>ipmi_sim 等 BMC 要求先申请保留 ID（清除期间独占 SEL），再携带保留 ID、
     * 'C' 'L' 'R' 魔数与 0xAA（发起擦除）执行清除。</p>
     */
    public void clearSel() {
        RawResponse reserve = this.raw(0x0A, 0x42);
        byte[] data = reserve.data();
        int reservationId = 0;
        // 部分 BMC 未实现 Reserve SEL 会返回非 0 完成码，按规范可用保留 ID 0 执行清除
        if (reserve.rawCompletionCode() == 0 && data != null && data.length >= 2) {
            reservationId = (data[0] & 0xFF) | ((data[1] & 0xFF) << 8);
        }
        // 第 6 字节必须为 0xAA（initiate erase）；0x00 仅查询擦除进度，不会真正清空 SEL
        RawResponse response = this.raw(0x0A, 0x47,
                reservationId & 0xFF,
                (reservationId >> 8) & 0xFF,
                0x43, 0x4C, 0x52,
                0xAA);
        if (response.rawCompletionCode() != 0) {
            throw new IllegalStateException(String.format(
                    "Clear SEL failed, completion code 0x%02X", response.rawCompletionCode()));
        }
    }

    /**
     * 获取启动选项（Get System Boot Options 参数 5）。
     *
     * @return 启动选项，响应不足时返回 null
     */
    public IpmiBootSetting bootSetting() {
        RawResponse response = this.raw(0x00, 0x09, 0x05, 0x00, 0x00);
        byte[] data = response.data();
        if (response.rawCompletionCode() != 0 || data == null || data.length < 4) {
            return null;
        }
        int flags = data[2] & 0xFF;
        int selector = data[3] & 0xFF;
        return new IpmiBootSetting(
                IpmiBootDevice.fromSelector(selector),
                (flags & 0x40) != 0,
                (flags & 0x80) != 0);
    }

    /**
     * 设置下次启动设备（Set System Boot Options 参数 5）。
     *
     * @param device     启动设备
     * @param persistent true 永久生效，false 仅下次启动
     */
    public void setBootDevice(IpmiBootDevice device, boolean persistent) {
        int flags = 0x80 | (persistent ? 0x40 : 0);
        int selector = device == null ? 0 : device.selector();
        RawResponse response = this.raw(0x00, 0x08, 0x05, flags, selector, 0x00, 0x00, 0x00, 0x00);
        if (response.rawCompletionCode() != 0) {
            throw new IllegalStateException(String.format(
                    "Set System Boot Options failed, completion code 0x%02X", response.rawCompletionCode()));
        }
    }

    /**
     * BMC 自检（Get Self Test Results，App 0x06/0x04）。
     *
     * @return 自检结果，BMC 不支持该命令（0xC1）时返回 null
     */
    public IpmiSelfTestResult selfTest() {
        RawResponse response = this.raw(0x06, 0x04);
        int code = response.rawCompletionCode();
        if (code == COMPLETION_CODE_INVALID_COMMAND) {
            return null;
        }
        if (code != 0) {
            throw new IllegalStateException(String.format(
                    "Get Self Test Results failed, completion code 0x%02X", code));
        }
        return IpmiSelfTestResult.parse(response.data());
    }

    /**
     * BMC 冷复位（Cold Reset，App 0x06/0x02）。
     *
     * @throws UnsupportedOperationException BMC 不支持该命令时抛出
     */
    public void coldReset() {
        this.resetCommand(0x02, "Cold Reset");
    }

    /**
     * BMC 热复位（Warm Reset，App 0x06/0x03）。
     *
     * @throws UnsupportedOperationException BMC 不支持该命令时抛出
     */
    public void warmReset() {
        this.resetCommand(0x03, "Warm Reset");
    }

    /**
     * 发送 BMC 复位命令。
     *
     * @param command 命令码
     * @param name    命令名称
     */
    private void resetCommand(int command, String name) {
        RawResponse response = this.raw(0x06, command);
        int code = response.rawCompletionCode();
        if (code == COMPLETION_CODE_INVALID_COMMAND) {
            throw new UnsupportedOperationException(name + " is not supported by the BMC (completion code 0xC1)");
        }
        if (code != 0) {
            throw new IllegalStateException(String.format("%s failed, completion code 0x%02X", name, code));
        }
    }

    /**
     * 获取看门狗状态（Get Watchdog Timer，App 0x06/0x25）。
     *
     * @return 看门狗状态，BMC 不支持该命令（0xC1）时返回 null
     */
    public IpmiWatchdog watchdog() {
        RawResponse response = this.raw(0x06, 0x25);
        int code = response.rawCompletionCode();
        if (code == COMPLETION_CODE_INVALID_COMMAND) {
            return null;
        }
        if (code != 0) {
            throw new IllegalStateException(String.format(
                    "Get Watchdog Timer failed, completion code 0x%02X", code));
        }
        return IpmiWatchdog.parse(response.data());
    }

    /**
     * 设置看门狗（Set Watchdog Timer，App 0x06/0x24）。
     *
     * @param use                   用途（1-5，见 IpmiWatchdog.USE_*）
     * @param action                超时动作（0-3，见 IpmiWatchdog.ACTION_*）
     * @param preTimeoutInterval    预超时间隔（秒）
     * @param preTimeoutInterrupt   预超时中断类型（0-3，见 IpmiWatchdog.PRE_*）
     * @param countdownSeconds      超时倒计时（秒），0 表示停止
     * @throws UnsupportedOperationException BMC 不支持该命令时抛出
     */
    public void setWatchdog(int use, int action, int preTimeoutInterval, int preTimeoutInterrupt,
                            double countdownSeconds) {
        if (use < IpmiWatchdog.USE_BIOS_FRB2 || use > IpmiWatchdog.USE_OEM) {
            throw new IllegalArgumentException("Invalid watchdog timer use: " + use);
        }
        if (action < IpmiWatchdog.ACTION_NONE || action > IpmiWatchdog.ACTION_POWER_CYCLE) {
            throw new IllegalArgumentException("Invalid watchdog timeout action: " + action);
        }
        if (preTimeoutInterrupt < IpmiWatchdog.PRE_NONE || preTimeoutInterrupt > IpmiWatchdog.PRE_MESSAGING) {
            throw new IllegalArgumentException("Invalid pre-timeout interrupt: " + preTimeoutInterrupt);
        }
        int rawCountdown = (int) Math.round(Math.max(0, countdownSeconds) * 10.0);
        rawCountdown = Math.max(0, Math.min(0xFFFF, rawCountdown));
        int preInterval = Math.max(0, Math.min(0xFF, preTimeoutInterval));
        int actionFlags = (action & 0x07) | ((preTimeoutInterrupt & 0x07) << 4);
        // 倒计时大于 0 表示启动定时器，Timer Use 字节需置 Timer Running 位（bit6），
        // 停止时（倒计时为 0）不置该位
        int useFlags = (use & 0x07) | (rawCountdown > 0 ? IpmiWatchdog.USE_FLAG_RUNNING : 0);
        RawResponse response = this.raw(0x06, 0x24,
                useFlags,
                actionFlags,
                preInterval,
                0x00,
                rawCountdown & 0xFF,
                (rawCountdown >> 8) & 0xFF);
        int code = response.rawCompletionCode();
        if (code == COMPLETION_CODE_INVALID_COMMAND) {
            throw new UnsupportedOperationException(
                    "Set Watchdog Timer is not supported by the BMC (completion code 0xC1)");
        }
        if (code != 0) {
            throw new IllegalStateException(String.format(
                    "Set Watchdog Timer failed, completion code 0x%02X", code));
        }
    }

    /**
     * 设置看门狗（无预超时中断）。
     *
     * @param use              用途（1-5）
     * @param action           超时动作（0-3）
     * @param countdownSeconds 超时倒计时（秒）
     */
    public void setWatchdog(int use, int action, double countdownSeconds) {
        this.setWatchdog(use, action, 0, IpmiWatchdog.PRE_NONE, countdownSeconds);
    }

    /**
     * 停止看门狗（保留当前用途，倒计时清零）。
     */
    public void stopWatchdog() {
        int use = IpmiWatchdog.USE_SMS_OS;
        try {
            IpmiWatchdog current = this.watchdog();
            if (current != null && current.getTimerUse() >= IpmiWatchdog.USE_BIOS_FRB2
                    && current.getTimerUse() <= IpmiWatchdog.USE_OEM) {
                use = current.getTimerUse();
            }
        } catch (RuntimeException ex) {
            JulLog.debug("IPMI watchdog query before stop failed: {}", ex.getMessage());
        }
        this.setWatchdog(use, IpmiWatchdog.ACTION_NONE, 0, IpmiWatchdog.PRE_NONE, 0);
    }

    /**
     * 重置看门狗倒计时（Reset Watchdog Timer，App 0x06/0x22）。
     *
     * @throws UnsupportedOperationException BMC 不支持该命令时抛出
     */
    public void resetWatchdog() {
        RawResponse response = this.raw(0x06, 0x22);
        int code = response.rawCompletionCode();
        if (code == COMPLETION_CODE_INVALID_COMMAND) {
            throw new UnsupportedOperationException(
                    "Reset Watchdog Timer is not supported by the BMC (completion code 0xC1)");
        }
        if (code != 0) {
            throw new IllegalStateException(String.format(
                    "Reset Watchdog Timer failed, completion code 0x%02X", code));
        }
    }

    /**
     * 读取可选命令响应数据：完成码非 0 或异常时返回 null。
     *
     * @param networkFunction 网络功能码
     * @param command         命令码
     * @param data            请求数据
     * @return 响应数据（不含完成码），不可用返回 null
     */
    private byte[] optionalRawData(int networkFunction, int command, int... data) {
        try {
            RawResponse response = this.raw(networkFunction, command, data);
            if (response.rawCompletionCode() != 0) {
                return null;
            }
            return response.data();
        } catch (RuntimeException ex) {
            JulLog.debug("IPMI optional command 0x{:02X}/0x{:02X} failed: {}",
                    networkFunction, command, ex.getMessage());
            return null;
        }
    }

    /**
     * 获取 LAN/网络配置（Get Channel Info 0x06/0x42 与 Get LAN Configuration Parameters 0x0C/0x02）。
     *
     * @return 网络配置，全部不可用时返回 null
     */
    public IpmiLanConfig lanConfig() {
        byte[] channelInfo = this.optionalRawData(0x06, 0x42, 0x0E);
        int channel = IpmiLanConfig.resolveChannel(channelInfo);
        byte[] ip = this.optionalRawData(0x0C, 0x02, channel, 0x01, 0x00, 0x00);
        byte[] subnet = this.optionalRawData(0x0C, 0x02, channel, 0x02, 0x00, 0x00);
        byte[] gateway = this.optionalRawData(0x0C, 0x02, channel, 0x03, 0x00, 0x00);
        byte[] mac = this.optionalRawData(0x0C, 0x02, channel, 0x04, 0x00, 0x00);
        byte[] vlan = this.optionalRawData(0x0C, 0x02, channel, 0x0C, 0x00, 0x00);
        if (channelInfo == null && ip == null && subnet == null
                && gateway == null && mac == null && vlan == null) {
            return null;
        }
        return IpmiLanConfig.parse(channel, channelInfo, ip, subnet, gateway, mac, vlan);
    }

    /**
     * 获取用户列表（Get User Access 0x06/0x44 与 Get User Name 0x06/0x46）。
     *
     * @return 有效用户列表（含用户名、IPMI 消息权限或非 0 权限）
     */
    public List<IpmiUserAccount> users() {
        List<IpmiUserAccount> accounts = new ArrayList<>();
        // 优先使用 Get Channel Info 返回的实际 LAN 通道号，避免真实机型 LAN 通道非 1 时查询不到
        byte[] channelInfo = this.optionalRawData(0x06, 0x42, 0x0E);
        int channel = IpmiLanConfig.resolveChannel(channelInfo);
        byte[] first = this.optionalRawData(0x06, 0x44, channel, 0x01);
        if (first == null) {
            return accounts;
        }
        int maxUsers = IpmiUserAccount.maxUserIds(first);
        if (maxUsers <= 0) {
            maxUsers = 15;
        }
        maxUsers = Math.min(maxUsers, 63);
        for (int userId = 1; userId <= maxUsers; userId++) {
            byte[] access = userId == 1 ? first : this.optionalRawData(0x06, 0x44, channel, userId);
            if (access == null || access.length == 0) {
                continue;
            }
            int accessByte = access.length == 2
                    ? access[1] & 0xFF : access[access.length - 1] & 0xFF;
            if (accessByte == 0) {
                continue;
            }
            byte[] name = this.optionalRawData(0x06, 0x46, userId);
            IpmiUserAccount account = IpmiUserAccount.parse(userId, access, name);
            if (account.hasAccess()) {
                accounts.add(account);
            }
        }
        return accounts;
    }

    /**
     * 获取 DCMI 能力信息（Get DCMI Capabilities Info，0x2C/0x01）。
     *
     * @return 能力信息，BMC 不支持时返回 null
     */
    public IpmiDcmiCapabilities dcmiCapabilities() {
        byte[] data = this.optionalRawData(0x2C, 0x01, 0xDC, 0x01);
        return data == null ? null : IpmiDcmiCapabilities.parse(data);
    }

    /**
     * 获取 DCMI 功耗读数（Get Power Reading，0x2C/0x02）。
     *
     * @return 功耗读数，BMC 不支持时返回 null
     */
    public IpmiDcmiPowerReading dcmiPowerReading() {
        byte[] data = this.optionalRawData(0x2C, 0x02, 0xDC, 0x01, 0x00, 0x00);
        return data == null ? null : IpmiDcmiPowerReading.parse(data);
    }

    /**
     * 获取 DCMI 温度读数（Get Temperature Readings，0x2C/0x10）。
     *
     * @param entityId 实体 ID（0x40 进风口、0x41 CPU、0x42 主板）
     * @return 温度读数列表，BMC 不支持时返回空列表
     */
    public List<IpmiDcmiTemperature> dcmiTemperatureReadings(int entityId) {
        List<IpmiDcmiTemperature> readings = new ArrayList<>();
        int offset = 0;
        int total = -1;
        for (int page = 0; page < 8; page++) {
            byte[] data = this.optionalRawData(0x2C, 0x10, 0xDC, 0x01, entityId, 0x00, offset);
            if (data == null || data.length < 3) {
                break;
            }
            if (total < 0) {
                total = data[1] & 0xFF;
            }
            int sets = data[2] & 0xFF;
            if (sets <= 0) {
                break;
            }
            readings.addAll(IpmiDcmiTemperature.parse(entityId, data));
            offset += sets;
            if (offset >= total) {
                break;
            }
        }
        return readings;
    }

    /**
     * 发送原始 IPMI 命令
     *
     * @param networkFunction 网络功能码
     * @param command         命令码
     * @param data            数据字节
     * @return 响应
     */
    public RawResponse raw(int networkFunction, int command, int... data) {
        RawRequest request = this.requireClient().raw(networkFunction, command);
        if (data != null && data.length > 0) {
            request = request.data(data);
        }
        return request.execute();
    }

    /**
     * 获取已连接的客户端
     *
     * @return 客户端
     */
    private IpmiClient requireClient() {
        IpmiClient client = this.ipmiClient;
        if (client == null) {
            throw new IllegalStateException("IPMI client is not connected");
        }
        return client;
    }

    /**
     * 释放底层资源
     */
    private void releaseResources() {
        SolConsole console = this.solConsole;
        this.solConsole = null;
        IOUtil.close(console);
        IpmiClient client = this.ipmiClient;
        this.ipmiClient = null;
        IOUtil.close(client);
    }

    @Override
    public synchronized void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        ACTIVE_CLIENTS.remove(this);
        try {
            this.releaseResources();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("IPMI client close error.", ex);
        } finally {
            try {
                this.state.set(ShellConnState.CLOSED);
                this.removeStateListener(this.stateListener);
                this.stateProperty().unbind();
            } finally {
                // 连接关闭后归还模块租约，空闲宽限期满由加载器池回收类元数据
                ModuleLease lease = this.moduleLease;
                this.moduleLease = null;
                if (lease != null) {
                    lease.close();
                }
            }
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public boolean isConnected() {
        return this.ipmiClient != null && this.state.get() == ShellConnState.CONNECTED;
    }

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 获取最后错误码
     *
     * @return 错误码
     */
    public Integer getLastErrorCode() {
        Throwable error = this.lastError;
        if (error instanceof IpmiCompletionCodeException ex) {
            return ex.rawCompletionCode();
        }
        return error == null ? 0 : 1;
    }

    /**
     * 获取最后错误位置
     *
     * @return 错误位置
     */
    public Integer getLastErrorLocation() {
        Throwable error = this.lastError;
        if (error instanceof IpmiCompletionCodeException ex) {
            return ex.networkFunction() == null ? ex.command() : ex.networkFunction().getCode() * 256 + ex.command();
        }
        return null;
    }

    /**
     * 获取 SOL 控制台打开失败的错误
     *
     * @return 错误
     */
    public Throwable getSolError() {
        return this.solError;
    }

    /**
     * 获取最近一次错误
     *
     * @return 错误
     */
    public Throwable getLastError() {
        return this.lastError;
    }

    /**
     * 获取最近一次连接失败的诊断类别
     *
     * @return 诊断类别
     */
    public IpmiDiagnosis.Category getLastDiagnosis() {
        return IpmiDiagnosis.diagnose(this.lastError);
    }

    @Override
    public void onModuleLease(ModuleLease lease) {
        this.moduleLease = lease;
    }
}
