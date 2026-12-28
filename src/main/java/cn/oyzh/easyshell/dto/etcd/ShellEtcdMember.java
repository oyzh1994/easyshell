package cn.oyzh.easyshell.dto.etcd;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd集群成员
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdMember {

    /**
     * 成员id
     */
    private String id;

    /**
     * 成员名称
     */
    private String name;

    /**
     * peer地址列表
     */
    private List<String> peerURLs = new ArrayList<>();

    /**
     * 客户端地址列表
     */
    private List<String> clientURLs = new ArrayList<>();

    /**
     * 是否为学习者
     */
    private boolean learner;

    /**
     * 创建集群成员
     *
     * @param id         成员id
     * @param name       成员名称
     * @param peerURLs   peer地址列表
     * @param clientURLs 客户端地址列表
     * @param learner    是否为学习者
     * @return 集群成员
     */
    public static ShellEtcdMember of(String id, String name, List<String> peerURLs,
                                     List<String> clientURLs, boolean learner) {
        ShellEtcdMember member = new ShellEtcdMember();
        member.id = id;
        member.name = name;
        member.peerURLs = peerURLs == null ? new ArrayList<>() : new ArrayList<>(peerURLs);
        member.clientURLs = clientURLs == null ? new ArrayList<>() : new ArrayList<>(clientURLs);
        member.learner = learner;
        return member;
    }

    // 已由 from(Member) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析集群成员
    //  *
    //  * @param json 响应json
    //  * @return 集群成员
    //  */
    // public static ShellEtcdMember parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdMember member = new ShellEtcdMember();
    //     member.id = json.getString("ID");
    //     member.name = json.getString("name");
    //     member.peerURLs = json.getList("peerURLs", String.class);
    //     member.clientURLs = json.getList("clientURLs", String.class);
    //     if (member.peerURLs == null) {
    //         member.peerURLs = new ArrayList<>();
    //     }
    //     if (member.clientURLs == null) {
    //         member.clientURLs = new ArrayList<>();
    //     }
    //     member.learner = json.getBooleanValue("isLearner");
    //     return member;
    // }
    //
    /**
     * 获取成员id
     *
     * @return 成员id
     */
    public String getId() {
        return id;
    }

    /**
     * 获取成员名称
     *
     * @return 成员名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取peer地址列表
     *
     * @return peer地址列表
     */
    public List<String> getPeerURLs() {
        return peerURLs;
    }

    /**
     * 获取客户端地址列表
     *
     * @return 客户端地址列表
     */
    public List<String> getClientURLs() {
        return clientURLs;
    }

    /**
     * 获取首选客户端地址
     *
     * @return 首选客户端地址
     */
    public String primaryClientURL() {
        return CollectionUtil.isEmpty(this.clientURLs) ? null : this.clientURLs.get(0);
    }

    /**
     * 是否为学习者
     *
     * @return 是否为学习者
     */
    public boolean isLearner() {
        return learner;
    }

    /**
     * 是否为当前leader
     *
     * @param leaderId leader成员id
     * @return 是否为当前leader
     */
    public boolean isLeader(String leaderId) {
        return StringUtil.isNotBlank(leaderId) && StringUtil.equals(this.id, leaderId);
    }
}