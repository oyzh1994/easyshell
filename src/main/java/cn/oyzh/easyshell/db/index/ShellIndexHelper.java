package cn.oyzh.easyshell.db.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 索引工具类
 * <p>
 * 索引设计以“定义”的方式编辑，这里提供与方言无关的语句判定与名称解析。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellIndexHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellIndexHelper() {
    }

    /**
     * 创建索引语句匹配模式
     * <p>
     * 达梦/Oracle 的 {@code DBMS_METADATA.GET_DDL('INDEX', ...)} 返回
     * {@code CREATE OR REPLACE INDEX}，必须识别该前缀，否则克隆时名称不会被替换，
     * 执行的是原索引的原地 REPLACE：既不报错也不会产生新索引。
     */
    private static final Pattern CREATE_INDEX_PATTERN = Pattern.compile(
            "(?mis)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?"
                    + "(?:UNIQUE\\s+|BITMAP\\s+|CLUSTERED\\s+|NONCLUSTERED\\s+|CLUSTER\\s+|FULLTEXT\\s+|SPATIAL\\s+|HASH\\s+|ASCENDING\\s+|DESCENDING\\s+)*+"
                    + "INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 达梦聚集索引创建语句匹配模式。
     * <p>
     * 达梦 {@code CREATE [OR REPLACE] CLUSTER INDEX} 才真正改写表的物理聚集顺序，
     * 与 SQLServer 的 {@code CLUSTERED} 非聚集属性不同。达梦每张普通表有且仅有一个
     * 聚集索引，克隆会以新名称再建一个聚集索引，属于数据库层面的非法/破坏性操作：
     * 若列不同会直接替换掉原聚集索引，若列相同则报错。无论哪种都必须显式提示，
     * 不能让它走 {@code OR REPLACE} 原地替换的静默路径。
     */
    private static final Pattern DAMENG_CLUSTER_INDEX_PATTERN = Pattern.compile(
            "(?mis)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?(?:UNIQUE\\s+)?CLUSTER\\s+INDEX\\s+");

    /**
     * 删除索引语句匹配模式
     */
    private static final Pattern DROP_INDEX_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:DROP\\s+INDEX|ALTER\\s+TABLE\\s+\\S+\\s+DROP\\s+INDEX)\\s+");

    /**
     * ClickHouse 通过 ALTER TABLE 增加/删除数据跳过索引
     */
    private static final Pattern ALTER_ADD_INDEX_PATTERN = Pattern.compile(
            "(?is)^\\s*ALTER\\s+TABLE\\s+\\S+\\s+ADD\\s+INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 是否创建索引语句
     *
     * @param sql SQL语句
     * @return 是否创建索引语句
     */
    public static boolean isCreateIndexSql(String sql) {
        return sql != null && (CREATE_INDEX_PATTERN.matcher(sql).find()
                || ALTER_ADD_INDEX_PATTERN.matcher(sql).find());
    }

    /**
     * 是否删除索引语句
     *
     * @param sql SQL语句
     * @return 是否删除索引语句
     */
    public static boolean isDropIndexSql(String sql) {
        return sql != null && DROP_INDEX_PATTERN.matcher(sql).find();
    }

    /**
     * 修改已有索引时是否需要先删除原索引
     *
     * @param sqlList SQL列表
     * @return 是否需要在执行创建语句前删除原索引
     */
    public static boolean requiresDropBeforeCreate(Collection<String> sqlList) {
        return sqlList != null
                && sqlList.stream().anyMatch(ShellIndexHelper::isCreateIndexSql)
                && sqlList.stream().noneMatch(ShellIndexHelper::isDropIndexSql);
    }

    /**
     * 解析创建索引语句中的索引名称
     *
     * @param sql SQL语句
     * @return 索引名称，未解析到返回null
     */
    public static String parseIndexName(String sql) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = CREATE_INDEX_PATTERN.matcher(sql);
        if (!matcher.find()) {
            matcher = ALTER_ADD_INDEX_PATTERN.matcher(sql);
            if (!matcher.find()) {
                return null;
            }
        }
        String name = matcher.group(1).strip();
        // 去掉模式前缀
        int offset = name.lastIndexOf('.');
        if (offset >= 0) {
            name = name.substring(offset + 1);
        }
        // 去掉标识符的包裹符
        return name.replace("\"", "").replace("`", "")
                .replace("[", "").replace("]", "").strip();
    }

    /**
     * 移除定义末尾的语句结束符
     *
     * @param definition 定义
     * @return 定义
     */
    public static String stripTerminator(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        String result = definition.strip();
        while (result.endsWith(";")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        return result;
    }

    /**
     * 将定义中的对象名称替换为新名称，保留模式前缀与标识符包裹符
     * <p>
     * 各对象的 Helper 传入各自的创建语句模式，第 1 组需捕获对象名称。
     *
     * @param definition 定义
     * @param pattern    创建语句模式
     * @param newName    新名称
     * @return 替换后的定义
     */
    public static String replaceDefinitionName(String definition, Pattern pattern, String newName) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newName) || pattern == null) {
            return definition;
        }
        Matcher matcher = pattern.matcher(definition);
        StringBuilder result = new StringBuilder();
        int cursor = 0;
        while (matcher.find()) {
            result.append(definition, cursor, matcher.start(1));
            result.append(renameIdentifier(matcher.group(1), newName));
            cursor = matcher.end(1);
        }
        result.append(definition, cursor, definition.length());
        return result.toString();
    }

    /**
     * 生成重命名后的标识符，保留原有模式前缀与引号风格
     *
     * @param token 令牌
     * @param newName new名称
     */
    private static String renameIdentifier(String token, String newName) {
        if (StringUtil.isBlank(token)) {
            return newName;
        }
        int offset = token.lastIndexOf('.');
        String prefix = offset >= 0 ? token.substring(0, offset + 1) : "";
        String identifier = offset >= 0 ? token.substring(offset + 1) : token;
        String wrapped;
        if (identifier.length() >= 2 && identifier.startsWith("\"") && identifier.endsWith("\"")) {
            wrapped = "\"" + newName.replace("\"", "\"\"") + "\"";
        } else if (identifier.length() >= 2 && identifier.startsWith("`") && identifier.endsWith("`")) {
            wrapped = "`" + newName.replace("`", "``") + "`";
        } else if (identifier.length() >= 2 && identifier.startsWith("[") && identifier.endsWith("]")) {
            wrapped = "[" + newName.replace("]", "]]") + "]";
        } else {
            wrapped = newName;
        }
        return prefix + wrapped;
    }

    /**
     * 将索引定义中的索引名称替换为新名称
     *
     * @param definition 索引定义
     * @param newName    新索引名称
     * @return 替换后的定义
     */
    public static String renameDefinition(String definition, String newName) {
        if (StringUtil.isNotBlank(definition) && ALTER_ADD_INDEX_PATTERN.matcher(definition).find()) {
            return replaceDefinitionName(definition, ALTER_ADD_INDEX_PATTERN, newName);
        }
        return replaceDefinitionName(definition, CREATE_INDEX_PATTERN, newName);
    }

    /**
     * 是否为达梦聚集索引定义（{@code CREATE [OR REPLACE] CLUSTER INDEX}）。
     * <p>
     * 达梦每张表只允许一个聚集索引，克隆会以新名称再建一个聚集索引，可能直接替换掉
     * 原聚集索引（列不同）或被数据库拒绝（列相同）。这类索引需要在克隆前拦截并提示，
     * 而不是让它静默原地替换。
     *
     * @param definition 索引定义
     * @return 是否达梦聚集索引定义
     */
    public static boolean isDamengClusterIndexDefinition(String definition) {
        return StringUtil.isNotBlank(definition)
                && DAMENG_CLUSTER_INDEX_PATTERN.matcher(definition).find();
    }

    /**
     * 达梦聚集索引克隆的拦截提示；非达梦聚集索引返回 null。
     *
     * @param definition 索引定义
     * @param dialect    数据库方言
     * @return 拦截提示，允许克隆时返回 null
     */
    public static String damengClusterCloneMessage(String definition, DBDialect dialect) {
        if (dialect != DBDialect.DAMENG || !isDamengClusterIndexDefinition(definition)) {
            return null;
        }
        return "Dameng allows only one clustered index (CLUSTER INDEX) per table; cloning would replace the original clustered index or be rejected by the database, so cloning was cancelled";
    }

    /**
     * 生成 TDengine 索引克隆定义。
     * <p>
     * TDengine 索引建在超级表标签列上，同一标签列只允许存在一个索引；克隆无法复用原标签列，
     * 否则必须先删除原索引（导致原索引丢失）。这里保留原索引，把相同索引定义落到同一超级表
     * 中按标签列顺序找到的第一个尚未建索引的标签列上；没有空闲标签列时显式报错。
     *
     * @param index        源索引
     * @param newName      新索引名称
     * @param tableIndexes 索引列表（用于判断已建索引的标签列）
     * @param columns      超级表字段列表（用于获取标签列）
     * @return 克隆索引定义
     */
    public static String tdengineCloneDefinition(DBIndex index, String newName,
                                                 List<? extends DBIndex> tableIndexes,
                                                 List<? extends DBColumn> columns) {
        Set<String> indexedColumns = new HashSet<>();
        if (tableIndexes != null) {
            for (DBIndex item : tableIndexes) {
                if (item == null || !StringUtil.equalsIgnoreCase(item.getTableName(), index.getTableName())) {
                    continue;
                }
                collectIndexedColumns(indexedColumns, item);
            }
        }
        collectIndexedColumns(indexedColumns, index);
        if (columns != null) {
            for (DBColumn column : columns) {
                if (!(column instanceof TdengineColumn tdengineColumn) || !tdengineColumn.isTag()
                        || StringUtil.isBlank(column.getName())) {
                    continue;
                }
                if (!indexedColumns.contains(column.getName().toLowerCase(Locale.ROOT))) {
                    return TdengineDdlUtil.indexDefinition(index.getDbName(), index.getTableName(),
                            newName, column.getName());
                }
            }
        }
        throw new ShellException("TDengine allows only one index per tag column and no free tag column is available for index: "
                + index.getName());
    }

    /**
     * 收集索引已占用的列名
     *
     * @param target 已占用列集合（小写）
     * @param index  索引
     */
    private static void collectIndexedColumns(Set<String> target, DBIndex index) {
        if (index == null || index.getColumns() == null) {
            return;
        }
        for (DBIndexColumn column : index.getColumns()) {
            if (column != null && StringUtil.isNotBlank(column.getColumnName())) {
                target.add(column.getColumnName().toLowerCase(Locale.ROOT));
            }
        }
    }

    /**
     * 按方言将定义解析为可逐条执行的SQL列表
     *
     * @param definition 定义
     * @param dialect    数据库方言
     * @return SQL列表
     */
    public static List<String> parseSqlList(String definition, DBDialect dialect) {
        return DBSqlParser.getParser(definition, dialect).parseSql().stream()
                .filter(StringUtil::isNotBlank)
                .toList();
    }

    /**
     * 方言是否允许把索引方法名写成 {@code CREATE <METHOD> INDEX} 前缀。
     * <p>
     * 索引方法名来自数据字典回读或设计页下拉框，但并非每个方法都能拼成前缀：
     * 达梦只接受 {@code BITMAP/CLUSTER/SPATIAL}（BTREE/NORMAL 用默认语法，HASH 是
     * 分区/表空间概念、全文索引用 CONTEXT INDEX、函数索引用表达式列）；Oracle 只接受
     * BITMAP；DB2 只接受 CLUSTER 聚簇属性。MySQL/PostgreSQL 走 {@code USING xxx} 后缀，
     * SQLServer 走专属生成器，均不在此处拼前缀。生成 DDL 前必须按方言裁剪，否则会产出
     * {@code CREATE HASH INDEX} 这类方言不支持的语句。
     *
     * @param dialect 方言
     * @param method  方法名
     * @return 该方言是否允许作为 CREATE INDEX 方法前缀
     */
    public static boolean isIndexMethodPrefix(DBDialect dialect, String method) {
        if (dialect == null || StringUtil.isBlank(method)) {
            return false;
        }
        return switch (dialect) {
            case DAMENG -> StringUtil.equalsAnyIgnoreCase(method, "BITMAP", "CLUSTER", "SPATIAL");
            case ORACLE -> StringUtil.equalsIgnoreCase(method, "BITMAP");
            case IRIS -> StringUtil.equalsIgnoreCase(method, "BITMAP");
            case DB2 -> StringUtil.equalsAnyIgnoreCase(method, "CLUSTER", "CLUSTERED");
            default -> false;
        };
    }

    /**
     * 按方言生成索引方法前缀（含尾部空格），方言不支持或方法为空时返回空串。
     *
     * @param dialect 方言
     * @param method  方法名
     * @return 方法前缀，如 {@code BITMAP }
     */
    public static String indexMethodPrefix(DBDialect dialect, String method) {
        return isIndexMethodPrefix(dialect, method) ? method.toUpperCase(Locale.ROOT) + " " : "";
    }

    /**
     * 唯一索引是否允许保留给定的访问方法。
     * <p>
     * 索引方法与唯一性并非任意组合都能被数据库接受。真库实测的互斥关系：
     * <ul>
     *   <li>Oracle：{@code UNIQUE BITMAP INDEX} 报 ORA-00968（位图索引不能唯一）；</li>
     *   <li>达梦：{@code CREATE UNIQUE BITMAP/CLUSTER INDEX} 语法分析出错；</li>
     *   <li>PostgreSQL：HASH/GIN/GIST/BRIN/SPGIST 不支持唯一索引，仅 BTREE 可唯一；</li>
     *   <li>SQLServer：COLUMNSTORE（含 CLUSTERED/NONCLUSTERED COLUMNSTORE）不能唯一。</li>
     * </ul>
     * MySQL/MariaDB 的 {@code USING BTREE/HASH} 与 DB2 的 {@code CLUSTER} 后缀均可配唯一，
     * 不在互斥之列。设计页允许同时勾选「唯一」与任意「索引方法」，生成器必须在拼装 DDL 前
     * 按此能力降级互斥的方法前缀，避免产出方言拒绝的语句（ORA-00968 等）。</p>
     *
     * @param dialect 方言
     * @param method  方法名
     * @return 唯一索引允许该方法时返回 true
     */
    public static boolean uniqueMethodAllowed(DBDialect dialect, String method) {
        if (dialect == null || StringUtil.isBlank(method)) {
            return true;
        }
        String m = method.toUpperCase(Locale.ROOT);
        return switch (dialect) {
            case ORACLE -> !"BITMAP".equals(m);
            case IRIS -> StringUtil.equalsAnyIgnoreCase(m, "", "BTREE");
            case CRATEDB -> false;
            case DAMENG -> !StringUtil.equalsAnyIgnoreCase(m, "BITMAP", "CLUSTER");
            case POSTGRESQL -> StringUtil.equalsAnyIgnoreCase(m, "", "BTREE");
            case OPENGAUSS -> StringUtil.equalsAnyIgnoreCase(m, "", "BTREE");
            case KINGBASE -> StringUtil.equalsAnyIgnoreCase(m, "", "BTREE");
            // CockroachDB：只有默认 BTREE 访问方法支持唯一索引，其他访问方法一律降级为默认 btree
            case COCKROACHDB -> StringUtil.equalsAnyIgnoreCase(m, "", "BTREE");
            case SQLSERVER -> !m.contains("COLUMNSTORE");
            default -> true;
        };
    }

    /**
     * 给定的索引是否应输出其访问方法（唯一性与方法互斥时降级）。
     * <p>非唯一索引一律保留方法；唯一索引仅在 {@link #uniqueMethodAllowed} 判定兼容时保留。</p>
     *
     * @param dialect 方言
     * @param method  方法名
     * @param unique  是否唯一索引
     * @return 应保留方法时返回 true
     */
    public static boolean methodAllowed(DBDialect dialect, String method, boolean unique) {
        return !unique || uniqueMethodAllowed(dialect, method);
    }

    /**
     * 生成唯一索引场景下应输出的访问方法前缀（含尾部空格）。
     * <p>方法为空、方言不支持、或与唯一性互斥时返回空串，由生成器退化为默认 B-tree 唯一索引。</p>
     *
     * @param dialect 方言
     * @param method  方法名
     * @param unique  是否唯一索引
     * @return 唯一索引方法前缀
     */
    public static String uniqueMethodPrefix(DBDialect dialect, String method, boolean unique) {
        if (!methodAllowed(dialect, method, unique)) {
            return "";
        }
        return indexMethodPrefix(dialect, method);
    }

    /**
     * 达梦表设计页允许选择的索引方式。
     * <p>
     * 这里只保留当前生成器能正确落地的普通 B+ 树、位图、聚集、空间索引。HASH/FULLTEXT/
     * FUNCTION 虽然存在于通用下拉清单中，但达梦对版本、表类型、列类型有额外限制，且当前
     * 生成器无法统一产出对应 DDL；如果继续放出，用户选择后只会被静默创建成普通索引，
     * 刷新后全部回显 BTREE，属于“选了但没生效”的假支持，因此不提供给新建/编辑选择。
     * </p>
     */
    private static final List<String> DAMENG_SELECTABLE_INDEX_METHODS =
            List.of("", "BTREE", "BITMAP", "CLUSTER", "SPATIAL");

    /**
     * 获取达梦索引方式下拉项。
     *
     * @param currentMethod 当前索引已有方式，可为 null
     * @return 下拉项；已有但不可新建的方式会补入列表，保证旧索引回显真实值
     */
    public static List<String> damengIndexMethodOptions(String currentMethod) {
        if (StringUtil.isBlank(currentMethod)) {
            return DAMENG_SELECTABLE_INDEX_METHODS;
        }
        String normalized = currentMethod.trim().toUpperCase(Locale.ROOT);
        boolean exists = DAMENG_SELECTABLE_INDEX_METHODS.stream()
                .anyMatch(method -> StringUtil.equalsIgnoreCase(method, normalized));
        if (exists) {
            return DAMENG_SELECTABLE_INDEX_METHODS;
        }
        List<String> options = new ArrayList<>(DAMENG_SELECTABLE_INDEX_METHODS);
        options.add(normalized);
        return options;
    }
    /**
     * Firebird 可选索引方式：仅普通 B-tree（无方法前缀）
     */
    private static final List<String> FIREBIRD_SELECTABLE_INDEX_METHODS = List.of("");

    /**
     * 获取Firebird索引方式下拉项。
     *
     * @param currentMethod 当前索引已有方式，可为 null
     * @return 下拉项；已有但不可新建的方式会补入列表，保证旧索引回显真实值
     */
    public static List<String> firebirdIndexMethodOptions(String currentMethod) {
        if (StringUtil.isBlank(currentMethod)) {
            return FIREBIRD_SELECTABLE_INDEX_METHODS;
        }
        String normalized = currentMethod.trim().toUpperCase(Locale.ROOT);
        boolean exists = FIREBIRD_SELECTABLE_INDEX_METHODS.stream()
                .anyMatch(method -> StringUtil.equalsIgnoreCase(method, normalized));
        if (exists) {
            return FIREBIRD_SELECTABLE_INDEX_METHODS;
        }
        List<String> options = new ArrayList<>(FIREBIRD_SELECTABLE_INDEX_METHODS);
        options.add(normalized);
        return options;
    }

    /**
     * 校验Firebird索引合法性：Firebird不支持SPATIAL索引，无额外校验。
     *
     * @param index   索引
     * @param columns 表设计页当前列列表
     * @return 固定返回 null
     */
    public static String invalidFirebirdSpatialIndexMessage(DBIndex index, Collection<? extends DBColumn> columns) {
        return null;
    }

    /**
     * Oracle 表设计页允许选择的索引方式。
     * <p>
     * 当前生成器只有普通 B-tree 与位图两种可落地 DDL；通用下拉清单里的 FUNCTION
     * 虽然 Oracle 本身支持函数索引，但 Oracle 没有 {@code CREATE FUNCTION INDEX}
     * 语法，函数索引必须把列写成表达式（如 {@code UPPER(col)}）。表设计页只能从
     * 字段列表选择普通列，生成器会忽略 FUNCTION 并按普通列创建，刷新后数据字典
     * 回显 BTREE，属于“选了但没生效”的假支持。这里只保留当前可落地的选项；
     * 数据字典中真实存在的函数索引仍通过 {@code currentMethod} 补入用于回显。
     * </p>
     */
    private static final List<String> ORACLE_SELECTABLE_INDEX_METHODS =
            List.of("", "BTREE", "BITMAP");

    /**
     * 获取 Oracle 索引方式下拉项。
     *
     * @param currentMethod 当前索引已有方式，可为 null
     * @return 下拉项；已有但不可新建的方式会补入列表，保证旧索引回显真实值
     */
    public static List<String> oracleIndexMethodOptions(String currentMethod) {
        if (StringUtil.isBlank(currentMethod)) {
            return ORACLE_SELECTABLE_INDEX_METHODS;
        }
        String normalized = currentMethod.trim().toUpperCase(Locale.ROOT);
        boolean exists = ORACLE_SELECTABLE_INDEX_METHODS.stream()
                .anyMatch(method -> StringUtil.equalsIgnoreCase(method, normalized));
        if (exists) {
            return ORACLE_SELECTABLE_INDEX_METHODS;
        }
        List<String> options = new ArrayList<>(ORACLE_SELECTABLE_INDEX_METHODS);
        options.add(normalized);
        return options;
    }

    /**
     * 达梦空间类型判定。
     * <p>
     * 达梦的 {@code CREATE SPATIAL INDEX} 只能建立在空间列上（如 {@code ST_GEOMETRY}、
     * {@code ST_POINT}、{@code DMGEO.GEOMETRY} 等），普通字符/数值列会报
     * 「索引指定了无效的列」。这里按常见空间类型名归一化，供 DDL 生成前预校验。
     *
     * @param type 列类型
     * @return 是否空间类型
     */
    public static boolean isDamengSpatialType(String type) {
        if (StringUtil.isBlank(type)) {
            return false;
        }
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        int bracket = normalized.indexOf('(');
        if (bracket >= 0) {
            normalized = normalized.substring(0, bracket).trim();
        }
        int dot = normalized.lastIndexOf('.');
        if (dot >= 0) {
            normalized = normalized.substring(dot + 1).trim();
        }
        return normalized.startsWith("ST_")
                || normalized.contains("GEOMETRY")
                || StringUtil.equalsAnyIgnoreCase(normalized,
                        "POINT", "LINESTRING", "POLYGON",
                        "MULTIPOINT", "MULTILINESTRING", "MULTIPOLYGON",
                        "GEOMETRYCOLLECTION");
    }

    /**
     * 校验达梦 SPATIAL 索引的列是否为空间列。
     * <p>
     * 返回非空错误文本表示校验失败；调用方必须在生成/执行任何 {@code DROP INDEX} 之前
     * 抛错，这样才能保留旧索引。列不存在、列已删除或类型不是空间类型均视为非法。
     *
     * @param index   索引
     * @param columns 表设计页当前列列表
     * @return 错误说明，合法时返回 null
     */
    public static String invalidDamengSpatialIndexMessage(DBIndex index,
                                                          Collection<? extends DBColumn> columns) {
        if (index == null || !StringUtil.equalsIgnoreCase(index.getMethod(), "SPATIAL")) {
            return null;
        }
        if (index.getColumns() == null || index.getColumns().isEmpty()) {
            return "A Dameng SPATIAL index must specify a spatial column";
        }
        for (DBIndexColumn indexColumn : index.getColumns()) {
            if (indexColumn == null || StringUtil.isBlank(indexColumn.getColumnName())) {
                return "A Dameng SPATIAL index contains an empty column name";
            }
            DBColumn column = findColumn(columns, indexColumn.getColumnName());
            if (column == null || !isDamengSpatialType(column.getType())) {
                String columnType = column == null ? "unknown" : column.getType();
                return "A Dameng SPATIAL index can only be created on spatial columns; column "
                        + indexColumn.getColumnName() + " has type " + columnType;
            }
        }
        return null;
    }

    /**
     * 在表设计列列表中按名称查找列（忽略大小写，跳过已删除列）。
     */
    private static DBColumn findColumn(Collection<? extends DBColumn> columns, String name) {
        if (columns == null) {
            return null;
        }
        for (DBColumn column : columns) {
            if (column != null && !DBObjectList.isDeleted(column)
                    && StringUtil.equalsIgnoreCase(column.getName(), name)) {
                return column;
            }
        }
        return null;
    }
}
