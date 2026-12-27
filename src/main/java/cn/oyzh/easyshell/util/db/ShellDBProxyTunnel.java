package cn.oyzh.easyshell.util.db;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.util.ShellProxyUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 通用数据库代理隧道：JDBC 驱动连接本地端口，隧道再通过代理访问目标数据库。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellDBProxyTunnel implements AutoCloseable {

    private final ShellProxyConfig proxyConfig;

    private final String targetHost;

    private final int targetPort;

    private final int connectTimeout;

    private final Set<Socket> sockets = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private final AtomicBoolean closed = new AtomicBoolean();

    private ServerSocket serverSocket;

    /**
     * 构造ShellDBProxyTunnel实例
     *
     * @param proxyConfig proxy配置
     * @param targetHost 目标主机
     * @param targetPort 目标端口
     * @param connectTimeout connect超时时间
     */
    public ShellDBProxyTunnel(ShellProxyConfig proxyConfig, String targetHost,
                              int targetPort, int connectTimeout) {
        if (proxyConfig == null || !ShellProxyUtil.isNeedProxy(proxyConfig)) {
            throw new IllegalArgumentException("proxy configuration is required");
        }
        this.proxyConfig = ShellProxyConfig.clone(proxyConfig);
        this.targetHost = targetHost;
        this.targetPort = targetPort;
        this.connectTimeout = Math.max(1, connectTimeout);
    }

    /**
     * 启动
     *
     * @return 处理结果
     * @throws IOException 异常
     */
    public synchronized int start() throws IOException {
        if (this.serverSocket != null && !this.serverSocket.isClosed()) {
            return this.serverSocket.getLocalPort();
        }
        if (this.closed.get()) {
            throw new IOException("database proxy tunnel is closed");
        }
        this.serverSocket = new ServerSocket();
        this.serverSocket.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 50);
        ThreadUtil.startVirtual(this::acceptLoop);
        return this.serverSocket.getLocalPort();
    }

    /**
     * 接受Loop
     */
    private void acceptLoop() {
        while (!this.closed.get() && this.serverSocket != null && !this.serverSocket.isClosed()) {
            try {
                Socket local = this.serverSocket.accept();
                this.sockets.add(local);
                ThreadUtil.startVirtual(() -> this.forward(local));
            } catch (SocketException ex) {
                return;
            } catch (IOException ex) {
                this.close();
                return;
            }
        }
    }

    /**
     * 执行forward处理
     *
     * @param local 参数
     */
    private void forward(Socket local) {
        Socket remote = null;
        try {
            local.setKeepAlive(true);
            local.setTcpNoDelay(true);
            remote = ShellProxyUtil.createSocket(
                    this.proxyConfig, this.targetHost, this.targetPort, this.connectTimeout);
            this.sockets.add(remote);
            Socket finalRemote = remote;
            Thread reverse = ThreadUtil.startVirtual(() -> this.copy(finalRemote, local));
            this.copy(local, remote);
            reverse.join();
        } catch (Exception ignored) {
        } finally {
            this.closeSocket(remote);
            this.closeSocket(local);
        }
    }

    /**
     * 复制
     *
     * @param source 来源
     * @param target 目标
     */
    private void copy(Socket source, Socket target) {
        try {
            InputStream input = source.getInputStream();
            OutputStream output = target.getOutputStream();
            byte[] buffer = new byte[32 * 1024];
            int length;
            while ((length = input.read(buffer)) >= 0) {
                output.write(buffer, 0, length);
                output.flush();
            }
            if (!target.isOutputShutdown()) {
                target.shutdownOutput();
            }
        } catch (IOException ignored) {
        } finally {
            this.closeSocket(source);
            this.closeSocket(target);
        }
    }

    /**
     * 关闭Socket
     *
     * @param socket 参数
     */
    private void closeSocket(Socket socket) {
        if (socket == null) {
            return;
        }
        this.sockets.remove(socket);
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    @Override
    public synchronized void close() {
        if (!this.closed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (this.serverSocket != null) {
                this.serverSocket.close();
            }
        } catch (IOException ignored) {
        }
        for (Socket socket : this.sockets) {
            this.closeSocket(socket);
        }
        this.sockets.clear();
    }
}
