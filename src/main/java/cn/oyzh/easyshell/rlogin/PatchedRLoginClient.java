package cn.oyzh.easyshell.rlogin;

import cn.oyzh.ssh.util.SSHUtil;
import org.apache.commons.net.bsd.RLoginClient;

import java.io.IOException;
import java.net.BindException;
import java.net.InetAddress;
import java.util.HashSet;
import java.util.Set;

/**
 * 修正版rlogin客户端，处理本地端口绑定失败时自动重试
 *
 * @author oyzh
 * @since 2026-09-21
 */
public class PatchedRLoginClient extends RLoginClient {

    @Override
    public void connect(InetAddress host, int port, InetAddress localAddr) throws IOException, IllegalArgumentException {
        // Windows 上连接回环地址时，getLocalHost() 可能返回局域网地址，绑定该地址会报错；
        // 目标为回环地址时改用回环本地地址，避免连接本机代理/测试服务失败。
        InetAddress bindAddress = localAddr;
        if (host != null && host.isLoopbackAddress() && (bindAddress == null || !bindAddress.isLoopbackAddress())) {
            bindAddress = host;
        }
        int localPort = 0;
        Set<Integer> excludes = new HashSet<>();
        while (true) {
            try {
                localPort = SSHUtil.findAvailablePort(excludes);
                super._socket_ = super._socketFactory_.createSocket(host, port, bindAddress, localPort);
                break;
            } catch (BindException ex) {
                excludes.add(localPort);
            }
        }
        super._connectAction_();
    }
}