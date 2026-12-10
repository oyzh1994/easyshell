package cn.oyzh.easyshell.tabs.db.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.view.DBView;

/**
 * 视图高级特性面板基类
 * <p>
 * 保存目标与方言上下文，供各方言高级特性面板复用。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public abstract class ShellDBViewAdvancedBase implements ShellDBViewAdvanced, DBDialectObject {

    /**
     * 视图设计目标
     */
    protected ShellViewTarget<?> target;

    /**
     * 是否新建
     */
    protected boolean newData;

    @Override
    public void init(ShellViewTarget<?> target, DBView view, boolean newData) {
        this.target = target;
        this.newData = newData;
        this.initView(view);
    }

    @Override
    public final DBDialect getDialect() {
        return this.target == null ? null : this.target.getDialect();
    }

    /**
     * 初始化视图字段到面板
     *
     * @param view 视图对象
     */
    protected abstract void initView(DBView view);
}
