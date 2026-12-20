package cn.oyzh.easyshell.domain.ipmi;

import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * IPMI 原始命令历史（本地持久化，按连接隔离）
 *
 * @author oyzh
 * @since 2026-12-18
 */
@Table("t_ipmi_raw_history")
public class ShellIpmiRawHistory implements Serializable {

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String uid;

    /**
     * 连接id
     *
     * @see cn.oyzh.easyshell.domain.ShellConnect
     */
    @Column
    private String iid;

    /**
     * 原始命令文本
     */
    @Column
    private String command;

    /**
     * 保存时间（毫秒时间戳）
     */
    @Column
    private long saveTime;

    /**
     * 获取数据id
     *
     * @return 数据id
     */
    public String getUid() {
        return uid;
    }

    /**
     * 设置数据id
     *
     * @param uid 数据id
     */
    public void setUid(String uid) {
        this.uid = uid;
    }

    /**
     * 获取连接id
     *
     * @return 连接id
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置连接id
     *
     * @param iid 连接id
     */
    public void setIid(String iid) {
        this.iid = iid;
    }

    /**
     * 获取原始命令文本
     *
     * @return 命令文本
     */
    public String getCommand() {
        return command;
    }

    /**
     * 设置原始命令文本
     *
     * @param command 命令文本
     */
    public void setCommand(String command) {
        this.command = command;
    }

    /**
     * 获取保存时间
     *
     * @return 保存时间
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
}
