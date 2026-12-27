package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.object.GreatsqlForeignKey;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * GreatSQL 修改表时外键语句顺序测试。
 *
 * <p>同名外键改动必须先删后加，且要落在同一条 ALTER 里，
 * 否则会报 Duplicate foreign key constraint name。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlForeignKeyAlterSqlTest {

    /**
     * 变更外键时先删后加
     */
    @Test
    public void changedForeignKeyDropsBeforeAdd() {
        GreatsqlForeignKey foreignKey = this.foreignKey("fk_7b2cc");
        // 建好原始快照后修改删除策略
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.initStatus();
        foreignKey.setDeletePolicy("NO ACTION");
        assertTrue(foreignKey.isChanged());

        List<String> sqlList = this.sql(foreignKey);

        // GreatSQL 在同一 ALTER 内 DROP 后 ADD 同名外键仍报重复，必须拆成两条且删除在前
        assertEquals(sqlList.toString(), 2, sqlList.size());
        String dropSql = sqlList.get(0);
        String addSql = sqlList.get(1);
        assertTrue(dropSql, dropSql.contains("DROP FOREIGN KEY `fk_7b2cc`"));
        assertFalse(dropSql, dropSql.contains("ADD CONSTRAINT"));
        assertTrue(addSql, addSql.contains("ADD CONSTRAINT `fk_7b2cc`"));
        assertTrue(addSql, addSql.contains("ON DELETE NO ACTION"));
    }

    /**
     * 单条 SQL 预览同样先删后加
     */
    @Test
    public void singleSqlKeepsDropBeforeAdd() {
        GreatsqlForeignKey foreignKey = this.foreignKey("fk_7b2cc");
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.initStatus();
        foreignKey.setDeletePolicy("NO ACTION");

        String single = DBTableAlertSqlGenerator.generateSqlSingle(this.param(foreignKey), GreatsqlTableAlertSqlGenerator.class);

        assertTrue(single, single.contains("DROP FOREIGN KEY `fk_7b2cc`"));
        assertTrue(single, single.contains("ADD CONSTRAINT `fk_7b2cc`"));
        assertTrue(single, single.indexOf("DROP FOREIGN KEY") < single.indexOf("ADD CONSTRAINT"));
    }

    /**
     * 删除外键只生成删除语句，不产生空 ALTER
     */
    @Test
    public void deletedForeignKeyOnlyDrops() {
        GreatsqlForeignKey foreignKey = this.foreignKey("fk_deleted");
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.initStatus();
        foreignKey.setDeleted(true);

        List<String> sqlList = this.sql(foreignKey);

        assertEquals(sqlList.toString(), 1, sqlList.size());
        String sql = sqlList.get(0);
        assertTrue(sql, sql.contains("DROP FOREIGN KEY `fk_deleted`"));
        assertFalse(sql, sql.contains("ADD CONSTRAINT"));
    }

    /**
     * 新增外键只生成添加子句，不产生空删除语句
     */
    @Test
    public void createdForeignKeyOnlyAdds() {
        GreatsqlForeignKey foreignKey = this.foreignKey(null);
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.setCreated(true);

        List<String> sqlList = this.sql(foreignKey);

        assertEquals(1, sqlList.size());
        String sql = sqlList.get(0);
        assertTrue(sql, sql.contains("ADD CONSTRAINT"));
        assertFalse(sql, sql.contains("DROP FOREIGN KEY"));
    }

    /**
     * 构造外键
     *
     * @param originalName 原始名称，新增外键传 null
     * @return 外键
     */
    private GreatsqlForeignKey foreignKey(String originalName) {
        GreatsqlForeignKey foreignKey = new GreatsqlForeignKey();
        foreignKey.setName(originalName == null ? "fk_created" : originalName);
        if (originalName != null) {
            foreignKey.setOriginalName(originalName);
        }
        foreignKey.setDbName("demo2");
        foreignKey.setTableName("t3");
        foreignKey.setColumns(new ArrayList<>(List.of("t2_id")));
        foreignKey.setReferencedDatabase("demo2");
        foreignKey.setReferencedTable("t2");
        foreignKey.setReferencedColumns(new ArrayList<>(List.of("id")));
        foreignKey.setUpdatePolicy("CASCADE");
        foreignKey.setDeletePolicy("CASCADE");
        return foreignKey;
    }

    /**
     * 生成 SQL
     *
     * @param foreignKey 外键
     * @return SQL 列表
     */
    private List<String> sql(GreatsqlForeignKey foreignKey) {
        return DBTableAlertSqlGenerator.generateSql(this.param(foreignKey), GreatsqlTableAlertSqlGenerator.class);
    }

    /**
     * 构造修改表参数
     *
     * @param foreignKey 外键
     * @return 参数
     */
    private DBTableAlertParam<GreatsqlTable> param(GreatsqlForeignKey foreignKey) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName("demo2");
        table.setName("t3");

        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));
        return param;
    }
}
