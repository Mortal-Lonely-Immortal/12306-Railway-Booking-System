package com.next.rag.controller;

import com.next.common.JsonData;
import com.next.rag.service.DocumentIngestService;
import com.next.rag.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * RAG 知识库接口（Rag = Retrieval-Augmented Generation 检索增强生成）
 *
 * 提供三个接口：
 *   POST /rag/ingest     摄入一份知识文档（切块→向量化→存库）
 *   POST /rag/chat       基于知识库问答（检索→拼提示词→LLM 生成）
 *   GET  /rag/documents  列出已摄入的文档（验证知识库里有啥）
 *
 * 用 @RestController（不是普通 @Controller）：
 *   因为这里只返回 JSON（JsonData 统一格式），不跳转 JSP 页面。
 */
@RestController                                     // 声明 REST 接口类（方法返回值直接序列化成 JSON）
@RequestMapping("/rag")                             // 所有接口都以 /rag 开头
public class RagController {

    @Autowired
    private DocumentIngestService ingestService;     // 文档摄入服务

    @Autowired
    private RagService ragService;                   // RAG 问答服务

    @Autowired
    @Qualifier("ragJdbcTemplate")                    // 查询已摄入文档列表用 PostgreSQL 的 JdbcTemplate
    private JdbcTemplate ragJdbcTemplate;

    /** 管理接口的鉴权密钥：只有带正确 X-Admin-Key 请求头的人才能写入/查看知识库 */
    @Value("${rag.admin-key}")
    private String adminKey;

    /** 管理密钥放在哪个请求头里 */
    private static final String ADMIN_KEY_HEADER = "X-Admin-Key";

    /**
     * 摄入一份知识文档
     *
     * 请求体 JSON：{"title":"退改签规则","category":"退改签","content":"退票规则是……"}
     * 返回：{"ret":true,"code":0,"data":{"chunkCount":8}}
     */
    @PostMapping("/ingest")
    public JsonData ingest(@RequestBody Map<String, String> body, HttpServletRequest request) {
        // 鉴权：没有正确管理密钥的请求直接拒绝，防止任何人往知识库灌数据
        if (!hasAdminPermission(request)) {
            return JsonData.fail("无权限：管理密钥缺失或错误");
        }
        String title = body.get("title");
        String category = body.get("category");
        String content = body.get("content");

        // 防御性校验：三个字段都不能为空，缺一个就直接返回错误，避免存进脏数据
        if (title == null || title.isBlank()) {
            return JsonData.fail("文档标题不能为空");
        }
        if (category == null || category.isBlank()) {
            return JsonData.fail("文档分类不能为空");
        }
        if (content == null || content.isBlank()) {
            return JsonData.fail("文档内容不能为空");
        }

        try {
            int chunkCount = ingestService.ingest(title, category, content);
            return JsonData.success(Map.of("chunkCount", chunkCount));
        } catch (Exception e) {
            // 摄入失败（向量化接口挂了、数据库断了等），把错误信息返回给前端
            return JsonData.fail("摄入失败：" + e.getMessage());
        }
    }

    /**
     * 知识库问答
     *
     * 请求体 JSON：{"query":"火车票可以改签几次？"}
     * 返回：{"ret":true,"code":0,"data":{"answer":"……"}}
     */
    @PostMapping("/chat")
    public JsonData chat(@RequestBody Map<String, String> body) {
        String query = body.get("query");
        if (query == null || query.isBlank()) {
            return JsonData.fail("问题不能为空");
        }
        try {
            String answer = ragService.answer(query);
            return JsonData.success(Map.of("answer", answer));
        } catch (Exception e) {
            return JsonData.fail("问答失败：" + e.getMessage());
        }
    }

    /**
     * 列出已摄入的文档（用于验证知识库内容）
     *
     * 返回：{"ret":true,"code":0,"data":[{"id":1,"title":"退改签规则","category":"退改签","chunkCount":8}]}
     */
    @GetMapping("/documents")
    public JsonData listDocuments(HttpServletRequest request) {
        if (!hasAdminPermission(request)) {
            return JsonData.fail("无权限：管理密钥缺失或错误");
        }
        // 一条 SQL 统计每份文档切了多少块：标题/分类存在 metadata JSONB 里，用 ->> 取出来按此分组
        String sql =
                "SELECT metadata->>'title' AS title, metadata->>'category' AS category, COUNT(*) AS chunk_count " +
                "FROM embedding_store " +
                "GROUP BY metadata->>'title', metadata->>'category' " +
                "ORDER BY title";

        List<Map<String, Object>> docs = ragJdbcTemplate.queryForList(sql);
        return JsonData.success(docs);
    }

    /**
     * 校验管理密钥（鉴权）：请求头 X-Admin-Key 必须等于配置的 rag.admin-key
     *
     * 为什么用"管理密钥"而不是"登录用户"？
     *   /rag/ingest、/rag/documents 是管理知识库的操作，应该只有"管理员"能做。
     *   但 frontend 模块登录的是普通乘客（TrainUser，没有 role 字段），没有管理员角色。
     *   所以用一把独立的管理密钥（API Key）来保护管理接口——这是"脚本/服务调管理接口"的常见做法。
     */
    private boolean hasAdminPermission(HttpServletRequest request) {
        String key = request.getHeader(ADMIN_KEY_HEADER);
        return adminKey != null && !adminKey.isBlank() && adminKey.equals(key);
    }
}
