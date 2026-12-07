package cn.oyzh.easyshell.event.db.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * 索引已重命名事件
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDBIndexRenamedEvent extends Event<DBIndex> implements ShellDBObjectChangedEvent {

    /**
     * 索引设计目标
     */
    private ShellIndexTarget target;

    /**
     * 原索引名称
     */
    private String oldName;

    /**
     * 新索引名称
     */
    private String newName;

    /**
     * 获取原索引名称
     *
     * @return 原索引名称
     */
    public String indexName() {
        if (StringUtil.isNotBlank(this.oldName)) {
            return this.oldName;
        }
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取新索引名称
     *
     * @return 新索引名称
     */
    public String newIndexName() {
        return this.newName;
    }

    /**
     * 获取索引所属范围
     *
     * @return 范围名称
     */
    public String scope() {
        return this.target == null ? null : this.target.indexScope();
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    @Override
    public DBDialect getDialect() {
        return this.target == null ? null : this.target.getDialect();
    }

    /**
     * 获取索引设计目标
     *
     * @return 索引设计目标
     */
    public ShellIndexTarget getTarget() {
        return target;
    }

    /**
     * 设置索引设计目标
     *
     * @param target 索引设计目标
     */
    public void setTarget(ShellIndexTarget target) {
        this.target = target;
    }

    /**
     * 获取原索引名称
     *
     * @return 原索引名称
     */
    public String getOldName() {
        return oldName;
    }

    /**
     * 设置原索引名称
     *
     * @param oldName 原索引名称
     */
    public void setOldName(String oldName) {
        this.oldName = oldName;
    }

    /**
     * 获取新索引名称
     *
     * @return 新索引名称
     */
    public String getNewName() {
        return newName;
    }

    /**
     * 设置新索引名称
     *
     * @param newName 新索引名称
     */
    public void setNewName(String newName) {
        this.newName = newName;
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.INDEX;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.RENAMED;
    }
}
