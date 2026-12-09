package cn.oyzh.easyshell.dameng.query;

/**
 * 达梦解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengExplainResult extends ShellDamengQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }
}
