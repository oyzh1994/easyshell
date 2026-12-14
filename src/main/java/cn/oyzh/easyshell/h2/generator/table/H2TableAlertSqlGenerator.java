package cn.oyzh.easyshell.h2.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.fx.db.DBSqlGenerator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * H2修改表SQL生成器
 *
 * <p>H2 支持标准 ALTER TABLE，字段与约束更新使用 ALTER 序列而非临时表重建。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2TableAlertSqlGenerator extends DBSqlGenerator {
    public H2TableAlertSqlGenerator( ) {
        super(DBDialect.H2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改表参数
     */
    private void _generate(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(
                param.getTable().originalName(), param.tableName());
        String targetTableName = param.tableName();
        String schema = StringUtil.blankToDefault(param.getTable().getSchema(), param.getTable().getDbName());
        String tableName = originalName;
        String qualifiedTable = H2GeneratorUtil.qualified(schema, tableName);
        Map<String, String> renamedColumns = renamedColumns(new ArrayList<>(param.getColumns()));
        List<String> scripts = new ArrayList<>();
        if (param.getTable().isCommentChanged()) {
            scripts.add("COMMENT ON TABLE " + qualifiedTable + " IS "
                    + H2GeneratorUtil.literal(StringUtil.blankToDefault(param.getTable().getComment(), null)));
        }
        // 选项面板的表级约束先删后加：删要在删字段前完成，加要在新字段就绪后完成。
        this.appendTableConstraintDrops(scripts, param, qualifiedTable);
        // 索引/触发器依附于字段：先删再改字段，否则 H2 不允许删除被索引引用的字段。
        // 创建放到表改名之后，避免定义里写了新表名时 ALTER 尚未执行导致 Table not found。
        this.appendIndexDrops(scripts, param, schema);
        this.appendTriggerDrops(scripts, param, schema);
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (column.isCreated()) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " ADD COLUMN " + H2TableCreateSqlGenerator.columnDefinition(column, renamedColumns));
                    if (StringUtil.isNotBlank(column.getComment())) {
                        scripts.add(H2TableCreateSqlGenerator.commentOnColumnSql(
                                schema, tableName, column.getName(), column.getComment()));
                    }
                    continue;
                }
                String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
                if (!StringUtil.equals(sourceName, column.getName())) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " ALTER COLUMN " + H2GeneratorUtil.quote(sourceName)
                            + " RENAME TO " + H2GeneratorUtil.quote(column.getName()));
                }
                appendColumnAlterScripts(scripts, schema, tableName, sourceName, column);
                if (column.isCommentChanged()) {
                    scripts.add(H2TableCreateSqlGenerator.commentOnColumnSql(
                            schema, tableName, column.getName(), column.getComment()));
                }
            }
            for (DBColumn column : param.getColumns()) {
                if (column != null && column.isDeleted()) {
                    String name = StringUtil.blankToDefault(column.originalName(), column.getName());
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " DROP COLUMN " + H2GeneratorUtil.quote(name));
                }
            }
        }
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check == null) {
                    continue;
                }
                boolean changed = check.isDeleted() || check.isChanged();
                if (!check.isCreated() && StringUtil.isNotBlank(check.originalName()) && changed) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " DROP CONSTRAINT " + H2GeneratorUtil.quote(check.originalName()));
                }
                if (!check.isDeleted() && (check.isCreated() || check.isChanged())
                        && StringUtil.isNotBlank(check.getClause())) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " ADD CONSTRAINT " + H2GeneratorUtil.quote(check.getName())
                            + " CHECK (" + H2GeneratorUtil.replaceColumnReferences(
                            check.getClause().trim(), renamedColumns) + ")");
                }
            }
        }
        if (param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey == null) {
                    continue;
                }
                boolean changed = foreignKey.isDeleted() || foreignKey.isChanged();
                if (!foreignKey.isCreated() && StringUtil.isNotBlank(foreignKey.originalName()) && changed) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " DROP CONSTRAINT " + H2GeneratorUtil.quote(foreignKey.originalName()));
                }
                if (!foreignKey.isDeleted() && (foreignKey.isCreated() || foreignKey.isChanged())
                        && !foreignKey.isInvalid()) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " ADD " + H2GeneratorUtil.replaceColumnReferences(
                            ((H2ForeignKey) foreignKey).toConstraintSql(), renamedColumns));
                }
            }
        }
        this.appendTableConstraintAdds(scripts, param, qualifiedTable);
        if (!StringUtil.equalsIgnoreCase(originalName, targetTableName)) {
            scripts.add("ALTER TABLE " + H2GeneratorUtil.qualified(schema, originalName)
                    + " RENAME TO " + H2GeneratorUtil.quote(targetTableName));
        }
        // 改名之后再建索引/触发器，统一按最终表名归一化定义并限定模式。
        this.appendIndexCreates(scripts, param, schema, targetTableName);
        this.appendTriggerCreates(scripts, param, schema, targetTableName);
        this.sqlBuilder.append(String.join(";\n", scripts));
        if (!scripts.isEmpty()) {
            this.sqlBuilder.append(';');
        }
    }

    /**
     * 收集需要先行删除的索引。H2 不允许删除被索引引用的字段，必须在字段变更前 DROP。
     */
    private static void appendIndexDrops(List<String> scripts, DBTableAlertParam<?> param, String schema) {
        if (param.getIndexes() == null) {
            return;
        }
        for (DBIndex index : param.getIndexes()) {
            if (index == null || index.isCreated() || StringUtil.isBlank(index.originalName())) {
                continue;
            }
            if (index.isDeleted() || index.isChangedDefinition()) {
                scripts.add("DROP INDEX " + H2GeneratorUtil.qualified(schema, index.originalName()));
            }
        }
    }

    /**
     * 收集需要先行删除的触发器，与索引同理。
     */
    private static void appendTriggerDrops(List<String> scripts, DBTableAlertParam<?> param, String schema) {
        if (param.getTriggers() == null) {
            return;
        }
        for (DBTrigger trigger : param.getTriggers()) {
            if (trigger == null || trigger.isCreated() || StringUtil.isBlank(trigger.originalName())) {
                continue;
            }
            if (trigger.isDeleted() || trigger.isChangedDefinition()) {
                scripts.add("DROP TRIGGER " + H2GeneratorUtil.qualified(schema, trigger.originalName()));
            }
        }
    }

    /**
     * 生成索引创建语句。定义中的表名一律以最终表名重写，避免残留旧表名/大小写不一致/未限定模式。
     */
    private static void appendIndexCreates(List<String> scripts, DBTableAlertParam<?> param,
                                           String schema, String targetTableName) {
        if (param.getIndexes() == null) {
            return;
        }
        for (DBIndex index : param.getIndexes()) {
            if (index == null || index.isDeleted() || StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            if (!index.isCreated() && !index.isChangedDefinition()) {
                continue;
            }
            String definition = H2GeneratorUtil.normalizeCreateIndex(
                    index.getDefinition(), schema, index.getName(), targetTableName);
            scripts.add(H2GeneratorUtil.stripSemicolon(definition));
        }
    }

    /**
     * 生成触发器创建语句。触发器 DDL 由属性重建，表名直接取最终表名。
     */
    private static void appendTriggerCreates(List<String> scripts, DBTableAlertParam<?> param,
                                             String schema, String targetTableName) {
        if (param.getTriggers() == null) {
            return;
        }
        for (DBTrigger trigger : param.getTriggers()) {
            if (trigger == null || trigger.isDeleted() || StringUtil.isBlank(trigger.getDefinition())) {
                continue;
            }
            if (!trigger.isCreated() && !trigger.isChangedDefinition()) {
                continue;
            }
            String definition = ((H2Trigger) trigger).normalizedDefinition(targetTableName, targetTableName);
            scripts.add(H2GeneratorUtil.stripSemicolon(
                    H2GeneratorUtil.qualifyCreateTrigger(definition, schema)));
        }
    }

    /**
     * 选项面板表级约束的原始快照与当前值。
     */
    private String[] tableConstraintStates(DBTableAlertParam<?> param) {
        if (!(param.getTable() instanceof H2Table table)) {
            return new String[]{null, null};
        }
        Object original = table.originalData().get("constraints");
        return new String[]{
                StringUtil.blankToDefault(original == null ? null : String.valueOf(original), null),
                StringUtil.blankToDefault(table.getConstraints(), null)
        };
    }

    /**
     * 删除被移除或改写的具名表级约束。
     */
    private void appendTableConstraintDrops(List<String> scripts, DBTableAlertParam<?> param,
                                            String qualifiedTable) {
        String[] states = this.tableConstraintStates(param);
        if (Objects.equals(states[0], states[1])) {
            return;
        }
        for (String name : this.constraintNames(states[0])) {
            scripts.add("ALTER TABLE " + qualifiedTable + " DROP CONSTRAINT " + H2GeneratorUtil.quote(name));
        }
    }

    /**
     * 新增界面上填写的表级约束定义。
     */
    private void appendTableConstraintAdds(List<String> scripts, DBTableAlertParam<?> param,
                                           String qualifiedTable) {
        String[] states = this.tableConstraintStates(param);
        if (Objects.equals(states[0], states[1])) {
            return;
        }
        for (String definition : this.splitDefinitions(states[1])) {
            scripts.add("ALTER TABLE " + qualifiedTable + " ADD " + definition);
        }
    }

    /**
     * 提取约束文本中的具名约束（CONSTRAINT xxx）。
     *
     * <p>H2 为 UNIQUE/PRIMARY KEY 自动生成的名字（如 CONSTRAINT_35）在 SHOW CREATE/SCRIPT
     * 中以双引号包裹，故需同时识别带引号标识符并还原引号。</p>
     */
    private Set<String> constraintNames(String definition) {
        Set<String> names = new LinkedHashSet<>();
        if (StringUtil.isBlank(definition)) {
            return names;
        }
        Matcher matcher = Pattern.compile(
                "CONSTRAINT\\s+(\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[A-Za-z_][A-Za-z0-9_]*)",
                Pattern.CASE_INSENSITIVE).matcher(definition);
        while (matcher.find()) {
            names.add(H2GeneratorUtil.unquote(matcher.group(1)));
        }
        return names;
    }

    /**
     * 按最外层逗号拆分表级约束定义，避免拆开 CHECK 表达式内部的逗号。
     */
    private List<String> splitDefinitions(String definition) {
        List<String> result = new ArrayList<>();
        if (StringUtil.isBlank(definition)) {
            return result;
        }
        int depth = 0;
        int start = 0;
        String text = definition.trim();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth = Math.max(0, depth - 1);
            } else if (c == ',' && depth == 0) {
                String part = text.substring(start, i).trim();
                if (!part.isEmpty()) {
                    result.add(part);
                }
                start = i + 1;
            }
        }
        String last = text.substring(start).trim();
        if (!last.isEmpty()) {
            result.add(last);
        }
        return result;
    }

    /**
     * 按属性生成字段级 ALTER 语句。
     *
     * @param scripts    语句集合
     * @param tableName  表名称
     * @param columnName 数据库中的字段名称
     * @param column     新字段定义
     * @param schema 参数
     */
    private static void appendColumnAlterScripts(List<String> scripts, String schema, String tableName,
                                                 String columnName, DBColumn column) {
        String table = H2GeneratorUtil.qualified(schema, tableName);
        String name = H2GeneratorUtil.quote(columnName);
        if (column.isGenerated()) {
            return;
        }
        if (column.isTypeChanged() || column.isSizeChanged() || column.isDigitsChanged()) {
            scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name
                    + " SET DATA TYPE " + H2TableCreateSqlGenerator.dataType(column));
        }
        if (column.isNullableChanged()) {
            if (!column.isNullable()) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " SET NOT NULL");
            } else if (!column.isPrimaryKey()) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " SET NULL");
            }
        }
        if (column.isDefaultValueChanged()) {
            if (StringUtil.isNotBlank(column.getDefaultValueString())) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name
                        + " SET DEFAULT " + column.getDefaultValueString().trim());
            } else {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " SET DEFAULT NULL");
            }
        }
        if (((H2Column) column).isCheckChanged()) {
            if (StringUtil.isNotBlank(((H2Column) column).getCheckName())) {
                scripts.add("ALTER TABLE " + table + " DROP CONSTRAINT "
                        + H2GeneratorUtil.quote(((H2Column) column).getCheckName()));
            }
            if (StringUtil.isNotBlank(((H2Column) column).getCheck())) {
                scripts.add("ALTER TABLE " + table + " ADD CHECK ("
                        + H2GeneratorUtil.replaceColumnReferences(
                        ((H2Column) column).getCheck().trim(),
                        Map.of(StringUtil.blankToDefault(column.originalName(), column.getName()),
                                column.getName())) + ")");
            }
        }
    }

    /**
     * 获取renamedColumns
     *
     * @param columns 参数
     * @return 结果字符串
     */
    private static Map<String, String> renamedColumns(List<DBColumn> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        if (columns == null) {
            return result;
        }
        for (DBColumn column : columns) {
            if (column == null) {
                continue;
            }
            String originalName = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (StringUtil.isNotBlank(originalName) && !StringUtil.equals(originalName, column.getName())) {
                result.put(originalName, column.getName());
            }
        }
        return result;
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public List<String> generate(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public String generateSingle(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableAlertParam<?> param) {
        return new H2TableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBTableAlertParam<?> param) {
        return new H2TableAlertSqlGenerator().generateSingle(param);
    }
}
