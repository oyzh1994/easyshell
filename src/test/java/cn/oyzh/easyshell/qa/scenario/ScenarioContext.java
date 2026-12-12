package cn.oyzh.easyshell.qa.scenario;

/**
 * 场景运行上下文：在一次方言运行内，供多个步骤共享的数据。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ScenarioContext {

    /**
     * 本次运行的唯一表名前缀（避免多方言、多场景互相污染）
     */
    private final String tablePrefix;

    public ScenarioContext(String tablePrefix) {
        this.tablePrefix = tablePrefix;
    }

    /**
     * 生成表名。
     *
     * @param suffix 后缀
     * @return 表名
     */
    public String table(String suffix) {
        return this.tablePrefix + "_" + suffix;
    }
}
