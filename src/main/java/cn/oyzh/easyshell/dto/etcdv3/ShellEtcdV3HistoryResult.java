package cn.oyzh.easyshell.dto.etcdv3;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3键历史版本查询结果
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3HistoryResult {

    /**
     * 历史版本（按revision倒序，最新在前）
     */
    private List<ShellEtcdV3HistoryData> histories;

    /**
     * 是否有较早历史已被压缩
     */
    private boolean compacted;

    /**
     * 压缩点版本
     */
    private long compactedRevision;

    public ShellEtcdV3HistoryResult() {
        this.histories = new ArrayList<>();
    }

    public ShellEtcdV3HistoryResult(List<ShellEtcdV3HistoryData> histories, boolean compacted, long compactedRevision) {
        this.histories = histories == null ? new ArrayList<>() : histories;
        this.compacted = compacted;
        this.compactedRevision = compactedRevision;
    }

    /**
     * 获取历史版本
     *
     * @return 历史版本
     */
    public List<ShellEtcdV3HistoryData> getHistories() {
        return histories;
    }

    /**
     * 设置历史版本
     *
     * @param histories 历史版本
     */
    public void setHistories(List<ShellEtcdV3HistoryData> histories) {
        this.histories = histories == null ? new ArrayList<>() : histories;
    }

    /**
     * 是否有较早历史已被压缩
     *
     * @return 结果
     */
    public boolean isCompacted() {
        return compacted;
    }

    /**
     * 设置是否有较早历史已被压缩
     *
     * @param compacted 是否已压缩
     */
    public void setCompacted(boolean compacted) {
        this.compacted = compacted;
    }

    /**
     * 获取压缩点版本
     *
     * @return 压缩点版本
     */
    public long getCompactedRevision() {
        return compactedRevision;
    }

    /**
     * 设置压缩点版本
     *
     * @param compactedRevision 压缩点版本
     */
    public void setCompactedRevision(long compactedRevision) {
        this.compactedRevision = compactedRevision;
    }
}