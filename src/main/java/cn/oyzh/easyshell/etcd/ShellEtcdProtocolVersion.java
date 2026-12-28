package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

/**
 * etcd 协议子版本选项
 *
 * @author oyzh
 * @since 2026-12-28
 */
public enum ShellEtcdProtocolVersion {

    /**
     * etcd v3
     */
    V3("etcd v3", "3", "etcdv3"),

    /**
     * etcd v2
     */
    V2("etcd v2", "2", "etcdv2");

    /**
     * 子版本扩展键
     */
    public static final String EXTRA_KEY = "etcdProtocolVersion";

    /**
     * 显示名称
     */
    private final String label;

    /**
     * 子版本编码
     */
    private final String code;

    /**
     * 协议标识
     */
    private final String protocol;

    /**
     * 构造
     *
     * @param label    显示名称
     * @param code     子版本编码
     * @param protocol 协议标识
     */
    ShellEtcdProtocolVersion(String label, String code, String protocol) {
        this.label = label;
        this.code = code;
        this.protocol = protocol;
    }

    /**
     * 获取显示名称
     *
     * @return 显示名称
     */
    public String getLabel() {
        return this.label;
    }

    /**
     * 获取子版本编码
     *
     * @return 子版本编码
     */
    public String getCode() {
        return this.code;
    }

    /**
     * 获取连接类型
     *
     * @return 连接类型
     */
    public String getConnectType() {
        return ShellPrototype.ETCD;
    }

    /**
     * 获取协议标识
     *
     * @return 协议标识
     */
    public String getProtocol() {
        return this.protocol;
    }

    /**
     * 是否为 etcd v2
     *
     * @return 结果
     */
    public boolean isV2() {
        return this == V2;
    }

    /**
     * 写入连接到子版本扩展属性
     *
     * @param connect 连接
     */
    public void storeTo(ShellConnect connect) {
        if (connect != null) {
            connect.putExtra(EXTRA_KEY, this.code);
            connect.setType(ShellPrototype.ETCD);
        }
    }

    /**
     * 读取连接的子版本，未设置时默认 etcd v3
     *
     * @param connect 连接
     * @return 子版本
     */
    public static ShellEtcdProtocolVersion get(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_KEY);
        return of(value == null ? null : value.toString());
    }

    /**
     * 根据子版本编码解析版本选项
     *
     * @param code 子版本编码
     * @return 版本选项，未知编码默认 etcd v3
     */
    public static ShellEtcdProtocolVersion of(String code) {
        String value = code == null ? "" : code.trim();
        if ("2".equals(value) || "v2".equalsIgnoreCase(value)) {
            return V2;
        }
        return V3;
    }

    @Override
    public String toString() {
        return this.label;
    }
}