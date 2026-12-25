package cn.oyzh.easyshell.query.polardbx;

/**
 * PolarDB-X解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxExplainResult extends ShellPolardbxQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
