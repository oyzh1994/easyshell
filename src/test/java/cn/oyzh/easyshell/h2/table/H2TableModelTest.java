package cn.oyzh.easyshell.h2.table;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.easyshell.h2.index.H2Index;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.h2.trigger.H2Trigger;

import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.h2.check.H2Check;
import cn.oyzh.easyshell.h2.column.H2Column;
import cn.oyzh.easyshell.h2.foreignKey.H2ForeignKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObjects;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * H2 表编辑模型测试。
 */
public class H2TableModelTest {

    @Test
    public void shouldKeepStructuredDataInCreateTableParam() {
        H2Column id = new H2Column("ID");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);

        H2Check check = new H2Check("CK_VALUE");
        check.setClause("VALUE > 0");

        H2ForeignKey foreignKey = new H2ForeignKey("FK_OWNER");
        foreignKey.setColumns(new ArrayList<>(List.of("OWNER_ID")));
        foreignKey.setReferencedTable("OWNER");
        foreignKey.setReferencedColumns(new ArrayList<>(List.of("ID")));

        H2Table table = new H2Table("ITEM");
        table.setDbName("PUBLIC");

        ShellTableCreateParam<H2Table, H2Column, H2Check, H2Index, H2Trigger, H2ForeignKey> param = new ShellTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<H2Column>(List.of(id)));
        param.setChecks(DBChecks.of(List.of(check)));
        param.setForeignKeys(DBForeignKeys.of(List.of(foreignKey)));

        assertEquals(1, param.getColumns().size());
        assertEquals(1, param.getChecks().size());
        assertEquals(1, param.getForeignKeys().size());
        assertTrue(param.getColumns().hasPrimaryKey());
        assertTrue(param.getColumns().hasAutoIncrement());
    }

    @Test
    public void shouldCopyTableWithoutStructuredCollections() {
        H2Table source = new H2Table("SOURCE");
        source.setDbName("PUBLIC");
        source.setComment("source");

        H2Table target = new H2Table();
        target.copy(source);

        assertEquals("SOURCE", target.getName());
        assertEquals("PUBLIC", target.getDbName());
        assertEquals("source", target.getComment());
    }
}
