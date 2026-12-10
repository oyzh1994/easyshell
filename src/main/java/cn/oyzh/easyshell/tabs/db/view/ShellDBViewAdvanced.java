package cn.oyzh.easyshell.tabs.db.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.view.DBView;

/**
 * 视图高级特性面板契约
 * <p>
 * 各数据库方言在 {@code tabs/<db>/view/} 下保留自己的高级特性面板（算法、定义者、
 * 安全性、检查选项、只读等），实现本接口后由公共视图设计页动态加载，实现高级特性的
 * 按方言动态装载。数据读写统一走 {@link DBView} 的公共属性，方言特有属性由面板自行转换。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public interface ShellDBViewAdvanced {

    /**
     * 初始化高级特性面板
     *
     * @param target  视图设计目标
     * @param view    视图对象
     * @param newData 是否新建
     */
    void init(ShellViewTarget<?> target, DBView view, boolean newData);

    /**
     * 把面板控件的值写入视图对象
     *
     * @param view 视图对象
     */
    void apply(DBView view);

    /**
     * 绑定面板控件的数据变更监听
     *
     * @param listener 数据监听器
     */
    void bindChanged(DBStatusListener listener);

    /**
     * 解除面板控件的数据变更监听
     *
     * @param listener 数据监听器
     */
    void unbindChanged(DBStatusListener listener);
}
