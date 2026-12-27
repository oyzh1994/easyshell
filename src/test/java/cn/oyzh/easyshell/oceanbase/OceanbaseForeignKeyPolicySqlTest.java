package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseForeignKey;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * OceanBase 外键动作 SQL 归一化测试。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class OceanbaseForeignKeyPolicySqlTest {

    @Test
    public void normalizeUnderscorePolicyInRestoreSql() {
        OceanbaseForeignKey foreignKey = new OceanbaseForeignKey();
        foreignKey.setName("fk_demo_parent");
        foreignKey.setTableName("object_test");
        foreignKey.setDbName("demo");
        foreignKey.addColumn("parent_code");
        foreignKey.setReferencedTable("object_test");
        foreignKey.setReferencedDatabase("demo");
        foreignKey.addReferencedColumn("code");
        // OceanBase information_schema.REFERENTIAL_CONSTRAINTS 的真实返回形式
        foreignKey.setDeletePolicy("SET_NULL");
        foreignKey.setUpdatePolicy("NO_ACTION");

        String sql = ShellDdlHelper.foreignKeyAddSql(
                "demo", "object_test", foreignKey, DBDialect.OCEANBASE, false);

        assertTrue(sql, sql.contains("ON DELETE SET NULL"));
        assertTrue(sql, sql.contains("ON UPDATE NO ACTION"));
        assertFalse(sql.contains("SET_NULL"));
        assertFalse(sql.contains("NO_ACTION"));
    }
}
