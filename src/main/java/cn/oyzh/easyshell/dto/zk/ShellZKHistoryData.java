package cn.oyzh.easyshell.dto.zk;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.store.jdbc.Column;
import com.alibaba.fastjson2.annotation.JSONField;

/**
 * zk数据历史
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKHistoryData {

    /**
     * 内容
     */
    @Column
    private byte[] data;

    /**
     * 数据大小
     */
    @Column
    private long dataLength;

    /**
     * 保存时间
     */
    @Column
    private long saveTime = System.currentTimeMillis();

    /**
     * 获取格式化的数据大小
     *
     * @return 数据大小
     */
    @JSONField(serialize = false, deserialize = false)
    public String getDataSize() {
        long length = this.dataLength;
        if (length < 1024) {
            return length + "b";
        }
        if (length < 1024 * 1024) {
            return this.dataLength / 1024 + "Kb";
        }
        if (length < 1024 * 1024 * 1024) {
            return this.dataLength / 1024 / 1024 + "Mb";
        }
        return this.dataLength / 1024 / 1024 / 1024 + "Gb";
    }

    /**
     * 获取内容
     */
    public byte[] getData() {
        return data;
    }

    /**
     * 获取数据大小
     */
    public long getDataLength() {
        return dataLength;
    }

    /**
     * 设置数据大小
     *
     * @param dataLength 数据长度
     */
    public void setDataLength(long dataLength) {
        this.dataLength = dataLength;
    }

    /**
     * 获取保存时间
     */
    public long getSaveTime() {
        return saveTime;
    }

    /**
     * 设置保存时间
     *
     * @param saveTime 保存时间
     */
    public void setSaveTime(long saveTime) {
        this.saveTime = saveTime;
    }

    /**
     * 设置内容
     *
     * @param data 数据
     */
    public void setData(byte[] data) {
        this.data = data;
        if (data != null) {
            this.dataLength = data.length;
        } else {
            this.dataLength = 0;
        }
    }

    /**
     * 获取格式化的保存时间
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public String getSaveTimeFormated() {
        return DateHelper.DATE_TIME_SIMPLE_FORMAT.format(this.getSaveTime());
    }
}
