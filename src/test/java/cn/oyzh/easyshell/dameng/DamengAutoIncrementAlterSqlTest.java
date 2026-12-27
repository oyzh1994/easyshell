package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦修改字段为自增时，自增语句必须在主键变更之后生成。
 *
 * <p>达梦要求自增列必须为主键约束的一部分，若先执行
 * {@code ADD COLUMN ... AUTO_INCREMENT} 后执行 {@code ADD PRIMARY KEY}，
 * 会报「AUTO_INCREMENT列必须为主键约束的一部分」。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengAutoIncrementAlterSqlTest {

    /**
     * 注册方言字段定义（应用启动时由 EasyShellApp 注册）
     */
    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
    }

    /**
     * 自增列变更且新增主键时，ADD PRIMARY KEY 必须排在 ADD COLUMN AUTO_INCREMENT 之前
     */
    @Test
    public void primaryKeyBeforeAutoIncrement() {
        DamengColumn id = column("id", "INT");
        // 模拟：原列非自增、非主键 → 现改为自增并设为主键
        id.initStatus();
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("AUTO_INCREMENT");
        assertTrue(id.isChanged());

        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t_log");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(id)));

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        int pkIndex = indexOfContaining(sqlList, "ADD PRIMARY KEY");
        int autoIndex = indexOfContaining(sqlList, "ADD COLUMN \"id\" AUTO_INCREMENT");
        assertTrue(sql, pkIndex >= 0);
        assertTrue(sql, autoIndex >= 0);
        assertTrue("ADD PRIMARY KEY 必须先于 ADD COLUMN AUTO_INCREMENT，实际 SQL:\n" + sql,
                pkIndex < autoIndex);
    }

    /**
     * 返回包含指定片段的语句序号，未找到返回 -1
     */
    private static int indexOfContaining(List<String> sqlList, String fragment) {
        for (int i = 0; i < sqlList.size(); i++) {
            if (sqlList.get(i).contains(fragment)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 构造列
     */
    private static DamengColumn column(String name, String type) {
        DamengColumn column = new DamengColumn(name);
        column.setType(type);
        column.setSchema("DEMO");
        column.setTableName("t_log");
        column.setNullable(true);
        return column;
    }
}
