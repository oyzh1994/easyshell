package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengTypeDefinition;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.fx.db.DBDialect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · showCreateType 作用域收敛防回归。
 *
 * <p>缺陷：Oracle/DB2/达梦的 {@code showCreateType} 漏传 typeName，走全量 selectTypes。
 * selectTypes 会对匹配集里的每个类型调用 {@code getTypeDefinition}
 * （Oracle 走 DBMS_METADATA.GET_DDL），导致「取一个类型定义」却拉全库类型 DDL。
 * 反复克隆类型时类型越积越多，每次克隆都触发全库 DDL，高频 GET_DDL 放大会话游标压力，
 * 最终 DROP TYPE ... FORCE 的内部递归 SQL 撞上 open_cursors 报 ORA-01000。</p>
 *
 * <p>本矩阵用 spy 客户端捕获 showCreateType 传给 selectTypes 的参数，断言 typeName 已下发，
 * selectTypes 因此只对单个类型计算定义（零真库依赖、稳定可反向验证）。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ShowCreateTypeScopeMatrixTest {

    /** 目标类型名（克隆命名风格，贴合报错场景）。 */
    private static final String TARGET = "T_ADDRESS1_clone_d67c";

    private static DBType type(String name) {
        DBTypeBase t = new DBTypeBase(DBDialect.ORACLE);
        t.setName(name);
        t.setSchema("DEMO");
        return t;
    }

    private static ShellConnect connect() {
        ShellConnect c = new ShellConnect();
        c.setType("Oracle");
        c.setHost("127.0.0.1:31521");
        c.setUser("DEMO");
        c.setPassword("Demo2026");
        c.setDatabase("FREEPDB1");
        return c;
    }

    @Test
    public void oracleShowCreateTypeScopesToTypeName() {
        AtomicReference<DBTypeSelectParam> captured = new AtomicReference<>();
        List<OracleTypeDefinition> defs = new ArrayList<>();
        OracleTypeDefinition def = new OracleTypeDefinition();
        def.setName(TARGET);
        def.setCreateDefinition("CREATE TYPE \"" + TARGET + "\" AS OBJECT (\"V\" NUMBER)");
        defs.add(def);

        ShellOracleClient spy = new ShellOracleClient(connect()) {
            @Override
            public List<OracleTypeDefinition> selectTypes(DBTypeSelectParam param) {
                captured.set(param);
                // 模拟真实 selectTypes 的过滤：无 typeName 时返回全量（含干扰项），有时只返回匹配项
                if (param.getTypeName() == null) {
                    OracleTypeDefinition other = new OracleTypeDefinition();
                    other.setName("OTHER_TYPE");
                    other.setCreateDefinition("CREATE TYPE \"OTHER_TYPE\" AS OBJECT (\"X\" NUMBER)");
                    return List.of(other, def);
                }
                return defs;
            }
        };

        String ddl = spy.showCreateType(type(TARGET));
        assertNotNull("应返回目标类型定义", ddl);
        assertTrue("应返回目标类型 DDL: " + ddl, ddl.contains(TARGET));
        DBTypeSelectParam param = captured.get();
        assertNotNull("showCreateType 必须调用 selectTypes", param);
        assertEquals("showCreateType 必须把 typeName 下发到 selectTypes，否则会全库拉 DDL",
                TARGET, param.getTypeName());
    }

    @Test
    public void db2ShowCreateTypeScopesToTypeName() {
        AtomicReference<DBTypeSelectParam> captured = new AtomicReference<>();
        List<Db2TypeDefinition> defs = new ArrayList<>();
        Db2TypeDefinition def = new Db2TypeDefinition();
        def.setName(TARGET);
        def.setCreateDefinition("CREATE TYPE \"" + TARGET + "\" AS OBJECT (\"V\" NUMBER)");
        defs.add(def);

        ShellDb2Client spy = new ShellDb2Client(connect()) {
            @Override
            public List<Db2TypeDefinition> selectTypes(DBTypeSelectParam param) {
                captured.set(param);
                return defs;
            }
        };

        String ddl = spy.showCreateType(type(TARGET));
        assertNotNull(ddl);
        DBTypeSelectParam param = captured.get();
        assertNotNull(param);
        assertEquals("DB2 showCreateType 必须下发 typeName", TARGET, param.getTypeName());
    }

    @Test
    public void damengShowCreateTypeScopesToTypeName() {
        AtomicReference<DBTypeSelectParam> captured = new AtomicReference<>();
        List<DamengTypeDefinition> defs = new ArrayList<>();
        DamengTypeDefinition def = new DamengTypeDefinition();
        def.setName(TARGET);
        def.setCreateDefinition("CREATE TYPE \"" + TARGET + "\" AS OBJECT (\"V\" NUMBER)");
        defs.add(def);

        ShellDamengClient spy = new ShellDamengClient(connect()) {
            @Override
            public List<DamengTypeDefinition> selectTypes(DBTypeSelectParam param) {
                captured.set(param);
                return defs;
            }
        };

        String ddl = spy.showCreateType(type(TARGET));
        assertNotNull(ddl);
        DBTypeSelectParam param = captured.get();
        assertNotNull(param);
        assertEquals("达梦 showCreateType 必须下发 typeName", TARGET, param.getTypeName());
    }
}
