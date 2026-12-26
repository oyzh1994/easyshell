package cn.oyzh.easyshell.dto.etcdv3;

/**
 * etcdv3键历史版本（来自etcdv3 MVCC版本历史）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3HistoryData {

    /**
     * 修改版本（revision）
     */
    private long revision;

    /**
     * 创建版本
     */
    private long createRevision;

    /**
     * 版本号
     */
    private long version;

    /**
     * 租约id（null表示无租约）
     */
    private String lease;

    /**
     * 是否为删除事件
     */
    private boolean deleted;

    /**
     * 历史值
     */
    private byte[] data;

    /**
     * 数据大小
     */
    private long dataLength;

    /**
     * 获取修改版本
     *
     * @return 修改版本
     */
    public long getRevision() {
        return revision;
    }

    /**
     * 设置修改版本
     *
     * @param revision 修改版本
     */
    public void setRevision(long revision) {
        this.revision = revision;
    }

    /**
     * 获取创建版本
     *
     * @return 创建版本
     */
    public long getCreateRevision() {
        return createRevision;
    }

    /**
     * 设置创建版本
     *
     * @param createRevision 创建版本
     */
    public void setCreateRevision(long createRevision) {
        this.createRevision = createRevision;
    }

    /**
     * 获取版本号
     *
     * @return 版本号
     */
    public long getVersion() {
        return version;
    }

    /**
     * 设置版本号
     *
     * @param version 版本号
     */
    public void setVersion(long version) {
        this.version = version;
    }

    /**
     * 获取租约id
     *
     * @return 租约id
     */
    public String getLease() {
        return lease;
    }

    /**
     * 设置租约id
     *
     * @param lease 租约id
     */
    public void setLease(String lease) {
        this.lease = lease;
    }

    /**
     * 是否为删除事件
     *
     * @return 结果
     */
    public boolean isDeleted() {
        return deleted;
    }

    /**
     * 设置是否为删除事件
     *
     * @param deleted 是否删除
     */
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    /**
     * 获取事件类型文本
     *
     * @return 事件类型文本
     */
    public String getEventType() {
        return this.deleted ? "DELETE" : "PUT";
    }

    /**
     * 获取历史值
     *
     * @return 历史值
     */
    public byte[] getData() {
        return data;
    }

    /**
     * 设置历史值
     *
     * @param data 历史值
     */
    public void setData(byte[] data) {
        this.data = data;
        this.dataLength = data == null ? 0 : data.length;
    }

    /**
     * 获取数据大小
     *
     * @return 数据大小
     */
    public long getDataLength() {
        return dataLength;
    }

    /**
     * 获取格式化的数据大小
     *
     * @return 数据大小
     */
    public String getDataSize() {
        long length = this.dataLength;
        if (length < 1024) {
            return length + "b";
        }
        if (length < 1024 * 1024) {
            return length / 1024 + "Kb";
        }
        if (length < 1024 * 1024 * 1024) {
            return length / 1024 / 1024 + "Mb";
        }
        return length / 1024 / 1024 / 1024 + "Gb";
    }
}