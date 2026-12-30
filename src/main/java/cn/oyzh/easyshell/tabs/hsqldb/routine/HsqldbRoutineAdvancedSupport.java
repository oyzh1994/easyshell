package cn.oyzh.easyshell.tabs.hsqldb.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;

import java.util.List;
import java.util.Locale;

/**
 * HSQDB 例程高级选项的纯业务适配。
 * <p>
 * HSQLDB 2.x 使用 SQL/PSM 例程，支持 DETERMINISTIC 与 SQL 数据访问特征
 * （CONTAINS SQL / READS SQL DATA / MODIFIES SQL DATA）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class HsqldbRoutineAdvancedSupport {

    /**
     * 缺少例程定义
     */
    public static final String SOURCE_REQUIRED = "shell.hsqldb.sourceRequired";

    /**
     * SQL 数据访问特征选项
     */
    public static final List<String> DATA_ACCESS_OPTIONS = List.of(
            "CONTAINS SQL", "READS SQL DATA", "MODIFIES SQL DATA");

    /**
     * 私有构造，禁止实例化
     */
    private HsqldbRoutineAdvancedSupport() {
    }

    /**
     * 把高级选项写回例程模型。
     *
     * @param routine       例程对象
     * @param deterministic 是否 DETERMINISTIC
     * @param dataAccess    SQL 数据访问特征
     */
    public static void apply(HsqldbRoutine routine, boolean deterministic, String dataAccess) {
        if (routine == null) {
            return;
        }
        routine.setDeterministic(deterministic);
        if (StringUtil.isNotBlank(dataAccess)) {
            routine.setDataAccess(dataAccess.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT));
        }
    }

    /**
     * 校验当前定义来源。
     *
     * @param routine 例程对象
     * @return i18n key，{@code null} 表示校验通过
     */
    public static String validate(HsqldbRoutine routine) {
        if (routine == null || StringUtil.isBlank(routine.getDefinition())) {
            return SOURCE_REQUIRED;
        }
        return null;
    }

    /**
     * 目录回读后还原高级选项状态。
     *
     * @param routine 例程对象
     */
    public static void restore(HsqldbRoutine routine) {
        if (routine != null && StringUtil.isBlank(routine.getDataAccess())) {
            routine.setDataAccess(null);
        }
    }
}
