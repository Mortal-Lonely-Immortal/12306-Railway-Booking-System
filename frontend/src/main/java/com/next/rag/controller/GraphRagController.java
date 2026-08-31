package com.next.rag.controller;

import com.next.common.JsonData;
import com.next.rag.service.GraphRagService;
import com.next.rag.service.GraphService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * GraphRAG 知识图谱接口（GraphRAG = 图谱 + 向量混合检索问答）
 *
 * 提供三个接口：
 *   POST /rag/graph/rebuild   全量重建图谱（MySQL → Neo4j）
 *   GET  /rag/graph/stats     查看图谱各类型节点/边数量
 *   POST /rag/graph/chat      基于图谱 + 知识库问答
 *
 * 鉴权方式和 RagController 一致：
 *   建图/看统计属于「管理操作」，用 X-Admin-Key 请求头保护；
 *   问答 /chat 和 /rag/chat 一样公开。
 *   （这三个路径已在 LoginFilter.PUBLIC_PATHS 放行，管理接口在此二次校验密钥。）
 */
@RestController
@RequestMapping("/rag/graph")
public class GraphRagController {

    @Autowired
    private GraphService graphService;

    @Autowired
    private GraphRagService graphRagService;

    /** 管理接口鉴权密钥（和 /rag/ingest 用的是同一把 rag.admin-key） */
    @Value("${rag.admin-key}")
    private String adminKey;

    private static final String ADMIN_KEY_HEADER = "X-Admin-Key";

    /**
     * 全量重建图谱。
     *
     * 为什么是「重建」而不是「增量」？
     *   演示项目数据量小（~7.6 万条停靠记录），清空重建最简单、最不易出错；
     *   增量同步（MySQL binlog → 图谱）是生产级的做法，超出演示范围。
     *
     * 返回：{"ret":true,"data":{"Province":32,"Station":3369,"STOPS_AT":76000,...}}
     */
    @PostMapping("/rebuild")
    public JsonData rebuild(HttpServletRequest request) {
        if (!hasAdminPermission(request)) {
            return JsonData.fail("无权限：管理密钥缺失或错误");
        }
        try {
            return JsonData.success(graphService.build());
        } catch (Exception e) {
            return JsonData.fail("建图失败：" + e.getMessage());
        }
    }

    /**
     * 查看图谱统计（验证建图结果）。
     */
    @GetMapping("/stats")
    public JsonData stats(HttpServletRequest request) {
        if (!hasAdminPermission(request)) {
            return JsonData.fail("无权限：管理密钥缺失或错误");
        }
        try {
            return JsonData.success(graphService.getStats());
        } catch (Exception e) {
            return JsonData.fail("统计失败：" + e.getMessage());
        }
    }

    /**
     * GraphRAG 问答。
     *
     * 请求体 JSON：{"query":"G3 途经哪些城市"}
     * 返回：{"ret":true,"data":{"answer":"……"}}
     */
    @PostMapping("/chat")
    public JsonData chat(@RequestBody Map<String, String> body) {
        String query = body.get("query");
        if (query == null || query.isBlank()) {
            return JsonData.fail("问题不能为空");
        }
        try {
            return JsonData.success(Map.of("answer", graphRagService.answer(query)));
        } catch (Exception e) {
            return JsonData.fail("问答失败：" + e.getMessage());
        }
    }

    /** 校验管理密钥：请求头 X-Admin-Key 必须等于配置的 rag.admin-key（逻辑同 RagController） */
    private boolean hasAdminPermission(HttpServletRequest request) {
        String key = request.getHeader(ADMIN_KEY_HEADER);
        return adminKey != null && !adminKey.isBlank() && adminKey.equals(key);
    }
}
