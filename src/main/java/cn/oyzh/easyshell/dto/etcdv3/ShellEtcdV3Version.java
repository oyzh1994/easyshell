package cn.oyzh.easyshell.dto.etcdv3;

import com.alibaba.fastjson2.JSONObject;
import io.etcd.jetcd.maintenance.StatusResponse;

/**
 * etcdv3版本信息
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3Version {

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
    public static ShellEtcdV3Version parse(JSONObject json) {
        ShellEtcdV3Version version = new ShellEtcdV3Version();
        if (json == null) {
            return version;
        }
        version.serverVersion = json.getString("etcdserver");
        version.clusterVersion = json.getString("etcdcluster");
        return version;
    }

    /**
     * 由gRPC端点状态转换（仅服务端版本）
     *
     * @param status 端点状态
     * @return 版本信息
     */
    public static ShellEtcdV3Version from(StatusResponse status) {
        ShellEtcdV3Version version = new ShellEtcdV3Version();
        if (status != null) {
            version.serverVersion = status.getVersion();
        }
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