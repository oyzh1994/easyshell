package cn.oyzh.easyshell.query.zk;

import cn.oyzh.easyshell.dto.zk.ShellZKEnvNode;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.apache.zookeeper.StatsTrack;
import org.apache.zookeeper.data.ACL;
import org.apache.zookeeper.data.ClientInfo;
import org.apache.zookeeper.data.Stat;

import java.util.List;

/**
 * zk查询结果
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryResult {

    /**
     * 耗时
     */
    private long cost;

    /**
     * 状态
     */
    private Stat stat;

    /**
     * 结果
     */
    private Object result;

    /**
     * 消息
     */
    private String message;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 获取costSeconds
     *
     * @return 结果字符串
     */
    public String costSeconds() {
        return ShellI18nHelper.seconds(this.cost / 1000.0);
    }

    /**
     * 作为数据
     *
     * @return 结果集合
     */
    public byte[] asData() {
        return (byte[]) this.result;
    }

    /**
     * 作为数量
     *
     * @return 处理结果
     */
    public Integer asCount() {
        return (Integer) this.result;
    }

    /**
     * 作为客户端信息
     *
     * @return 结果集合
     */
    public List<ClientInfo> asClientInfo() {
        return (List<ClientInfo>) this.result;
    }

    /**
     * 作为Env信息
     *
     * @return 结果集合
     */
    public List<ShellZKEnvNode> asEnvInfo() {
        return (List<ShellZKEnvNode>) this.result;
    }

    /**
     * 作为Quota
     *
     * @return 处理结果
     */
    public StatsTrack asQuota() {
        return (StatsTrack) this.result;
    }

    /**
     * 作为ACL
     *
     * @return 结果集合
     */
    public List<ACL> asACL() {
        return (List<ACL>) this.result;
    }

    /**
     * 作为节点
     *
     * @return 结果字符串
     */
    public List<String> asNode() {
        return (List<String>) this.result;
    }

    /**
     * 获取Cost
     *
     * @return 获取到的Cost
     */
    public long getCost() {
        return cost;
    }

    /**
     * 设置Cost
     *
     * @param cost 参数
     */
    public void setCost(long cost) {
        this.cost = cost;
    }

    /**
     * 获取Stat
     *
     * @return 获取到的Stat
     */
    public Stat getStat() {
        return stat;
    }

    /**
     * 设置Stat
     *
     * @param stat 参数
     */
    public void setStat(Stat stat) {
        this.stat = stat;
    }

    /**
     * 获取结果
     *
     * @return 获取到的结果
     */
    public Object getResult() {
        return result;
    }

    /**
     * 设置结果
     *
     * @param result 结果
     */
    public void setResult(Object result) {
        this.result = result;
    }

    /**
     * 获取消息
     *
     * @return 获取到的消息
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置消息
     *
     * @param message 消息
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 判断是否为Success
     *
     * @return 是否满足条件
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 设置Success
     *
     * @param success 参数
     */
    public void setSuccess(boolean success) {
        this.success = success;
    }
}
