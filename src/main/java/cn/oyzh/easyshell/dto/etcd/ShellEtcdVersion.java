package cn.oyzh.easyshell.dto.etcd;

import com.alibaba.fastjson2.JSONObject;

/**
 * etcd版本信息
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdVersion {

    /**
     * 服务端版本
     */
    private String serverVersion;

    /**
     * 集群版本
     */
    private String clusterVersion;

    /**
     * 解析版本信息
     *
     * @param json 响应json
     * @return 版本信息
     */
    public static ShellEtcdVersion parse(JSONObject json) {
        ShellEtcdVersion version = new ShellEtcdVersion();
        if (json == null) {
            return version;
        }
        version.serverVersion = json.getString("etcdserver");
        version.clusterVersion = json.getString("etcdcluster");
        return version;
    }

    /**
     * 创建版本信息
     *
     * @param serverVersion  服务端版本
     * @param clusterVersion 集群版本
     * @return 版本信息
     */
    public static ShellEtcdVersion of(String serverVersion, String clusterVersion) {
        ShellEtcdVersion version = new ShellEtcdVersion();
        version.serverVersion = serverVersion;
        version.clusterVersion = clusterVersion;
        return version;
    }

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    public String getServerVersion() {
        return serverVersion;
    }

    /**
     * 获取集群版本
     *
     * @return 集群版本
     */
    public String getClusterVersion() {
        return clusterVersion;
    }
}