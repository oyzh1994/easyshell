package cn.oyzh.easyshell.event.db.type;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBTypeDefinition;

/**
 * 类型已重命名事件
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDBTypeRenamedEvent extends Event<DBTypeDefinition> implements ShellDBObjectChangedEvent {

    /**
     * 类型设计目标
     */
    private ShellTypeTarget target;

    /**
     * 原类型名称
     */
    private String oldName;

    /**
     * 新类型名称
     */
    private String newName;

    /**
     * 获取原类型名称
     *
     * @return 原类型名称
     */
    public String typeName() {
        if (StringUtil.isNotBlank(this.oldName)) {
            return this.oldName;
        }
        return this.data() == null ? null : this.data().getName();
    }

    /**
     * 获取新类型名称
     *
     * @return 新类型名称
     */
    public String newTypeName() {
        return this.newName;
    }

    /**
     * 获取类型所属范围
     *
     * @return 范围名称
     */
    public String scope() {
        return this.target == null ? null : this.target.typeScope();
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
     * 获取类型设计目标
     *
     * @return 类型设计目标
     */
    public ShellTypeTarget getTarget() {
        return target;
    }

    /**
     * 设置类型设计目标
     *
     * @param target 类型设计目标
     */
    public void setTarget(ShellTypeTarget target) {
        this.target = target;
    }

    /**
     * 获取原类型名称
     *
     * @return 原类型名称
     */
    public String getOldName() {
        return oldName;
    }

    /**
     * 设置原类型名称
     *
     * @param oldName 原类型名称
     */
    public void setOldName(String oldName) {
        this.oldName = oldName;
    }

    /**
     * 获取新类型名称
     *
     * @return 新类型名称
     */
    public String getNewName() {
        return newName;
    }

    /**
     * 设置新类型名称
     *
     * @param newName 新类型名称
     */
    public void setNewName(String newName) {
        this.newName = newName;
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.TYPE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.RENAMED;
    }
}
