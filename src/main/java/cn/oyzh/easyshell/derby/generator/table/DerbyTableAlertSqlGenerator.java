package cn.oyzh.easyshell.derby.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby修改表SQL生成器
 *
 * <p>Derby 支持标准 ALTER TABLE，字段与约束更新使用 ALTER 序列而非临时表重建。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbyTableAlertSqlGenerator extends DBTableAlertSqlGenerator {
    public DerbyTableAlertSqlGenerator( ) {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(
                param.getTable().originalName(), param.tableName());
        String targetTableName = param.tableName();
        String schema = StringUtil.blankToDefault(param.getTable().getSchema(), param.getTable().getDbName());
        String tableName = originalName;
        String qualifiedTable = DerbyGeneratorUtil.qualified(schema, tableName);
        String qualifiedTarget = DerbyGeneratorUtil.qualified(schema, targetTableName);
        // Derby 的 RENAME TABLE 在表被 CHECK/触发器/入站外键引用时会失败，
        // RENAME COLUMN 在被 CHECK 引用时会失败：相关约束先删，改名后再按新表名/新列名重建。
        boolean renamedTable = !StringUtil.equalsIgnoreCase(originalName, targetTableName);
        List<DBColumn> columns = param.getColumns() == null
                ? new ArrayList<>() : new ArrayList<>(param.getColumns());
        Map<String, String> renamedColumns = renamedColumns(columns);
        Map<String, String> addedTableChecks = new LinkedHashMap<>();
        List<String> addedColumnChecks = new ArrayList<>();
        Set<String> droppedChecks = new LinkedHashSet<>();
        List<String> scripts = new ArrayList<>();
        // 选项面板的表级约束先删后加：删要在删字段前完成，加要在新字段就绪后完成。
        this.appendTableConstraintDrops(scripts, param, qualifiedTable);
        // 列级 CHECK（Derby 自动命名的单列检查）随列重命名/表改名一起处理
        for (DBColumn column : columns) {
            if (column == null || column.isCreated()) {
                continue;
            }
            DerbyColumn derbyColumn = (DerbyColumn) column;
            String checkName = derbyColumn.getCheckName();
            if (StringUtil.isBlank(checkName)) {
                // 无原约束名的列级 CHECK 变更（新增或改写）：改名后以新列名重建
                if (StringUtil.isNotBlank(derbyColumn.getCheck()) && derbyColumn.isCheckChanged()) {
                    addedColumnChecks.add(DerbyGeneratorUtil.replaceColumnReferences(
                            derbyColumn.getCheck().trim(), renamedColumns));
                }
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            boolean columnRenamed = !StringUtil.equalsIgnoreCase(sourceName, column.getName());
            boolean affected = renamedTable || columnRenamed || column.isDeleted() || derbyColumn.isCheckChanged();
            if (!affected) {
                continue;
            }
            if (droppedChecks.add(checkName.toUpperCase(Locale.ROOT))) {
                scripts.add("ALTER TABLE " + qualifiedTable + " DROP CONSTRAINT "
                        + DerbyGeneratorUtil.quote(checkName));
            }
            if (!column.isDeleted() && StringUtil.isNotBlank(derbyColumn.getCheck())) {
                String clause = DerbyGeneratorUtil.replaceColumnReferences(
                        derbyColumn.getCheck().trim(), renamedColumns);
                addedColumnChecks.add(clause);
            }
        }
        // 表级 CHECK：改名、列改名或手工修改时先删后加
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check == null) {
                    continue;
                }
                String clause = StringUtil.blankToDefault(check.getClause(), "").trim();
                String replacedClause = DerbyGeneratorUtil.replaceColumnReferences(clause, renamedColumns);
                boolean affectedByRename = renamedTable || !StringUtil.equals(clause, replacedClause);
                boolean changed = check.isDeleted() || check.isChanged();
                if (!check.isCreated() && StringUtil.isNotBlank(check.originalName())
                        && (changed || affectedByRename)) {
                    if (droppedChecks.add(check.originalName().toUpperCase(Locale.ROOT))) {
                        scripts.add("ALTER TABLE " + qualifiedTable
                                + " DROP CONSTRAINT " + DerbyGeneratorUtil.quote(check.originalName()));
                    }
                }
                if (!check.isDeleted() && StringUtil.isNotBlank(clause)
                        && (check.isCreated() || changed || affectedByRename)) {
                    String name = StringUtil.blankToDefault(check.getName(), check.originalName());
                    String definition = (StringUtil.isBlank(name) ? "" : "CONSTRAINT "
                            + DerbyGeneratorUtil.quote(name) + " ")
                            + "CHECK (" + replacedClause + ")";
                    addedTableChecks.putIfAbsent(name == null ? definition : name.toUpperCase(Locale.ROOT),
                            definition);
                }
            }
        }
        // 索引/触发器依附于字段：先删再改字段，否则 Derby 不允许删除被索引引用的字段。
        // 创建放到表改名之后，避免定义里写了新表名时 ALTER 尚未执行导致 Table not found。
        this.appendIndexDrops(scripts, param, schema);
        // 表改名或任一字段改名时，Derby 会把该表上所有触发器都视为依赖对象（即使触发器没引用被改名字段），
        // 必须先全部删除，改名后再按新表名/新列名重建
        boolean triggerRecreateAll = renamedTable || !renamedColumns.isEmpty();
        if (triggerRecreateAll) {
            if (param.getTriggers() != null) {
                for (DBTrigger trigger : param.getTriggers()) {
                    if (trigger == null || trigger.isCreated() || StringUtil.isBlank(trigger.originalName())) {
                        continue;
                    }
                    scripts.add("DROP TRIGGER " + DerbyGeneratorUtil.qualified(schema, trigger.originalName()));
                }
            }
        } else {
            this.appendTriggerDrops(scripts, param, schema);
        }
        if (param.getColumns() != null) {
            for (DBColumn column : columns) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (column.isCreated()) {
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " ADD COLUMN " + DerbyTableCreateSqlGenerator.columnDefinition(
                            column, renamedColumns, !renamedTable));
                    if (renamedTable && StringUtil.isNotBlank(((DerbyColumn) column).getCheck())) {
                        addedColumnChecks.add(DerbyGeneratorUtil.replaceColumnReferences(
                                ((DerbyColumn) column).getCheck().trim(), renamedColumns));
                    }
                    continue;
                }
                String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
                if (!StringUtil.equals(sourceName, column.getName())) {
                    scripts.add("RENAME COLUMN " + qualifiedTable + "." + DerbyGeneratorUtil.quote(sourceName)
                            + " TO " + DerbyGeneratorUtil.quote(column.getName()));
                }
                // 改名后继续 ALTER 时必须使用新列名
                appendColumnAlterScripts(scripts, schema, tableName, column.getName(), column);
            }
            for (DBColumn column : columns) {
                if (column != null && column.isDeleted()) {
                    String name = StringUtil.blankToDefault(column.originalName(), column.getName());
                    scripts.add("ALTER TABLE " + qualifiedTable
                            + " DROP COLUMN " + DerbyGeneratorUtil.quote(name));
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
                            + " DROP CONSTRAINT " + DerbyGeneratorUtil.quote(foreignKey.originalName()));
                }
            }
        }
        this.appendTableConstraintAdds(scripts, param, qualifiedTable, renamedColumns);
        if (renamedTable) {
            scripts.add("RENAME TABLE " + DerbyGeneratorUtil.qualified(schema, originalName)
                    + " TO " + DerbyGeneratorUtil.quote(targetTableName));
        }
        // 约束重建统一放在改名之后，使用最终表名
        String addTable = renamedTable ? qualifiedTarget : qualifiedTable;
        for (String clause : addedColumnChecks) {
            scripts.add("ALTER TABLE " + addTable + " ADD CHECK (" + clause + ")");
        }
        for (String definition : addedTableChecks.values()) {
            scripts.add("ALTER TABLE " + addTable + " ADD " + definition);
        }
        if (param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey == null || foreignKey.isDeleted() || foreignKey.isInvalid()) {
                    continue;
                }
                boolean changed = foreignKey.isCreated() || foreignKey.isChanged();
                if (!changed) {
                    continue;
                }
                scripts.add("ALTER TABLE " + addTable
                        + " ADD " + DerbyGeneratorUtil.replaceColumnReferences(
                        ((DerbyForeignKey) foreignKey).toConstraintSql(), renamedColumns));
            }
        }
        // 改名之后再建索引/触发器，统一按最终表名归一化定义并限定模式。
        this.appendIndexCreates(scripts, param, schema, targetTableName);
        this.appendTriggerCreates(scripts, param, schema, originalName, targetTableName,
                triggerRecreateAll, renamedColumns);
        this.sqlBuilder.append(String.join(";\n", scripts));
        if (!scripts.isEmpty()) {
            this.sqlBuilder.append(';');
        }
    }

    /**
     * 收集需要先行删除的索引。Derby 不允许删除被索引引用的字段，必须在字段变更前 DROP。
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
                scripts.add("DROP INDEX " + DerbyGeneratorUtil.qualified(schema, index.originalName()));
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
                scripts.add("DROP TRIGGER " + DerbyGeneratorUtil.qualified(schema, trigger.originalName()));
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
            String definition = DerbyGeneratorUtil.normalizeCreateIndex(
                    index.getDefinition(), schema, index.getName(), targetTableName);
            scripts.add(DerbyGeneratorUtil.stripSemicolon(definition));
        }
    }

    /**
     * 生成触发器创建语句。触发器 DDL 由属性重建，表名直接取最终表名。
     */
    private static void appendTriggerCreates(List<String> scripts, DBTableAlertParam<?> param,
                                             String schema, String originalTableName,
                                             String targetTableName, boolean recreateAll,
                                             Map<String, String> renamedColumns) {
        if (param.getTriggers() == null) {
            return;
        }
        for (DBTrigger trigger : param.getTriggers()) {
            if (trigger == null || trigger.isDeleted() || StringUtil.isBlank(trigger.getDefinition())) {
                continue;
            }
            boolean unchanged = !trigger.isCreated() && !trigger.isChangedDefinition();
            if (!recreateAll && unchanged) {
                continue;
            }
            DerbyTrigger source = (DerbyTrigger) trigger;
            // 未被改动的触发器随字段改名被动重建时，主体里引用的原列名要换成新列名
            if (unchanged && !renamedColumns.isEmpty()) {
                DerbyTrigger copy = new DerbyTrigger();
                copy.copy(source);
                copy.setDefinition(DerbyGeneratorUtil.replaceColumnReferences(
                        source.getDefinition(), renamedColumns));
                source = copy;
            }
            String definition = source.normalizedDefinition(targetTableName, targetTableName);
            // 触发器主体里可能引用被改名的原表，统一按新表名重写
            if (recreateAll && StringUtil.isNotBlank(originalTableName)) {
                definition = DerbyGeneratorUtil.replaceTableReference(definition,
                        originalTableName, targetTableName);
            }
            scripts.add(DerbyGeneratorUtil.stripSemicolon(
                    DerbyGeneratorUtil.qualifyCreateTrigger(definition, schema)));
        }
    }

    /**
     * 选项面板表级约束的原始快照与当前值。
     */
    private String[] tableConstraintStates(DBTableAlertParam<?> param) {
        if (!(param.getTable() instanceof DerbyTable table)) {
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
            scripts.add("ALTER TABLE " + qualifiedTable + " DROP CONSTRAINT " + DerbyGeneratorUtil.quote(name));
        }
    }

    /**
     * 新增界面上填写的表级约束定义。
     */
    private void appendTableConstraintAdds(List<String> scripts, DBTableAlertParam<?> param,
                                           String qualifiedTable, Map<String, String> renamedColumns) {
        String[] states = this.tableConstraintStates(param);
        if (Objects.equals(states[0], states[1])) {
            return;
        }
        for (String definition : this.splitDefinitions(states[1])) {
            scripts.add("ALTER TABLE " + qualifiedTable + " ADD "
                    + DerbyGeneratorUtil.replaceColumnReferences(definition, renamedColumns));
        }
    }

    /**
     * 提取约束文本中的具名约束（CONSTRAINT xxx）。
     *
     * <p>Derby 为 UNIQUE/PRIMARY KEY 自动生成的名字（如 CONSTRAINT_35）在 SHOW CREATE/SCRIPT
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
            names.add(DerbyGeneratorUtil.unquote(matcher.group(1)));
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
        String table = DerbyGeneratorUtil.qualified(schema, tableName);
        String name = DerbyGeneratorUtil.quote(columnName);
        if (column.isGenerated()) {
            return;
        }
        if (column.isTypeChanged() || column.isSizeChanged() || column.isDigitsChanged()) {
            scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name
                    + " SET DATA TYPE " + DerbyTableCreateSqlGenerator.dataType(column));
        }
        if (column.isNullableChanged()) {
            if (!column.isNullable()) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " SET NOT NULL");
            } else if (!column.isPrimaryKey()) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " DROP NOT NULL");
            }
        }
        if (column.isDefaultValueChanged()) {
            if (StringUtil.isNotBlank(column.getDefaultValueString())) {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name
                        + " SET DEFAULT " + column.getDefaultValueString().trim());
            } else {
                scripts.add("ALTER TABLE " + table + " ALTER COLUMN " + name + " DROP DEFAULT");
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
}
