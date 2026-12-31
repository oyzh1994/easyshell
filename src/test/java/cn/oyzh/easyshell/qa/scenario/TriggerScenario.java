package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * 触发器场景：覆盖触发器新增、触发行为、改定义、改触发方式、删除。
 *
 * <p>用一张日志表记录触发事件：插入源表行后日志应出现对应标记。改定义/改方式
 * 在 UI 中落为「删旧建新」，此处沿用同一语义。触发体方言差异由驱动封装。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TriggerScenario implements Scenario {

    private static final String NAME = "trigger";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String source = context.table("TRG_SRC");
        String log = context.table("TRG_LOG");
        driver.dropTableIfExists(source);
        driver.dropTableIfExists(log);
        try {
            createLogTable(driver, log);
            lifecycle(driver, matrix, source, log);
        } finally {
            driver.dropTableIfExists(source);
            driver.dropTableIfExists(log);
        }
    }

    private void createLogTable(DbDriver driver, String log) {
        // 日志表只保留 event 列：H2 无隐式 rowid，避免触发器插入时主键为空。
        DBColumn event = driver.newColumn("event");
        event.setType("VARCHAR");
        event.setSize(20);
        driver.saveCreate(driver.createParam(log, null, new ArrayList<>(List.of(event))));
    }

    private List<DBColumn> sourceColumns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        DBColumn value = driver.newColumn("val");
        value.setType("INTEGER");
        return new ArrayList<>(List.of(id, value));
    }

    private void lifecycle(DbDriver driver, CoverageMatrix matrix, String source, String log) {
        List<DBColumn> columns = sourceColumns(driver);
        DBTrigger afterInsert = driver.newTrigger(source, "trg_ai", "AFTER INSERT",
                driver.triggerBody(log, "AI"));

        // 新增触发器（建表时携带）。
        ScenarioAssert.check(driver, matrix, NAME, "create-execute", () ->
                driver.saveCreate(driver.createParam(source, null, columns,
                        List.of(), List.of(afterInsert), List.of(), List.of())));
        ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
            List<DBTrigger> loaded = driver.readTriggers(source);
            ScenarioAssert.isTrue(ScenarioAssert.findTrigger(loaded, "trg_ai") != null,
                    "建表后回读缺少触发器 trg_ai");
        });

        // 触发行为：插入源表行后，日志表应出现 AI 标记。
        ScenarioAssert.check(driver, matrix, NAME, "fire", () -> {
            String q = driver.quote(source);
            driver.execute("DELETE FROM " + driver.quote(log));
            driver.execute("INSERT INTO " + q + "(\"id\",\"val\") VALUES (1,10)");
            String event = ScenarioAssert.queryString(driver,
                    "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='AI'");
            ScenarioAssert.equals("AI", event, "AFTER INSERT 触发器未触发");
        });

        boolean beforeDml = driver.supportsBeforeTriggerDml();
        // 改触发方式：删除 AFTER INSERT，新建 BEFORE INSERT（写入 BI 标记）。
        // HSQLDB 的 BEFORE 触发器不允许修改其他表，改为 AFTER UPDATE 验证触发方式变更。
        if (driver.supportsTriggerPolicy() && beforeDml) {
            ScenarioAssert.check(driver, matrix, NAME, "change-policy-execute", () -> {
                List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(source));
                DBTrigger old = ScenarioAssert.findTrigger(triggers, "trg_ai");
                ScenarioAssert.isTrue(old != null, "改方式前回读缺少 trg_ai");
                if (old != null) {
                    old.setDeleted(true);
                }
                triggers.add(driver.newTrigger(source, "trg_bi", policy(driver),
                        driver.triggerBody(log, "BI")));
                driver.saveAlter(driver.alertParam(source, columns, List.of(), triggers,
                        List.of(), List.of()), source);
            });
            ScenarioAssert.check(driver, matrix, NAME, "change-policy-behavior", () -> {
                String q = driver.quote(source);
                driver.execute("DELETE FROM " + driver.quote(log));
                if (driver.supportsBeforeTriggerDml()) {
                    driver.execute("INSERT INTO " + q + "(\"id\",\"val\") VALUES (2,20)");
                } else {
                    driver.execute("UPDATE " + q + " SET \"val\"=21 WHERE \"id\"=1");
                }
                String bi = ScenarioAssert.queryString(driver,
                        "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='BI'");
                ScenarioAssert.equals("BI", bi, "触发器改方式后未触发");
                long aiCount = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='AI'");
                ScenarioAssert.equals(0L, aiCount, "旧 AFTER INSERT 触发器仍在触发");
            });
        } else if (driver.supportsTriggerPolicy()) {
            ScenarioAssert.check(driver, matrix, NAME, "change-policy-execute", () -> {
                List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(source));
                DBTrigger old = ScenarioAssert.findTrigger(triggers, "trg_ai");
                ScenarioAssert.isTrue(old != null, "改方式前回读缺少 trg_ai");
                if (old != null) {
                    old.setDeleted(true);
                }
                triggers.add(driver.newTrigger(source, "trg_au", "AFTER UPDATE",
                        driver.triggerBody(log, "AU")));
                driver.saveAlter(driver.alertParam(source, columns, List.of(), triggers,
                        List.of(), List.of()), source);
            });
            ScenarioAssert.check(driver, matrix, NAME, "change-policy-behavior", () -> {
                String q = driver.quote(source);
                driver.execute("DELETE FROM " + driver.quote(log));
                driver.execute("INSERT INTO " + q + "(\"id\",\"val\") VALUES (2,20)");
                driver.execute("UPDATE " + q + " SET \"val\"=21 WHERE \"id\"=2");
                String au = ScenarioAssert.queryString(driver,
                        "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='AU'");
                ScenarioAssert.equals("AU", au, "AFTER UPDATE 触发器未触发");
                long aiCount = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='AI'");
                ScenarioAssert.equals(0L, aiCount, "旧 AFTER INSERT 触发器仍在触发");
            });
        } else {
            ScenarioAssert.skip(driver, matrix, NAME, "change-policy", driver.id() + " 不支持触发方式");
        }

        String activeTrigger = beforeDml ? "trg_bi" : "trg_au";
        String activePolicy = beforeDml ? "BEFORE INSERT" : "AFTER UPDATE";
        String editedEvent = beforeDml ? "BI2" : "AU2";
        // 改定义：把当前触发器定义改为写入新事件标记。
        ScenarioAssert.check(driver, matrix, NAME, "change-definition-execute", () -> {
            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(source));
            DBTrigger old = ScenarioAssert.findTrigger(triggers, activeTrigger);
            ScenarioAssert.isTrue(old != null, "改定义前回读缺少 " + activeTrigger);
            if (old != null) {
                old.setDeleted(true);
            }
            triggers.add(driver.newTrigger(source, activeTrigger, activePolicy,
                    driver.triggerBody(log, editedEvent)));
            driver.saveAlter(driver.alertParam(source, columns, List.of(), triggers,
                    List.of(), List.of()), source);
        });
        ScenarioAssert.check(driver, matrix, NAME, "change-definition-behavior", () -> {
            String q = driver.quote(source);
            driver.execute("DELETE FROM " + driver.quote(log));
            driver.execute("INSERT INTO " + q + "(\"id\",\"val\") VALUES (3,30)");
            if (!beforeDml) {
                driver.execute("UPDATE " + q + " SET \"val\"=31 WHERE \"id\"=3");
            }
            String bi2 = ScenarioAssert.queryString(driver,
                    "SELECT \"event\" AS \"value\" FROM " + driver.quote(log) + " WHERE \"event\"='" + editedEvent + "'");
            ScenarioAssert.equals(editedEvent, bi2, "改定义后触发器未按新定义触发");
        });

        // 删除触发器：删除后插入不再写日志。
        ScenarioAssert.check(driver, matrix, NAME, "drop-execute", () -> {
            List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(source));
            DBTrigger target = ScenarioAssert.findTrigger(triggers, activeTrigger);
            ScenarioAssert.isTrue(target != null, "删触发器前回读缺少 " + activeTrigger);
            if (target != null) {
                target.setDeleted(true);
            }
            driver.saveAlter(driver.alertParam(source, columns, List.of(), triggers,
                    List.of(), List.of()), source);
        });
        ScenarioAssert.check(driver, matrix, NAME, "drop-behavior", () -> {
            List<DBTrigger> loaded = driver.readTriggers(source);
            ScenarioAssert.isTrue(ScenarioAssert.findTrigger(loaded, activeTrigger) == null,
                    "删触发器后 " + activeTrigger + " 仍存在");
            driver.execute("DELETE FROM " + driver.quote(log));
            driver.execute("INSERT INTO " + driver.quote(source) + "(\"id\",\"val\") VALUES (4,40)");
            if (!beforeDml) {
                driver.execute("UPDATE " + driver.quote(source) + " SET \"val\"=41 WHERE \"id\"=4");
            }
            long count = ScenarioAssert.queryLong(driver,
                    "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(log));
            ScenarioAssert.equals(0L, count, "删触发器后仍在写日志");
        });
    }

    /**
     * 触发器方式：普通方言用 BEFORE INSERT，BEFORE 触发器不允许 DML 的方言改测 AFTER UPDATE。
     */
    private static String policy(DbDriver driver) {
        return driver.supportsBeforeTriggerDml() ? "BEFORE INSERT" : "AFTER UPDATE";
    }
}
