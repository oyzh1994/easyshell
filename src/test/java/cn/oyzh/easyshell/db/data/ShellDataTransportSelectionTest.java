package cn.oyzh.easyshell.db.data;

import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 数据传输对象选择规则测试。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataTransportSelectionTest {

    /**
     * 执行nullSelectionKeepsLegacyAutomaticDependencyBehavior处理
     */
    @Test
    public void nullSelectionKeepsLegacyAutomaticDependencyBehavior() {
        assertTrue(ShellDataTransportSelection.contains(null, "ADDRESS_TYPE"));
    }

    /**
     * 执行emptySelectionExplicitlySelectsNothing处理
     */
    @Test
    public void emptySelectionExplicitlySelectsNothing() {
        assertFalse(ShellDataTransportSelection.contains(List.of(), "ADDRESS_TYPE"));
    }

    /**
     * 执行nonEmptySelectionMatchesOnlySelectedNames处理
     */
    @Test
    public void nonEmptySelectionMatchesOnlySelectedNames() {
        DBDataTransportObject selected = new DBDataTransportObject();
        selected.setName("ADDRESS_TYPE");

        assertTrue(ShellDataTransportSelection.contains(List.of(selected), "ADDRESS_TYPE"));
        assertFalse(ShellDataTransportSelection.contains(List.of(selected), "PHONE_TYPE"));
    }
}
