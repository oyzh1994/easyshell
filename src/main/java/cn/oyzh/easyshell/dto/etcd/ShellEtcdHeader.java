package cn.oyzh.easyshell.dto.etcd;

import com.alibaba.fastjson2.JSONObject;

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
     * 解析响应头
     *
     * @param json 响应json
     * @return 响应头
     */
    public static ShellEtcdHeader parse(JSONObject json) {
        if (json == null) {
            return null;
        }
        ShellEtcdHeader header = new ShellEtcdHeader();
        header.clusterId = json.getString("cluster_id");
        header.memberId = json.getString("member_id");
        header.revision = json.getLongValue("revision");
        header.raftTerm = json.getLongValue("raft_term");
        return header;
    }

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