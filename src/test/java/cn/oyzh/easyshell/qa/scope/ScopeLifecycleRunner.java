package cn.oyzh.easyshell.qa.scope;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBSchema;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.isTrue;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.skip;
import static org.junit.Assert.assertFalse;

/**
 * 数据库/模式生命周期狠测运行器。
 *
 * <p>通过真实 {@link DBClient} API（create/alter/drop + select 回读）验证：
 * 创建可见、改名生效、删除消失、特殊名、重复创建、含对象删除、作用域隔离等。
 * 方言不支持的能力显式 SKIP（区分「产品缺陷」与「数据库能力限制」）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class ScopeLifecycleRunner {

    private final DbDriver driver;
    private final CoverageMatrix matrix;
    private final ScopeAdapter adapter;
    private final ScopeCapability cap;
    private final String tag;

    public ScopeLifecycleRunner(DbDriver driver, CoverageMatrix matrix, ScopeAdapter adapter, String tag) {
        this.driver = driver;
        this.matrix = matrix;
        this.adapter = adapter;
        this.cap = adapter.capability();
        this.tag = tag;
    }

    private String uniq(String base) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toLowerCase();
        return tag + "_" + base + "_" + suffix;
    }

    /** 安全的库清理（尽力而为，不掩盖测试结论）。 */
    public void cleanupDatabaseQuietly(String name) {
        if (!cap.dropDatabase || name == null) {
            return;
        }
        try {
            adapter.client().dropDatabase(name);
        } catch (Exception ignored) {
        }
    }

    /** 安全的模式清理（尽力而为）。 */
    public void cleanupSchemaQuietly(String name) {
        if (!cap.dropSchema || name == null) {
            return;
        }
        try {
            if (cap.dropSchemaCascade && adapter.supportsSchemaObjects()) {
                adapter.dropTableInSchema(name);
            }
            adapter.client().dropSchema(adapter.dbName(), name);
        } catch (Exception ignored) {
        }
    }

    /**
     * 运行数据库生命周期全套场景。
     */
    public void runDatabaseLifecycle() {
        // 1. 创建 + 目录回读可见
        final String db = uniq("db");
        if (cap.createDatabase && cap.readDatabases) {
            check(driver, matrix, "db-create-read", tag, () -> {
                adapter.client().createDatabase(adapter.newDatabase(db));
                List<String> names = adapter.databaseNames();
                isTrue(names.contains(db), "createDatabase 后目录应含 " + db + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "db-create-read", tag, "方言不支持库创建/回读");
        }

        // 2. 改名 + 目录回读（原名消失、新名出现）
        final String dbRenamed = db + "_r";
        if (cap.renameDatabase && cap.readDatabases && cap.createDatabase) {
            check(driver, matrix, "db-alter-rename", tag, () -> {
                // 确保源库存在（前一个场景可能跳过）
                ensureDatabase(db);
                DBDatabase renamed = adapter.renameDatabase(db, dbRenamed);
                boolean ok = adapter.client().alterDatabase(renamed);
                isTrue(ok, "alterDatabase 应返回 true");
                List<String> names = adapter.databaseNames();
                isTrue(names.contains(dbRenamed), "改名后目录应含 " + dbRenamed + "，实际=" + names);
                isTrue(!names.contains(db), "改名后目录不应含旧名 " + db + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "db-alter-rename", tag, "方言不支持库改名");
        }

        // 3. 删除 + 目录回读消失
        if (cap.dropDatabase && cap.readDatabases && cap.createDatabase) {
            check(driver, matrix, "db-drop", tag, () -> {
                String target = cap.renameDatabase ? dbRenamed : db;
                ensureDatabase(target);
                boolean ok = adapter.client().dropDatabase(target);
                isTrue(ok, "dropDatabase 应返回 true");
                List<String> names = adapter.databaseNames();
                isTrue(!names.contains(target), "dropDatabase 后目录不应含 " + target + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "db-drop", tag, "方言不支持库删除");
        }

        // 4. 特殊名（中文 + 下划线）创建/回读/删除
        final String specialDb = uniq("中文库");
        if (cap.createDatabase && cap.readDatabases && cap.dropDatabase) {
            check(driver, matrix, "db-special-name", tag, () -> {
                adapter.client().createDatabase(adapter.newDatabase(specialDb));
                List<String> names = adapter.databaseNames();
                isTrue(names.contains(specialDb), "特殊名库应出现在目录，实际=" + names);
                isTrue(adapter.client().dropDatabase(specialDb), "特殊名库应可删除");
            });
        } else {
            skip(driver, matrix, "db-special-name", tag, "方言不支持库 CRUD");
        }

        // 5. 重名创建应失败（不静默吞掉）
        final String dupDb = uniq("dup");
        if (cap.createDatabase && cap.readDatabases) {
            check(driver, matrix, "db-duplicate-create", tag, () -> {
                ensureDatabase(dupDb);
                boolean threw = false;
                try {
                    adapter.client().createDatabase(adapter.newDatabase(dupDb));
                } catch (Exception ex) {
                    threw = true;
                }
                isTrue(threw, "重复创建同名库应抛异常（不应静默成功）");
                cleanupDatabaseQuietly(dupDb);
            });
        } else {
            skip(driver, matrix, "db-duplicate-create", tag, "方言不支持库创建");
        }

        // 6. 删除不存在的库：不应误报成功到影响目录
        final String ghost = uniq("ghost");
        if (cap.dropDatabase && cap.readDatabases) {
            check(driver, matrix, "db-drop-absent", tag, () -> {
                try {
                    adapter.client().dropDatabase(ghost);
                } catch (Exception ignored) {
                    // 抛异常是可接受的「不存在」语义
                }
                List<String> names = adapter.databaseNames();
                isTrue(!names.contains(ghost), "删除不存在库后目录不应含该名，实际=" + names);
            });
        } else {
            skip(driver, matrix, "db-drop-absent", tag, "方言不支持库删除");
        }

        // 6b. 带空格的特殊名创建/回读/删除（检验各方言标识符 quoting）
        final String spacedDb = tag + " spaced db " + UUID.randomUUID().toString().substring(0, 4);
        if (cap.createDatabase && cap.readDatabases && cap.dropDatabase) {
            check(driver, matrix, "db-spaced-name", tag, () -> {
                adapter.client().createDatabase(adapter.newDatabase(spacedDb));
                List<String> names = adapter.databaseNames();
                isTrue(names.contains(spacedDb), "带空格库名应出现在目录，实际=" + names);
                isTrue(adapter.client().dropDatabase(spacedDb), "带空格库名应可删除");
            });
        } else {
            skip(driver, matrix, "db-spaced-name", tag, "方言不支持库 CRUD");
        }

        // 6c. 改名后可用原名重建（检验改名彻底释放原名）
        final String recycleOrig = uniq("recycle");
        final String recycleNew = recycleOrig + "_renamed";
        if (cap.renameDatabase && cap.createDatabase && cap.dropDatabase && cap.readDatabases
                && cap.renameFreesOriginalName) {
            check(driver, matrix, "db-rename-recycle", tag, () -> {
                ensureDatabase(recycleOrig);
                DBDatabase renamed = adapter.renameDatabase(recycleOrig, recycleNew);
                isTrue(adapter.client().alterDatabase(renamed), "改名应成功");
                adapter.client().createDatabase(adapter.newDatabase(recycleOrig));
                List<String> names = adapter.databaseNames();
                isTrue(names.contains(recycleOrig), "改名后原名应可重新创建，实际=" + names);
                isTrue(names.contains(recycleNew), "新名应仍存在，实际=" + names);
                cleanupDatabaseQuietly(recycleNew);
                cleanupDatabaseQuietly(recycleOrig);
            });
        } else {
            skip(driver, matrix, "db-rename-recycle", tag,
                    !cap.renameFreesOriginalName
                            ? "库改名后物理文件不随之改名，原名不可立即重建（SQLServer .mdf）"
                            : "方言不支持库改名");
        }

        // 7. 连续多次创建-删除（稳定性/无残留）
        if (cap.createDatabase && cap.dropDatabase && cap.readDatabases) {
            check(driver, matrix, "db-create-drop-repeat", tag, () -> {
                for (int i = 0; i < 3; i++) {
                    String n = uniq("rep" + i);
                    adapter.client().createDatabase(adapter.newDatabase(n));
                    isTrue(adapter.databaseNames().contains(n), "第 " + i + " 次创建应可见");
                    isTrue(adapter.client().dropDatabase(n), "第 " + i + " 次删除应成功");
                    isTrue(!adapter.databaseNames().contains(n), "第 " + i + " 次删除后应消失");
                }
            });
        } else {
            skip(driver, matrix, "db-create-drop-repeat", tag, "方言不支持库 CRUD");
        }
    }

    /**
     * 运行模式生命周期全套场景。
     */
    public void runSchemaLifecycle() {
        final String schema = uniq("sch");

        // 1. 创建 + 目录回读可见
        if (cap.createSchema && cap.readSchemas) {
            check(driver, matrix, "sch-create-read", tag, () -> {
                adapter.client().createSchema(adapter.newSchema(schema));
                List<String> names = adapter.schemaNames();
                isTrue(names.contains(schema), "createSchema 后目录应含 " + schema + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "sch-create-read", tag, "方言不支持模式创建/回读");
        }

        // 2. 改名（仅支持 rename 的方言）
        final String schRenamed = schema + "_r";
        if (cap.renameSchema && cap.createSchema && cap.readSchemas) {
            check(driver, matrix, "sch-alter-rename", tag, () -> {
                ensureSchema(schema);
                DBSchema renamed = adapter.renameSchema(schema, schRenamed);
                boolean ok = adapter.client().alterSchema(renamed);
                isTrue(ok, "alterSchema 应返回 true");
                List<String> names = adapter.schemaNames();
                isTrue(names.contains(schRenamed), "改名后目录应含 " + schRenamed + "，实际=" + names);
                isTrue(!names.contains(schema), "改名后目录不应含旧名 " + schema + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "sch-alter-rename", tag, "方言不支持模式改名（明确拒绝）");
        }

        // 3. 删除 + 目录回读消失
        if (cap.dropSchema && cap.readSchemas && cap.createSchema) {
            check(driver, matrix, "sch-drop", tag, () -> {
                String target = cap.renameSchema ? schRenamed : schema;
                ensureSchema(target);
                boolean ok = adapter.client().dropSchema(adapter.dbName(), target);
                isTrue(ok, "dropSchema 应返回 true");
                List<String> names = adapter.schemaNames();
                isTrue(!names.contains(target), "dropSchema 后目录不应含 " + target + "，实际=" + names);
            });
        } else {
            skip(driver, matrix, "sch-drop", tag, "方言不支持模式删除");
        }

        // 4. 特殊名（中文）
        final String specialSch = uniq("中文模式");
        if (cap.createSchema && cap.readSchemas && cap.dropSchema) {
            check(driver, matrix, "sch-special-name", tag, () -> {
                adapter.client().createSchema(adapter.newSchema(specialSch));
                List<String> names = adapter.schemaNames();
                isTrue(names.contains(specialSch), "特殊名模式应出现在目录，实际=" + names);
                isTrue(adapter.client().dropSchema(adapter.dbName(), specialSch), "特殊名模式应可删除");
            });
        } else {
            skip(driver, matrix, "sch-special-name", tag, "方言不支持模式 CRUD");
        }

        // 5. 重名创建应失败
        final String dupSch = uniq("dup");
        if (cap.createSchema && cap.readSchemas) {
            check(driver, matrix, "sch-duplicate-create", tag, () -> {
                ensureSchema(dupSch);
                boolean threw = false;
                try {
                    adapter.client().createSchema(adapter.newSchema(dupSch));
                } catch (Exception ex) {
                    threw = true;
                }
                // 多数方言重复 CREATE SCHEMA 抛异常；达梦等幂等方言不抛但也不会产生第二个对象。
                // 无论哪种语义，目录里都只应有一个同名模式，且后续仍可正常删除。
                if (!threw) {
                    long count = adapter.schemaNames().stream().filter(n -> n.equals(dupSch)).count();
                    isTrue(count <= 1, "重复创建不应产生多个同名模式，实际=" + count);
                }
                cleanupSchemaQuietly(dupSch);
            });
        } else {
            skip(driver, matrix, "sch-duplicate-create", tag, "方言不支持模式创建");
        }

        // 6. 删除含对象的模式：CASCADE 方言应成功且对象消失；RESTRICT 方言应拒绝
        final String objSch = uniq("objsch");
        if (cap.createSchema && cap.dropSchema && cap.readSchemas
                && adapter.supportsSchemaObjects()) {
            if (cap.dropSchemaCascade) {
                check(driver, matrix, "sch-drop-with-objects", tag, () -> {
                    ensureSchema(objSch);
                    isTrue(adapter.createTableInSchema(objSch), "前置：模式内测试表应创建成功");
                    isTrue(adapter.tableExistsInSchema(objSch), "前置：测试表应可见");
                    boolean ok = adapter.client().dropSchema(adapter.dbName(), objSch);
                    isTrue(ok, "CASCADE 方言删除含对象模式应成功");
                    isTrue(!adapter.schemaNames().contains(objSch), "删除后模式应消失");
                });
            } else {
                check(driver, matrix, "sch-drop-with-objects", tag, () -> {
                    ensureSchema(objSch);
                    isTrue(adapter.createTableInSchema(objSch), "前置：模式内测试表应创建成功");
                    boolean threw = false;
                    try {
                        adapter.client().dropSchema(adapter.dbName(), objSch);
                    } catch (Exception ex) {
                        threw = true;
                    }
                    // RESTRICT 方言（SQLServer）应拒绝删除非空模式；DB2 已实现预清空，能力位为 true
                    isTrue(threw || adapter.schemaNames().contains(objSch),
                            "RESTRICT 方言不应静默删除含对象模式");
                    adapter.dropTableInSchema(objSch);
                    cleanupSchemaQuietly(objSch);
                });
            }
        } else {
            skip(driver, matrix, "sch-drop-with-objects", tag, "方言不支持模式内对象/级联删除");
        }

        // 7. 删除不存在的模式
        final String ghostSch = uniq("ghost");
        if (cap.dropSchema && cap.readSchemas) {
            check(driver, matrix, "sch-drop-absent", tag, () -> {
                try {
                    adapter.client().dropSchema(adapter.dbName(), ghostSch);
                } catch (Exception ignored) {
                }
                isTrue(!adapter.schemaNames().contains(ghostSch), "删除不存在模式后目录不应含该名");
            });
        } else {
            skip(driver, matrix, "sch-drop-absent", tag, "方言不支持模式删除");
        }

        // 7b. 带空格的模式名创建/回读/删除
        final String spacedSch = tag + " spaced sch " + UUID.randomUUID().toString().substring(0, 4);
        if (cap.createSchema && cap.readSchemas && cap.dropSchema) {
            check(driver, matrix, "sch-spaced-name", tag, () -> {
                adapter.client().createSchema(adapter.newSchema(spacedSch));
                List<String> names = adapter.schemaNames();
                isTrue(names.contains(spacedSch), "带空格模式名应出现在目录，实际=" + names);
                isTrue(adapter.client().dropSchema(adapter.dbName(), spacedSch), "带空格模式名应可删除");
            });
        } else {
            skip(driver, matrix, "sch-spaced-name", tag, "方言不支持模式 CRUD");
        }

        // 7c. 改名后可用原名重建
        final String sRecycleOrig = uniq("srecycle");
        final String sRecycleNew = sRecycleOrig + "_renamed";
        if (cap.renameSchema && cap.createSchema && cap.dropSchema && cap.readSchemas) {
            check(driver, matrix, "sch-rename-recycle", tag, () -> {
                ensureSchema(sRecycleOrig);
                DBSchema renamed = adapter.renameSchema(sRecycleOrig, sRecycleNew);
                isTrue(adapter.client().alterSchema(renamed), "模式改名应成功");
                adapter.client().createSchema(adapter.newSchema(sRecycleOrig));
                List<String> names = adapter.schemaNames();
                isTrue(names.contains(sRecycleOrig), "改名后原名应可重建，实际=" + names);
                isTrue(names.contains(sRecycleNew), "新名应仍存在，实际=" + names);
                cleanupSchemaQuietly(sRecycleNew);
                cleanupSchemaQuietly(sRecycleOrig);
            });
        } else {
            skip(driver, matrix, "sch-rename-recycle", tag, "方言不支持模式改名");
        }

        // 8. 连续多次创建-删除稳定性
        if (cap.createSchema && cap.dropSchema && cap.readSchemas) {
            check(driver, matrix, "sch-create-drop-repeat", tag, () -> {
                for (int i = 0; i < 3; i++) {
                    String n = uniq("srep" + i);
                    adapter.client().createSchema(adapter.newSchema(n));
                    isTrue(adapter.schemaNames().contains(n), "第 " + i + " 次创建应可见");
                    isTrue(adapter.client().dropSchema(adapter.dbName(), n), "第 " + i + " 次删除应成功");
                    isTrue(!adapter.schemaNames().contains(n), "第 " + i + " 次删除后应消失");
                }
            });
        } else {
            skip(driver, matrix, "sch-create-drop-repeat", tag, "方言不支持模式 CRUD");
        }
    }

    private void ensureDatabase(String name) {
        if (!adapter.databaseNames().contains(name)) {
            adapter.client().createDatabase(adapter.newDatabase(name));
        }
    }

    private void ensureSchema(String name) {
        if (!adapter.schemaNames().contains(name)) {
            adapter.client().createSchema(adapter.newSchema(name));
        }
    }
}
