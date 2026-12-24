package cn.oyzh.easyshell.query.oceanbase;

/**
 * OceanBase解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseExplainResult extends ShellOceanbaseQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
