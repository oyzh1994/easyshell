package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * 数据库测试矩阵 · H2 检查约束回读显示形态（bug 登记：命名 CHECK 不显示）。
 *
 * <p>缺陷背景：H2 的 {@code SCRIPT} 把 CHECK 回显为
 * {@code ALTER TABLE ... ADD CONSTRAINT "SCHEMA"."CK_XXX" CHECK(...) NOCHECK}。
 * {@code checks()} 能正确解析 clause，但旧版 {@code enrichColumnChecks} 把所有只引用
 * 单列的约束都回填到字段属性，显式命名的表级 CHECK（如 CK_STATUS）随即被
 * {@code checksExcludingColumns} 从表设计页「检查」页签排除 —— 约束存在却不显示。</p>
 *
 * <p>修复：只回填 H2 自动命名（{@code CONSTRAINT_xxxx}）的列级 check；显式命名的
 * CHECK 保留在「检查」页签。真库行为回归由 {@code H2CheckReadbackTest} 覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class CheckDefinitionDialectMatrixTest {

    /**
     * H2 check 回读形态矩阵：命名 CHECK 不回填（显示）/ 自动名 check 回填（字段属性）。
     */
    @Test
    public void h2CheckReadbackShapeMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();

        // 形态 1：显式命名的单列 CHECK（init.sql / 用户在检查页签新建）必须保留在检查页签。
        H2Column statusColumn = new H2Column("STATUS");
        H2Check named = new H2Check("CK_STATUS");
        named.setClause("\"STATUS\" IN('NEW','CLOSED')");
        H2ColumnDefinitionParser.enrichColumnChecks(List.of(statusColumn), List.of(named));
        boolean namedKeptInTab = statusColumn.getCheckName() == null;
        matrix.record("h2-check:named-single-column", "H2",
                namedKeptInTab ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                namedKeptInTab ? "显式命名 CHECK 不回填到列，保留在检查页签"
                        : "显式命名 CHECK 被回填到列并从检查页签排除（不显示）");

        // 形态 2：H2 自动命名的单列 check（用户经字段属性设置、ADD CHECK 保存）仍回填到列。
        H2Column amountColumn = new H2Column("AMOUNT");
        H2Check auto = new H2Check("CONSTRAINT_385");
        auto.setClause("\"AMOUNT\" >= 0");
        H2ColumnDefinitionParser.enrichColumnChecks(List.of(amountColumn), List.of(auto));
        boolean autoBackfilled = amountColumn.getCheckName() != null && amountColumn.getCheck() != null;
        matrix.record("h2-check:auto-single-column", "H2",
                autoBackfilled ? CoverageMatrix.Status.PASS : CoverageMatrix.Status.FAIL,
                autoBackfilled ? "自动名列级 check 回填到字段属性，不在检查页签重复显示"
                        : "自动名列级 check 未回填，字段属性 check 丢失");

        // 非 H2 方言无此 SCRIPT/回填形态，显式 SKIP，杜绝静默跳过。
        for (DBDialect dialect : DBDialect.values()) {
            if (dialect == DBDialect.H2) {
                continue;
            }
            matrix.record("h2-check:named-single-column", dialect.name(), CoverageMatrix.Status.SKIP,
                    "单列 CHECK 回填字段属性并由 SCRIPT 回显是 H2 表设计页独有形态");
            matrix.record("h2-check:auto-single-column", dialect.name(), CoverageMatrix.Status.SKIP,
                    "H2 自动约束名 CONSTRAINT_xxxx 为 H2 独有");
        }
        assertMatrix(matrix, "H2 检查约束回读显示形态矩阵");
    }

    private static void assertMatrix(CoverageMatrix matrix, String title) {
        System.out.println(matrix.render(title));
        assertFalse("矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }
}
