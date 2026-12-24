package cn.oyzh.easyshell.query.polardb;

/**
 * PolarDB解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbExplainResult extends ShellPolardbQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
