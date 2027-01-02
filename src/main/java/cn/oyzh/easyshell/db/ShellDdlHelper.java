package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.object.DBObjectList;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.oyzh.fx.db.index.DBIndexBase;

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

    // 安全重建原语已下沉到 fx-db 的 DBClient（DdlAction / rebuildCreateFirst / rebuildDropFirst），
    // 供所有方言客户端统一继承；对象级入口见 DBClient.rebuildIndex/rebuildTrigger/rebuildType。
    // 原实现整段注释保留待清理：
    //    @FunctionalInterface
    //    public interface DdlAction { void run() throws Exception; }
    //    public static void rebuildCreateFirst(String objectDesc, DdlAction createNew,
    //                                          DdlAction dropOld, DdlAction dropNewCompensation) { ... }
    //    public static void rebuildDropFirst(String objectDesc, DdlAction dropOld,
    //                                        DdlAction createNew, DdlAction restoreOld) { ... }

    /**
     * 按「先删后建」语义重建索引。
     * <p>
     * DB2 / Oracle / 达梦禁止同一列组合上存在两个索引，因此改名时不能用默认的
     * 「先建新后删旧」顺序；必须先删除旧索引，再按新定义创建，失败时恢复旧定义。
     *
     * @param client        数据库客户端
     * @param index         原索引
     * @param newDefinition 新定义（索引名已替换为目标名称）
     */
    public static void rebuildIndexDropFirst(DBClient client, DBIndex index, String newDefinition) {
        List<String> sqlList = client.parseDdlList(newDefinition);
        if (sqlList.isEmpty()) {
            throw new DBException("Index definition not found: " + index.getName());
        }
        String desc = "Rebuild index " + index.getName();
        String oldDefinition = client.selectIndexDefinition(index);
        client.rebuildDropFirst(desc,
                () -> client.dropIndex(index),
                () -> client.executeIndexSql(index.getDbName(), index.getSchema(), sqlList),
                oldDefinition == null ? null
                        : () -> client.executeIndexSql(index.getDbName(), index.getSchema(),
                                client.parseDdlList(oldDefinition)));
    }

    /**
     * 保存前捕获本次表修改中将被删除/变更的索引旧定义，用于 DDL 隐式提交方言的失败补偿。
     * <p>
     * 达梦/Oracle 的 DDL 隐式提交，表设计页把索引的 {@code DROP INDEX} 与 {@code CREATE INDEX}
     * 拆成独立语句放进同一批次执行；一旦 CREATE 失败（例如方法/列名不被方言支持），JDBC 事务
     * 回滚对已提交的 DROP 无效，旧索引被删且新索引未建 → 索引丢失。本方法必须在批次执行
     * <b>前</b>调用，读取将被 DROP 的索引旧定义（按 originalName 定位，变更索引当前名已是新名）。
     * 读取失败不纳入补偿、也不阻断主流程。
     *
     * @param client  数据库客户端
     * @param indexes 本次表修改涉及的索引列表（含状态标记）
     * @return 索引原名 → [dbName, schema, oldDefinition] 的补偿快照
     */
    public static Map<String, String[]> captureDroppedIndexDefinitions(DBClient client,
                                                                        Collection<? extends DBIndex> indexes) {
        Map<String, String[]> backup = new java.util.LinkedHashMap<>();
        if (CollectionUtil.isEmpty(indexes)) {
            return backup;
        }
        for (DBIndex index : indexes) {
            if (index == null) {
                continue;
            }
            // 只有"被删除"或"被变更（先删后建）"的索引才可能在批次里被 DROP
            boolean dropped = DBObjectList.isDeleted(index)
                    || DBObjectList.isChanged(index);
            if (!dropped) {
                continue;
            }
            String name = StringUtil.isNotBlank(index.originalName())
                    ? index.originalName() : index.getName();
            if (StringUtil.isBlank(name)) {
                continue;
            }
            try {
                // 变更索引的 getName() 已是新名，须按原名构造探针读取仍存在于库中的旧定义
                DBIndexBase probe =
                        new DBIndexBase(index.getDialect());
                probe.setDbName(index.getDbName());
                probe.setSchema(index.getSchema());
                probe.setTableName(index.getTableName());
                probe.setName(name);
                String definition = client.selectIndexDefinition(probe);
                // 数据库侧读不到定义时，退回设计页加载时的原始定义，避免补偿快照为空。
                if (StringUtil.isBlank(definition)) {
                    definition = index.getOriginalDefinition();
                }
                if (StringUtil.isNotBlank(definition)) {
                    backup.put(name, new String[]{index.getDbName(), index.getSchema(), definition});
                }
            } catch (Exception ignored) {
                // 旧定义读取失败则不纳入补偿，不影响主流程保存
            }
        }
        return backup;
    }

    /**
     * 批次保存失败后，按快照重建被 DROP 的索引，恢复为保存前状态。
     * <p>
     * 每个恢复动作独立 try/catch：单个补偿失败以 suppressed 形式挂到原始异常上，
     * 保证其余索引仍被尽力恢复，且绝不吞掉导致保存失败的根因。
     *
     * @param client      数据库客户端
     * @param backup      {@link #captureDroppedIndexDefinitions} 捕获的快照
     * @param primaryFailure 导致保存失败的原始异常（可为 null）
     */
    public static void restoreIndexes(DBClient client, Map<String, String[]> backup, Throwable primaryFailure) {
        if (backup == null || backup.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String[]> entry : backup.entrySet()) {
            String name = entry.getKey();
            String[] snapshot = entry.getValue();
            try {
                List<String> sqlList = client.parseDdlList(snapshot[2]);
                if (!sqlList.isEmpty()) {
                    client.executeIndexSql(snapshot[0], snapshot[1], sqlList);
                }
            } catch (Exception restoreEx) {
                if (primaryFailure != null) {
                    primaryFailure.addSuppressed(restoreEx);
                }
            }
        }
    }

    /**
     * 保存前捕获本次表修改中将被删除/变更的触发器旧定义，用于 DDL 隐式提交方言的失败补偿。
     * <p>
     * MySQL/MariaDB 不支持 CREATE OR REPLACE TRIGGER，改表生成器把变更触发器拆成
     * 「DROP TRIGGER 旧 → CREATE TRIGGER 新」两条独立语句；DDL 隐式提交使 rollback 无法撤销已执行
     * 的 DROP，一旦 CREATE 失败（如定义引用不存在的表/列），旧触发器永久丢失。本方法在批次执行
     * <b>前</b>按 originalName 读取库中仍存在的旧定义快照，读取失败不纳入补偿、不阻断主流程。
     *
     * @param client   数据库客户端
     * @param triggers 本次表修改涉及的触发器列表（含状态标记）
     * @return 触发器原名 → [dbName, schema, oldDefinition] 的补偿快照
     */
    public static Map<String, String[]> captureDroppedTriggers(DBClient client,
                                                               Collection<? extends DBTrigger> triggers) {
        Map<String, String[]> backup = new java.util.LinkedHashMap<>();
        if (CollectionUtil.isEmpty(triggers)) {
            return backup;
        }
        for (DBTrigger trigger : triggers) {
            if (trigger == null) {
                continue;
            }
            boolean dropped = ShellTriggerHelper.isDropRequired(trigger);
            if (!dropped) {
                continue;
            }
            String name = StringUtil.isNotBlank(trigger.originalName())
                    ? trigger.originalName() : trigger.getName();
            if (StringUtil.isBlank(name)) {
                continue;
            }
            try {
                // 变更触发器的 getName() 已是新名，须按原名构造探针读取仍存在于库中的旧定义
                DBTriggerBase probe = new DBTriggerBase(trigger.getDialect());
                probe.setDbName(trigger.getDbName());
                probe.setSchema(trigger.getSchema());
                probe.setTableName(trigger.getTableName());
                probe.setName(name);
                String definition = client.showCreateTrigger(probe);
                if (StringUtil.isBlank(definition)) {
                    definition = trigger.getOriginalDefinition();
                }
                if (StringUtil.isNotBlank(definition)) {
                    backup.put(name, new String[]{trigger.getDbName(), trigger.getSchema(), definition});
                }
            } catch (Exception ignored) {
                // 旧定义读取失败则不纳入补偿，不影响主流程保存
            }
        }
        return backup;
    }

    /**
     * 批次保存失败后，按快照重建被 DROP 的触发器，恢复为保存前状态。
     * <p>
     * 与 {@link #restoreIndexes} 一致：每个恢复动作独立 try/catch，单个失败以 suppressed 附加，
     * 不吞掉导致保存失败的根因。
     *
     * @param client         数据库客户端
     * @param backup         {@link #captureDroppedTriggers} 捕获的快照
     * @param primaryFailure 导致保存失败的原始异常（可为 null）
     */
    public static void restoreTriggers(DBClient client, Map<String, String[]> backup, Throwable primaryFailure) {
        if (backup == null || backup.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String[]> entry : backup.entrySet()) {
            String[] snapshot = entry.getValue();
            try {
                List<String> sqlList = client.parseDdlList(snapshot[2]);
                if (!sqlList.isEmpty()) {
                    client.executeTriggerSql(snapshot[0], snapshot[1], sqlList);
                }
            } catch (Exception restoreEx) {
                if (primaryFailure != null) {
                    primaryFailure.addSuppressed(restoreEx);
                }
            }
        }
    }

    /**
     * 构造外键的 ADD CONSTRAINT 语句。
     * <p>
     * 字段与策略取自外键对象；{@code original=true} 时取原始字段快照（即保存前状态），
     * 用于 DDL 隐式提交方言的失败补偿。格式与方言改表生成器一致，保证补偿重建出的语句可被数据库接受。
     *
     * @param fk       外键
     * @param dialect  方言
     * @param original true=用原始快照重建保存前的外键，false=用当前值
     * @return ADD CONSTRAINT 语句
     */
    public static String foreignKeyAddSql(DBForeignKey fk, DBDialect dialect, boolean original) {
        // 兼容旧调用：以外键对象自身的 schema/tableName 作为表级参数。
        // 注意：部分加载路径未给外键对象填 schema/tableName，此时会生成不带 schema 限定的表名，
        // 补偿执行报「无效的表或视图名」。调用方应使用下面的带表级参数重载，与生成器保持一致。
        return foreignKeyAddSql(fk.getSchema(), fk.getTableName(), fk, dialect, original);
    }

    /**
     * 将外键动作归一化为 SQL 字面量。
     * <p>
     * OceanBase 的 information_schema.REFERENTIAL_CONSTRAINTS 会把
     * {@code SET NULL}/{@code NO ACTION} 以下划线形式（{@code SET_NULL}、
     * {@code NO_ACTION}）返回；直接拼接会产生非法 DDL。UI/缓存中也可能残留枚举式值，
     * 因此所有外键重建 SQL 统一在这里转换。
     *
     * @param action 原始动作
     * @return SQL 动作；入参为空时返回 {@code NO ACTION}
     */
    public static String normalizeForeignKeyAction(String action) {
        if (StringUtil.isBlank(action)) {
            return "NO ACTION";
        }
        return action.trim().toUpperCase(java.util.Locale.ROOT).replace('_', ' ');
    }

    /**
     * 构造外键的 ADD CONSTRAINT 语句（表级 schema/tableName 由调用方显式给出）。
     * <p>
     * 与 {@link #foreignKeyAddSql(DBForeignKey, DBDialect, boolean)} 的唯一区别是表名来源：
     * 本重载用调用方传入的表级 schema/tableName，保证补偿 SQL 与批次内正常 SQL 的表名限定
     * 完全一致（生成器用 {@code DBUtil.wrap(param.getSchema(), param.tableName(), dialect)}）。
     *
     * @param schema    表所属模式（来自 DBTableAlertParam.getSchema()）
     * @param tableName 表名（来自 DBTableAlertParam.tableName()）
     * @param fk        外键
     * @param dialect   方言
     * @param original  true=用原始快照重建保存前的外键，false=用当前值
     * @return ADD CONSTRAINT 语句
     */
    public static String foreignKeyAddSql(String schema, String tableName,
            DBForeignKey fk, DBDialect dialect, boolean original) {
        // 原始快照缺失时（部分加载路径只用 addColumn 累积字段，未建立 columns 原始快照）
        // 回退到当前值：补偿重建的是"能落地的旧定义"，字段没变时当前值即旧值。
        String name = original ? StringUtil.blankToDefault(fk.originalName(), fk.getName()) : fk.getName();
        List<String> columns = original
                ? CollectionUtil.isEmpty(fk.originalColumns()) ? fk.getColumns() : fk.originalColumns()
                : fk.getColumns();
        String refDatabase = original
                ? StringUtil.blankToDefault(fk.originalReferencedDatabase(), fk.getReferencedDatabase())
                : fk.getReferencedDatabase();
        String refTable = original
                ? StringUtil.blankToDefault(fk.originalReferencedTable(), fk.getReferencedTable())
                : fk.getReferencedTable();
        List<String> refColumns = original
                ? CollectionUtil.isEmpty(fk.originalReferencedColumns()) ? fk.getReferencedColumns() : fk.originalReferencedColumns()
                : fk.getReferencedColumns();
        String deletePolicy = original
                ? StringUtil.blankToDefault(fk.originalDeletePolicy(), fk.getDeletePolicy())
                : fk.getDeletePolicy();
        String updatePolicy = original
                ? StringUtil.blankToDefault(fk.originalUpdatePolicy(), fk.getUpdatePolicy())
                : fk.getUpdatePolicy();
        // 表名用调用方传入的表级 schema/tableName，与生成器 foreignKeyHandle 一致。
        // 不能依赖 fk.getSchema()/fk.getTableName()：部分加载路径未填这两个字段，会生成
        // 不带 schema 限定的表名，补偿时报「无效的表或视图名[xxx]」。
        String tableFullName = DBUtil.wrap(schema, tableName, dialect);
        StringBuilder builder = new StringBuilder();
        builder.append("ALTER TABLE ").append(tableFullName).append(" ")
                .append(" ADD CONSTRAINT ").append(DBUtil.wrap(name, dialect))
                .append(" FOREIGN KEY (");
        if (!CollectionUtil.isEmpty(columns)) {
            for (String column : columns) {
                builder.append(DBUtil.wrap(column, dialect)).append(",");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(") REFERENCES ")
                .append(DBUtil.wrap(refDatabase, refTable, dialect)).append(" (");
        if (!CollectionUtil.isEmpty(refColumns)) {
            for (String column : refColumns) {
                builder.append(DBUtil.wrap(column, dialect)).append(",");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(") ON DELETE ").append(normalizeForeignKeyAction(deletePolicy))
                .append(" ON UPDATE ").append(normalizeForeignKeyAction(updatePolicy));
        builder.append(";");
        return builder.toString();
    }

    /**
     * 保存前捕获本次表修改中将被删除/变更的外键旧定义，用于 DDL 隐式提交方言的失败补偿。
     * <p>
     * 达梦/Oracle 的 DDL 隐式提交，表设计页把外键的 {@code DROP CONSTRAINT} 与 {@code ADD CONSTRAINT}
     * 拆成独立语句放进同一批次执行；外键无法像检查约束那样「先建后删」（达梦同一列不允许两个外键，
     * 先 ADD 会自动移除旧约束）。一旦新 ADD 失败（例如策略 SET DEFAULT 但列无默认值），
     * JDBC 回滚对已提交的 DROP 无效，旧外键被删且新外键未建 → 外键丢失。本方法必须在批次执行
     * <b>前</b>调用，用外键对象的原始字段快照重建保存前的 ADD 语句，不依赖数据库读取。
     *
     * @param foreignKeys 本次表修改涉及的外键列表（含状态标记）
     * @param dialect     方言
     * @return 外键原名 → [dbName, schema, oldAddSql] 的补偿快照
     */
    public static Map<String, String[]> captureDroppedForeignKeys(
            Collection<? extends DBForeignKey> foreignKeys, DBDialect dialect) {
        return captureDroppedForeignKeys(foreignKeys, dialect, null, null, null);
    }

    /**
     * 保存前捕获本次表修改中将被删除/变更的外键旧定义，用于 DDL 隐式提交方言的失败补偿。
     * <p>
     * 表名必须用调用方传入的表级 {@code dbName/schema/tableName}（来自 DBTableAlertParam），
     * 与生成器 foreignKeyHandle 完全一致；外键对象自身的 schema/tableName 在部分加载路径中为空，
     * 直接拿来构造补偿 SQL 会得到不带 schema 限定的表名，执行时报「无效的表或视图名[xxx]」，
     * 导致补偿失败、外键仍然丢失。
     *
     * @param foreignKeys 本次表修改涉及的外键列表（含状态标记）
     * @param dialect     方言
     * @param dbName      表所属库（来自 DBTableAlertParam.getDbName()）
     * @param schema      表所属模式（来自 DBTableAlertParam.getSchema()）
     * @param tableName   表名（来自 DBTableAlertParam.tableName()）
     * @return 外键原名 → [dbName, schema, oldAddSql] 的补偿快照
     */
    public static Map<String, String[]> captureDroppedForeignKeys(
            Collection<? extends DBForeignKey> foreignKeys, DBDialect dialect,
            String dbName, String schema, String tableName) {
        List<DBForeignKey> droppedForeignKeys = new ArrayList<>();
        if (!CollectionUtil.isEmpty(foreignKeys)) {
            for (DBForeignKey fk : foreignKeys) {
                // 只有"被删除"或"被变更（先删后建）"的外键才可能在批次里被 DROP
                if (fk != null && (DBObjectList.isDeleted(fk) || DBObjectList.isChanged(fk))) {
                    droppedForeignKeys.add(fk);
                }
            }
        }
        return captureForeignKeys(droppedForeignKeys, dialect, dbName, schema, tableName);
    }

    /**
     * 捕获指定外键集合的原始 ADD 语句，用于批次中临时删除外键后的失败补偿。
     *
     * @param foreignKeys 可能被删除的外键集合
     * @param dialect     方言
     * @param dbName      表所属库
     * @param schema      表所属模式
     * @param tableName   表名
     * @return 外键原名 → [dbName, schema, oldAddSql] 的补偿快照
     */
    public static Map<String, String[]> captureForeignKeys(
            Collection<? extends DBForeignKey> foreignKeys, DBDialect dialect,
            String dbName, String schema, String tableName) {
        Map<String, String[]> backup = new LinkedHashMap<>();
        if (CollectionUtil.isEmpty(foreignKeys)) {
            return backup;
        }
        for (DBForeignKey fk : foreignKeys) {
            if (fk == null) {
                continue;
            }
            String name = StringUtil.isNotBlank(fk.originalName()) ? fk.originalName() : fk.getName();
            if (StringUtil.isBlank(name)) {
                continue;
            }
            try {
                // 表级 schema/tableName 为空时回退到外键对象自身字段（兼容旧调用方）
                String fkDbName = StringUtil.blankToDefault(dbName, fk.getDbName());
                String fkSchema = StringUtil.blankToDefault(schema, fk.getSchema());
                String fkTable = StringUtil.blankToDefault(tableName, fk.getTableName());
                // 变更外键的 getName() 与字段已是新值，必须用原始快照重建保存前的定义
                String oldAddSql = foreignKeyAddSql(fkSchema, fkTable, fk, dialect, true);
                backup.put(name, new String[]{fkDbName, fkSchema, oldAddSql});
            } catch (Exception ignored) {
                // 原始快照不全导致无法重建时不纳入补偿，不影响主流程保存
            }
        }
        return backup;
    }

    /**
     * 找出会阻塞索引删除/重建的未变更外键。
     * <p>
     * MySQL/OceanBase 要求外键本地列存在以其为前缀的索引；直接 DROP/CHANGE 这类索引会报
     * “used in a foreign key constraint”。外键自身已在本批次删除或变更时，生成器会先处理外键，
     * 因此这里只返回保持不变、需要为索引重建临时摘除并恢复的外键。
     *
     * @param foreignKeys 表上的外键集合
     * @param indexes     本次保存的索引集合
     * @return 需要临时删除并在索引重建后恢复的外键（按名称去重、保持顺序）
     */
    public static List<DBForeignKey> foreignKeysBlockingIndexDrops(
            Collection<? extends DBForeignKey> foreignKeys,
            Collection<? extends DBIndex> indexes) {
        Map<String, DBForeignKey> result = new LinkedHashMap<>();
        if (CollectionUtil.isEmpty(foreignKeys) || CollectionUtil.isEmpty(indexes)) {
            return List.of();
        }
        for (DBIndex index : indexes) {
            if (index == null || (!DBObjectList.isDeleted(index) && !DBObjectList.isChanged(index))) {
                continue;
            }
            List<String> indexColumns = originalIndexColumnNames(index);
            if (indexColumns.isEmpty()) {
                continue;
            }
            for (DBForeignKey fk : foreignKeys) {
                if (fk == null || DBObjectList.isDeleted(fk) || DBObjectList.isChanged(fk)
                        || DBObjectList.isCreated(fk)) {
                    continue;
                }
                if (foreignKeyMatchesIndexPrefix(fk, indexColumns)) {
                    String name = StringUtil.blankToDefault(fk.originalName(), fk.getName());
                    if (StringUtil.isNotBlank(name)) {
                        result.putIfAbsent(name, fk);
                    }
                }
            }
        }
        return new ArrayList<>(result.values());
    }

    private static List<String> originalIndexColumnNames(DBIndex index) {
        List<DBIndexColumn> columns = index.originalColumns();
        if (CollectionUtil.isEmpty(columns)) {
            columns = index.getColumns();
        }
        if (CollectionUtil.isEmpty(columns)) {
            return List.of();
        }
        List<String> names = new ArrayList<>(columns.size());
        for (DBIndexColumn column : columns) {
            if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                names.add(column.getColumnName().trim().toUpperCase(java.util.Locale.ROOT));
            }
        }
        return names;
    }

    private static boolean foreignKeyMatchesIndexPrefix(DBForeignKey fk, List<String> indexColumns) {
        List<String> fkColumns = fk.getColumns();
        if (CollectionUtil.isEmpty(fkColumns) || fkColumns.size() > indexColumns.size()) {
            return false;
        }
        for (int i = 0; i < fkColumns.size(); i++) {
            String fkColumn = fkColumns.get(i);
            if (StringUtil.isBlank(fkColumn)
                    || !fkColumn.trim().equalsIgnoreCase(indexColumns.get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 批次保存失败后，按快照重建被 DROP 的外键，恢复为保存前状态。
     * <p>
     * 每个恢复动作独立 try/catch：单个补偿失败以 suppressed 形式挂到原始异常上，
     * 保证其余外键仍被尽力恢复，且绝不吞掉导致保存失败的根因。
     *
     * @param client         数据库客户端
     * @param backup         {@link #captureDroppedForeignKeys} 捕获的快照
     * @param primaryFailure 导致保存失败的原始异常（可为 null）
     */
    public static void restoreForeignKeys(DBClient client, Map<String, String[]> backup, Throwable primaryFailure) {
        if (backup == null || backup.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String[]> entry : backup.entrySet()) {
            String[] snapshot = entry.getValue();
            try {
                List<String> sqlList = List.of(snapshot[2]);
                client.executeSqlList(snapshot[0], snapshot[1], sqlList);
            } catch (Exception restoreEx) {
                if (primaryFailure != null) {
                    primaryFailure.addSuppressed(restoreEx);
                }
            }
        }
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
                    + "(?:(?:GLOBAL|LOCAL|TEMPORARY|TEMP|UNLOGGED|EDITIONABLE|NONEDITIONABLE|FORCE|NO\\s+FORCE|UNIQUE|BITMAP)\\s+)*+"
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
     * 可补模式限定的对象语句匹配模式（前缀与名称分开捕获）
     * <p>
     * 兼容 {@code CREATE OR REPLACE/ALTER}、{@code IF NOT EXISTS}、{@code TYPE BODY}、
     * {@code GLOBAL TEMPORARY}、{@code MATERIALIZED}、{@code UNLOGGED} 等修饰关键字。
     * 刻意<b>不含</b> {@code INDEX}：索引归属由 {@code ON 表} 决定，给索引名补模式反而会改语义；
     * 也不含 {@code DATABASE/SCHEMA/USER/LOGIN/ROLE} 等非模式对象。
     */
    private static final Pattern QUALIFY_OBJECT_PATTERN = Pattern.compile(
            "(?is)^(\\s*(?:CREATE|ALTER|DROP)\\s+"
                    + "(?:OR\\s+(?:REPLACE|ALTER)\\s+)?"
                    + "(?:(?:GLOBAL|LOCAL|TEMPORARY|TEMP|UNLOGGED|MATERIALIZED|EDITIONABLE|NONEDITIONABLE"
                    + "|FORCE|NO\\s+FORCE|UNIQUE|BITMAP)\\s+)*+"
                    + "(?:TABLE|VIEW|SEQUENCE|TRIGGER|FUNCTION|PROCEDURE|TYPE|DOMAIN|CLASS|SYNONYM)\\s+"
                    + "(?:BODY\\s+)?"
                    + "(?:IF\\s+(?:NOT\\s+)?EXISTS\\s+)?)"
                    + "([^\\s(;]+)");

    /**
     * DML 写目标表匹配模式（前缀与表名分开捕获）
     * <p>
     * 只处理写目标，不处理 {@code SELECT} 的 {@code FROM/JOIN}
     * （后者需要 SQL 语法树，纯文本改写会误伤临时表、三段名与表减值）。
     */
    private static final Pattern QUALIFY_TARGET_PATTERN = Pattern.compile(
            "(?is)^(\\s*(?:INSERT\\s+INTO|DELETE\\s+FROM|TRUNCATE\\s+TABLE|MERGE(?:\\s+INTO)?"
                    + "|UPDATE(?!\\s+(?:STATISTICS|TEXT)))\\s+)([^\\s(;]+)");

    /**
     * 通用表表达式前缀匹配模式
     */
    private static final Pattern CTE_PREFIX_PATTERN = Pattern.compile("(?is)^\\s*WITH\\b");

    /**
     * 模式补全时依次尝试的匹配模式
     */
    private static final Pattern[] QUALIFY_PATTERNS = {QUALIFY_OBJECT_PATTERN, QUALIFY_TARGET_PATTERN};

    /**
     * 为单条语句补全模式限定名
     * <p>
     * 适用于 SQL Server 这类「JDBC 不支持切换会话默认模式」的方言：模式是显式入参时，
     * 只要让每条语句自带 {@code [模式].} 前缀，就能保证对象落在目标模式而不依赖会话状态。
     * 已带限定、临时表（{@code #}/{@code ##}）、表变量（{@code @}）以及非模式对象语句原样返回。
     *
     * @param sql     SQL 语句
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的语句；无需补全时原样返回
     */
    public static String qualifySchema(String sql, String schema, DBDialect dialect) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
            return sql;
        }
        // 通用表表达式以 WITH 开头时，后续 DML 的目标可能是 CTE 名称，补模式会直接破坏语句
        boolean cte = CTE_PREFIX_PATTERN.matcher(sql).find();
        for (Pattern pattern : QUALIFY_PATTERNS) {
            if (pattern == QUALIFY_TARGET_PATTERN && cte) {
                continue;
            }
            Matcher matcher = pattern.matcher(sql);
            if (!matcher.find()) {
                continue;
            }
            String name = matcher.group(2);
            if (isTemporaryName(name) || hasQualifier(name)) {
                return sql;
            }
            // DML 目标是函数调用（OPENROWSET、表值函数等）时不能补模式
            if (pattern == QUALIFY_TARGET_PATTERN
                    && matcher.end(2) < sql.length() && sql.charAt(matcher.end(2)) == '(') {
                return sql;
            }
            return sql.substring(0, matcher.start(2))
                    + DBUtil.wrap(schema, unquote(name), dialect)
                    + sql.substring(matcher.end(2));
        }
        return sql;
    }

    /**
     * 为多条语句批量补全模式限定名
     *
     * @param sqlList SQL 语句列表
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的语句列表
     */
    public static List<String> qualifySchema(List<String> sqlList, String schema, DBDialect dialect) {
        if (CollectionUtil.isEmpty(sqlList) || StringUtil.isBlank(schema)) {
            return sqlList;
        }
        List<String> result = new ArrayList<>(sqlList.size());
        for (String sql : sqlList) {
            result.add(qualifySchema(sql, schema, dialect));
        }
        return result;
    }

    /**
     * 判断语句是否以通用表表达式开头
     *
     * @param sql SQL 语句
     * @return 结果
     */
    public static boolean isCteSql(String sql) {
        return sql != null && CTE_PREFIX_PATTERN.matcher(sql).find();
    }

    /**
     * DDL 语句起始关键字
     * <p>
     * 用于识别会改变库表对象的语句，以便在查询页执行后刷新补全索引。
     */
    private static final Pattern DDL_STATEMENT_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:CREATE|ALTER|DROP|TRUNCATE|RENAME|COMMENT|GRANT|REVOKE)\\b");

    /**
     * SQL 行注释与块注释
     */
    private static final Pattern SQL_COMMENT_PATTERN = Pattern.compile("(?s)--[^\\r\\n]*|/\\*.*?\\*/");

    /**
     * 判断 SQL 是否包含会改变库表对象的 DDL 语句
     * <p>
     * 先剔除注释再按分号切分，任一条语句以 DDL 关键字开头即视为 DDL；
     * 查询页据此在 SQL 执行成功后刷新补全索引。
     *
     * @param sql SQL 语句（可包含多条）
     * @return 包含 DDL 时返回 true
     */
    public static boolean isDdl(String sql) {
        if (StringUtil.isBlank(sql)) {
            return false;
        }
        String clean = SQL_COMMENT_PATTERN.matcher(sql).replaceAll(" ");
        for (String statement : clean.split(";")) {
            if (DDL_STATEMENT_PATTERN.matcher(statement).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断标识符是否已带模式限定
     *
     * @param name 标识符
     * @return 结果
     */
    private static boolean hasQualifier(String name) {
        boolean bracket = false;
        boolean quote = false;
        boolean backtick = false;
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (ch == '[') {
                bracket = true;
            } else if (ch == ']') {
                bracket = false;
            } else if (ch == '"') {
                quote = !quote;
            } else if (ch == '`') {
                backtick = !backtick;
            } else if (ch == '.' && !bracket && !quote && !backtick) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为临时对象名称（临时表、表变量），此类名称不能补模式
     *
     * @param name 标识符
     * @return 结果
     */
    private static boolean isTemporaryName(String name) {
        return name.startsWith("#") || name.startsWith("@");
    }

    /**
     * 去掉标识符的包裹符（方括号、双引号、反引号）
     *
     * @param name 标识符
     * @return 结果
     */
    private static String unquote(String name) {
        if (name.length() >= 2) {
            char first = name.charAt(0);
            char last = name.charAt(name.length() - 1);
            if ((first == '[' && last == ']') || (first == '"' && last == '"') || (first == '`' && last == '`')) {
                return name.substring(1, name.length() - 1);
            }
        }
        return name;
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

    /**
     * 建表语句中的命名约束匹配模式（前缀与名称分开捕获）
     * <p>
     * 达梦/Oracle 的 {@code DBMS_METADATA.GET_DDL('TABLE')} 会把 CHECK 等约束
     * 连同原始名字内嵌在建表语句里。约束名在 schema 内唯一，克隆表只替换表名时，
     * 内嵌约束会撞上源表同名约束而报「数据库对象已存在」。这里按
     * {@code CONSTRAINT 名称} 定位，兼容带引号和不带引号两种写法。
     */
    private static final Pattern TABLE_CONSTRAINT_PATTERN = Pattern.compile(
            "(\\bCONSTRAINT\\s+)(\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)",
            Pattern.CASE_INSENSITIVE);

    /**
     * 为对象生成克隆名称：原名 + 克隆后缀。
     *
     * @param name       原对象名称
     * @param cloneSuffix 克隆后缀（全库统一，保证建表语句与对象列表改名一致）
     * @return 克隆名称
     */
    public static String cloneObjectName(String name, String cloneSuffix) {
        if (StringUtil.isBlank(name)) {
            return cloneSuffix;
        }
        return name + cloneSuffix;
    }

    /**
     * 方言安全的最大标识符长度。
     * <p>
     * Oracle 11g 的标识符上限是 30 字符，即使 12c+ 放宽到 128，沿用 30 仍然安全；
     * PostgreSQL 是 63，MySQL/MariaDB 常见对象名上限是 64。UI 的克隆名不能再无脑
     * 追加时间戳后缀，否则长对象名会直接 ORA-00972 / 同名截断冲突。
     *
     * @param dialect 方言
     * @return 最大标识符长度
     */
    public static int maxIdentifierLength(DBDialect dialect) {
        if (dialect == null) {
            return 128;
        }
        return switch (dialect) {
            case ORACLE -> 30;
            case POSTGRESQL, OPENGAUSS, KINGBASE, COCKROACHDB -> 63;
            case MYSQL, MARIADB, TIDB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> 64;
            case SQLSERVER, DB2, DAMENG, HIVE, TRINO -> 128;
            case FIREBIRD, QUESTDB, INFLUXDB -> 63;
            case IRIS -> 128;
            case DERBY -> 128;
            // Access/Jet 与 UCanAccess 标识符上限 64，留出历史重命名余量按 60 截断
            case ACCESS -> 60;
            case HSQLDB -> 128;
            case H2, SQLITE, DUCKDB, CLICKHOUSE, TDENGINE, CRATEDB, PHOENIX -> 255;
            default -> 128;
        };
    }

    /**
     * 生成不超过方言标识符上限的克隆名称。
     * <p>
     * 截断时保留后缀尾部并给原名前段附加短哈希，既控制长度又尽量避免不同长名
     * 被截成同一个克隆名。
     *
     * @param name        原对象名称
     * @param cloneSuffix 克隆后缀
     * @param dialect     方言
     * @return 方言安全的克隆名称
     */
    public static String cloneObjectName(String name, String cloneSuffix, DBDialect dialect) {
        return cloneObjectName(name, cloneSuffix, maxIdentifierLength(dialect));
    }

    /**
     * 生成不超过指定长度的克隆名称。
     *
     * @param name        原对象名称
     * @param cloneSuffix 克隆后缀
     * @param maxLength   最大长度
     * @return 截断后的克隆名称
     */
    public static String cloneObjectName(String name, String cloneSuffix, int maxLength) {
        if (maxLength <= 0) {
            return "";
        }
        String suffix = StringUtil.blankToDefault(cloneSuffix, "");
        String suffixPart = suffix.length() >= maxLength
                ? suffix.substring(suffix.length() - maxLength) : suffix;
        int prefixLength = maxLength - suffixPart.length();
        if (prefixLength <= 0 || StringUtil.isBlank(name)) {
            return suffixPart;
        }
        if (name.length() <= prefixLength) {
            return name + suffixPart;
        }
        String hash = Integer.toHexString(name.hashCode());
        int hashLength = Math.min(hash.length(), Math.min(6, prefixLength));
        int availablePrefixLength = prefixLength - hashLength - (hashLength > 0 ? 1 : 0);
        if (availablePrefixLength < 0) {
            availablePrefixLength = 0;
        }
        return name.substring(0, availablePrefixLength)
                + (hashLength > 0 ? "_" + hash.substring(0, hashLength) : "")
                + suffixPart;
    }

    /**
     * 重命名建表语句中已命名的约束，避免克隆表复用源表的约束名。
     * <p>
     * 后缀由调用方生成并传给本方法，保证建表语句里改过的约束名与随后
     * {@code alertTable} 里对象列表的约束名完全一致，从而可被
     * {@link #filterConstraintsAlreadyInTableSql} 正确过滤。
     *
     * @param definition  建表语句
     * @param cloneSuffix 克隆后缀
     * @param dialect     方言
     * @return 重命名约束后的建表语句
     */
    public static String renameTableConstraints(String definition, String cloneSuffix, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(cloneSuffix)) {
            return definition;
        }
        Matcher matcher = TABLE_CONSTRAINT_PATTERN.matcher(definition);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String oldName = matcher.group(2);
            String unwrappedName = oldName.startsWith("\"") && oldName.endsWith("\"")
                    ? oldName.substring(1, oldName.length() - 1)
                    : oldName;
            String replacement = matcher.group(1)
                    + DBUtil.wrap(cloneObjectName(unwrappedName, cloneSuffix), dialect);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * 过滤建表语句中已经包含的检查/外键约束。
     * <p>
     * 建表语句已内嵌的约束不能再通过 {@code ALTER TABLE ... ADD CONSTRAINT} 添加一遍，
     * 否则 Name 相同的约束会报重复。按对象当前名称匹配，调用方需保证对象列表
     * 与建表语句使用同一克隆后缀改过名。
     *
     * @param constraints 约束对象列表
     * @param tableSql    建表语句
     * @param <T>         约束类型
     * @return 仍需通过 ALTER 创建的约束列表
     */
    public static <T extends DBName> List<T> filterConstraintsAlreadyInTableSql(
            List<T> constraints, String tableSql) {
        if (CollectionUtil.isEmpty(constraints)) {
            return List.of();
        }
        if (StringUtil.isBlank(tableSql)) {
            return constraints;
        }
        List<T> result = new ArrayList<>();
        for (T constraint : constraints) {
            String constraintName = constraint.getName();
            if (StringUtil.isBlank(constraintName)) {
                result.add(constraint);
                continue;
            }
            Pattern pattern = Pattern.compile(
                    "\\bCONSTRAINT\\s+(?:\"" + Pattern.quote(constraintName) + "\"|"
                            + Pattern.quote(constraintName) + "\\b)",
                    Pattern.CASE_INSENSITIVE);
            if (!pattern.matcher(tableSql).find()) {
                result.add(constraint);
            }
        }
        return result;
    }
}
