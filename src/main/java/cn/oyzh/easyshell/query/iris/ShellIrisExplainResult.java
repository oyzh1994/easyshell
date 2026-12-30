package cn.oyzh.easyshell.query.iris;

/**
 * InterSystems IRIS解释结果
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisExplainResult extends ShellIrisQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }
}
