package cn.oyzh.easyshell.oracle.query;

/**
 * Oracle解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleExplainResult extends ShellOracleQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
