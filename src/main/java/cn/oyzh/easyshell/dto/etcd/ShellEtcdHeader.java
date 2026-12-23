package cn.oyzh.easyshell.dto.etcd;

import io.etcd.jetcd.Response;

/**
 * etcd响应头
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdHeader {

    /**
     * 集群id
     */
    private String clusterId;

    /**
     * 成员id
     */
    private String memberId;

    /**
     * 当前revision
     */
    private long revision;

    /**
     * raft任期
     */
    private long raftTerm;

    /**
     * 由gRPC响应头转换
     *
     * @param header 响应头
     * @return 响应头
     */
    public static ShellEtcdHeader from(Response.Header header) {
        if (header == null) {
            return null;
        }
        ShellEtcdHeader result = new ShellEtcdHeader();
        result.clusterId = Long.toUnsignedString(header.getClusterId());
        result.memberId = Long.toUnsignedString(header.getMemberId());
        result.revision = header.getRevision();
        result.raftTerm = header.getRaftTerm();
        return result;
    }

    // 已由 from(Response.Header) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析响应头
    //  *
    //  * @param json 响应json
    //  * @return 响应头
    //  */
    // public static ShellEtcdHeader parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdHeader header = new ShellEtcdHeader();
    //     header.clusterId = json.getString("cluster_id");
    //     header.memberId = json.getString("member_id");
    //     header.revision = json.getLongValue("revision");
    //     header.raftTerm = json.getLongValue("raft_term");
    //     return header;
    // }
    //
    /**
     * 获取集群id
     *
     * @return 集群id
     */
    public String getClusterId() {
        return clusterId;
    }

    /**
     * 获取成员id
     *
     * @return 成员id
     */
    public String getMemberId() {
        return memberId;
    }

    /**
     * 获取当前revision
     *
     * @return 当前revision
     */
    public long getRevision() {
        return revision;
    }

    /**
     * 获取raft任期
     *
     * @return raft任期
     */
    public long getRaftTerm() {
        return raftTerm;
    }
}