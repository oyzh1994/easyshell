package cn.oyzh.easyshell.sqlite.function;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.fx.db.DBName;

/**
 * SQLite 函数定义。
 *
 * <p>SQLite 不支持服务端持久化存储函数。该模型同时表达内置/扩展函数元数据，
 * 以及 EasyShell 提供的生成列和表函数视图设计模板。</p>
 *
 * @since 2026-11-03
 */
public class SQLiteFunction implements DBFunction, DBName {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    public static final String KIND_BUILTIN = "BUILTIN";

    public static final String KIND_GENERATED_COLUMN = "GENERATED_COLUMN";

    public static final String KIND_TABLE_VIEW = "TABLE_VIEW";

    public static final String KIND_SQL_EXPRESSION = "SQL_EXPRESSION";

    private String dbName = "main";

    private String name;

    private String kind = KIND_BUILTIN;

    private int argumentCount = -1;

    private boolean deterministic;

    private boolean directOnly;

    private boolean finalFunction;

    private String returnType;

    private String targetTable;

    private String expression;

    private String definition;

    private String generatedStorage = "VIRTUAL";

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return this.dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取Kind
     *
     * @return 获取到的Kind
     */
    public String getKind() {
        return this.kind;
    }

    /**
     * 设置Kind
     *
     * @param kind 参数
     */
    public void setKind(String kind) {
        this.kind = kind;
    }

    /**
     * 获取Argument数量
     *
     * @return 获取到的Argument数量
     */
    public int getArgumentCount() {
        return this.argumentCount;
    }

    /**
     * 设置Argument数量
     *
     * @param argumentCount argument数量
     */
    public void setArgumentCount(int argumentCount) {
        this.argumentCount = argumentCount;
    }

    /**
     * 判断是否为Deterministic
     *
     * @return 是否满足条件
     */
    public boolean isDeterministic() {
        return this.deterministic;
    }

    /**
     * 设置Deterministic
     *
     * @param deterministic 参数
     */
    public void setDeterministic(boolean deterministic) {
        this.deterministic = deterministic;
    }

    /**
     * 判断是否为DirectOnly
     *
     * @return 是否满足条件
     */
    public boolean isDirectOnly() {
        return this.directOnly;
    }

    /**
     * 设置DirectOnly
     *
     * @param directOnly directOnly
     */
    public void setDirectOnly(boolean directOnly) {
        this.directOnly = directOnly;
    }

    /**
     * 判断是否为FinalFunction
     *
     * @return 是否满足条件
     */
    public boolean isFinalFunction() {
        return this.finalFunction;
    }

    /**
     * 设置FinalFunction
     *
     * @param finalFunction finalFunction
     */
    public void setFinalFunction(boolean finalFunction) {
        this.finalFunction = finalFunction;
    }

    /**
     * 获取Return类型
     *
     * @return 获取到的Return类型
     */
    public String getReturnType() {
        return this.returnType;
    }

    /**
     * 设置Return类型
     *
     * @param returnType return类型
     */
    public void setReturnType(String returnType) {
        this.returnType = returnType;
    }

    /**
     * 获取目标表
     *
     * @return 获取到的目标表
     */
    public String getTargetTable() {
        return this.targetTable;
    }

    /**
     * 设置目标表
     *
     * @param targetTable 目标表
     */
    public void setTargetTable(String targetTable) {
        this.targetTable = targetTable;
    }

    /**
     * 获取Expression
     *
     * @return 获取到的Expression
     */
    public String getExpression() {
        return this.expression;
    }

    /**
     * 设置Expression
     *
     * @param expression 参数
     */
    public void setExpression(String expression) {
        this.expression = expression;
    }

    /**
     * 获取GeneratedStorage
     *
     * @return 获取到的GeneratedStorage
     */
    public String getGeneratedStorage() {
        return this.generatedStorage;
    }

    /**
     * 设置GeneratedStorage
     *
     * @param generatedStorage generatedStorage
     */
    public void setGeneratedStorage(String generatedStorage) {
        this.generatedStorage = generatedStorage;
    }

    /**
     * 获取Definition
     *
     * @return 获取到的Definition
     */
    public String getDefinition() {
        return this.definition;
    }

    /**
     * 设置Definition
     *
     * @param definition 参数
     */
    public void setDefinition(String definition) {
        this.definition = definition;
    }

    /**
     * 校验保存数据
     *
     * @param function 函数对象
     */
    public static void validate(SQLiteFunction function) {
        if (function == null || StringUtil.isBlank(function.getName())) {
            throw new IllegalArgumentException("SQLite function name is empty");
        }
        String kind = function.getKind();
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(kind)) {
            if (StringUtil.isBlank(function.getTargetTable())) {
                throw new IllegalArgumentException("Generated column requires a target table");
            }
            if (StringUtil.isBlank(function.getReturnType())) {
                throw new IllegalArgumentException("Generated column requires a return type");
            }
            if (StringUtil.isBlank(function.getExpression())) {
                throw new IllegalArgumentException("Generated column expression is empty");
            }
            String storage = function.getGeneratedStorage();
            if (!"VIRTUAL".equalsIgnoreCase(storage) && !"STORED".equalsIgnoreCase(storage)) {
                throw new IllegalArgumentException("Generated column storage must be VIRTUAL or STORED");
            }
            return;
        }
        if (SQLiteFunction.KIND_TABLE_VIEW.equals(kind)) {
            if (StringUtil.isBlank(function.getDefinition())) {
                throw new IllegalArgumentException("SQLite view definition is empty");
            }
            return;
        }
        if (SQLiteFunction.KIND_SQL_EXPRESSION.equals(kind)) {
            if (StringUtil.isBlank(function.getExpression())) {
                throw new IllegalArgumentException("SQL expression is empty");
            }
            return;
        }
        throw new IllegalArgumentException("Unsupported SQLite function kind: " + kind);
    }

    /**
     * 转换为生成列定义。
     *
     * @return SQLite字段
     */
    public SQLiteColumn toColumn() {
        SQLiteColumn column = new SQLiteColumn();
        column.setName(this.name);
        column.setType(this.returnType);
        column.setGeneratedExpression(this.expression);
        column.setGeneratedStorage(this.generatedStorage);
        return column;
    }
}
