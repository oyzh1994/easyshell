package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;

/**
 * 达梦存储过程高级特征 SQL 生成测试。
 *
 * <p>用户日志：过程设计页勾选 PARALLEL_ENABLE 保存，达梦在 PARALLEL_ENABLE 处报
 * “语法分析出错”。真库验证：达梦 DM8 的 CREATE PROCEDURE 不接受 PARALLEL_ENABLE
 * （任何参数形式、是否带 AUTHID、何种顺序均失败），与函数不同（函数支持 PARALLEL_ENABLE）。
 * 本测试锁定两个过程生成器不再输出该特征，即便旧数据 characteristic 仍残留。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengProcedureCharacteristicTest {

    @Test
    public void createGeneratorOmitsParallelEnableEvenIfCharacteristicRetained() {
        String sql = createSql("PARALLEL_ENABLE", "DEFINER");
        assertFalse("CREATE PROCEDURE 不应输出 PARALLEL_ENABLE", sql.contains("PARALLEL_ENABLE"));
        assertTrue("AUTHID 仍应输出", sql.contains("AUTHID DEFINER"));
    }

    @Test
    public void alertGeneratorOmitsParallelEnableEvenIfCharacteristicRetained() {
        String sql = alertSql("PARALLEL_ENABLE", "DEFINER");
        assertFalse("CREATE OR REPLACE PROCEDURE 不应输出 PARALLEL_ENABLE", sql.contains("PARALLEL_ENABLE"));
        assertTrue("AUTHID 仍应输出", sql.contains("AUTHID DEFINER"));
    }

    @Test
    public void nullCharacteristicStillEmitsAuthId() {
        String sql = alertSql(null, "INVOKER");
        assertFalse(sql.contains("PARALLEL_ENABLE"));
        assertTrue(sql.contains("AUTHID INVOKER"));
        assertTrue("仍应生成过程体", sql.contains("AS"));
    }

    private static DamengProcedure procedure(String characteristic, String securityType) {
        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema("DEMO");
        procedure.setName("PX_FEATURE");
        procedure.setCharacteristic(characteristic);
        procedure.setSecurityType(securityType);
        procedure.setDefinition("BEGIN NULL; END;");
        return procedure;
    }

    private static String createSql(String characteristic, String securityType) {
        DBProcedureCreateParam<DamengProcedure> param = new DBProcedureCreateParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setProcedure(procedure(characteristic, securityType));
        return DBProcedureCreateSqlGenerator.generateSqlSingle(param, DamengProcedureCreateSqlGenerator.class);
    }

    private static String alertSql(String characteristic, String securityType) {
        DBProcedureAlertParam<DamengProcedure> param = new DBProcedureAlertParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setProcedure(procedure(characteristic, securityType));
        return DBProcedureAlertSqlGenerator.generateSqlSingle(param, DamengProcedureAlertSqlGenerator.class);
    }
}
