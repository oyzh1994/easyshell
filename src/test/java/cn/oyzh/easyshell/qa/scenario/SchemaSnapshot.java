package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 结构快照：把目录回读结果归一化成可比较文本。
 *
 * <p>借鉴 schema diff 工具的「期望态 vs 实际态」思路：表编辑场景不只检查单个
 * 属性，而是在变更前取快照、变更后取快照，再在回滚/重复应用后比对整张快照，
 * 用于发现未被当前断言覆盖的附带结构漂移。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class SchemaSnapshot {

    private SchemaSnapshot() {
    }

    /**
     * 读取当前表结构快照。
     *
     * @param driver 方言驱动
     * @param table  表名
     * @return 归一化结构文本
     */
    public static String of(DbDriver driver, String table) {
        List<String> parts = new ArrayList<>();
        if (driver.supportsTableComment()) {
            parts.add("table-comment=" + text(driver.readTableComment(table)));
        }

        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        columns.sort(Comparator.comparing(column -> text(column.getName())));
        for (DBColumn column : columns) {
            StringBuilder part = new StringBuilder("column:").append(text(column.getName()))
                    .append("|type=").append(text(column.getType()));
            if (driver.supportsColumnSizeReadback()) {
                part.append("|size=").append(text(column.getSize()));
            }
            part.append("|digits=").append(text(column.getDigits()))
                    .append("|nullable=").append(column.getNullable())
                    .append("|default=").append(text(column.getDefaultValue()));
            if (driver.supportsGeneratedReadback()) {
                part.append("|generated=").append(column.isGenerated())
                        .append("|expression=").append(text(column.getGeneratedExpression()));
            }
            if (driver.supportsColumnComment()) {
                part.append("|comment=").append(text(column.getComment()));
            }
            parts.add(part.toString());
        }

        List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
        indexes.sort(Comparator.comparing(index -> text(index.getName())));
        for (DBIndex index : indexes) {
            parts.add("index:" + text(index.getName())
                    + "|unique=" + index.isUnique()
                    + "|definition=" + text(index.getDefinition()));
        }

        List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
        checks.sort(Comparator.comparing(check -> text(check.getName())));
        for (DBCheck check : checks) {
            parts.add("check:" + text(check.getName()) + "|clause=" + text(check.getClause()));
        }

        List<DBForeignKey> foreignKeys = new ArrayList<>(driver.readForeignKeys(table));
        foreignKeys.sort(Comparator.comparing(key -> text(key.getName())));
        for (DBForeignKey key : foreignKeys) {
            parts.add("fk:" + text(key.getName())
                    + "|columns=" + text(key.getColumns())
                    + "|refTable=" + text(key.getReferencedTable())
                    + "|refColumns=" + text(key.getReferencedColumns())
                    + "|deletePolicy=" + text(key.getDeletePolicy()));
        }

        List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(table));
        triggers.sort(Comparator.comparing(trigger -> text(trigger.getName())));
        for (DBTrigger trigger : triggers) {
            parts.add("trigger:" + text(trigger.getName())
                    + "|policy=" + text(trigger.getPolicy())
                    + "|definition=" + text(trigger.getDefinition()));
        }
        return String.join("\n", parts);
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
