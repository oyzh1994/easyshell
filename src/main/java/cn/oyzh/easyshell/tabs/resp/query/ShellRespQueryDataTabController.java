package cn.oyzh.easyshell.tabs.resp.query;

import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.fxml.FXML;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * RESP 查询数据标签页控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespQueryDataTabController extends RichTabController {

    /**
     * 数据表格组件
     */
    @FXML
    private FXTableView<KeyValueProperty<Integer, Object>> dataTable;

    /**
     * 初始化查询数据
     *
     * @param list 数据集合
     */
    public void init(Collection<?> list) {
        List<KeyValueProperty<Integer, Object>> data = new ArrayList<>();
        int index = 1;
        for (Object o : list) {
            this.parseObject(o, index++, data);
        }
        this.dataTable.setItem(data);
    }

    /**
     * 初始化查询数据
     *
     * @param o 数据对象
     */
    public void init(Object o) {
        List<KeyValueProperty<Integer, Object>> data = new ArrayList<>();
        this.parseObject(o, 1, data);
        this.dataTable.setItem(data);
    }

    /**
     * 解析数据对象为表格数据
     *
     * @param o     数据对象
     * @param index 序号
     * @param data  表格数据集合
     */
    private void parseObject(Object o, int index, List<KeyValueProperty<Integer, Object>> data) {
        switch (o) {
            case byte[] bytes -> data.add(KeyValueProperty.of(index, new String(bytes, StandardCharsets.UTF_8)));
            case Collection<?> c -> data.add(KeyValueProperty.of(index, this.formatCollection(c)));
            case null -> data.add(KeyValueProperty.of(index, ""));
            default -> data.add(KeyValueProperty.of(index, o.toString()));
        }
    }

    /**
     * 格式化集合数据
     *
     * @param collection 集合
     * @return 格式化文本
     */
    private String formatCollection(Collection<?> collection) {
        StringBuilder builder = new StringBuilder("[");
        int index = 0;
        for (Object item : collection) {
            if (index++ > 0) {
                builder.append(", ");
            }
            if (item instanceof byte[] bytes) {
                builder.append(new String(bytes, StandardCharsets.UTF_8));
            } else {
                builder.append(item);
            }
        }
        return builder.append(']').toString();
    }
}
