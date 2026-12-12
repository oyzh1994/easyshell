package cn.oyzh.easyshell.sqlite.generator.function;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * SQLite创建函数SQL生成器
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteFunctionCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 完整查询语句的起始关键字。SQL 表达式编辑器用的是查询编辑器，用户可能直接写完整 SELECT，
     * 此时不能再套一层 {@code SELECT ... AS name}，否则会拼出 {@code SELECT SELECT ...} 语法错误。
     */
    private static final Pattern FULL_QUERY = Pattern.compile(
            "^\\s*(SELECT|WITH|VALUES)\\b", Pattern.CASE_INSENSITIVE);

    public SQLiteFunctionCreateSqlGenerator( ) {
        super(DBDialect.SQLITE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建函数参数
     */
    private void _generate(DBFunctionCreateParam<?> param) {
        this.sqlBuilder.append(createFunction(param == null ? null : (SQLiteFunction) param.getFunction()));
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public String generateSingle(DBFunctionCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBFunctionCreateParam<?> param) {
        return new SQLiteFunctionCreateSqlGenerator().generateSingle(param);
    }

    /**
     * 创建SQLite函数设计SQL
     *
     * @param function 函数对象
     * @return SQL语句
     */
    public static String createFunction(SQLiteFunction function) {
        SQLiteFunction value = function == null ? new SQLiteFunction() : function;
        String kind = Objects.toString(value.getKind(), "");
        String name = SQLiteGeneratorUtil.quote(Objects.toString(value.getName(), ""));
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(kind)) {
            StringBuilder sql = new StringBuilder("ALTER TABLE ")
                    .append(SQLiteGeneratorUtil.quote(Objects.toString(value.getTargetTable(), "")))
                    .append(" ADD COLUMN ")
                    .append(name);
            String type = Objects.toString(value.getReturnType(), "");
            if (!type.isEmpty()) {
                sql.append(' ').append(type);
            }
            sql.append(" GENERATED ALWAYS AS (")
                    .append(Objects.toString(value.getExpression(), ""))
                    .append(')');
            String storage = Objects.toString(value.getGeneratedStorage(), "");
            if (!storage.isEmpty()) {
                sql.append(' ').append(storage);
            }
            return sql.append(';').toString();
        }
        if (SQLiteFunction.KIND_TABLE_VIEW.equals(kind)) {
            return "CREATE VIEW " + name + " AS\n"
                    + Objects.toString(value.getDefinition(), "") + ";";
        }
        String expression = Objects.toString(value.getExpression(), "");
        // 已是完整查询（SELECT/WITH/VALUES 开头）时直接返回，不再包装，避免 SELECT SELECT 重复
        if (FULL_QUERY.matcher(expression).find()) {
            return expression.stripTrailing().replaceAll(";\\s*$", "") + ";";
        }
        return "SELECT " + expression + " AS " + name + ";";
    }
}
