package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.view.DamengViewAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * 达梦视图不支持 Oracle 的 BEQUEATH 子句，安全性字段必须被忽略。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengViewBequeathTest {

    @Test
    public void createViewIgnoresSecurityType() {
        DamengView view = view();
        DBViewCreateParam<DamengView> param = new DBViewCreateParam<>(view);
        param.setSchema("DEMO");
        param.setView(view);

        String sql = DBViewCreateSqlGenerator.generateSqlSingle(param, DamengViewCreateSqlGenerator.class);

        assertTrue(sql, sql.startsWith("CREATE VIEW \"DEMO\".\"v1\" AS"));
        assertFalse("达梦不支持 BEQUEATH", sql.contains("BEQUEATH"));
        assertTrue("WITH READ ONLY 达梦支持，应保留", sql.contains("WITH READ ONLY"));
    }

    @Test
    public void alertViewIgnoresSecurityType() {
        DamengView view = view();
        DBViewAlertParam<DamengView> param = new DBViewAlertParam<>(view);
        param.setSchema("DEMO");
        param.setView(view);

        String sql = DBViewAlertSqlGenerator.generateSqlSingle(param, DamengViewAlertSqlGenerator.class);

        assertTrue(sql, sql.startsWith("CREATE OR REPLACE  VIEW \"DEMO\".\"v1\" AS"));
        assertFalse("达梦不支持 BEQUEATH", sql.contains("BEQUEATH"));
        assertTrue("WITH READ ONLY 达梦支持，应保留", sql.contains("WITH READ ONLY"));
    }

    @Test
    public void readOnlyModeFollowsExplicitDdlClause() {
        assertFalse("DDL 带 WITH READ ONLY 时应回显只读",
                ShellDamengClient.resolveViewUpdatable("Y", "CREATE VIEW \"DEMO\".\"v2\" AS SELECT 1 WITH READ ONLY;"));
        assertTrue("DDL 无 WITH READ ONLY 时应回显非只读，忽略 DM 派生只读位",
                ShellDamengClient.resolveViewUpdatable("Y", "CREATE VIEW \"DEMO\".\"v2\" AS SELECT 1;"));
        assertFalse("没有 DDL 时仍按字典 READ_ONLY 兜底",
                ShellDamengClient.resolveViewUpdatable("Y", null));
        assertTrue("没有 DDL 且 READ_ONLY=N 时为非只读",
                ShellDamengClient.resolveViewUpdatable("N", null));
    }

    @Test
    public void updatableViewDoesNotAppendReadOnly() {
        DamengView view = view();
        view.setUpdatable(true);
        DBViewCreateParam<DamengView> param = new DBViewCreateParam<>(view);
        param.setSchema("DEMO");
        param.setView(view);

        String sql = DBViewCreateSqlGenerator.generateSqlSingle(param, DamengViewCreateSqlGenerator.class);

        assertFalse("非只读视图不应带 WITH READ ONLY", sql.contains("WITH READ ONLY"));
        assertFalse("达梦不支持 BEQUEATH", sql.contains("BEQUEATH"));
    }

    private static DamengView view() {
        DamengView view = new DamengView();
        view.setSchema("DEMO");
        view.setName("v1");
        view.setSecurityType("CURRENT_USER");
        view.setUpdatable(false);
        view.setDefinition("SELECT id FROM complex_types");
        return view;
    }
}
