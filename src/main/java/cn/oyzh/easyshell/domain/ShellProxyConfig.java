package cn.oyzh.easyshell.domain;

import cn.oyzh.ssh.domain.SSHProxyConfig;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

/**
 * shell代理配置
 *
 * @author oyzh
 * @since 2025-04-14
 */
@Table("t_proxy")
public class ShellProxyConfig extends SSHProxyConfig {

    /**
     * 所属连接id
     */
    @Column
    private String iid;

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String id;

    /**
     * 获取所属连接id
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置所属连接id
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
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
     * 克隆代理配置
     *
     * @param config 代理配置
     * @return 克隆后的代理配置
     */
    public static ShellProxyConfig clone(ShellProxyConfig config) {
        if (config == null) {
            return null;
        }
        ShellProxyConfig proxyConfig = new ShellProxyConfig();
        proxyConfig.copy(config);
        return proxyConfig;
    }
}
