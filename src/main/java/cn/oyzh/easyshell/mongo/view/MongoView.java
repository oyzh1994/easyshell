package cn.oyzh.easyshell.mongo.view;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MongoDB 视图。
 *
 * @author oyzh
 * @since 2026-11-26
 */
public class MongoView implements DBName, ObjectComparator<MongoView>, ObjectCopier<MongoView> {

    /**
     * 获取Dialect。
     *
     * @return 处理结果。
     */
    public DBDialect getDialect() {
        return DBDialect.MONGODB;
    }

    /**
     * 视图名称
     */
    private String name;

    /**
     * 数据库名称
     */
    private String dbName;

    /**
     * 源集合或视图名称
     */
    private String viewOn;

    /**
     * 聚合管道
     */
    private List<Document> pipeline;

    /**
     * 从 MongoDB listCollections 文档构建视图对象。
     *
     * @param info listCollections 文档
     * @return 视图对象
     */
    public static MongoView from(Document info) {
        MongoView view = new MongoView();
        if (info == null) {
            return view;
        }
        view.setName(info.getString("name"));
        Document options = info.get("options", Document.class);
        if (options != null) {
            view.setViewOn(options.getString("viewOn"));
            view.setPipeline(toDocumentList(options.get("pipeline")));
        }
        return view;
    }

    /**
     * 转换为聚合管道文档列表。
     *
     * @param value 值
     * @return 聚合管道
     */
    public static List<Document> toDocumentList(Object value) {
        List<Document> pipeline = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object item : list) {
                Document document = toDocument(item);
                if (document != null) {
                    pipeline.add(document);
                }
            }
        }
        return pipeline;
    }

    /**
     * 转换为文档
     *
     * @param value 值
     * @return 处理结果
     */
    private static Document toDocument(Object value) {
        if (value instanceof Document document) {
            return document;
        }
        if (value instanceof Map<?, ?> map) {
            Document document = new Document();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                document.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return document;
        }
        if (value instanceof org.bson.BsonDocument document) {
            return Document.parse(document.toJson());
        }
        return null;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取视图On
     *
     * @return 获取到的视图On
     */
    public String getViewOn() {
        return viewOn;
    }

    /**
     * 设置视图On
     *
     * @param viewOn 视图On
     */
    public void setViewOn(String viewOn) {
        this.viewOn = viewOn;
    }

    /**
     * 获取Pipeline
     *
     * @return 获取到的Pipeline
     */
    public List<Document> getPipeline() {
        return pipeline;
    }

    /**
     * 设置Pipeline
     *
     * @param pipeline 参数
     */
    public void setPipeline(List<Document> pipeline) {
        this.pipeline = pipeline;
    }

    /**
     * 是否为新视图。
     *
     * @return 是否为新视图
     */
    public boolean isNew() {
        return StringUtil.isBlank(this.name);
    }

    @Override
    public boolean compare(MongoView view) {
        if (view == null) {
            return false;
        }
        if (view == this) {
            return true;
        }
        return StringUtil.equals(this.name, view.name)
                && StringUtil.equals(this.dbName, view.dbName);
    }

    @Override
    public void copy(MongoView view) {
        if (view != null) {
            this.setName(view.name);
            this.setDbName(view.dbName);
            this.setViewOn(view.viewOn);
            this.setPipeline(view.pipeline);
        }
    }
}
