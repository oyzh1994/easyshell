package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.view.DamengViewAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.view.DamengViewCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦视图不支持 Oracle 的 BEQUEATH 子句，安全性字段必须被忽略。
 */
public class DamengViewBequeathTest {

    @Test
    public void createViewIgnoresSecurityType() {
        DamengView view = view();
        DBViewCreateParam<DamengView> param = new DBViewCreateParam<>(view);
        param.setSchema("DEMO");
        param.setView(view);

        String sql = DamengViewCreateSqlGenerator.generateSqlSingle(param);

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

        String sql = DamengViewAlertSqlGenerator.generateSqlSingle(param);

        assertTrue(sql, sql.startsWith("CREATE OR REPLACE  VIEW \"DEMO\".\"v1\" AS"));
        assertFalse("达梦不支持 BEQUEATH", sql.contains("BEQUEATH"));
        assertTrue("WITH READ ONLY 达梦支持，应保留", sql.contains("WITH READ ONLY"));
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
