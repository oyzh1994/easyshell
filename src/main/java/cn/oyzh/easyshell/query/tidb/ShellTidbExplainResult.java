package cn.oyzh.easyshell.query.tidb;

/**
 * tidb解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTidbExplainResult extends ShellTidbQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
