package cn.oyzh.easyshell.mongo.condition;

import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.i18n.I18nHelper;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.Arrays;

/**
 * 包含条件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoNotEmptyCondition extends MongoCondition {

    public final static MongoNotEmptyCondition INSTANCE = new MongoNotEmptyCondition();

    /**
     * 构造MongoNotEmptyCondition实例
     */
    public MongoNotEmptyCondition() {
        super(I18nHelper.notIsEmpty(), "!=''", false);
    }

    @Override
    public Bson wrapCondition(String columnName, Object condition) {
        Bson bson1;
        if (ShellMongoUtil.ID.equals(columnName)) {
            bson1 = Filters.expr(
                    new Document("$ne", Arrays.asList(
                            new Document("$toString", "$_id"),
                            ""
                    ))
            );
        } else {
            bson1 = Filters.ne(columnName,"");
        }
        return bson1;
    }

}
