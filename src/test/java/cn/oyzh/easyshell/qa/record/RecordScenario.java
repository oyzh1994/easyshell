package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.qa.CoverageMatrix;

/**
 * 记录页测试场景。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public interface RecordScenario {

    /**
     * 场景名称（矩阵行名）。
     *
     * @return 名称
     */
    String name();

    /**
     * 执行场景。
     *
     * @param driver 方言驱动
     * @param matrix 覆盖矩阵
     */
    void run(RecordDriver driver, CoverageMatrix matrix);
}
