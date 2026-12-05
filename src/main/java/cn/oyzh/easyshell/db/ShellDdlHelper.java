package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 建对象语句文本助手
 * <p>
 * 克隆、改名等场景需要把建对象语句中的对象名称替换为新名称。数据字典
 * （Oracle/达梦的 {@code DBMS_METADATA}、{@code ALL_SOURCE}）输出的语句在
 * 不同版本之间空格数量、限定前缀、修饰关键字都会变化，按固定文本替换会静默失效，
 * 因此统一用正则定位对象关键字之后的标识符。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDdlHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDdlHelper() {
    }

    /**
     * 建对象语句中对象名称的匹配模式
     * <p>
     * 兼容 {@code CREATE OR REPLACE FORCE EDITIONABLE VIEW ...}、
     * {@code CREATE OR ALTER VIEW ...}（SQL Server 重命名后模块文本仍保留旧名称）、
     * {@code CREATE GLOBAL TEMPORARY TABLE ...} 等修饰前缀，以及多个空格。
     */
    private static final Pattern CREATE_OBJECT_NAME_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:OR\\s+(?:REPLACE|ALTER)\\s+)?"
                    + "(?:(?:GLOBAL|LOCAL|TEMPORARY|TEMP|UNLOGGED|EDITIONABLE|NONEDITIONABLE|FORCE|NO\\s+FORCE|UNIQUE|BITMAP)\\s+)*"
                    + "(?:TABLE|VIEW|SEQUENCE|FUNCTION|PROCEDURE|TRIGGER|TYPE|CLASS|SYNONYM)\\s+([^\\s(]+)");

    /**
     * 替换建对象语句中的对象名称
     *
     * @param definition 建对象语句
     * @param schema     模式名称，用于生成限定名
     * @param newName    新对象名称
     * @param dialect    方言
     * @return 替换后的语句，定位不到对象名称时原样返回
     */
    public static String renameCreateDefinition(String definition, String schema, String newName, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newName)) {
            return definition;
        }
        Matcher matcher = CREATE_OBJECT_NAME_PATTERN.matcher(definition);
        if (!matcher.find()) {
            return definition;
        }
        return definition.substring(0, matcher.start(1))
                + DBUtil.wrap(schema, newName, dialect)
                + definition.substring(matcher.end(1));
    }

    /**
     * 替换语句中所有对指定对象的限定引用
     * <p>
     * 用于表克隆这类需要同步改写自引用（如外键、检查约束）的场景。
     *
     * @param definition 语句
     * @param schema     模式名称
     * @param oldName    原对象名称
     * @param newName    新对象名称
     * @param dialect 参数
     * @return 替换后的语句
     */
    public static String renameQualifiedReferences(String definition, String schema, String oldName,
                                                   String newName, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(schema)
                || StringUtil.isBlank(oldName) || StringUtil.isBlank(newName)) {
            return definition;
        }
        String result = definition.replace(
                DBUtil.wrap(schema, oldName, dialect),
                DBUtil.wrap(schema, newName, dialect));
        // 未加引号的写法（如 schema.table）一并处理
        String pattern = "(?i)(?<![\\p{L}\\p{N}_$\"])(" + Pattern.quote(schema)
                + "\\s*\\.\\s*" + Pattern.quote(oldName) + ")(?![\\p{L}\\p{N}_$])";
        return result.replaceAll(pattern, Matcher.quoteReplacement(DBUtil.wrap(schema, newName, dialect)));
    }
}
