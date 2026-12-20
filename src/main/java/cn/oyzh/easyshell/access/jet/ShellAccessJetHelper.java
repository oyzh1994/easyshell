package cn.oyzh.easyshell.access.jet;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.easyshell.exception.ShellException;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Microsoft Access Jet 文件（.accdb/.mdb）原生辅助工具。
 * <p>
 * UCanAccess 驱动不支持视图的 CREATE/ALTER/DROP，这些元数据保存在 Access 文件自身的
 * {@code MSysObjects}（Type=5）与 {@code MSysQueries} 系统表里。本类通过驱动隔离类加载器
 * 反射调用其内置的 Jackcess（shaded.io.github.spannm.jackcess）直接读写这两个系统表，
 * 将 SELECT 语句解析为 Access 保存查询行；写入完成后清空 UCanAccess 的
 * {@code DBReferenceSingleton.dbRegistry} 缓存，确保新连接重新从文件加载。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellAccessJetHelper {

    private static final String MSYS_OBJECTS = "MSysObjects";
    private static final String MSYS_QUERIES = "MSysQueries";
    private static final String DATABASE_BUILDER = "shaded.io.github.spannm.jackcess.DatabaseBuilder";
    private static final String TABLE_DESCRIPTION_PROP = "Description";
    private static final Pattern SELECT_PATTERN = Pattern.compile("(?is)^SELECT\\s+(.*?)\\s+FROM\\s+(.*)$");
    private static final Pattern ALIAS_PATTERN = Pattern.compile("(?is)^(.+)\\s+AS\\s+([^\\s]+)$");
    private static final Pattern CREATE_VIEW_PATTERN = Pattern.compile("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?VIEW\\s+[^\\s]+\\s+AS\\s+(.*)$");

    private ShellAccessJetHelper() {
    }

    /**
     * 视图条目
     *
     * @param name       视图名称
     * @param definition 视图定义（SELECT 语句，不含结尾分号）
     */
    public record ViewEntry(String name, String definition) {
    }

    /**
     * 获取连接所属驱动的类加载器
     * <p>
     * fx-db 的连接是代理对象，真实连接由驱动隔离加载器创建；该加载器同时可见
     * UCanAccess 与其内嵌的 Jackcess，且持有同一份 DBReferenceSingleton 缓存。
     *
     * @param connection JDBC 连接
     * @return 类加载器
     */
    public static ClassLoader driverClassLoader(java.sql.Connection connection) {
        if (connection == null) {
            return null;
        }
        try {
            if (Proxy.isProxyClass(connection.getClass())) {
                InvocationHandler handler = Proxy.getInvocationHandler(connection);
                for (Field field : handler.getClass().getDeclaredFields()) {
                    if (java.sql.Connection.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        Object real = field.get(handler);
                        if (real != null) {
                            return real.getClass().getClassLoader();
                        }
                    }
                }
            }
            return connection.getClass().getClassLoader();
        } catch (Throwable ex) {
            JulLog.debug("Resolve driver classloader failed: {}", ex.getMessage());
            return connection.getClass().getClassLoader();
        }
    }

    /**
     * 读取文件中的视图列表
     *
     * @param path   文件路径
     * @param loader 驱动类加载器
     * @return 视图列表
     */
    public static List<ViewEntry> readViews(Path path, ClassLoader loader) {
        List<ViewEntry> entries = new ArrayList<>();
        Object database = null;
        try {
            database = openDatabase(loader, path, true);
            Object queries = invoke(database, "getQueries");
            if (queries instanceof Iterable<?> iterable) {
                for (Object query : iterable) {
                    if (query == null) {
                        continue;
                    }
                    try {
                        Object hidden = invoke(query, "isHidden");
                        if (Boolean.TRUE.equals(hidden)) {
                            continue;
                        }
                        Object type = invoke(query, "getType");
                        if (type != null && !"SELECT".equalsIgnoreCase(String.valueOf(type))) {
                            continue;
                        }
                        String name = (String) invoke(query, "getName");
                        if (StringUtil.isBlank(name)) {
                            continue;
                        }
                        String sql;
                        try {
                            sql = (String) invoke(query, "toSQLString");
                        } catch (Throwable ex) {
                            continue;
                        }
                        if (StringUtil.isNotBlank(sql)) {
                            entries.add(new ViewEntry(name, AccessDdlUtil.stripSemicolon(sql)));
                        }
                    } catch (Throwable ex) {
                        JulLog.debug("Skip Access query entry: {}", ex.getMessage());
                    }
                }
            }
        } catch (Throwable ex) {
            throw new ShellException("Read Access views failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
        return entries;
    }

    /**
     * 查询原始行快照
     * <p>
     * 保存 MSysObjects 查询行与对应 MSysQueries 行的原始列值，用于临时摘除依赖查询
     * 后原样恢复，避免重新解析 SQL 造成定义细节丢失。
     *
     * @param objectRow  MSysObjects 查询行
     * @param queryRows  MSysQueries 行列表
     */
    public record QuerySnapshot(Map<String, Object> objectRow, List<Map<String, Object>> queryRows) {
    }

    /**
     * 列出依赖指定表的查询名称（含依赖这些查询的其他查询）
     * <p>
     * 仅基于只读读取到的 SELECT 查询定义做名称引用判断，返回按依赖层级从底向上的顺序
     * （直接引用表的查询在前，引用这些查询的视图在后）。
     *
     * @param views     全部 SELECT 查询
     * @param tableName 表名称
     * @return 依赖该表的查询名称列表
     */
    public static List<String> dependentViewNames(List<ViewEntry> views, String tableName) {
        if (views == null || views.isEmpty() || StringUtil.isBlank(tableName)) {
            return List.of();
        }
        Set<String> targets = new HashSet<>();
        targets.add(tableName.toLowerCase(Locale.ROOT));
        List<String> result = new ArrayList<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ViewEntry view : views) {
                if (view == null || StringUtil.isBlank(view.name()) || StringUtil.isBlank(view.definition())) {
                    continue;
                }
                if (containsIgnoreCase(result, view.name())) {
                    continue;
                }
                if (referencesAny(view.definition(), targets)) {
                    result.add(view.name());
                    targets.add(view.name().toLowerCase(Locale.ROOT));
                    changed = true;
                }
            }
        }
        return result;
    }

    private static boolean containsIgnoreCase(Collection<String> values, String target) {
        for (String value : values) {
            if (StringUtil.equalsIgnoreCase(value, target)) {
                return true;
            }
        }
        return false;
    }

    private static boolean referencesAny(String definition, Collection<String> names) {
        for (String name : names) {
            if (StringUtil.isBlank(name)) {
                continue;
            }
            String quoted = Pattern.quote(name);
            if (Pattern.compile("(?i)(?<![A-Za-z0-9_$])" + quoted + "(?![A-Za-z0-9_$])")
                    .matcher(definition).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 临时摘除指定查询并返回原始行快照
     *
     * @param path   文件路径
     * @param loader 驱动类加载器
     * @param names  查询名称
     * @return 原始行快照
     */
    public static List<QuerySnapshot> detachQueries(Path path, ClassLoader loader, Collection<String> names) {
        List<QuerySnapshot> snapshots = new ArrayList<>();
        if (names == null || names.isEmpty()) {
            return snapshots;
        }
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object queries = systemTable(database, MSYS_QUERIES);
            List<Object> matchedRows = new ArrayList<>();
            for (String name : names) {
                if (StringUtil.isBlank(name)) {
                    continue;
                }
                Object row = findQueryRow(objects, name);
                if (row == null) {
                    continue;
                }
                Object idValue = mapValue(row, "Id");
                if (!(idValue instanceof Number number)) {
                    continue;
                }
                int id = number.intValue();
                List<Map<String, Object>> queryRows = new ArrayList<>();
                for (Object queryRow : rows(queries)) {
                    Object objectId = mapValue(queryRow, "ObjectId");
                    if (objectId instanceof Number value && value.intValue() == id) {
                        queryRows.add(copyRow(queryRow));
                    }
                }
                snapshots.add(new QuerySnapshot(copyRow(row), queryRows));
                matchedRows.add(row);
            }
            for (Object row : matchedRows) {
                Object idValue = mapValue(row, "Id");
                if (idValue instanceof Number number) {
                    deleteQueryRows(queries, number.intValue());
                }
                deleteRow(objects, row);
            }
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Detach Access views failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
        return snapshots;
    }

    /**
     * 按原始行快照恢复查询
     *
     * @param path      文件路径
     * @param loader    驱动类加载器
     * @param snapshots 原始行快照
     */
    public static void attachQueries(Path path, ClassLoader loader, List<QuerySnapshot> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object queries = systemTable(database, MSYS_QUERIES);
            for (QuerySnapshot snapshot : snapshots) {
                if (snapshot == null || snapshot.objectRow() == null) {
                    continue;
                }
                Object idValue = snapshot.objectRow().get("Id");
                if (!(idValue instanceof Number number)) {
                    continue;
                }
                int id = number.intValue();
                // 恢复时沿用原 Id，保证 MSysQueries.ObjectId 等内部引用不变
                if (findQueryRow(objects, String.valueOf(snapshot.objectRow().get("Name"))) != null) {
                    continue;
                }
                addRow(objects, new HashMap<>(snapshot.objectRow()));
                if (snapshot.queryRows() != null) {
                    insertQueryRows(queries, id, snapshot.queryRows(), null);
                }
            }
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Attach Access views failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    private static Map<String, Object> copyRow(Object row) {
        Map<String, Object> copy = new LinkedHashMap<>();
        if (row instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    copy.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
        }
        return copy;
    }

    /**
     * 读取表的说明属性
     * <p>
     * UCanAccess 不读取也不写回 Access 表属性 Description，这里直接通过 Jackcess
     * 读取 Jet 表属性；只读打开，可与当前连接并存。
     *
     * @param path       文件路径
     * @param loader     驱动类加载器
     * @param tableNames 表名称集合
     * @return 表名称到说明的映射（无说明的表不在结果中）
     */
    public static Map<String, String> readTableDescriptions(Path path, ClassLoader loader,
                                                            Collection<String> tableNames) {
        Map<String, String> result = new LinkedHashMap<>();
        if (loader == null || path == null || tableNames == null || tableNames.isEmpty()) {
            return result;
        }
        Object database = null;
        try {
            database = openDatabase(loader, path, true);
            for (String tableName : tableNames) {
                if (StringUtil.isBlank(tableName)) {
                    continue;
                }
                try {
                    Object table = invoke(database, "getTable", tableName);
                    Object properties = invoke(table, "getProperties");
                    Object value = invoke(properties, "getValue", TABLE_DESCRIPTION_PROP);
                    if (value != null && StringUtil.isNotBlank(String.valueOf(value))) {
                        result.put(tableName, String.valueOf(value));
                    }
                } catch (Throwable ex) {
                    JulLog.debug("Read Access table description failed: table={}, {}", tableName, ex.getMessage());
                }
            }
        } catch (Throwable ex) {
            JulLog.debug("Read Access table descriptions failed: {}", ex.getMessage());
        } finally {
            closeDatabase(database);
        }
        return result;
    }

    /**
     * 写入表的说明属性
     * <p>
     * 说明为空时移除 Description 属性；仅操作 Description（MEMO 类型）属性，
     * 实测 ValidationRule 等 DDL 类型属性会导致 UCanAccess 后续写行报 FIXME，不能触碰。
     *
     * @param path        文件路径
     * @param loader      驱动类加载器
     * @param tableName   表名称
     * @param description 表说明（为空表示清除）
     */
    public static void writeTableDescription(Path path, ClassLoader loader, String tableName,
                                             String description) {
        AccessDdlUtil.requireName(tableName);
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object table = invoke(database, "getTable", tableName);
            Object properties = invoke(table, "getProperties");
            if (StringUtil.isBlank(description)) {
                try {
                    invoke(properties, "remove", TABLE_DESCRIPTION_PROP);
                } catch (Throwable ignored) {
                    // 属性不存在时忽略
                }
            } else {
                invoke(properties, "put", TABLE_DESCRIPTION_PROP, description.trim());
            }
            invoke(properties, "save");
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Write Access table description failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 移除表自身持有的关系记录（外键指向其他表）
     * <p>
     * UCanAccess 删除带外键的表后，Jet 的 MSysRelationships 行可能不会被清理；随后删除被引用表
     * 会因悬空关系报 {@code Reference to missing table}。删除表前先移除该表作为从表的
     * 关系行，表本身即将删除，不影响其他表的外键约束。
     *
     * @param path       文件路径
     * @param loader     驱动类加载器
     * @param tableNames 待删除的表名集合
     * @return 移除的关系行数量
     */
    public static int detachTableRelationships(Path path, ClassLoader loader, Collection<String> tableNames) {
        if (tableNames == null || tableNames.isEmpty()) {
            return 0;
        }
        Set<String> targets = new HashSet<>();
        for (String tableName : tableNames) {
            if (StringUtil.isNotBlank(tableName)) {
                targets.add(tableName.toLowerCase(Locale.ROOT));
            }
        }
        if (targets.isEmpty()) {
            return 0;
        }
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object relationships = systemTable(database, "MSysRelationships");
            List<Object> matched = new ArrayList<>();
            for (Object row : rows(relationships)) {
                Object object = mapValue(row, "szObject");
                if (object != null && targets.contains(String.valueOf(object).toLowerCase(Locale.ROOT))) {
                    matched.add(row);
                }
            }
            for (Object row : matched) {
                deleteRow(relationships, row);
            }
            if (!matched.isEmpty()) {
                flush(database);
            }
            return matched.size();
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Detach Access table relationships failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 创建视图
     *
     * @param path       文件路径
     * @param loader     驱动类加载器
     * @param name       视图名称
     * @param definition 视图定义
     */
    public static void createView(Path path, ClassLoader loader, String name, String definition) {
        AccessDdlUtil.requireName(name);
        String select = normalizeSelect(definition);
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object queries = systemTable(database, MSYS_QUERIES);
            if (findQueryRow(objects, name) != null) {
                throw new ShellException("Access view already exists: " + name);
            }
            int id = nextObjectId(objects);
            Map<String, Object> objectRow = new HashMap<>();
            objectRow.put("Id", id);
            objectRow.put("ParentId", 0);
            objectRow.put("Name", name);
            objectRow.put("Type", (short) 5);
            objectRow.put("DateCreate", LocalDateTime.now());
            objectRow.put("DateUpdate", LocalDateTime.now());
            objectRow.put("Flags", 0);
            addRow(objects, objectRow);
            insertQueryRows(queries, id, parseSelectRows(id, select), null);
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Create Access view failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 修改视图（可同时改名）
     *
     * @param path       文件路径
     * @param loader     驱动类加载器
     * @param oldName    原视图名称
     * @param newName    新视图名称（为空或相同表示不改名）
     * @param definition 新视图定义
     */
    public static void alertView(Path path, ClassLoader loader, String oldName, String newName,
                                 String definition) {
        AccessDdlUtil.requireName(oldName);
        String select = normalizeSelect(definition);
        String targetName = StringUtil.isBlank(newName) ? oldName : newName.trim();
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object queries = systemTable(database, MSYS_QUERIES);
            Object row = findQueryRow(objects, oldName);
            if (row == null) {
                throw new ShellException("Access view does not exist: " + oldName);
            }
            if (!StringUtil.equalsIgnoreCase(oldName, targetName) && findQueryRow(objects, targetName) != null) {
                throw new ShellException("Access view already exists: " + targetName);
            }
            int id = ((Number) mapValue(row, "Id")).intValue();
            deleteQueryRows(queries, id);
            if (row instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) row;
                map.put("Name", targetName);
                map.put("DateUpdate", LocalDateTime.now());
            }
            updateRow(objects, row);
            insertQueryRows(queries, id, parseSelectRows(id, select), null);
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Alert Access view failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 重命名视图
     *
     * @param path    文件路径
     * @param loader  驱动类加载器
     * @param oldName 原视图名称
     * @param newName 新视图名称
     */
    public static void renameView(Path path, ClassLoader loader, String oldName, String newName) {
        AccessDdlUtil.requireName(oldName);
        AccessDdlUtil.requireName(newName);
        if (StringUtil.equals(oldName, newName)) {
            return;
        }
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object row = findQueryRow(objects, oldName);
            if (row == null) {
                throw new ShellException("Access view does not exist: " + oldName);
            }
            if (findQueryRow(objects, newName) != null) {
                throw new ShellException("Access view already exists: " + newName);
            }
            if (row instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> map = (Map<String, Object>) row;
                map.put("Name", newName);
                map.put("DateUpdate", LocalDateTime.now());
            }
            updateRow(objects, row);
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Rename Access view failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 删除视图
     *
     * @param path   文件路径
     * @param loader 驱动类加载器
     * @param name   视图名称
     */
    public static void dropView(Path path, ClassLoader loader, String name) {
        AccessDdlUtil.requireName(name);
        Object database = null;
        try {
            database = openDatabase(loader, path, false);
            Object objects = systemTable(database, MSYS_OBJECTS);
            Object queries = systemTable(database, MSYS_QUERIES);
            Object row = findQueryRow(objects, name);
            if (row == null) {
                throw new ShellException("Access view does not exist: " + name);
            }
            int id = ((Number) mapValue(row, "Id")).intValue();
            deleteQueryRows(queries, id);
            deleteRow(objects, row);
            flush(database);
        } catch (ShellException ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new ShellException("Drop Access view failed: " + ex.getMessage(), ex);
        } finally {
            closeDatabase(database);
        }
    }

    /**
     * 清理 UCanAccess 的 DBReference 缓存条目
     * <p>
     * Jackcess 直接改写文件后，UCanAccess 内存中的旧 HSQLDB 镜像与 DBReference 仍会生效；
     * 必须按文件绝对路径移除缓存项，下一次建立连接时才会重新从文件加载新的查询元数据。
     *
     * @param loader 驱动类加载器
     * @param path   文件路径
     */
    @SuppressWarnings("unchecked")
    public static void invalidateRegistry(ClassLoader loader, Path path) {
        if (loader == null || path == null) {
            return;
        }
        try {
            Class<?> type = loader.loadClass("net.ucanaccess.jdbc.DBReferenceSingleton");
            Object singleton = method(type, "getInstance", 0).invoke(null);
            Field field = type.getDeclaredField("dbRegistry");
            field.setAccessible(true);
            Object registry = field.get(singleton);
            if (!(registry instanceof Map<?, ?> map)) {
                return;
            }
            // 5.4.0 起 registry 键为 File.getCanonicalPath()，macOS 临时目录存在
            // /var -> /private/var 符号链接，必须同样按规范路径比较才能命中
            String target = canonicalKey(path.toFile());
            List<Object> matched = new ArrayList<>();
            for (Object key : new ArrayList<>(map.keySet())) {
                if (key != null && canonicalKey(new java.io.File(String.valueOf(key)))
                        .equalsIgnoreCase(target)) {
                    matched.add(key);
                }
            }
            for (Object key : matched) {
                ((Map<Object, Object>) map).remove(key);
            }
        } catch (Throwable ex) {
            JulLog.debug("Invalidate UCanAccess registry failed: {}", ex.getMessage());
        }
    }

    private static String canonicalKey(java.io.File file) {
        try {
            return normalizeKey(file.getCanonicalPath());
        } catch (Exception ex) {
            return normalizeKey(file.toPath().toAbsolutePath().normalize().toString());
        }
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.replace('\\', '/').replaceAll("/+$", "");
    }

    // ===== Jackcess 反射操作 =====

    private static Object openDatabase(ClassLoader loader, Path path, boolean readOnly) throws Exception {
        ClassLoader cl = loader == null ? Thread.currentThread().getContextClassLoader() : loader;
        Class<?> builderClass = Class.forName(DATABASE_BUILDER, true, cl);
        Object builder = builderClass.getConstructor(Path.class).newInstance(path);
        if (readOnly) {
            try {
                Object result = method(builderClass, "withReadOnly", 1).invoke(builder, true);
                if (result != null) {
                    builder = result;
                }
            } catch (Throwable ignored) {
                // 旧版 Jackcess 无 withReadOnly 时退回默认打开
            }
        }
        return method(builder.getClass(), "open", 0).invoke(builder);
    }

    private static Object systemTable(Object database, String name) throws Exception {
        Object table = invoke(database, "getSystemTable", name);
        if (table == null) {
            throw new ShellException("Access system table not found: " + name);
        }
        return table;
    }

    private static Iterable<?> rows(Object table) throws Exception {
        Object iterator = method(table.getClass(), "iterator", 0).invoke(table);
        List<Object> list = new ArrayList<>();
        if (iterator instanceof java.util.Iterator<?> it) {
            while (it.hasNext()) {
                list.add(it.next());
            }
        }
        return list;
    }

    private static Object findQueryRow(Object objects, String name) throws Exception {
        for (Object row : rows(objects)) {
            Object type = mapValue(row, "Type");
            if (!(type instanceof Number number) || number.shortValue() != 5) {
                continue;
            }
            Object rowName = mapValue(row, "Name");
            if (rowName != null && StringUtil.equalsIgnoreCase(String.valueOf(rowName), name)) {
                return row;
            }
        }
        return null;
    }

    private static int nextObjectId(Object objects) throws Exception {
        int maxId = 0;
        for (Object row : rows(objects)) {
            Object id = mapValue(row, "Id");
            if (id instanceof Number number && number.intValue() > maxId && number.intValue() < 100000) {
                maxId = number.intValue();
            }
        }
        return maxId + 1;
    }

    private static Object mapValue(Object row, String key) {
        if (row instanceof Map<?, ?> map) {
            return map.get(key);
        }
        return null;
    }

    private static void addRow(Object table, Map<String, Object> row) throws Exception {
        method(table.getClass(), "addRowFromMap", 1).invoke(table, row);
    }

    private static void updateRow(Object table, Object row) throws Exception {
        methodForArg(table.getClass(), "updateRow", row).invoke(table, row);
    }

    private static void deleteRow(Object table, Object row) throws Exception {
        methodForArg(table.getClass(), "deleteRow", row).invoke(table, row);
    }

    /**
     * 按实参类型选择单参数方法，避开重载/桥接方法造成的 argument type mismatch。
     */
    private static Method methodForArg(Class<?> type, String name, Object arg) throws Exception {
        if (arg != null) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 1
                        && method.getParameterTypes()[0].isInstance(arg)) {
                    method.setAccessible(true);
                    return method;
                }
            }
            for (Class<?> current = type; current != null; current = current.getSuperclass()) {
                for (Method method : current.getDeclaredMethods()) {
                    if (method.getName().equals(name) && method.getParameterCount() == 1
                            && method.getParameterTypes()[0].isInstance(arg)) {
                        method.setAccessible(true);
                        return method;
                    }
                }
            }
        }
        return method(type, name, 1);
    }

    private static void deleteQueryRows(Object queries, int objectId) throws Exception {
        List<Object> matched = new ArrayList<>();
        for (Object row : rows(queries)) {
            Object value = mapValue(row, "ObjectId");
            if (value instanceof Number number && number.intValue() == objectId) {
                matched.add(row);
            }
        }
        for (Object row : matched) {
            deleteRow(queries, row);
        }
    }

    private static void insertQueryRows(Object queries, int objectId, List<Map<String, Object>> rows,
                                        Object ignored) throws Exception {
        for (Map<String, Object> row : rows) {
            Map<String, Object> values = new HashMap<>(row);
            values.put("ObjectId", objectId);
            addRow(queries, values);
        }
    }

    private static void flush(Object database) throws Exception {
        invoke(database, "flush");
    }

    private static void closeDatabase(Object database) {
        if (database != null) {
            try {
                method(database.getClass(), "close", 0).invoke(database);
            } catch (Throwable ignored) {
            }
        }
    }

    private static Object invoke(Object target, String name, Object... args) throws Exception {
        Method method = methodForArgs(target.getClass(), name, args);
        return method.invoke(target, args);
    }

    /**
     * 按名称与参数类型选择重载方法，避免仅按参数个数误选同参数个数的重载
     * （如 Jackcess {@code getTable(String)} 与 {@code getTable(int)}）。
     */
    private static Method methodForArgs(Class<?> type, String name, Object[] args) throws NoSuchMethodException {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args.length
                    && argsMatch(method.getParameterTypes(), args)) {
                method.setAccessible(true);
                return method;
            }
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == args.length
                        && argsMatch(method.getParameterTypes(), args)) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "#" + name + "/" + args.length);
    }

    /**
     * 判断实参是否可赋给目标参数类型（支持基本类型装箱匹配）
     */
    private static boolean argsMatch(Class<?>[] types, Object[] args) {
        for (int i = 0; i < types.length; i++) {
            Object arg = args[i];
            Class<?> type = types[i];
            if (arg == null) {
                if (type.isPrimitive()) {
                    return false;
                }
                continue;
            }
            if (type.isPrimitive()) {
                Class<?> boxed = switch (type.getName()) {
                    case "int" -> Integer.class;
                    case "long" -> Long.class;
                    case "short" -> Short.class;
                    case "byte" -> Byte.class;
                    case "boolean" -> Boolean.class;
                    case "char" -> Character.class;
                    case "float" -> Float.class;
                    case "double" -> Double.class;
                    default -> type;
                };
                if (!boxed.isInstance(arg)) {
                    return false;
                }
            } else if (!type.isInstance(arg)) {
                return false;
            }
        }
        return true;
    }

    private static Method method(Class<?> type, String name, int parameterCount) throws NoSuchMethodException {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                method.setAccessible(true);
                return method;
            }
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == parameterCount) {
                    method.setAccessible(true);
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "#" + name + "/" + parameterCount);
    }

    // ===== SELECT 解析为 Access 保存查询行 =====

    /**
     * 规整 SELECT 文本
     *
     * @param definition 原始定义
     * @return SELECT 语句
     */
    private static String normalizeSelect(String definition) {
        String sql = StringUtil.blankToDefault(definition, "").trim();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        Matcher createMatcher = CREATE_VIEW_PATTERN.matcher(sql);
        if (createMatcher.find()) {
            sql = createMatcher.group(1).trim();
            while (sql.endsWith(";")) {
                sql = sql.substring(0, sql.length() - 1).trim();
            }
        }
        if (sql.isEmpty()) {
            throw new IllegalArgumentException("Access view definition is empty");
        }
        return sql;
    }

    /**
     * 解析 SELECT 为 MSysQueries 行集合
     *
     * @param objectId 对象 Id
     * @param sql      SELECT 语句
     * @return 查询行
     */
    static List<Map<String, Object>> parseSelectRows(int objectId, String sql) {
        Matcher matcher = SELECT_PATTERN.matcher(sql);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Access view definition must be a SELECT statement");
        }
        String columnsPart = matcher.group(1).trim();
        String rest = matcher.group(2).trim();
        // 先剥离 DISTINCT/DISTINCTROW/TOP n [PERCENT]
        int flag = 0;
        String top = null;
        while (true) {
            String upper = columnsPart.toUpperCase(Locale.ROOT);
            if (startsWithWord(columnsPart, "DISTINCTROW")) {
                flag |= 8;
                columnsPart = afterWord(columnsPart, "DISTINCTROW");
            } else if (startsWithWord(columnsPart, "DISTINCT")) {
                flag |= 2;
                columnsPart = afterWord(columnsPart, "DISTINCT");
            } else if (startsWithWord(columnsPart, "TOP")) {
                String remainder = afterWord(columnsPart, "TOP").trim();
                int split = 0;
                while (split < remainder.length() && Character.isDigit(remainder.charAt(split))) {
                    split++;
                }
                if (split == 0) {
                    break;
                }
                top = remainder.substring(0, split);
                flag |= 16;
                remainder = remainder.substring(split).trim();
                if (startsWithWord(remainder, "PERCENT")) {
                    flag |= 32;
                    remainder = afterWord(remainder, "PERCENT");
                }
                columnsPart = remainder;
            } else {
                break;
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(row(0, null, null, null, 0, null));
        Map<String, Object> flagRow = row(3, null, null, null, flag, null);
        if (top != null) {
            flagRow.put("Name1", top);
        }
        rows.add(flagRow);
        // 分离尾部子句
        int clauseStart = rest.length();
        for (String keyword : new String[]{"WHERE", "GROUP BY", "HAVING", "ORDER BY"}) {
            int index = findKeyword(rest, keyword, 0);
            if (index >= 0 && index < clauseStart) {
                clauseStart = index;
            }
        }
        String fromPart = rest.substring(0, clauseStart).trim();
        String tail = rest.substring(clauseStart).trim();
        int order = 2;
        int joinIndex = findJoinIndex(fromPart);
        if (joinIndex >= 0) {
            String joinText = fromPart.substring(joinIndex).trim();
            String upper = joinText.toUpperCase(Locale.ROOT);
            int joinFlag = 1;
            int keywordLen;
            if (upper.startsWith("LEFT OUTER JOIN")) {
                joinFlag = 2;
                keywordLen = "LEFT OUTER JOIN".length();
            } else if (upper.startsWith("LEFT JOIN")) {
                joinFlag = 2;
                keywordLen = "LEFT JOIN".length();
            } else if (upper.startsWith("RIGHT OUTER JOIN")) {
                joinFlag = 3;
                keywordLen = "RIGHT OUTER JOIN".length();
            } else if (upper.startsWith("RIGHT JOIN")) {
                joinFlag = 3;
                keywordLen = "RIGHT JOIN".length();
            } else if (upper.startsWith("INNER JOIN")) {
                keywordLen = "INNER JOIN".length();
            } else if (upper.startsWith("JOIN")) {
                keywordLen = "JOIN".length();
            } else {
                keywordLen = 0;
            }
            int onIndex = findKeyword(joinText, "ON", keywordLen);
            String left = fromPart.substring(0, joinIndex).trim();
            String right = onIndex < 0 ? joinText.substring(keywordLen).trim()
                    : joinText.substring(keywordLen, onIndex).trim();
            String on = onIndex < 0 ? null : joinText.substring(onIndex + 2).trim();
            rows.add(row(5, left, null, null, 0, null));
            rows.add(row(5, right, null, null, 0, null));
            rows.add(row(7, left, right, on, joinFlag, null));
        } else {
            for (String table : splitTopLevel(fromPart, ',')) {
                if (StringUtil.isNotBlank(table)) {
                    // Access 实际格式：Name1 存表名，Expression 存别名（通常为 null）
                    rows.add(row(5, table.trim(), null, null, 0, null));
                }
            }
        }
        // 字段部分
        String trimmedColumns = columnsPart.trim();
        if (trimmedColumns.equals("*")) {
            flag |= 1;
            flagRow.put("Flag", flag);
        } else if (!trimmedColumns.isEmpty()) {
            int columnOrder = 10;
            for (String item : splitTopLevel(trimmedColumns, ',')) {
                String text = item.trim();
                if (text.isEmpty()) {
                    continue;
                }
                String expression = text;
                String alias = null;
                Matcher aliasMatcher = ALIAS_PATTERN.matcher(text);
                if (aliasMatcher.find()) {
                    expression = aliasMatcher.group(1).trim();
                    alias = aliasMatcher.group(2).trim();
                }
                rows.add(row(6, alias, null, expression, 0, null));
                columnOrder++;
            }
        }
        // 尾部子句按 WHERE → GROUP BY → HAVING → ORDER BY 顺序解析
        String remaining = tail;
        if (remaining != null && !remaining.isEmpty()) {
            if (startsWithWord(remaining, "WHERE")) {
                remaining = afterWord(remaining, "WHERE");
                int end = nextClause(remaining);
                String where = remaining.substring(0, end).trim();
                remaining = remaining.substring(end).trim();
                if (!where.isEmpty()) {
                    rows.add(row(8, null, null, where, 0, null));
                }
            }
            if (startsWithWord(remaining, "GROUP")) {
                remaining = afterWord(afterWord(remaining, "GROUP"), "BY");
                int end = nextClause(remaining);
                String group = remaining.substring(0, end).trim();
                remaining = remaining.substring(end).trim();
                int groupOrder = 20;
                for (String item : splitTopLevel(group, ',')) {
                    if (StringUtil.isNotBlank(item)) {
                        rows.add(row(9, null, null, item.trim(), 0, null));
                    }
                }
            }
            if (startsWithWord(remaining, "HAVING")) {
                remaining = afterWord(remaining, "HAVING");
                int end = nextClause(remaining);
                String having = remaining.substring(0, end).trim();
                remaining = remaining.substring(end).trim();
                if (!having.isEmpty()) {
                    rows.add(row(10, null, null, having, 0, null));
                }
            }
            if (startsWithWord(remaining, "ORDER")) {
                remaining = afterWord(afterWord(remaining, "ORDER"), "BY");
                for (String item : splitTopLevel(remaining, ',')) {
                    String text = item.trim();
                    if (text.isEmpty()) {
                        continue;
                    }
                    String upper = text.toUpperCase(Locale.ROOT);
                    boolean desc = false;
                    if (upper.endsWith(" DESC")) {
                        desc = true;
                        text = text.substring(0, text.length() - 5).trim();
                    } else if (upper.endsWith(" ASC")) {
                        text = text.substring(0, text.length() - 4).trim();
                    }
                    rows.add(row(11, desc ? "D" : null, null, text, 0, null));
                }
            }
        }
        rows.add(row(-1, null, null, null, 0, null));
        // 补齐 Order 列（Jackcess 以 byte[2] 大端存储）
        for (int i = 0; i < rows.size(); i++) {
            int value = i;
            Map<String, Object> current = rows.get(i);
            Object attribute = current.get("Attribute");
            if (attribute instanceof Number number && number.intValue() == -1) {
                value = 99;
            }
            current.put("Order", new byte[]{(byte) (value >> 8), (byte) value});
        }
        return rows;
    }

    private static Map<String, Object> row(int attribute, String name1, String name2,
                                           String expression, int flag, String extra) {
        Map<String, Object> row = new HashMap<>();
        row.put("Attribute", (byte) attribute);
        row.put("Name1", name1);
        row.put("Name2", name2);
        row.put("Expression", expression);
        row.put("Flag", flag);
        row.put("LvExtra", extra);
        return row;
    }

    private static boolean startsWithWord(String text, String word) {
        if (text == null || text.length() < word.length()) {
            return false;
        }
        if (!text.regionMatches(true, 0, word, 0, word.length())) {
            return false;
        }
        return text.length() == word.length() || !isIdentifierChar(text.charAt(word.length()));
    }

    private static String afterWord(String text, String word) {
        String value = text == null ? "" : text.trim();
        if (value.regionMatches(true, 0, word, 0, word.length())) {
            value = value.substring(word.length());
        }
        return value.trim();
    }

    private static boolean isIdentifierChar(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
    }

    private static int findJoinIndex(String sql) {
        int best = -1;
        for (String keyword : new String[]{"LEFT OUTER JOIN", "RIGHT OUTER JOIN", "LEFT JOIN",
                "RIGHT JOIN", "INNER JOIN", "JOIN"}) {
            int index = findKeyword(sql, keyword, 0);
            if (index >= 0 && (best < 0 || index < best)) {
                best = index;
            }
        }
        return best;
    }

    private static int nextClause(String text) {
        int end = text.length();
        for (String keyword : new String[]{"GROUP BY", "HAVING", "ORDER BY"}) {
            int index = findKeyword(text, keyword, 0);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        return end;
    }

    /**
     * 查找顶层（括号/引号之外）关键字
     *
     * @param sql     文本
     * @param keyword 关键字（可含空格，按任意空白匹配）
     * @param from    起始位置
     * @return 匹配起始索引，未找到返回 -1
     */
    private static int findKeyword(String sql, String keyword, int from) {
        if (sql == null) {
            return -1;
        }
        String upper = sql.toUpperCase(Locale.ROOT);
        String key = keyword.toUpperCase(Locale.ROOT).trim();
        int depth = 0;
        char quote = 0;
        for (int i = Math.max(0, from); i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (quote != 0) {
                if (ch == quote) {
                    if (quote != ']' && i + 1 < sql.length() && sql.charAt(i + 1) == quote) {
                        i++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                continue;
            }
            if (ch == '[') {
                quote = ']';
                continue;
            }
            if (ch == '(') {
                depth++;
                continue;
            }
            if (ch == ')') {
                depth--;
                continue;
            }
            if (depth != 0) {
                continue;
            }
            if (i > 0 && isIdentifierChar(sql.charAt(i - 1))) {
                continue;
            }
            int end = matchesPhrase(upper, i, key);
            if (end > 0 && (end >= sql.length() || !isIdentifierChar(sql.charAt(end)))) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 在指定位置匹配关键字短语（词间允许多个空白）
     *
     * @return 匹配结束后的索引，不匹配返回 -1
     */
    private static int matchesPhrase(String upper, int start, String key) {
        int position = start;
        String[] words = key.split("\\s+");
        for (int w = 0; w < words.length; w++) {
            String word = words[w];
            if (position + word.length() > upper.length()
                    || !upper.regionMatches(position, word, 0, word.length())) {
                return -1;
            }
            position += word.length();
            if (w < words.length - 1) {
                int saved = position;
                while (position < upper.length() && Character.isWhitespace(upper.charAt(position))) {
                    position++;
                }
                if (position == saved) {
                    return -1;
                }
            }
        }
        return position;
    }

    private static List<String> splitTopLevel(String text, char separator) {
        List<String> parts = new ArrayList<>();
        if (text == null) {
            return parts;
        }
        StringBuilder builder = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quote != 0) {
                builder.append(ch);
                if (ch == quote) {
                    if (quote != ']' && i + 1 < text.length() && text.charAt(i + 1) == quote) {
                        builder.append(text.charAt(++i));
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                builder.append(ch);
            } else if (ch == '[') {
                quote = ']';
                builder.append(ch);
            } else if (ch == '(') {
                depth++;
                builder.append(ch);
            } else if (ch == ')') {
                depth--;
                builder.append(ch);
            } else if (ch == separator && depth == 0) {
                parts.add(builder.toString());
                builder.setLength(0);
            } else {
                builder.append(ch);
            }
        }
        if (builder.length() > 0) {
            parts.add(builder.toString());
        }
        return parts;
    }
}
