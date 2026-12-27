package cn.oyzh.easyshell.polardbx;

import cn.oyzh.easyshell.polardbx.generator.table.PolardbxTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.object.PolardbxForeignKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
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
 * PolarDB-X 修改表时外键语句顺序测试。
 *
 * <p>与 MySQL 一致：同名外键改动必须拆成两条语句且删除在前，
 * 同一条 ALTER 里先 DROP 再 ADD 会报 Duplicate foreign key constraint name。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxForeignKeyAlterSqlTest {

    /**
     * 变更外键时先删后加
     */
    @Test
    public void changedForeignKeyDropsBeforeAdd() {
        PolardbxForeignKey foreignKey = new PolardbxForeignKey();
        foreignKey.setName("fk_7b2cc");
        foreignKey.setOriginalName("fk_7b2cc");
        foreignKey.setDbName("demo2");
        foreignKey.setTableName("t3");
        foreignKey.setColumns(new ArrayList<>(List.of("t2_id")));
        foreignKey.setReferencedDatabase("demo2");
        foreignKey.setReferencedTable("t2");
        foreignKey.setReferencedColumns(new ArrayList<>(List.of("id")));
        foreignKey.setUpdatePolicy("CASCADE");
        foreignKey.setDeletePolicy("CASCADE");
        foreignKey.initStatus();
        foreignKey.setDeletePolicy("NO ACTION");

        PolardbxTable table = new PolardbxTable();
        table.setDbName("demo2");
        table.setName("t3");
        DBTableAlertParam<PolardbxTable> param = new DBTableAlertParam<>(table);
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, PolardbxTableAlertSqlGenerator.class);

        assertEquals(sqlList.toString(), 2, sqlList.size());
        assertTrue(sqlList.get(0), sqlList.get(0).contains("DROP FOREIGN KEY `fk_7b2cc`"));
        assertFalse(sqlList.get(0), sqlList.get(0).contains("ADD CONSTRAINT"));
        assertTrue(sqlList.get(1), sqlList.get(1).contains("ADD CONSTRAINT `fk_7b2cc`"));
        assertTrue(sqlList.get(1), sqlList.get(1).contains("ON DELETE NO ACTION"));
    }
}
