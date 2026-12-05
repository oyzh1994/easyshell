package cn.oyzh.easyshell.data.mongo;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.RegexUtil;

/**
 * Mongo数据导入助手
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDataImportHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellMongoDataImportHelper() {
    }

    /**
     * 解析值
     *
     * @param value 值
     * @return 结果
     */
    public static Object parseValue(String value) {
        if (value == null) {
            return null;
        }
        if (RegexUtil.isDecimal(value)) {
            return Double.parseDouble(value);
        }
        if (RegexUtil.isNumber(value)) {
            return Integer.parseInt(value);
        }
        // json array
        if (value.startsWith("[") && value.endsWith("]")) {
            return JSONUtil.parseArray(value);
        }
        return value;
    }
}
