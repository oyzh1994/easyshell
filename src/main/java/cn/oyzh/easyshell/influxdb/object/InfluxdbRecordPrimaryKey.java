package cn.oyzh.easyshell.influxdb.object;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * InfluxDB 记录主键。
 * <p>
 * InfluxDB 数据点由 measurement + 全部 tag + time 唯一确定，仅凭 time 无法定位单个点，
 * 这里额外保存编辑前的完整原记录，供更新/删除构造精确的数据点标识条件，避免误删同时间其它序列
 * 或丢失未修改字段。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbRecordPrimaryKey extends DBRecordPrimaryKey<DBColumn> {

    /**
     * 编辑前的完整原记录
     */
    private DBRecordData originalRecord;

    /**
     * 获取编辑前的完整原记录
     *
     * @return 原记录数据
     */
    public DBRecordData getOriginalRecord() {
        return this.originalRecord;
    }

    /**
     * 设置编辑前的完整原记录
     *
     * @param originalRecord 原记录数据
     */
    public void setOriginalRecord(DBRecordData originalRecord) {
        this.originalRecord = originalRecord;
    }
}
