package cn.oyzh.easyshell.dto.etcd;

import io.etcd.jetcd.maintenance.StatusResponse;

/**
 * etcd端点状态
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdStatus {

    /**
     * 响应头
     */
    private ShellEtcdHeader header;

    /**
     * 服务端版本
     */
    private String version;

    /**
     * 数据库大小（字节）
     */
    private long dbSize;

    /**
     * 数据库实际使用大小（字节）
     */
    private long dbSizeInUse;

    /**
     * leader成员id
     */
    private String leader;

    /**
     * raft索引
     */
    private long raftIndex;

    /**
     * raft任期
     */
    private long raftTerm;

    /**
     * 已应用的raft索引
     */
    private long raftAppliedIndex;

    /**
     * 是否为学习者
     */
    private boolean learner;

    /**
     * 由gRPC端点状态转换
     *
     * @param status 端点状态
     * @return 端点状态
     */
    public static ShellEtcdStatus from(StatusResponse status) {
        ShellEtcdStatus result = new ShellEtcdStatus();
        if (status == null) {
            return result;
        }
        result.header = ShellEtcdHeader.from(status.getHeader());
        result.version = status.getVersion();
        result.dbSize = status.getDbSize();
        result.dbSizeInUse = status.getDbSizeInUse();
        result.leader = Long.toUnsignedString(status.getLeader());
        result.raftIndex = status.getRaftIndex();
        result.raftTerm = status.getRaftTerm();
        result.raftAppliedIndex = status.getRaftAppliedIndex();
        result.learner = status.isLearner();
        return result;
    }

    // 已由 from(StatusResponse) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析端点状态
    //  *
    //  * @param json 响应json
    //  * @return 端点状态
    //  */
    // public static ShellEtcdStatus parse(JSONObject json) {
    //     ShellEtcdStatus status = new ShellEtcdStatus();
    //     if (json == null) {
    //         return status;
    //     }
    //     status.header = ShellEtcdHeader.parse(json.getJSONObject("header"));
    //     status.version = json.getString("version");
    //     status.dbSize = json.getLongValue("dbSize");
    //     status.dbSizeInUse = json.getLongValue("dbSizeInUse");
    //     status.leader = json.getString("leader");
    //     status.raftIndex = json.getLongValue("raftIndex");
    //     status.raftTerm = json.getLongValue("raftTerm");
    //     status.raftAppliedIndex = json.getLongValue("raftAppliedIndex");
    //     status.learner = json.getBooleanValue("isLearner");
    //     return status;
    // }
    //
    /**
     * 获取响应头
     *
     * @return 响应头
     */
    public ShellEtcdHeader getHeader() {
        return header;
    }

    /**
     * 获取服务端版本
     *
     * @return 服务端版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * 获取数据库大小（字节）
     *
     * @return 数据库大小
     */
    public long getDbSize() {
        return dbSize;
    }

    /**
     * 获取数据库实际使用大小（字节）
     *
     * @return 数据库实际使用大小
     */
    public long getDbSizeInUse() {
        return dbSizeInUse;
    }

    /**
     * 获取leader成员id
     *
     * @return leader成员id
     */
    public String getLeader() {
        return leader;
    }

    /**
     * 获取raft索引
     *
     * @return raft索引
     */
    public long getRaftIndex() {
        return raftIndex;
    }

    /**
     * 获取raft任期
     *
     * @return raft任期
     */
    public long getRaftTerm() {
        return raftTerm;
    }

    /**
     * 获取已应用的raft索引
     *
     * @return 已应用的raft索引
     */
    public long getRaftAppliedIndex() {
        return raftAppliedIndex;
    }

    /**
     * 是否为学习者
     *
     * @return 是否为学习者
     */
    public boolean isLearner() {
        return learner;
    }
}