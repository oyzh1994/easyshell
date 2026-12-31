package cn.oyzh.easyshell.tabs.derby.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;

/**
 * Derby 例程高级选项的纯业务适配。
 * <p>
 * 统一设计页的「定义」页签承载 Java 源码；高级面板的「使用外部方法」选项
 * 决定该定义如何落到 {@code CREATE ALIAS}：源码走 {@code AS '<source>'}，
 * 外部方法走 {@code FOR '<externalName>'}，两者互斥。逻辑集中在此处，
 * 便于无 JavaFX 环境直接验证。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public final class DerbyRoutineAdvancedSupport {

    /**
     * 缺少 Java 源码
     */
    public static final String SOURCE_REQUIRED = "shell.derby.sourceRequired";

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
     * <p>
     * 统一控制器先写入定义编辑器内容，再调用本方法；外部方法模式下必须清空定义，
     * 避免生成器优先选 {@code AS} 而忽略用户选择的外部方法。
     *
     * @param routine        例程对象
     * @param externalMethod 是否使用外部方法
     * @param method         外部方法名
     * @param deterministic  是否 DETERMINISTIC
     */
    public static void apply(DerbyRoutine routine, boolean externalMethod, String method, boolean deterministic) {
        if (routine == null) {
            return;
        }
        routine.setDeterministic(deterministic);
        routine.setExternalMethodMode(externalMethod);
        if (externalMethod) {
            routine.setDefinition(null);
            routine.setExternalName(StringUtil.blankToDefault(method == null ? null : method.strip(), null));
        } else {
            routine.setExternalName(null);
        }
    }

    /**
     * 校验当前定义来源。
     *
     * @param routine 例程对象
     * @return i18n key，{@code null} 表示校验通过
     */
    public static String validate(DerbyRoutine routine) {
        if (routine == null) {
            return SOURCE_REQUIRED;
        }
        if (routine.isExternalMethodMode()) {
            return StringUtil.isBlank(routine.getExternalName()) ? METHOD_REQUIRED : null;
        }
        return StringUtil.isBlank(routine.getDefinition()) ? SOURCE_REQUIRED : null;
    }

    /**
     * 目录回读后还原高级选项状态。
     *
     * @param routine 例程对象
     */
    public static void restore(DerbyRoutine routine) {
        if (routine != null) {
            routine.setExternalMethodMode(StringUtil.isNotBlank(routine.getExternalName()));
        }
    }
}
