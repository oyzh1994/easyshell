package cn.oyzh.easyshell.db2.generator.table;

import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.table.Db2AlertTableParam;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Db2表结构修改SQL生成器，根据表变更参数生成对应的 ALTER TABLE 等语句
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2TableAlertSqlGenerator extends DBSqlGenerator {

    /**
     * 当前数据库是否支持IDENTITY；11g自动降级为序列触发器。
     */
    private boolean identitySupported = true;

    /**
     * 执行SQL生成，依次处理主键、字段、索引、外键、检查、触发器、表空间和表注释的变更
     *
     * @param param 表修改参数
     */
    private void _generate(Db2AlertTableParam param) {
        Db2Table table = param.getTable();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);
        // DB2 不允许直接修改被索引引用的列。先临时删除受影响索引，
        // 完成所有列变更后再重建未删除、未改定义的索引。
        Set<String> preDroppedIndexes = this.dropIndexesForColumnChanges(param);
        // 修改字段
        if (param.columnChanged()) {
            this.columnHandle(param);
        }
        // 主键变更，应在修改字段后
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(param);
        }
        // 修改索引
        if (param.hasIndex()) {
            this.indexHandle(param, preDroppedIndexes);
        }
        // 修改外键
        if (param.hasForeignKey()) {
            this.foreignKeyHandle(param);
        }
        // 修改检查
        if (param.hasCheck()) {
            this.checkHandle(param);
        }
        // 修改触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // 修改表空间
        if (table.hasTableSpace()) {
            // DB2 LUW 没有 Oracle 的 ALTER TABLE ... MOVE TABLESPACE 语法，
            // 迁移表空间需要调用 SYSPROC.ADMIN_MOVE_TABLE 存储过程，涉及原表锁定与目标表空间校验，
            // 这里不生成语句，避免输出无法执行的DDL。
            // StringBuilder builder = new StringBuilder();
            // builder.append("ALTER TABLE ")
            //         .append(fullName)
            //         .append(" MOVE TABLESPACE ")
            //         .append(table.getTableSpace()).append(";");
            // this.sqlList.add(builder.toString());
        }
        // 修改表注释
        if (table.hasComment()) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(fullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(table.getComment(), DBDialect.DB2)).append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 触发器处理
     *
     * @param param 表修改参数
     */
    protected void triggerHandle(Db2AlertTableParam param) {
        DBObjects<Db2Trigger> triggers = param.getTriggers();
        // 删除、变更的语句先执行，否则可能异常
        for (Db2Trigger trigger : triggers) {
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(param.getSchema(), trigger.originalName(), DBDialect.DB2))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                // DB2 LUW 不支持 CREATE OR REPLACE TRIGGER，上面已先 DROP
                this.sqlList.add(ShellDb2Helper.buildTriggerDdl(param.getSchema(), trigger.getName(),
                        trigger.getPolicy(), param.tableName(), trigger.getDefinition()));
            }
        }
    }

    /**
     * 字段处理
     *
     * @param param 表修改参数
     */
    protected void columnHandle(Db2AlertTableParam param) {
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);

        // 字段重命名
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                String renameSql = "ALTER TABLE " + fullName + " RENAME COLUMN "
                        + DBUtil.wrap(column.originalName(), DBDialect.DB2) + " TO "
                        + DBUtil.wrap(column.getName(), DBDialect.DB2) + ";";
                this.sqlList.add(renameSql);
            }
        }

        // 删除字段
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                this.sqlList.add("ALTER TABLE " + fullName + " DROP COLUMN "
                        + DBUtil.wrap(column.getName(), DBDialect.DB2) + ";");
            }
        }

        // 新增字段
        // DB2 LUW 不支持 ALTER TABLE ... ADD (c1,c2,...) 的多列写法，每条 ADD COLUMN 单独执行
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                this.sqlList.add(this.buildAddColumnSql(fullName, column));
            }
        }

        // 被虚拟列引用的基础列不能直接修改，先临时删除相关虚拟列。
        List<Db2Column> dependentVirtualColumns = this.dependentVirtualColumns(param);
        for (int i = dependentVirtualColumns.size() - 1; i >= 0; i--) {
            Db2Column column = dependentVirtualColumns.get(i);
            this.sqlList.add("ALTER TABLE " + fullName + " DROP COLUMN "
                    + DBUtil.wrap(column.getName(), DBDialect.DB2) + ";");
        }

        // 修改字段
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && this.hasDefinitionChanged(column)) {
                if (dependentVirtualColumns.contains(column)) {
                    continue;
                }
                if (column.isGeneratedChanged() && column.isGenerated()) {
                    this.convertColumnToVirtual(fullName, param, column);
                    continue;
                }
                if (column.isGeneratedChanged() && !column.isGenerated()) {
                    this.materializeVirtualColumn(fullName, param, column);
                    continue;
                }
                if (this.requiresColumnRebuild(column)) {
                    this.rebuildColumn(fullName, param, column);
                    this.autoIncrementHandle(param, column);
                    continue;
                }
                this.alterColumnHandle(fullName, column);
                this.autoIncrementHandle(param, column);
            }
        }

        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                this.autoIncrementHandle(param, column);
            }
        }

        // 基础列修改完成后按原依赖顺序重建虚拟列。
        for (Db2Column column : dependentVirtualColumns) {
            this.sqlList.add(this.buildAddColumnSql(fullName, column));
        }

        // 注释
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (column.hasComment()
                        && (DBObjectList.isCreated(column) || column.isCommentChanged())) {
                    String commentSql = "COMMENT ON COLUMN "
                            + DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2)
                            + "." + DBUtil.wrap(column.getName(), DBDialect.DB2) + " IS "
                            + DBUtil.wrapData(column.getComment(), DBDialect.DB2) + ";";
                    this.sqlList.add(commentSql);
                }
            }
        }
        if (this.requiresReorg(param)) {
            this.sqlList.add("CALL SYSPROC.ADMIN_CMD("
                    + DBUtil.wrapData("REORG TABLE " + fullName, DBDialect.DB2) + ");");
        }
    }

    /**
     * 列类型、长度、精度或生成属性变更后，DB2 可能将表置为 REORG PENDING。
     * 在重建索引前必须先整理表。
     */
    private boolean requiresReorg(Db2AlertTableParam param) {
        for (Db2Column column : param.getColumns()) {
            if (DBObjectList.isChanged(column)
                    && (column.isTypeChanged()
                    || column.isSizeChanged()
                    || column.isDigitsChanged()
                    || column.isGeneratedChanged()
                    || column.isGeneratedExpressionChanged())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Db2在列非空时不允许直接减小NUMBER精度或标度，此时需要重建该列。
     */
    private boolean requiresColumnRebuild(Db2Column column) {
        if (column.isPrimaryKey() || column.isAutoIncrement() || column.isGenerated()) {
            return false;
        }
        if (!column.isTypeChanged() && !column.isSizeChanged() && !column.isDigitsChanged()) {
            return false;
        }
        String originalType = StringUtil.blankToDefault(column.originalType(), column.getType());
        String targetType = StringUtil.blankToDefault(column.getType(), originalType);
        if (!this.isNumericType(originalType) || !this.isNumericType(targetType)) {
            return false;
        }
        int originalScale = this.effectiveScale(
                originalType, column.originalDigits());
        int targetScale = this.effectiveScale(
                targetType, column.getDigits());
        if (targetScale < originalScale) {
            return true;
        }
        int originalPrecision = column.originalSize() == null ? 0 : column.originalSize();
        int targetPrecision = column.getSize() == null ? 0 : column.getSize();
        return targetPrecision > 0 && originalPrecision > 0 && targetPrecision < originalPrecision;
    }

    private int effectiveScale(String type, Integer digits) {
        String upper = StringUtil.blankToDefault(type, "").toUpperCase(java.util.Locale.ROOT);
        if (upper.equals("INT") || upper.contains("INTEGER")
                || upper.equals("SMALLINT") || upper.equals("BIGINT")) {
            return 0;
        }
        return digits == null ? 0 : digits;
    }

    private boolean isNumericType(String type) {
        String upper = StringUtil.blankToDefault(type, "").toUpperCase(java.util.Locale.ROOT);
        return upper.contains("NUMBER") || upper.contains("INTEGER") || upper.equals("INT")
                || upper.contains("DECIMAL") || upper.contains("NUMERIC")
                || upper.startsWith("FLOAT") || upper.startsWith("BINARY_FLOAT")
                || upper.startsWith("BINARY_DOUBLE");
    }

    /**
     * 通过临时列转换并替换原列，避免Db2要求先清空数据。
     */
    private void rebuildColumn(String tableFullName, Db2AlertTableParam param, Db2Column column) {
        String temporary = "TMP_" + Integer.toUnsignedString(
                (param.tableName() + "." + column.getName()).hashCode(), 16)
                .toUpperCase(java.util.Locale.ROOT);
        String original = DBUtil.wrap(column.getName(), DBDialect.DB2);
        String temporaryName = DBUtil.wrap(temporary, DBDialect.DB2);
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(tableFullName).append(" ADD COLUMN ").append(temporaryName);
        this.appendColumnDataType(builder, column);
        builder.append(";");
        this.sqlList.add(builder.toString());
        this.sqlList.add("UPDATE " + tableFullName + " SET " + temporaryName
                + " = " + original + ";");
        if (!column.isNullable()) {
            this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN "
                    + temporaryName + " SET NOT NULL;");
        }
        this.sqlList.add("ALTER TABLE " + tableFullName + " DROP COLUMN " + original + ";");
        this.sqlList.add("ALTER TABLE " + tableFullName + " RENAME COLUMN "
                + temporaryName + " TO " + original + ";");
        if (!column.isAutoIncrement() && column.getDefaultValueFix() != null) {
            this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN " + original
                    + " SET DEFAULT " + column.getDefaultValueFix() + ";");
        }
        if (StringUtil.isNotBlank(column.getComment())) {
            this.sqlList.add("COMMENT ON COLUMN " + tableFullName + "." + original + " IS "
                    + DBUtil.wrapData(column.getComment(), DBDialect.DB2) + ";");
        }
    }

    /**
     * 查找因基础列定义变化而必须临时重建的已有虚拟列。
     */
    private List<Db2Column> dependentVirtualColumns(Db2AlertTableParam param) {
        List<Db2Column> changedBaseColumns = param.getColumns().stream()
                .filter(column -> !DBObjectList.isCreated(column))
                .filter(column -> !DBObjectList.isDeleted(column))
                .filter(column -> DBObjectList.isChanged(column) && this.hasDefinitionChanged(column))
                .toList();
        if (changedBaseColumns.isEmpty()) {
            return List.of();
        }
        List<Db2Column> virtualColumns = param.getColumns().stream()
                .filter(column -> column.isGenerated()
                        && !DBObjectList.isCreated(column)
                        && !DBObjectList.isDeleted(column))
                .toList();
        Set<Db2Column> dependent = new HashSet<>();
        for (Db2Column virtualColumn : virtualColumns) {
            for (Db2Column baseColumn : changedBaseColumns) {
                if (this.expressionReferences(
                        virtualColumn.getGeneratedExpression(), baseColumn.getName())
                        || this.expressionReferences(
                        virtualColumn.getGeneratedExpression(), baseColumn.originalName())) {
                    dependent.add(virtualColumn);
                    break;
                }
            }
        }
        // 虚拟列之间也可能存在引用，按原列顺序逐步补齐依赖，删除时反向执行。
        boolean added;
        do {
            added = false;
            for (Db2Column virtualColumn : virtualColumns) {
                if (dependent.contains(virtualColumn)) {
                    continue;
                }
                for (Db2Column dependency : dependent) {
                    if (this.expressionReferences(
                            virtualColumn.getGeneratedExpression(), dependency.getName())) {
                        dependent.add(virtualColumn);
                        added = true;
                        break;
                    }
                }
            }
        } while (added);
        List<Db2Column> result = new ArrayList<>();
        for (Db2Column virtualColumn : virtualColumns) {
            if (dependent.contains(virtualColumn)) {
                result.add(virtualColumn);
            }
        }
        return result;
    }

    private boolean expressionReferences(String expression, String columnName) {
        if (StringUtil.isBlank(expression) || StringUtil.isBlank(columnName)) {
            return false;
        }
        return java.util.regex.Pattern.compile(
                        "(?i)(?<![A-Z0-9_$#])" + java.util.regex.Pattern.quote(columnName)
                                + "(?![A-Z0-9_$#])")
                .matcher(expression).find();
    }

    /**
     * Db2不能直接移除虚拟列表达式，先复制计算值到临时普通列，再替换原列。
     */
    private void materializeVirtualColumn(String tableFullName, Db2AlertTableParam param,
                                          Db2Column column) {
        String temporary = "TMP_" + Integer.toUnsignedString(
                (param.tableName() + "." + column.getName()).hashCode(), 16)
                .toUpperCase(java.util.Locale.ROOT);
        String original = DBUtil.wrap(column.getName(), DBDialect.DB2);
        String temporaryName = DBUtil.wrap(temporary, DBDialect.DB2);
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(tableFullName).append(" ADD COLUMN ").append(temporaryName);
        this.appendColumnType(builder, column, true);
        builder.append(";");
        this.sqlList.add(builder.toString());
        this.sqlList.add("UPDATE " + tableFullName + " SET " + temporaryName
                + " = " + original + ";");
        this.sqlList.add("ALTER TABLE " + tableFullName + " DROP COLUMN " + original + ";");
        this.sqlList.add("ALTER TABLE " + tableFullName + " RENAME COLUMN "
                + temporaryName + " TO " + original + ";");
        if (StringUtil.isNotBlank(column.getComment())) {
            this.sqlList.add("COMMENT ON COLUMN " + tableFullName + "." + original + " IS "
                    + DBUtil.wrapData(column.getComment(), DBDialect.DB2) + ";");
        }
    }

    /**
     * Db2不能直接把普通列改成虚拟列，通过临时虚拟列替换原列。
     */
    private void convertColumnToVirtual(String tableFullName, Db2AlertTableParam param,
                                        Db2Column column) {
        if (!column.supportGenerated()) {
            throw new IllegalArgumentException(
                    "Db2 column type does not support virtual columns: " + column.getName());
        }
        String expression = StringUtil.blankToDefault(
                column.getGeneratedExpression(), "").trim();
        if (StringUtil.isBlank(expression)) {
            throw new IllegalArgumentException(
                    "Db2 virtual column expression is empty: " + column.getName());
        }
        if (column.isPrimaryKey()) {
            throw new IllegalArgumentException(
                    "Db2 primary key columns cannot be converted to virtual columns: "
                            + column.getName());
        }
        if (BooleanUtil.isTrue(column.originalAutoIncrement())) {
            throw new IllegalArgumentException(
                    "Db2 auto-increment columns cannot be converted to virtual columns: "
                            + column.getName());
        }
        String temporary = "TMP_" + Integer.toUnsignedString(
                (param.tableName() + "." + column.getName()).hashCode(), 16)
                .toUpperCase(java.util.Locale.ROOT);
        String original = DBUtil.wrap(column.getName(), DBDialect.DB2);
        String temporaryName = DBUtil.wrap(temporary, DBDialect.DB2);
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(tableFullName).append(" ADD COLUMN ").append(temporaryName);
        this.appendColumnType(builder, column, true);
        builder.append(";");
        this.sqlList.add(builder.toString());
        this.sqlList.add("ALTER TABLE " + tableFullName + " DROP COLUMN " + original + ";");
        this.sqlList.add("ALTER TABLE " + tableFullName + " RENAME COLUMN "
                + temporaryName + " TO " + original + ";");
        if (StringUtil.isNotBlank(column.getComment())) {
            this.sqlList.add("COMMENT ON COLUMN " + tableFullName + "." + original + " IS "
                    + DBUtil.wrapData(column.getComment(), DBDialect.DB2) + ";");
        }
    }

    private boolean hasDefinitionChanged(Db2Column column) {
        return column.isNameChanged()
                || column.isTypeChanged()
                || column.isSizeChanged()
                || column.isDigitsChanged()
                || column.isDefaultValueChanged()
                || column.isNullableChanged()
                || column.isAutoIncrementChanged()
                || column.isAutoIncrementTypeChanged()
                || column.isGeneratedChanged()
                || column.isGeneratedExpressionChanged();
    }

    /**
     * 维护 DB2 LUW 的 IDENTITY 自增列。
     * <p>
     * DB2 LUW 自 9.7 起支持用 ALTER TABLE ... ALTER COLUMN ... SET GENERATED 原地转换
     * IDENTITY 列，不需要 Oracle 那种“序列 + 触发器”的模拟方案，也不需要新建序列。
     */
    protected void autoIncrementHandle(Db2AlertTableParam param, Db2Column column) {
        if (!DBObjectList.isCreated(column) && !column.isAutoIncrementChanged()
                && !column.isAutoIncrementTypeChanged()) {
            return;
        }
        // 新增列的 IDENTITY 定义已写在 ADD COLUMN 语句中，无需额外处理
        if (DBObjectList.isCreated(column)) {
            return;
        }
        boolean originalIdentity = StringUtil.equalsIgnoreCase(column.getAutoIncrementTypeOriginal(), "IDENTITY");
        boolean targetIdentity = this.isIdentity(column);
        if (targetIdentity == originalIdentity) {
            return;
        }
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);
        String targetColumnName = DBUtil.wrap(column.getName(), DBDialect.DB2);
        if (targetIdentity) {
            // DB2 LUW：把已有数值列转换为 IDENTITY 列
            this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN " + targetColumnName
                    + " SET GENERATED BY DEFAULT AS IDENTITY (START WITH 1 INCREMENT BY 1);");
        } else {
            // DB2 LUW：移除 IDENTITY 属性，列本身保留
            this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN "
                    + targetColumnName + " DROP IDENTITY;");
        }
        // 原Oracle实现：通过序列+触发器模拟自增，DB2 LUW 原生 IDENTITY 不再需要
        //        String sourceColumnName = column.isNameChanged() ? column.originalName() : column.getName();
        //        String generatedSequenceName = autoIncrementObjectName(param.tableName(), sourceColumnName, "SEQ");
        //        ...
        //        this.sqlList.add("CREATE OR REPLACE TRIGGER " + ... + " FROM DUAL; END;");
    }

    /**
     * 新建序列。
     * <p>
     * DB2 LUW 使用原生 IDENTITY 列，不再需要为自增列创建序列，
     * 保留本方法仅为兼容原有的方法签名。
     */
    private void createAutoIncrementSequence(Db2AlertTableParam param, String sequenceName,
                                             String columnName, boolean created) {
        String sequenceFullName = DBUtil.wrap(param.getSchema(), sequenceName, DBDialect.DB2);
        // DB2 序列语法为 NO CACHE（Oracle 为 NOCACHE）
        if (created) {
            this.sqlList.add("CREATE SEQUENCE " + sequenceFullName
                    + " AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;");
            return;
        }
        // DB2 无法在序列定义中引用表数据，从当前最大值之后开始需要先查询再建序列，
        // 这里退化为从 1 开始，由调用方保证列值不冲突。
        this.sqlList.add("CREATE SEQUENCE " + sequenceFullName
                + " AS BIGINT START WITH 1 INCREMENT BY 1 NO CACHE;");
    }

    private void dropAutoIncrementTrigger(Db2AlertTableParam param, String triggerName) {
        this.sqlList.add("DROP TRIGGER " + DBUtil.wrap(param.getSchema(), triggerName, DBDialect.DB2) + ";");
    }

    private void dropAutoIncrementSequence(Db2AlertTableParam param, String sequenceName) {
        this.sqlList.add("DROP SEQUENCE " + DBUtil.wrap(param.getSchema(), sequenceName, DBDialect.DB2) + ";");
    }

    /**
     * 生成兼容 DB2 LUW 128 字符标识符限制的对象名称。
     */
    protected static String autoIncrementObjectName(String tableName, String columnName, String suffix) {
        String raw = tableName + "_" + columnName;
        String normalized = raw.toUpperCase().replaceAll("[^A-Z0-9_$#]", "_");
        int maxBaseLength = 128 - suffix.length() - 1;
        return normalized.substring(0, Math.min(normalized.length(), maxBaseLength)) + "_" + suffix;
    }

    /**
     * 主键处理
     *
     * @param param 表修改参数
     */
    protected void primaryKeyHandle(Db2AlertTableParam param) {
        int len;
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);

        // 删除主键
        if (param.isExistPrimaryKey()) {
            for (String primaryKey : param.getPrimaryKeys()) {
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" DROP CONSTRAINT ");
                builder.append(DBUtil.wrap(primaryKey, DBDialect.DB2));
                // DB2 LUW 的 DROP CONSTRAINT 不支持 CASCADE 选项
                builder.append(";");
                this.sqlList.add(builder.toString());
                StringUtil.clear(builder);
            }
        }

        // 新增主键
        // DB2 LUW 要求主键必须通过 ADD CONSTRAINT <约束名> PRIMARY KEY 定义
        StringUtil.clear(builder);
        builder.append("ALTER TABLE ").append(tableFullName).append(" ");
        builder.append(" ADD CONSTRAINT ").append(this.primaryKeyName(param)).append(" PRIMARY KEY (");
        len = builder.length();
        for (Db2Column column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2));
            builder.append(",");
        }
        StringUtil.deleteLast(builder, ",");
        if (len != builder.length()) {
            builder.append(");");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 构造 DB2 主键约束名称，约束名在模式内唯一。
     */
    private String primaryKeyName(Db2AlertTableParam param) {
        String name = "PK_" + param.tableName();
        name = name.toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9_$#]", "_");
        if (name.length() > 128) {
            name = name.substring(0, 128);
        }
        return name;
    }

    /**
     * 索引处理
     *
     * @param param              表修改参数
     * @param preDroppedIndexes  已为列变更提前删除的索引
     */
    protected void indexHandle(Db2AlertTableParam param, Set<String> preDroppedIndexes) {
        DBObjects<Db2Index> indexes = param.getIndexes();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);

        // 删除索引
        for (Db2Index index : indexes) {
            // 索引删除用独立DROP INDEX语句（DB2不支持 ALTER TABLE DROP INDEX）
            // DB2 的索引名属于模式对象，需要带上模式限定
            if ((DBObjectList.isDeleted(index) || DBObjectList.isChanged(index))
                    && !preDroppedIndexes.contains(this.indexKey(index.originalName()))) {
                this.addDropIndexSql(param, index.originalName());
            }
        }

        // 新增、编辑索引，以及为列变更临时删除后需要恢复的原索引
        for (Db2Index index : indexes) {
            boolean restore = preDroppedIndexes.contains(this.indexKey(index.originalName()))
                    && !DBObjectList.isDeleted(index);
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index) || restore) {
                this.addCreateIndexSql(param, index, tableFullName);
            }
        }
    }

    /**
     * 删除依赖待修改列的索引，返回已删除索引名称。
     */
    private Set<String> dropIndexesForColumnChanges(Db2AlertTableParam param) {
        Set<String> dropped = new HashSet<>();
        if (!param.hasColumns() || !param.hasIndex()) {
            return dropped;
        }
        Set<String> affectedColumns = new HashSet<>();
        for (Db2Column column : param.getColumns()) {
            boolean structuralChange = DBObjectList.isDeleted(column)
                    || (DBObjectList.isChanged(column)
                    && (column.isNameChanged()
                    || column.isTypeChanged()
                    || column.isSizeChanged()
                    || column.isDigitsChanged()
                    || column.isGeneratedChanged()
                    || column.isGeneratedExpressionChanged()));
            if (structuralChange) {
                if (StringUtil.isNotBlank(column.originalName())) {
                    affectedColumns.add(column.originalName());
                }
                if (StringUtil.isNotBlank(column.getName())) {
                    affectedColumns.add(column.getName());
                }
            }
        }
        // 基础列变更时相关虚拟列会被临时删除并重建，其索引也必须一并处理。
        for (Db2Column column : this.dependentVirtualColumns(param)) {
            affectedColumns.add(column.getName());
        }
        if (affectedColumns.isEmpty()) {
            return dropped;
        }
        for (Db2Index index : param.getIndexes()) {
            if (index.getColumns() == null) {
                continue;
            }
            boolean depends = index.getColumns().stream()
                    .anyMatch(column -> affectedColumns.stream()
                            .anyMatch(name -> StringUtil.equalsIgnoreCase(
                                    name, column.getColumnName())));
            if (depends) {
                this.addDropIndexSql(param, index.originalName());
                dropped.add(this.indexKey(index.originalName()));
            }
        }
        return dropped;
    }

    private void addDropIndexSql(Db2AlertTableParam param, String indexName) {
        if (StringUtil.isBlank(indexName)) {
            return;
        }
        this.sqlList.add("DROP INDEX "
                + DBUtil.wrap(param.getSchema(), indexName, DBDialect.DB2) + ";");
    }

    private void addCreateIndexSql(Db2AlertTableParam param, Db2Index index,
                                   String tableFullName) {
        StringBuilder builder = new StringBuilder("CREATE ");
        builder.append(Db2TableCreateSqlGenerator.indexTypePrefix(index));
        builder.append("INDEX ")
                .append(DBUtil.wrap(param.getSchema(), index.getName(), DBDialect.DB2))
                .append(" ON ").append(tableFullName)
                .append(" (");
        for (DBIndexColumn column : index.getColumns()) {
            builder.append(DBUtil.wrap(this.currentColumnName(param, column.getColumnName()),
                    DBDialect.DB2));
            builder.append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(");");
        this.sqlList.add(builder.toString());
    }

    private String currentColumnName(Db2AlertTableParam param, String indexedColumnName) {
        for (Db2Column column : param.getColumns()) {
            if (StringUtil.equalsIgnoreCase(column.originalName(), indexedColumnName)
                    || StringUtil.equalsIgnoreCase(column.getName(), indexedColumnName)) {
                return column.getName();
            }
        }
        return indexedColumnName;
    }

    private String indexKey(String indexName) {
        String name = StringUtil.blankToDefault(indexName, "").strip();
        return name.toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * 外键处理
     *
     * @param param 表修改参数
     */
    protected void foreignKeyHandle(Db2AlertTableParam param) {
        DBObjects<Db2ForeignKey> foreignKeys = param.getForeignKeys();
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);

        // 删除外键
        for (Db2ForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isDeleted(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                String fkName = foreignKey.originalName();
                // 名称为null是临时数据
                if (StringUtil.isNotBlank(fkName)) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                    builder.append(" DROP CONSTRAINT ")
                            .append(DBUtil.wrap(foreignKey.originalName(), DBDialect.DB2))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }

        // 新增外键
        for (Db2ForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isCreated(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(foreignKey.getName(), DBDialect.DB2))
                        .append(" FOREIGN KEY (");
                for (String column : foreignKey.getColumns()) {
                    builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")")
                        .append(" REFERENCES ")
                        .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), DBDialect.DB2))
                        .append(" (");
                for (String column : foreignKey.getReferencedColumns()) {
                    builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")")
                    .append(Db2TableCreateSqlGenerator.deletePolicy(foreignKey.getDeletePolicy()));
                // 拼接,
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 检查处理
     *
     * @param param 表修改参数
     */
    protected void checkHandle(Db2AlertTableParam param) {
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);
        DBObjects<Db2Check> checks = param.getChecks();

        // 删除检查
        for (Db2Check check : checks) {
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), DBDialect.DB2))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增、编辑检查
        for (Db2Check check : checks) {
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(check.getName(), DBDialect.DB2))
                        .append(" CHECK (")
                        .append(check.getClause())
                        .append(")");
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 追加列类型定义（类型、长度、默认值、NULL、IDENTITY等）
     *
     * @param builder SQL构建器
     * @param column  列
     * @param created 是否为新增列
     */
    private void appendColumnType(StringBuilder builder, Db2Column column, boolean created) {
        this.appendColumnDataType(builder, column);
        if (column.isGenerated()) {
            if (!column.supportGenerated()) {
                throw new IllegalArgumentException(
                        "Db2 column type does not support virtual columns: " + column.getName());
            }
            String expression = StringUtil.blankToDefault(
                    column.getGeneratedExpression(), "").trim();
            if (StringUtil.isBlank(expression)) {
                throw new IllegalArgumentException(
                        "Db2 virtual column expression is empty: " + column.getName());
            }
            // DB2 LUW 的生成列不用 Oracle 的 VIRTUAL 关键字
            builder.append(" GENERATED ALWAYS AS (").append(expression).append(")");
        }
        boolean isIdentity = !column.isGenerated() && this.isIdentity(column);
        if (created && isIdentity) {
            // DB2 LUW 使用 GENERATED BY DEFAULT AS IDENTITY，没有 ON NULL 子句
            builder.append(" GENERATED BY DEFAULT AS IDENTITY");
        }
        if (isIdentity) {
            // IDENTITY 列由 DB2 强制为 NOT NULL。
        } else if (column.isNullable()) {
            // 可空列在新增时显式声明，修改可空性由独立的 ALTER COLUMN 语句处理
            if (created) {
                builder.append(" NULL");
            }
        } else {
            if (created) {
                builder.append(" NOT NULL");
            }
        }
        if (!column.isGenerated() && !column.isAutoIncrement()
                && column.getDefaultValueFix() != null) {
            builder.append(" DEFAULT ").append(column.getDefaultValueFix());
        }
    }

    /**
     * 构造 DB2 新增列的语句。
     * <p>
     * DB2 LUW 只支持单列 ALTER TABLE ... ADD COLUMN，无法像 Oracle 那样用 ADD (...) 一次添加多列。
     *
     * @param tableFullName 表全名
     * @param column        列
     * @return 新增列语句
     */
    private String buildAddColumnSql(String tableFullName, Db2Column column) {
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(tableFullName).append(" ADD COLUMN ")
                .append(DBUtil.wrap(column.getName(), DBDialect.DB2));
        this.appendColumnType(builder, column, true);
        builder.append(";");
        return builder.toString();
    }

    /**
     * 构造 DB2 修改列定义的语句。
     * <p>
     * DB2 LUW 没有 ALTER TABLE ... MODIFY (...) 语法，数据类型、可空性、默认值
     * 都需要用独立的 ALTER TABLE ... ALTER COLUMN 语句分别处理。
     *
     * @param tableFullName 表全名
     * @param column        列
     */
    private void alterColumnHandle(String tableFullName, Db2Column column) {
        String columnName = DBUtil.wrap(column.getName(), DBDialect.DB2);
        // 数据类型（含长度、精度、标度）
        if (column.isTypeChanged() || column.isSizeChanged() || column.isDigitsChanged()) {
            StringBuilder builder = new StringBuilder("ALTER TABLE ")
                    .append(tableFullName).append(" ALTER COLUMN ").append(columnName)
                    .append(" SET DATA TYPE");
            this.appendColumnDataType(builder, column);
            builder.append(";");
            this.sqlList.add(builder.toString());
        }
        // 默认值
        if (!column.isGenerated() && !column.isAutoIncrement() && column.isDefaultValueChanged()) {
            if (column.getDefaultValueFix() != null) {
                this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN " + columnName
                        + " SET DEFAULT " + column.getDefaultValueFix() + ";");
            } else {
                this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN " + columnName
                        + " DROP DEFAULT;");
            }
        }
        // 可空性
        if (!column.isGenerated() && !this.isIdentity(column) && column.isNullableChanged()) {
            this.sqlList.add("ALTER TABLE " + tableFullName + " ALTER COLUMN " + columnName
                    + (column.isNullable() ? " DROP NOT NULL;" : " SET NOT NULL;"));
        }
    }

    private void appendColumnDataType(StringBuilder builder, Db2Column column) {
        builder.append(" ").append(column.getType());
        Integer size = column.getSize() != null
                ? column.getSize()
                : ShellDb2ColumnUtil.requiredSize(column.getType());
        if (column.supportSize() && size != null) {
            builder.append("(").append(size);
            if (column.supportDigits() && column.getDigits() != null) {
                builder.append(",").append(column.getDigits());
            }
            builder.append(")");
        } else if (column.supportValue() && column.getValue() != null) {
            builder.append("(").append(column.getValue()).append(")");
        }
    }

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public List<String> generate(Db2AlertTableParam param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 按数据库能力生成表修改SQL列表。
     *
     * @param param             表修改参数
     * @param identitySupported 是否支持IDENTITY
     * @return SQL列表
     */
    public List<String> generate(Db2AlertTableParam param, boolean identitySupported) {
        this.identitySupported = identitySupported;
        return this.generate(param);
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public String generateSingle(Db2AlertTableParam param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public static List<String> generateSql(Db2AlertTableParam param) {
        return new Db2TableAlertSqlGenerator().generate(param);
    }

    /**
     * 按数据库能力生成表修改SQL列表。
     *
     * @param param             表修改参数
     * @param identitySupported 是否支持IDENTITY
     * @return SQL列表
     */
    public static List<String> generateSql(Db2AlertTableParam param, boolean identitySupported) {
        return new Db2TableAlertSqlGenerator().generate(param, identitySupported);
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(Db2AlertTableParam param) {
        return new Db2TableAlertSqlGenerator().generateSingle(param);
    }

    private boolean isIdentity(Db2Column column) {
        // 表设计器可能仍带有旧版默认值 SEQUENCE_TRIGGER。DB2 LUW 支持原生
        // IDENTITY，因此自增属性统一生成可执行的 IDENTITY 变更语句。
        return this.identitySupported && column.isAutoIncrement();
    }

}
