package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;

/**
 * 数据库测试工具：场景接口。
 *
 * <p>一个场景用与方言无关的写法描述一类表编辑行为，内部通过 {@link DbDriver}
 * 完成方言特定动作，并把每一步结果写进 {@link CoverageMatrix}。新增场景只需实现
 * 本接口并注册，即可在所有已接入方言上运行。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface Scenario {

    /**
     * 场景名（矩阵行名）
     *
     * @return 场景名
     */
    String name();

    /**
     * 执行场景。
     *
     * @param driver  方言适配器
     * @param matrix  覆盖矩阵
     * @param context 本次运行的共享上下文（如测试表名）
     */
    void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context);
}
