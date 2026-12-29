package cn.oyzh.easyshell.query.dolt;

/**
 * dolt解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDoltExplainResult extends ShellDoltQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
