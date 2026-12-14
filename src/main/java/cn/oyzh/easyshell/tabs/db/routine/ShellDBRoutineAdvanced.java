package cn.oyzh.easyshell.tabs.db.routine;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.routine.DBRoutineSchema;

/**
 * 存储例程（函数/过程）方言高级特性面板契约。
 * <p>
 * 各数据库方言在 {@code tabs/<db>/function|procedure/} 下保留自己的高级特性面板
 * （特征、定义者、安全性、并行/DETERMINISTIC 等复选框），实现本接口后由统一设计页
 * 动态加载。公共属性（注释、定义者、安全性、特征）走 {@link DBRoutineSchema} 统一
 * 读写，方言特有属性由面板自行 {@code instanceof} 具体模型转换。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellDBRoutineAdvanced {

    /**
     * 初始化高级特性面板
     *
     * @param target  设计目标
     * @param routine 例程对象（函数或过程）
     * @param newData 是否新建
     */
    void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData);

    /**
     * 把面板控件的值写入例程对象
     *
     * @param routine 例程对象
     */
    void apply(DBRoutineSchema routine);

    /**
     * 保存前校验方言高级选项。
     *
     * @param routine 例程对象
     * @return 错误文案，{@code null} 表示通过
     */
    default String validate(DBRoutineSchema routine) {
        return null;
    }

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
