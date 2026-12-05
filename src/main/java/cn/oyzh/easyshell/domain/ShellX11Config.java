package cn.oyzh.easyshell.domain;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * shell x11配置
 *
 * @author oyzh
 * @since 2025-03-08
 */
@Table("t_x11_config")
public class ShellX11Config implements Serializable, ObjectCopier<ShellX11Config> {

    /**
     * 端口
     */
    @Column
    private int port;

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String id;

    /**
     * 连接id
     *
     * @see ShellConnect
     */
    @Column
    private String iid;

    /**
     * 地址
     */
    @Column
    private String host;

    /**
     * cookie
     */
    @Column
    private String cookie;

    /**
     * 是否本地转发
     *
     * @return 结果
     */
    public boolean isLocal() {
        return StringUtil.equalsAnyIgnoreCase(this.host, "localhost", "127.0.0.1");
    }

    /**
     * 获取端口
     */
    public int getPort() {
        return port;
    }

    /**
     * 设置端口
     *
     * @param port 端口
     */
    public void setPort(int port) {
        this.port = port;
    }

    /**
     * 获取数据id
     */
    public String getId() {
        return id;
    }

    /**
     * 设置数据id
     *
     * @param id 标识
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取连接id
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置连接id
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
    }

    /**
     * 获取地址
     */
    public String getHost() {
        return host;
    }

    /**
     * 设置地址
     *
     * @param host 主机
     */
    public void setHost(String host) {
        this.host = host;
    }

    /**
     * 获取cookie
     */
    public String getCookie() {
        return cookie;
    }

    /**
     * 设置cookie
     *
     * @param cookie 参数
     */
    public void setCookie(String cookie) {
        this.cookie = cookie;
    }

    /**
     * 获取屏幕编号
     *
     * @return 屏幕编号
     */
    public int screen() {
        return this.port - 6000;
    }

    @Override
    public void copy(ShellX11Config t1) {
        this.port = t1.getPort();
        this.host = t1.getHost();
        this.cookie = t1.getCookie();
    }

    /**
     * 克隆配置
     *
     * @param config 配置
     * @return 结果
     */
    public static ShellX11Config clone(ShellX11Config config) {
        if (config == null) {
            return null;
        }
        ShellX11Config x11Config = new ShellX11Config();
        x11Config.copy(config);
        return x11Config;
    }

}
