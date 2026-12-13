package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.qa.CoverageMatrix;

/**
 * 终端协议测试矩阵：场景接口。
 *
 * <p>一个场景用与协议无关的写法描述一类终端行为，内部通过 {@link TermDriver}
 * 完成协议特定动作，并把每一步结果写进 {@link CoverageMatrix}。某个协议不具备
 * 该能力时显式记录 SKIP，不做静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public interface TermScenario {

    /**
     * 场景名（矩阵行名）。
     *
     * @return 场景名
     */
    String name();

    /**
     * 执行场景。
     *
     * @param driver 协议适配器
     * @param matrix 覆盖矩阵
     */
    void run(TermDriver driver, CoverageMatrix matrix);
}
