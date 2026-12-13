package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦序列传输/导入 DDL 归一化测试。
 *
 * <p>用户日志：数据传输时回放 DBMS_METADATA.GET_DDL 得到的
 * {@code CREATE SEQUENCE ... START WITH 1 MAXVALUE 999999 MINVALUE 1 CYCLE CACHE 10 NOORDER}
 * 报 {@code -3605 MINVALUE 不能大于当前值/MAXVALUE不能小于当前值}。
 * 达梦用内部已发放值（START WITH - INCREMENT）校验边界，初值等于/小于 MINVALUE
 * 或大于等于 MAXVALUE 均被拒绝（与 dexp/dimp 已知问题同类）。归一化后边界必须
 * 与 START WITH 保持严格间隔，同时保留其余选项与大小写。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengSequenceTransportDdlTest {

    /**
     * 用户日志原始 DDL：START WITH 与 MINVALUE 相等，必须把 MINVALUE 下调 1 形成严格间隔
     */
    @Test
    public void equalStartAndMinIsNormalized() {
        String ddl = "CREATE SEQUENCE \"seq_order\"\n"
                + "INCREMENT BY 1\nSTART WITH 1\nMAXVALUE 999999\nMINVALUE 1\nCYCLE\nCACHE 10\nNOORDER\n;";
        String normalized = ShellDamengUtil.normalizeSequenceCreateDdl(ddl);
        assertTrue("MINVALUE 应下调为 0: " + normalized,
                normalized.contains("MINVALUE 0"));
        assertFalse("不应残留 MINVALUE 1: " + normalized,
                normalized.contains("MINVALUE 1"));
        assertTrue("START WITH 必须原样保留: " + normalized, normalized.contains("START WITH 1"));
        assertTrue("MAXVALUE 必须原样保留: " + normalized, normalized.contains("MAXVALUE 999999"));
        assertTrue("CYCLE 必须原样保留: " + normalized, normalized.contains("CYCLE"));
        assertTrue("CACHE 必须原样保留: " + normalized, normalized.contains("CACHE 10"));
        assertTrue("NOORDER 必须原样保留: " + normalized, normalized.contains("NOORDER"));
        assertTrue("INCREMENT 必须原样保留: " + normalized, normalized.contains("INCREMENT BY 1"));
    }

    /**
     * 社区 dexp/dimp 案例：START WITH 远小于 MINVALUE，MINVALUE 降到 START WITH - 1
     */
    @Test
    public void startBelowMinIsNormalized() {
        String ddl = "CREATE SEQUENCE \"SEQ_HNZWFUGS\" INCREMENT BY 1 START WITH 165412871 "
                + "MAXVALUE 9223372036854775807 MINVALUE 2200000000000000001 NOCYCLE NOCACHE NOORDER;";
        String normalized = ShellDamengUtil.normalizeSequenceCreateDdl(ddl);
        assertTrue("MINVALUE 应降到 START WITH - 1: " + normalized,
                normalized.contains("MINVALUE 165412870"));
        assertTrue("MAXVALUE 不应被改动: " + normalized,
                normalized.contains("MAXVALUE 9223372036854775807"));
        assertTrue("START WITH 不应被改动: " + normalized, normalized.contains("START WITH 165412871"));
    }

    /**
     * 社区 dexp/dimp 案例：CYCLE 回绕导致 START WITH 为负数且低于 MINVALUE
     */
    @Test
    public void negativeStartBelowMinIsNormalized() {
        String ddl = "CREATE SEQUENCE \"SEQ_YZHTLIC\" INCREMENT BY 1 START WITH -330301439 "
                + "MAXVALUE 9223372036854775807 MINVALUE 1 NOCYCLE CACHE 20 NOORDER;";
        String normalized = ShellDamengUtil.normalizeSequenceCreateDdl(ddl);
        assertTrue("MINVALUE 应降到 START WITH - 1: " + normalized,
                normalized.contains("MINVALUE -330301440"));
        assertTrue("START WITH 不应被改动: " + normalized, normalized.contains("START WITH -330301439"));
    }

    /**
     * START WITH 大于等于 MAXVALUE，MAXVALUE 升到 START WITH + 1
     */
    @Test
    public void startAtOrAboveMaxIsNormalized() {
        String atMax = "CREATE SEQUENCE S START WITH 999999 MAXVALUE 999999 MINVALUE 1;";
        assertEquals("MAXVALUE 应升到 START WITH + 1",
                "CREATE SEQUENCE S START WITH 999999 MAXVALUE 1000000 MINVALUE 1;",
                ShellDamengUtil.normalizeSequenceCreateDdl(atMax));

        String aboveMax = "CREATE SEQUENCE S START WITH 1000000 MAXVALUE 999999 MINVALUE 1;";
        assertEquals("MAXVALUE 应升到 START WITH + 1",
                "CREATE SEQUENCE S START WITH 1000000 MAXVALUE 1000001 MINVALUE 1;",
                ShellDamengUtil.normalizeSequenceCreateDdl(aboveMax));
    }

    /**
     * START WITH 严格位于边界内时不得改动任何字节
     */
    @Test
    public void inRangeDdlIsUntouched() {
        String ddl = "CREATE SEQUENCE S INCREMENT BY 2 START WITH 5 MAXVALUE 100 MINVALUE 1 CYCLE CACHE 2 NOORDER;";
        assertEquals("合法 DDL 必须原样返回", ddl, ShellDamengUtil.normalizeSequenceCreateDdl(ddl));
    }

    /**
     * 无 START WITH 或数值无法解析时原样返回，交由数据库给出原始错误
     */
    @Test
    public void unparseableDdlIsUntouched() {
        String noStart = "CREATE SEQUENCE S MAXVALUE 100 MINVALUE 200;";
        assertEquals("无 START WITH 应原样返回", noStart,
                ShellDamengUtil.normalizeSequenceCreateDdl(noStart));
        String noMin = "CREATE SEQUENCE S START WITH 1 MAXVALUE 100;";
        assertEquals("无 MINVALUE 应原样返回", noMin,
                ShellDamengUtil.normalizeSequenceCreateDdl(noMin));
        String empty = "";
        assertEquals("空 SQL 应原样返回", empty, ShellDamengUtil.normalizeSequenceCreateDdl(empty));
    }

    /**
     * 只识别独立的 MINVALUE/MAXVALUE 关键字，不能误伤 NOMINVALUE/NOMAXVALUE
     */
    @Test
    public void noValueKeywordsAreNotTouched() {
        String ddl = "CREATE SEQUENCE S START WITH 1 NOMAXVALUE NOMINVALUE NOCYCLE NOCACHE;";
        assertEquals("NOMINVALUE/NOMAXVALUE 不应被改写", ddl,
                ShellDamengUtil.normalizeSequenceCreateDdl(ddl));
    }
}
