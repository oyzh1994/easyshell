package cn.oyzh.easyshell.ipmi;

import cn.oyzh.common.log.JulLog;
import org.metricshub.ipmi.core.coding.Decoder;
import org.metricshub.ipmi.core.coding.Encoder;
import org.metricshub.ipmi.core.coding.commands.IpmiVersion;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;
import org.metricshub.ipmi.core.coding.commands.session.GetChannelAuthenticationCapabilities;
import org.metricshub.ipmi.core.coding.commands.session.GetChannelAuthenticationCapabilitiesResponseData;
import org.metricshub.ipmi.core.coding.protocol.AuthenticationType;
import org.metricshub.ipmi.core.coding.protocol.decoder.Protocolv15Decoder;
import org.metricshub.ipmi.core.coding.protocol.encoder.Protocolv15Encoder;
import org.metricshub.ipmi.core.coding.security.CipherSuite;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * IPMI 局域网发现：向目标主机发送 RMCP Get Channel Authentication Capabilities
 * （IPMI 1.5 无会话格式，IPMI 2.0 规范要求的通用发现请求），根据响应识别 IPMI BMC。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiLanDiscovery {

    /**
     * 默认 IPMI 端口
     */
    public static final int DEFAULT_PORT = 623;

    /**
     * 单主机默认等待超时（毫秒）
     */
    public static final int DEFAULT_TIMEOUT_MS = 800;

    /**
     * 单次扫描允许的最大地址数量
     */
    public static final int MAX_HOSTS = 1024;

    /**
     * 最大并发探测线程数
     */
    private static final int MAX_THREADS = 32;

    /**
     * CIDR 正则
     */
    private static final Pattern CIDR_PATTERN = Pattern.compile(
            "^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})/(\\d{1,2})$");

    /**
     * 探测请求包（协议与输入无关，构造一次复用）
     */
    private static final byte[] PROBE_PACKET = createProbePacket();

    /**
     * 私有构造
     */
    private IpmiLanDiscovery() {
    }

    /**
     * 创建探测请求包
     *
     * @return 请求字节
     */
    private static byte[] createProbePacket() {
        try {
            GetChannelAuthenticationCapabilities request = new GetChannelAuthenticationCapabilities(
                    IpmiVersion.V15, IpmiVersion.V20, CipherSuite.forId(3), PrivilegeLevel.User, (byte) 0x0E);
            return Encoder.encode(new Protocolv15Encoder(), request, 1, 0, 0);
        } catch (Exception ex) {
            throw new IllegalStateException("create IPMI discovery probe failed", ex);
        }
    }

    /**
     * 扫描目标并返回发现的设备。
     *
     * @param targetSpec 目标（IP、主机名或 CIDR，逗号/空格分隔多个）
     * @param port       端口
     * @param timeoutMs  单主机等待超时（毫秒）
     * @return 发现的设备列表（按目标顺序）
     */
    public static List<IpmiDiscoveredDevice> discover(String targetSpec, int port, int timeoutMs) {
        List<String> hosts = expandTargets(targetSpec);
        int wait = timeoutMs <= 0 ? DEFAULT_TIMEOUT_MS : timeoutMs;
        int listenPort = port <= 0 ? DEFAULT_PORT : port;
        List<IpmiDiscoveredDevice> result = new ArrayList<>();
        if (hosts.isEmpty()) {
            return result;
        }
        int threads = Math.min(MAX_THREADS, hosts.size());
        ExecutorService executor = Executors.newFixedThreadPool(threads, runnable -> {
            Thread thread = new Thread(runnable, "ipmi-discovery");
            thread.setDaemon(true);
            return thread;
        });
        try {
            List<Future<IpmiDiscoveredDevice>> futures = new ArrayList<>(hosts.size());
            for (String host : hosts) {
                Callable<IpmiDiscoveredDevice> task = () -> probe(host, listenPort, wait);
                futures.add(executor.submit(task));
            }
            for (Future<IpmiDiscoveredDevice> future : futures) {
                try {
                    IpmiDiscoveredDevice device = future.get(wait + 500L, TimeUnit.MILLISECONDS);
                    if (device != null) {
                        result.add(device);
                    }
                } catch (Exception ex) {
                    future.cancel(true);
                }
            }
        } finally {
            executor.shutdownNow();
        }
        return result;
    }

    /**
     * 探测单台主机。
     *
     * @param host      主机地址
     * @param port      端口
     * @param timeoutMs 超时（毫秒）
     * @return 发现的设备，无响应或响应非法返回 null
     */
    private static IpmiDiscoveredDevice probe(String host, int port, int timeoutMs) {
        long start = System.currentTimeMillis();
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(timeoutMs);
            InetAddress address = InetAddress.getByName(host);
            socket.send(new DatagramPacket(PROBE_PACKET, PROBE_PACKET.length,
                    new InetSocketAddress(address, port)));
            byte[] buffer = new byte[512];
            DatagramPacket response = new DatagramPacket(buffer, buffer.length);
            socket.receive(response);
            byte[] payload = new byte[response.getLength()];
            System.arraycopy(buffer, 0, payload, 0, payload.length);
            Object data = Decoder.decode(payload, new Protocolv15Decoder(),
                    new GetChannelAuthenticationCapabilities());
            if (data instanceof GetChannelAuthenticationCapabilitiesResponseData capabilities) {
                List<String> authTypes = new ArrayList<>();
                if (capabilities.getAuthenticationTypes() != null) {
                    for (AuthenticationType type : capabilities.getAuthenticationTypes()) {
                        if (type != null) {
                            authTypes.add(type.name().toUpperCase(Locale.ROOT));
                        }
                    }
                }
                return new IpmiDiscoveredDevice(address.getHostAddress(), port,
                        capabilities.getChannelNumber() & 0xFF, capabilities.isIpmiv20Support(),
                        authTypes, System.currentTimeMillis() - start);
            }
        } catch (SocketTimeoutException ex) {
            JulLog.debug("IPMI discovery timeout for {}:{}", host, port);
        } catch (Exception ex) {
            JulLog.debug("IPMI discovery failed for {}:{} - {}", host, port, ex.getMessage());
        }
        return null;
    }

    /**
     * 展开扫描目标（支持 IP、主机名、IPv4 CIDR，逗号/空格/换行分隔）。
     *
     * @param targetSpec 目标描述
     * @return 主机列表（去重且保持顺序）
     * @throws IllegalArgumentException 目标为空、格式非法、无法解析或数量超限时抛出
     */
    public static List<String> expandTargets(String targetSpec) {
        if (targetSpec == null || targetSpec.isBlank()) {
            throw new IllegalArgumentException("target is empty");
        }
        String[] tokens = targetSpec.trim().split("[,\\s]+");
        List<String> hosts = new ArrayList<>();
        for (String token : tokens) {
            if (token.isEmpty()) {
                continue;
            }
            if (!token.contains("/")) {
                String host = resolveHost(token);
                if (!hosts.contains(host)) {
                    hosts.add(host);
                }
                if (hosts.size() > MAX_HOSTS) {
                    throw new IllegalArgumentException("too many targets, max " + MAX_HOSTS);
                }
                continue;
            }
            Matcher matcher = CIDR_PATTERN.matcher(token);
            if (!matcher.matches()) {
                throw new IllegalArgumentException("invalid CIDR target: " + token);
            }
            long base = 0;
            for (int i = 1; i <= 4; i++) {
                int octet = Integer.parseInt(matcher.group(i));
                if (octet < 0 || octet > 255) {
                    throw new IllegalArgumentException("invalid CIDR target: " + token);
                }
                base = (base << 8) | octet;
            }
            int prefix = Integer.parseInt(matcher.group(5));
            if (prefix < 0 || prefix > 32) {
                throw new IllegalArgumentException("invalid CIDR prefix: " + token);
            }
            long size = 1L << (32 - prefix);
            long mask = prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
            long network = base & mask;
            long first = prefix >= 31 ? network : network + 1;
            long last = prefix >= 31 ? (network + size - 1) : (network + size - 2);
            long count = last - first + 1;
            if (hosts.size() + count > MAX_HOSTS) {
                throw new IllegalArgumentException("too many targets, max " + MAX_HOSTS);
            }
            for (long address = first; address <= last; address++) {
                String host = formatIpv4(address);
                if (!hosts.contains(host)) {
                    hosts.add(host);
                }
            }
        }
        return hosts;
    }

    /**
     * 解析主机名为 IP 字符串
     *
     * @param token 主机名或 IP
     * @return IP 字符串
     */
    private static String resolveHost(String token) {
        try {
            return InetAddress.getByName(token).getHostAddress();
        } catch (Exception ex) {
            throw new IllegalArgumentException("cannot resolve host: " + token, ex);
        }
    }

    /**
     * 长整型转 IPv4 字符串
     *
     * @param value 地址值
     * @return 点分十进制字符串
     */
    private static String formatIpv4(long value) {
        return String.format(Locale.ROOT, "%d.%d.%d.%d",
                (value >> 24) & 0xFF, (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF);
    }

    /**
     * 推测当前主机所在局域网 /24 网段（无可用网卡时返回 127.0.0.1）。
     *
     * @return 目标描述
     */
    public static String suggestLocalTarget() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        byte[] bytes = address.getAddress();
                        return String.format(Locale.ROOT, "%d.%d.%d.0/24",
                                bytes[0] & 0xFF, bytes[1] & 0xFF, bytes[2] & 0xFF);
                    }
                }
            }
        } catch (IOException ex) {
            JulLog.debug("resolve local subnet failed: {}", ex.getMessage());
        }
        return "127.0.0.1";
    }
}
