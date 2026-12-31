package cn.oyzh.easyshell.tabs.derby.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;

/**
 * Derby 例程高级选项的纯业务适配。
 * <p>
 * Derby 的函数/过程必须绑定到 JVM classpath 上的 Java 方法（{@code EXTERNAL NAME 'class.method'}），
 * 不支持内联源码，因此外部方法名是唯一来源，高级面板只维护方法名与 DETERMINISTIC。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public final class DerbyRoutineAdvancedSupport {

    /**
     * 缺少外部方法名
     */
    public static final String METHOD_REQUIRED = "shell.derby.externalMethodRequired";

    /**
     * 私有构造，禁止实例化
     */
    private DerbyRoutineAdvancedSupport() {
    }

    /**
     * 把高级选项写回例程模型。
     *
     * @param routine       例程对象
     * @param method        外部方法名
     * @param deterministic 是否 DETERMINISTIC
     */
    public static void apply(DerbyRoutine routine, String method, boolean deterministic) {
        if (routine == null) {
            return;
        }
        routine.setDeterministic(deterministic);
        routine.setExternalMethodMode(true);
        routine.setDefinition(null);
        routine.setExternalName(StringUtil.blankToDefault(method == null ? null : method.strip(), null));
    }

    /**
     * 校验当前定义来源。
     *
     * @param routine 例程对象
     * @return i18n key，{@code null} 表示校验通过
     */
    public static String validate(DerbyRoutine routine) {
        if (routine == null || StringUtil.isBlank(routine.getExternalName())) {
            return METHOD_REQUIRED;
        }
        return null;
    }

    /**
     * 目录回读后还原高级选项状态。
     *
     * @param routine 例程对象
     */
    public static void restore(DerbyRoutine routine) {
        if (routine != null) {
            routine.setExternalMethodMode(true);
            routine.setDefinition(null);
        }
    }
}
