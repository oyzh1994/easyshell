package cn.oyzh.easyshell.event.dragonfly;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * dragonfly键ttl更新事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeyTTLUpdatedEvent extends Event<ShellConnect> implements  EventFormatter {

    /**
     * ttl值
     */
    private Long ttl;

    /**
     * 获取Ttl
     *
     * @return 获取到的Ttl
     */
    public Long getTtl() {
        return ttl;
    }

    /**
     * 设置Ttl
     *
     * @param ttl 参数
     */
    public void setTtl(Long ttl) {
        this.ttl = ttl;
    }

    /**
     * 获取键
     *
     * @return 获取到的键
     */
    public String getKey() {
        return key;
    }

    /**
     * 设置键
     *
     * @param key 键
     */
    public void setKey(String key) {
        this.key = key;
    }

    /**
     * 获取数据库索引
     *
     * @return 获取到的数据库索引
     */
    public int getDbIndex() {
        return dbIndex;
    }

    /**
     * 设置数据库索引
     *
     * @param dbIndex 数据库索引
     */
    public void setDbIndex(int dbIndex) {
        this.dbIndex = dbIndex;
    }

    /**
     * 键名称
     */
    private String key;

    /**
     * 数据库索引
     */
    private int dbIndex;

    @Override
    public String eventFormat() {
return ShellI18nHelper.dragonflyTtlUpdated(this.data().getName(), this.key, this.dbIndex, this.ttl);
    }
}
