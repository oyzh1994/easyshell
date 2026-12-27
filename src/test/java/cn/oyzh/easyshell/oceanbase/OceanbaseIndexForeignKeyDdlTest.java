package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.oceanbase.generator.table.OceanbaseTableAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseForeignKey;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseIndex;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * OceanBase 索引重建与外键依赖顺序测试。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class OceanbaseIndexForeignKeyDdlTest {

    @Test
    public void detachesForeignKeyBeforeDroppingSupportedIndex() {
        OceanbaseTable table = new OceanbaseTable();
        table.setDbName("demo");
        table.setName("object_test");

        OceanbaseIndex index = new OceanbaseIndex();
        index.setDbName("demo");
        index.setTableName("object_test");
        index.setName("idx_owner_code");
        index.setOriginalName("idx_owner_code");
        index.setUnique(false);
        index.setType("NORMAL");
        index.setMethod("BTREE");
        // 先建立原始列快照，再模拟界面把索引列改成 qty。
        index.setColumns(new ArrayList<>(List.of(new DBIndexColumn("owner_code"))));
        index.getColumns().clear();
        index.addColumn("qty");
        index.setChanged(true);

        OceanbaseForeignKey foreignKey = new OceanbaseForeignKey();
        foreignKey.setDbName("demo");
        foreignKey.setTableName("object_test");
        foreignKey.setName("fk_owner");
        foreignKey.addColumn("owner_code");
        foreignKey.setReferencedDatabase("demo");
        foreignKey.setReferencedTable("object_test");
        foreignKey.addReferencedColumn("code");
        foreignKey.setDeletePolicy("SET NULL");
        foreignKey.setUpdatePolicy("CASCADE");

        DBTableAlertParam<OceanbaseTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<>(List.of()));
        param.setIndexes(DBIndexs.of(List.of(index)));
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of()));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                param, OceanbaseTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        int fkDrop = indexOf(sql, "DROP FOREIGN KEY `fk_owner`");
        int indexDrop = indexOf(sql, "DROP INDEX `idx_owner_code`");
        int indexAdd = indexOf(sql, "ADD INDEX `idx_owner_code`");
        int fkAdd = indexOf(sql, "ADD CONSTRAINT `fk_owner`");

        assertTrue(sql, fkDrop >= 0);
        assertTrue(sql, indexDrop >= 0);
        assertTrue(sql, indexAdd >= 0);
        assertTrue(sql, fkAdd >= 0);
        assertTrue(sql, fkDrop < indexDrop);
        assertTrue(sql, indexDrop < indexAdd);
        assertTrue(sql, indexAdd < fkAdd);
        assertTrue(sql, sql.contains("FOREIGN KEY (`owner_code`)"));
    }

    private static int indexOf(String sql, String fragment) {
        return sql.indexOf(fragment);
    }
}
