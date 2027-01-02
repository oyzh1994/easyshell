package cn.oyzh.easyshell.influxdb.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * InfluxDB 数据库信息。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbDatabase extends DBObject implements DBDatabase {

    /**
     * 构造InfluxdbDatabase实例
     */
    public InfluxdbDatabase() {
    }

    /**
     * 构造InfluxdbDatabase实例
     *
     * @param name 数据库名称
     */
    public InfluxdbDatabase(String name) {
        this.setName(name);
    }

    /**
     * 获取默认保留策略名称
     *
     * @return 保留策略名称
     */
    public String getRetentionPolicy() {
        return this.getDataString("retentionPolicy");
    }

    /**
     * 设置默认保留策略名称
     *
     * @param retentionPolicy 保留策略名称
     */
    public void setRetentionPolicy(String retentionPolicy) {
        this.putData("retentionPolicy", retentionPolicy);
    }
}
