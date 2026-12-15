package cn.oyzh.easyshell.h2.generator.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * H2 例程 SQL 生成器基类。
 * <p>
 * H2 的函数与过程同为 {@code ALIAS}，因此共用一套 CREATE/DROP 语义；
 * 本类继承 {@link DBSqlGenerator}，与其余方言的函数/过程生成器保持同一结构：
 * 具体入口由 function/procedure 包下的 Create/Alert 生成器提供，落库与预览复用此处的语句生成。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2RoutineSqlGenerator extends DBSqlGenerator {

    /**
     * 构造H2RoutineSqlGenerator实例
     */
    public H2RoutineSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成 CREATE ALIAS 语句（不含结束分号），落库与预览共用。
     *
     * @param routine 例程
     * @return SQL
     */
    public static String create(H2Routine routine) {
        H2GeneratorUtil.requireName(routine == null ? null : routine.getName());
        StringBuilder sql = new StringBuilder("CREATE ALIAS ")
                .append(H2GeneratorUtil.qualified(routine.getSchema(), routine.getName()));
        if (routine.isDeterministic()) {
            sql.append(" DETERMINISTIC");
        }
        if (StringUtil.isNotBlank(routine.getDefinition())) {
            return sql.append(" AS ")
                    .append(H2GeneratorUtil.literal(normalizeSource(routine.getDefinition())))
                    .toString();
        }
        if (StringUtil.isNotBlank(routine.getExternalName())) {
            return sql.append(" FOR ")
                    .append(H2GeneratorUtil.literal(routine.getExternalName().strip()))
                    .toString();
        }
        throw new IllegalArgumentException("H2 function source or external method is required");
    }

    /**
     * 生成 DROP ALIAS IF EXISTS 语句（不含结束分号）。
     *
     * @param schema 模式
     * @param name   名称
     * @return SQL
     */
    public static String drop(String schema, String name) {
        H2GeneratorUtil.requireName(name);
        return "DROP ALIAS IF EXISTS " + H2GeneratorUtil.qualified(schema, name);
    }

    /**
     * 追加新建预览语句（CREATE ALIAS ...;）。
     *
     * @param routine 例程
     */
    protected void appendCreate(H2Routine routine) {
        this.sqlBuilder.append(create(routine)).append(';');
    }

    /**
     * 追加修改预览语句（DROP ALIAS ...; 换行 CREATE ALIAS ...;）。
     * <p>
     * H2 不支持 ALTER ALIAS，实际保存走先删后建（见 {@code ShellH2Client#alterFunction}），
     * 预览必须体现 DROP + CREATE 两步，否则复制执行会因别名已存在而失败。
     *
     * @param routine 例程
     */
    protected void appendAlert(H2Routine routine) {
        if (routine == null) {
            throw new IllegalArgumentException("H2 routine is required");
        }
        String name = routine.getName();
        H2GeneratorUtil.requireName(name);
        this.sqlList.add(drop(routine.getSchema(), name) + ";");
        this.sqlList.add(create(routine) + ";");
    }

    /**
     * H2 的 AS 参数是方法源码，不是完整 Java 类。兼容用户粘贴完整单方法类。
     *
     * @param source 来源
     * @return 归一化后的源码
     */
    static String normalizeSource(String source) {
        String value = source.strip();
        if (!Pattern.compile("(?is)\\b(class|interface|enum)\\s+[A-Za-z_$]")
                .matcher(value).find()) {
            return removeStaticModifiers(value);
        }
        Matcher method = Pattern.compile(
                        "(?is)public\\s+static\\s+([^{;]+\\([^)]*\\))\\s*\\{")
                .matcher(value);
        if (!method.find()) {
            throw new IllegalArgumentException(
                    "H2 function source requires one public static Java method");
        }
        int brace = value.indexOf('{', method.start());
        int end = matchingBrace(value, brace);
        if (end < 0) {
            throw new IllegalArgumentException("H2 function source has unbalanced braces");
        }
        return method.group(1).strip() + " {\n"
                + value.substring(brace + 1, end).stripIndent().stripTrailing()
                + "\n}";
    }

    /**
     * 删除源码开头的 static 修饰符。
     *
     * @param source 来源
     * @return 结果
     */
    private static String removeStaticModifiers(String source) {
        Matcher matcher = Pattern.compile("^(public\\s+)?static\\s+")
                .matcher(source);
        return matcher.find() ? source.substring(matcher.end()) : source;
    }

    /**
     * 查找与 start 处左花括号匹配的右花括号位置。
     *
     * @param source 源码
     * @param start  左花括号位置
     * @return 右花括号位置，未找到返回 -1
     */
    private static int matchingBrace(String source, int start) {
        if (start < 0) {
            return -1;
        }
        int depth = 0;
        boolean string = false;
        boolean character = false;
        boolean escape = false;
        for (int index = start; index < source.length(); index++) {
            char value = source.charAt(index);
            if (escape) {
                escape = false;
                continue;
            }
            if ((string || character) && value == '\\') {
                escape = true;
                continue;
            }
            if (!character && value == '"') {
                string = !string;
                continue;
            }
            if (!string && value == '\'') {
                character = !character;
                continue;
            }
            if (string || character) {
                continue;
            }
            if (value == '{') {
                depth++;
            } else if (value == '}' && --depth == 0) {
                return index;
            }
        }
        return -1;
    }
}
