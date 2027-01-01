package cn.oyzh.easyshell.domain.dragonfly;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * dragonfly键过滤历史
 *
 * @author oyzh
 * @since 2027-01-01
 */
@Table("t_dragonfly_key_filter_history")
public class ShellDragonflyKeyFilterHistory implements ObjectComparator<ShellDragonflyKeyFilterHistory>, Serializable {

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String uid;

    /**
     * 连接id
     * @see cn.oyzh.easyshell.domain.ShellConnect
     */
    @Column
    private String iid;

    /**
     * 模式
     */
    @Column
    private String pattern;

    /**
     * 保存时间
     */
    @Column
    private long saveTime = System.currentTimeMillis();

//    public ShellDragonflyKeyFilterHistory() {
//    }
//
//    public ShellDragonflyKeyFilterHistory(String uid, String pattern) {
//        this.uid = uid;
//        this.pattern = pattern;
//    }

    @Override
    public boolean compare(ShellDragonflyKeyFilterHistory t1) {
        if (t1 == null) {
            return false;
        }
        if (Objects.equals(this, t1)) {
            return true;
        }
        return Objects.equals(this.pattern, t1.pattern);
    }

    /**
     * 获取数据id
     */
    public String getUid() {
        return uid;
    }

    /**
     * 设置数据id
     *
     * @param uid 参数
     */
    public void setUid(String uid) {
        this.uid = uid;
    }

    /**
     * 获取模式
     */
    public String getPattern() {
        return pattern;
    }

    /**
     * 设置模式
     *
     * @param pattern 模式
     */
    public void setPattern(String pattern) {
        this.pattern = pattern;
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
     * 获取连接id
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置连接id
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
    }
}
