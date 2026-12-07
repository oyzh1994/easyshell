package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;

/**
 * 表设计页无效项提示工具
 * <p>
 * 保存前校验失败时只能提示「存在无效列」的话，用户不知道是哪一行出的问题，九种数据库的
 * 表设计页都只能靠肉眼逐行找。这里统一把具体对象名称拼进提示：列名、索引名、外键名、
 * 触发器名、检查约束名。新增行尚未命名时没有名称可用，改用该行在表格中的行号定位。
 * <p>
 * 行号通过对象在列表中的位置计算，模型类均未覆写 {@code equals}，因此是引用相等，
 * 不会把两个同名（或都未命名）的行混为一行。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDBInvalidUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellDBInvalidUtil() {
    }

    /**
     * 获取无效列提示
     *
     * @param column 列对象
     * @param items  设计页列列表
     * @return 提示文本
     */
    public static String invalidColumn(DBColumn column, List<?> items) {
        return ShellI18nHelper.invalidColumn(nameOf(column.getName(), column, items));
    }

    /**
     * 获取无效索引提示
     *
     * @param index 索引对象
     * @param items 设计页索引列表
     * @return 提示文本
     */
    public static String invalidIndex(DBIndex index, List<?> items) {
        return ShellI18nHelper.invalidIndex(nameOf(index.getName(), index, items));
    }

    /**
     * 获取无效外键提示
     *
     * @param foreignKey 外键对象
     * @param items      设计页外键列表
     * @return 提示文本
     */
    public static String invalidForeignKey(DBForeignKey foreignKey, List<?> items) {
        return ShellI18nHelper.invalidForeignKey(nameOf(foreignKey.getName(), foreignKey, items));
    }

    /**
     * 获取无效触发器提示
     *
     * @param trigger 触发器对象
     * @param items   设计页触发器列表
     * @return 提示文本
     */
    public static String invalidTrigger(DBTrigger trigger, List<?> items) {
        return ShellI18nHelper.invalidTrigger(nameOf(trigger.getName(), trigger, items));
    }

    /**
     * 获取无效检查约束提示
     *
     * @param check 检查约束对象
     * @param items 设计页检查约束列表
     * @return 提示文本
     */
    public static String invalidCheck(DBCheck check, List<?> items) {
        return ShellI18nHelper.invalidCheck(nameOf(check.getName(), check, items));
    }

    /**
     * 获取用于提示的对象名称
     * <p>
     * 名称是对象在界面上的标识，优先使用；名称缺失（新增行还没填名称）时用行号代替，
     * 行号从 1 开始，与设计页表格的行序一致。
     *
     * @param name  对象名称，可为空
     * @param item  对象
     * @param items 对象所在的设计页列表
     * @return 提示用的名称或行号提示
     */
    private static String nameOf(String name, Object item, List<?> items) {
        if (StringUtil.isNotBlank(name)) {
            return name;
        }
        int index = items == null ? -1 : items.indexOf(item);
        return ShellI18nHelper.unnamedRow(index < 0 ? 1 : index + 1);
    }
}
