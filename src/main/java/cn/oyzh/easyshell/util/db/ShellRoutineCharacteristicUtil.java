package cn.oyzh.easyshell.util.db;

import cn.oyzh.common.util.StringUtil;

import java.util.List;
import java.util.Locale;

/**
 * MySQL/MariaDB 存储例程“特征”工具。
 * <p>
 * INFORMATION_SCHEMA.ROUTINES 中只有 {@code SQL_DATA_ACCESS} 和 {@code IS_DETERMINISTIC}
 * 能表达该下拉框需要的特征。{@code LANGUAGE SQL} 是默认语言且不单独存储，
 * {@code SQL SECURITY} 由独立的安全性字段维护，两者都不能从这个字段回显。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellRoutineCharacteristicUtil {

    /**
     * 默认数据访问方式。
     */
    public static final String CONTAINS_SQL = "CONTAINS SQL";

    /**
     * 确定性前缀。
     */
    public static final String DETERMINISTIC = "DETERMINISTIC";

    /**
     * 可回显的“特征”选项。仅包含 SQL_DATA_ACCESS 与 IS_DETERMINISTIC 的组合。
     */
    public static final List<String> ITEMS = List.of(
            "CONTAINS SQL",
            "NO SQL",
            "READS SQL DATA",
            "MODIFIES SQL DATA",
            "DETERMINISTIC CONTAINS SQL",
            "DETERMINISTIC NO SQL",
            "DETERMINISTIC READS SQL DATA",
            "DETERMINISTIC MODIFIES SQL DATA"
    );

    private ShellRoutineCharacteristicUtil() {
    }

    /**
     * 按数据库元数据组装可回显的特征值。
     *
     * @param sqlDataAccess   SQL_DATA_ACCESS
     * @param isDeterministic IS_DETERMINISTIC
     * @return 特征值
     */
    public static String fromMetadata(String sqlDataAccess, String isDeterministic) {
        String access = StringUtil.isBlank(sqlDataAccess)
                ? CONTAINS_SQL
                : sqlDataAccess.trim()
                        .replace('_', ' ')
                        .replaceAll("\\s+", " ")
                        .toUpperCase(Locale.ROOT);
        if ("YES".equalsIgnoreCase(isDeterministic)) {
            return DETERMINISTIC + " " + access;
        }
        return access;
    }
}
