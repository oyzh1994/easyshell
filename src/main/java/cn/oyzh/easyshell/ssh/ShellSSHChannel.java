package cn.oyzh.easyshell.ssh;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * @author oyzh
 * @since 2025/03/08
 */
public class ShellSSHChannel implements AutoCloseable {

    private Channel channel;

    /**
     * 获取通道
     *
     * @return 获取到的通道
     */
    public Channel getChannel() {
        return this.channel;
    }

    /**
     * 构造ShellSSHChannel实例
     *
     * @param channel 通道
     */
    public ShellSSHChannel(Channel channel) {
        this.channel = channel;
    }

    @Override
    public void close() {
        if (this.channel != null) {
            this.channel.disconnect();
            this.channel = null;
//            Channel channelTemp = this.channel;
//            this.channel = null;
//            TaskManager.startTimeout(() -> {
//                try {
//                    channelTemp.disconnect();
//                } catch (Exception ex) {
//                    ex.printStackTrace();
//                }
//            }, 100);
        }
    }

    /**
     * 判断是否为Closed
     *
     * @return 是否满足条件
     */
    public boolean isClosed() {
        return this.channel == null || this.channel.isClosed();
    }

    /**
     * 判断是否为Connected
     *
     * @return 是否满足条件
     */
    public boolean isConnected() {
        return this.channel != null && this.channel.isConnected();
    }

    /**
     * 连接
     *
     * @throws JSchException 异常
     */
    public void connect() throws JSchException {
        if (!this.isConnected()) {
            this.channel.connect();
        }
    }

    /**
     * 执行连接
     *
     * @param connectTimeout 超时时间
     * @throws JSchException 异常
     */
    public void connect(int connectTimeout) throws JSchException {
        if (!this.isConnected()) {
            this.channel.connect(connectTimeout);
        }
    }

    /**
     * 获取输入流
     *
     * @return 获取到的输入流
     * @throws IOException 异常
     */
    public InputStream getInputStream() throws IOException {
        return this.channel.getInputStream();
    }

    /**
     * 设置输入流
     *
     * @param inputStream 输入流
     */
    public void setInputStream(InputStream inputStream) {
        this.channel.setInputStream(inputStream);
    }

    /**
     * 获取输出流
     *
     * @return 获取到的输出流
     * @throws IOException 异常
     */
    public OutputStream getOutputStream() throws IOException {
        return this.channel.getOutputStream();
    }

    /**
     * 设置输出流
     *
     * @param outputStream 输出流
     */
    public void setOutputStream(OutputStream outputStream) {
        this.channel.setOutputStream(outputStream);
    }

    /**
     * 获取会话
     *
     * @return 获取到的会话
     * @throws JSchException 异常
     */
    public Session getSession() throws JSchException {
        return this.channel.getSession();
    }

    /**
     * 判断是否为EOF
     *
     * @return 是否满足条件
     */
    public boolean isEOF() {
        return this.channel.isEOF();
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        this.close();
    }

    /**
     * 发送信号
     *
     * @param signal 信号
     * @throws Exception 异常
     */
    public void sendSignal(String signal) throws Exception {
        this.channel.sendSignal(signal);
    }

    /**
     * 获取Exit状态
     *
     * @return 获取到的Exit状态
     */
    public int getExitStatus() {
        return this.channel.getExitStatus();
    }

    /**
     * 获取标识
     *
     * @return 获取到的标识
     */
    public int getId() {
        return this.channel.getId();
    }

    /**
     * 获取Ext输入流
     *
     * @return 获取到的Ext输入流
     * @throws IOException 异常
     */
    public InputStream getExtInputStream() throws IOException {
        return this.channel.getExtInputStream();
    }

    /**
     * 设置XForwarding
     *
     * @param xForwarding xForwarding
     */
    public void setXForwarding(boolean xForwarding) {
        this.channel.setXForwarding(xForwarding);
    }

    /**
     * 设置Ext输出流
     *
     * @param stream 流
     */
    public void setExtOutputStream(OutputStream stream) {
        this.channel.setExtOutputStream(stream);
    }

    /**
     * 设置Ext输出流
     *
     * @param stream 流
     * @param dontclose 参数
     */
    public void setExtOutputStream(OutputStream stream, boolean dontclose) {
        this.channel.setExtOutputStream(stream, dontclose);
    }
}
