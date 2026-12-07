package cn.oyzh.easyshell.sync;

import cn.oyzh.common.util.CollectionUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.util.EntityUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * gitee gist操作器
 *
 * @author oyzh
 * @since 2025-10-11
 */
public class ShellGiteeGistOperator extends ShellGistOperator {

    /**
     * gitee gist接口地址
     */
    private static final String GITEE_API_BASE = "https://gitee.com/api/v5/gists";

    /**
     * 构造gitee gist操作器
     *
     * @param accessToken 访问令牌
     */
    public ShellGiteeGistOperator(String accessToken) {
        super(accessToken);
    }

    @Override
    public List<JSONObject> listGists() throws Exception {
        String url = GITEE_API_BASE + "?access_token=" + this.accessToken + "&page=1&per_page=100";
        HttpGet request = new HttpGet(url);
        try (CloseableHttpResponse response = this.httpClient.execute(request)) {
            String json = EntityUtils.toString(response.getEntity());
            JSONArray gists = JSON.parseArray(json);
            List<JSONObject> result = new ArrayList<>();
            for (int i = 0; i < gists.size(); i++) {
                JSONObject gist = gists.getJSONObject(i);
                result.add(gist);
            }
            return result;
        }
    }

    @Override
    public JSONObject getGist(String gistId) throws Exception {
        String url = GITEE_API_BASE + "/" + gistId + "?access_token=" + this.accessToken;
        HttpGet request = new HttpGet(url);
        try (CloseableHttpResponse response = this.httpClient.execute(request)) {
            String json = EntityUtils.toString(response.getEntity());
            return JSON.parseObject(json);
        }
    }

    @Override
    public String createGist(String description, Map<String, String> files, boolean isPublic) throws Exception {
        String url = GITEE_API_BASE + "?access_token=" + this.accessToken;
        JSONObject requestBody = new JSONObject();
        requestBody.put("description", description);
        requestBody.put("public", isPublic);
        JSONObject filesNode = new JSONObject();
        for (Map.Entry<String, String> file : files.entrySet()) {
            JSONObject fileNode = new JSONObject();
            fileNode.put("content", file.getValue());
            filesNode.put(file.getKey(), fileNode);
        }
        requestBody.put("files", filesNode);
        HttpPost request = new HttpPost(url);
        request.setHeader("Content-Type", "application/json;charset=UTF-8");
        StringEntity entity = new StringEntity(requestBody.toJSONString(), StandardCharsets.UTF_8);
        request.setEntity(entity);
        try (CloseableHttpResponse response = this.httpClient.execute(request)) {
            String json = EntityUtils.toString(response.getEntity());
            JSONObject result = JSON.parseObject(json);
            return result.getString("id");
        }
    }

    @Override
    public boolean updateGist(String gistId, String description, Map<String, String> files) throws Exception {
        String url = GITEE_API_BASE + "/" + gistId + "?access_token=" + this.accessToken;
        JSONObject requestBody = new JSONObject();
        if (description != null) {
            requestBody.put("description", description);
        }
        if (CollectionUtil.isNotEmpty(files)) {
            JSONObject filesNode = new JSONObject();
            for (Map.Entry<String, String> file : files.entrySet()) {
                JSONObject fileNode = new JSONObject();
                fileNode.put("content", file.getValue());
                filesNode.put(file.getKey(), fileNode);
            }
            requestBody.put("files", filesNode);
        }
        HttpPatch request = new HttpPatch(url);
        request.setHeader("Content-Type", "application/json;charset=utf-8");
        StringEntity entity = new StringEntity(requestBody.toJSONString(), StandardCharsets.UTF_8);
        request.setEntity(entity);
        try (CloseableHttpResponse response = this.httpClient.execute(request)) {
            return response.getStatusLine().getStatusCode() == 200;
        }
    }

    @Override
    public boolean deleteGist(String gistId) throws Exception {
        String url = GITEE_API_BASE + "/" + gistId + "?access_token=" + this.accessToken;
        HttpDelete request = new HttpDelete(url);
        try (CloseableHttpResponse response = this.httpClient.execute(request)) {
            return response.getStatusLine().getStatusCode() == 204;
        }
    }
}
