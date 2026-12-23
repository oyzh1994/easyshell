package cn.oyzh.easyshell.dto.etcd;

import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.lease.LeaseTimeToLiveResponse;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * etcd租约
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdLease {

    /**
     * 租约id
     */
    private String id;

    /**
     * 剩余存活时间（秒）
     */
    private long ttl;

    /**
     * 授予的存活时间（秒）
     */
    private long grantedTtl;

    /**
     * 关联的键列表
     */
    private List<String> keys = new ArrayList<>();

    /**
     * 由租约授予结果转换
     *
     * @param response 租约授予响应
     * @return 租约
     */
    public static ShellEtcdLease fromGrant(LeaseGrantResponse response) {
        ShellEtcdLease lease = new ShellEtcdLease();
        if (response == null) {
            return lease;
        }
        lease.id = Long.toUnsignedString(response.getID());
        lease.ttl = response.getTTL();
        lease.grantedTtl = lease.ttl;
        return lease;
    }

    /**
     * 由租约续期结果转换
     *
     * @param response 租约续期响应
     * @return 租约
     */
    public static ShellEtcdLease fromKeepAlive(LeaseKeepAliveResponse response) {
        if (response == null) {
            return null;
        }
        ShellEtcdLease lease = new ShellEtcdLease();
        lease.id = Long.toUnsignedString(response.getID());
        lease.ttl = response.getTTL();
        lease.grantedTtl = lease.ttl;
        return lease;
    }

    /**
     * 由租约存活时间结果转换
     *
     * @param response 租约存活时间响应
     * @return 租约
     */
    public static ShellEtcdLease fromTimeToLive(LeaseTimeToLiveResponse response) {
        ShellEtcdLease lease = new ShellEtcdLease();
        if (response == null) {
            return lease;
        }
        lease.id = Long.toUnsignedString(response.getID());
        lease.ttl = response.getTTL();
        lease.grantedTtl = response.getGrantedTTL();
        List<ByteSequence> keys = response.getKeys();
        if (keys != null) {
            for (ByteSequence key : keys) {
                if (key != null) {
                    lease.keys.add(key.toString(StandardCharsets.UTF_8));
                }
            }
        }
        return lease;
    }

    // 已由 fromGrant/fromKeepAlive/fromTimeToLive 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析租约授予结果
    //  *
    //  * @param json 响应json
    //  * @return 租约
    //  */
    // public static ShellEtcdLease parseGrant(JSONObject json) {
    //     ShellEtcdLease lease = new ShellEtcdLease();
    //     if (json == null) {
    //         return lease;
    //     }
    //     lease.id = json.getString("ID");
    //     lease.ttl = json.getLongValue("TTL");
    //     lease.grantedTtl = lease.ttl;
    //     return lease;
    // }
    //
    // /**
    //  * 解析租约续期结果
    //  *
    //  * @param json 响应json
    //  * @return 租约
    //  */
    // public static ShellEtcdLease parseKeepAlive(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     JSONObject result = json.getJSONObject("result");
    //     return parseGrant(result == null ? json : result);
    // }
    //
    // /**
    //  * 解析租约存活时间结果
    //  *
    //  * @param json 响应json
    //  * @return 租约
    //  */
    // public static ShellEtcdLease parseTimeToLive(JSONObject json) {
    //     ShellEtcdLease lease = new ShellEtcdLease();
    //     if (json == null) {
    //         return lease;
    //     }
    //     lease.id = json.getString("ID");
    //     lease.ttl = json.getLongValue("TTL");
    //     lease.grantedTtl = json.getLongValue("grantedTTL");
    //     List<String> keys = json.getList("keys", String.class);
    //     if (keys != null) {
    //         lease.keys = keys;
    //     }
    //     return lease;
    // }
    //
    /**
     * 获取租约id
     *
     * @return 租约id
     */
    public String getId() {
        return id;
    }

    /**
     * 获取剩余存活时间（秒）
     *
     * @return 剩余存活时间
     */
    public long getTtl() {
        return ttl;
    }

    /**
     * 获取授予的存活时间（秒）
     *
     * @return 授予的存活时间
     */
    public long getGrantedTtl() {
        return grantedTtl;
    }

    /**
     * 获取关联的键列表
     *
     * @return 关联的键列表
     */
    public List<String> getKeys() {
        return keys;
    }
}