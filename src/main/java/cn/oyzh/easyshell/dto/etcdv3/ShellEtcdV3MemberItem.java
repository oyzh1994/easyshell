package cn.oyzh.easyshell.dto.etcdv3;

/**
 * etcdv3集群成员表格行
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3MemberItem {

    /**
     * 成员id
     */
    private String id;

    /**
     * 成员名称
     */
    private String name;

    /**
     * peer地址
     */
    private String peerUrls;

    /**
     * client地址
     */
    private String clientUrls;

    /**
     * 是否学习者
     */
    private String learner;

    /**
     * 是否领导者
     */
    private String leader;

    /**
     * 获取成员id
     *
     * @return 成员id
     */
    public String getId() {
        return id;
    }

    /**
     * 设置成员id
     *
     * @param id 成员id
     */
    public void setId(String id) {
        this.id = id;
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
     * 设置成员名称
     *
     * @param name 成员名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取peer地址
     *
     * @return peer地址
     */
    public String getPeerUrls() {
        return peerUrls;
    }

    /**
     * 设置peer地址
     *
     * @param peerUrls peer地址
     */
    public void setPeerUrls(String peerUrls) {
        this.peerUrls = peerUrls;
    }

    /**
     * 获取client地址
     *
     * @return client地址
     */
    public String getClientUrls() {
        return clientUrls;
    }

    /**
     * 设置client地址
     *
     * @param clientUrls client地址
     */
    public void setClientUrls(String clientUrls) {
        this.clientUrls = clientUrls;
    }

    /**
     * 获取是否学习者
     *
     * @return 是否学习者
     */
    public String getLearner() {
        return learner;
    }

    /**
     * 设置是否学习者
     *
     * @param learner 是否学习者
     */
    public void setLearner(String learner) {
        this.learner = learner;
    }

    /**
     * 获取是否领导者
     *
     * @return 是否领导者
     */
    public String getLeader() {
        return leader;
    }

    /**
     * 设置是否领导者
     *
     * @param leader 是否领导者
     */
    public void setLeader(String leader) {
        this.leader = leader;
    }
}