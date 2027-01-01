package cn.oyzh.easyshell.domain.tendis;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * redis收藏
 *
 * @author oyzh
 * @since 2027-01-01
 */
@Table("t_tendis_collect")
public class ShellTendisCollect implements Serializable, ObjectCopier<ShellTendisCollect> {

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String uid;

    /**
     * 信息id
     *
     * @see cn.oyzh.easyshell.domain.ShellConnect
     */
    @Column
    private String iid;

    /**
     * db索引
     */
    @Column
    private int dbIndex;

    /**
     * 键
     */
    @Column
    private String key;

    /**
     * 构造函数
     */
    public ShellTendisCollect() {

    }

    /**
     * 构造函数
     *
     * @param iid     连接id
     * @param dbIndex db索引
     * @param key     键
     */
    public ShellTendisCollect(String iid, int dbIndex, String key) {
        this.iid = iid;
        this.key = key;
        this.dbIndex = dbIndex;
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

    /**
     * 获取db索引
     */
    public int getDbIndex() {
        return dbIndex;
    }

    /**
     * 设置db索引
     *
     * @param dbIndex 数据库索引
     */
    public void setDbIndex(int dbIndex) {
        this.dbIndex = dbIndex;
    }

    /**
     * 获取键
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

    @Override
    public void copy(ShellTendisCollect t1) {
        this.key = t1.getKey();
        this.iid = t1.getIid();
        this.dbIndex = t1.getDbIndex();
    }

    /**
     * 克隆收藏列表
     *
     * @param collects 收藏列表
     * @return 克隆后的收藏列表
     */
    public static List<ShellTendisCollect> clone(List<ShellTendisCollect> collects) {
        if (CollectionUtil.isEmpty(collects)) {
            return Collections.emptyList();
        }
        List<ShellTendisCollect> list = new ArrayList<>();
        for (ShellTendisCollect collect : collects) {
            ShellTendisCollect tendisCollect = new ShellTendisCollect();
            tendisCollect.copy(collect);
            list.add(tendisCollect);
        }
        return list;
    }

}
