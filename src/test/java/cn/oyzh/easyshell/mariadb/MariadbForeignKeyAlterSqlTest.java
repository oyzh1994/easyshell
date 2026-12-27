package cn.oyzh.easyshell.mariadb;

import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbForeignKey;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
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
 * MariaDB 修改表时外键语句顺序测试。
 *
 * <p>与 MySQL 一致：同名外键改动必须拆成两条语句且删除在前，
 * 同一条 ALTER 里先 DROP 再 ADD 会报 Duplicate foreign key constraint name。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MariadbForeignKeyAlterSqlTest {

    /**
     * 变更外键时先删后加
     */
    @Test
    public void changedForeignKeyDropsBeforeAdd() {
        MariadbForeignKey foreignKey = new MariadbForeignKey();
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

        MariadbTable table = new MariadbTable();
        table.setDbName("demo2");
        table.setName("t3");
        DBTableAlertParam<MariadbTable> param = new DBTableAlertParam<>(table);
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, MariadbTableAlertSqlGenerator.class);

        assertEquals(sqlList.toString(), 2, sqlList.size());
        assertTrue(sqlList.get(0), sqlList.get(0).contains("DROP FOREIGN KEY `fk_7b2cc`"));
        assertFalse(sqlList.get(0), sqlList.get(0).contains("ADD CONSTRAINT"));
        assertTrue(sqlList.get(1), sqlList.get(1).contains("ADD CONSTRAINT `fk_7b2cc`"));
        assertTrue(sqlList.get(1), sqlList.get(1).contains("ON DELETE NO ACTION"));
    }
}
