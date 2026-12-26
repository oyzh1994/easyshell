package cn.oyzh.easyshell.dto.etcdv3;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import io.etcd.jetcd.cluster.Member;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3集群成员
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3Member {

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
     * 由gRPC集群成员转换
     *
     * @param source 集群成员
     * @return 集群成员
     */
    public static ShellEtcdV3Member from(Member source) {
        if (source == null) {
            return null;
        }
        ShellEtcdV3Member member = new ShellEtcdV3Member();
        member.id = Long.toUnsignedString(source.getId());
        member.name = source.getName();
        member.peerURLs = new ArrayList<>();
        if (source.getPeerURIs() != null) {
            for (URI uri : source.getPeerURIs()) {
                if (uri != null) {
                    member.peerURLs.add(uri.toString());
                }
            }
        }
        member.clientURLs = new ArrayList<>();
        if (source.getClientURIs() != null) {
            for (URI uri : source.getClientURIs()) {
                if (uri != null) {
                    member.clientURLs.add(uri.toString());
                }
            }
        }
        member.learner = source.isLearner();
        return member;
    }

    // 已由 from(Member) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析集群成员
    //  *
    //  * @param json 响应json
    //  * @return 集群成员
    //  */
    // public static ShellEtcdV3Member parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdV3Member member = new ShellEtcdV3Member();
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