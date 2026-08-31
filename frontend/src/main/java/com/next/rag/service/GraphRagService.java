package com.next.rag.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GraphRAG 编排服务（GraphRAG = Graph + RAG = 图谱关系推理 + 向量语义检索 混合）
 *
 * 为什么需要这个类？
 *   单纯的 RAG（RagService）只会按「文字相似度」检索知识块，回答不了「G3 途经哪些城市」这种
 *   需要顺着关系走多步的问题——知识库里根本没有"车次停靠表"这种数据。
 *   这个类把两类信息拼在一起喂给 LLM：
 *     - 图谱事实（GraphService 查出来的结构化关系，精确）
 *     - 知识库文本（RagService 向量检索出来的规则文本，语义相关）
 *   让 LLM 综合两者生成答案，这就是 GraphRAG 的核心思路。
 *
 * answer() 的四步流程：
 *   ① 实体抽取（让 LLM 从问题里抽出站名/车次/城市）
 *   ② 图谱查询（按实体跑对应 Cypher，拿到关系事实）
 *   ③ 向量检索（复用 RagService，拿到知识块）
 *   ④ 拼提示词 → LLM 生成
 */
@Service
public class GraphRagService {

    private static final String SYSTEM_PROMPT =
            "你是12306智能客服助手。回答时优先参考【图谱检索结果】（结构化事实），" +
            "再参考【知识库资料】（规则类文本），两者结合回答。\n" +
            "规则：\n" +
            "1. 图谱结果和知识库资料都没有的信息，一律回答\"抱歉，未找到相关信息\"，严禁编造\n" +
            "2. 回答简洁、准确、口语化，用中文\n" +
            "3. 不要输出 markdown 表格和 emoji";

    private static final String EXTRACT_PROMPT =
            "你是实体抽取助手。从下面的问题中抽取交通实体，只输出一行 JSON，不要任何解释、不要 markdown 代码块。\n" +
            "JSON 字段及含义：fromStation(出发站标准名)、toStation(到达站标准名)、" +
            "trainName(车次，形如 G3、Z82)、cityName(城市名)。没有的字段填 null。\n" +
            "站名/城市名用标准名称（如\"北京\"\"上海\"\"济南西\"）。\n" +
            "问题：";

    private final GraphService graphService;
    private final RagService ragService;
    private final ChatLanguageModel chatLanguageModel;
    /** JSON 解析器：把 LLM 抽取实体返回的 JSON 字符串解析成 Map（线程安全，单例复用） */
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GraphRagService(GraphService graphService,
                           RagService ragService,
                           ChatLanguageModel chatLanguageModel) {
        this.graphService = graphService;
        this.ragService = ragService;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * GraphRAG 问答（对外唯一入口，供 /rag/graph/chat 调用）。
     */
    public String answer(String query) {
        // ① 实体抽取：从问题里抽出站名/车次/城市
        Map<String, String> entities = extractEntities(query);

        // ② 图谱查询：按实体跑对应 Cypher，得到结构化关系事实
        String graphFacts = buildGraphFacts(entities);

        // ③ 向量检索：复用 RagService 拿知识块（和纯 RAG 同一套检索）
        String vectorChunks = ragService.retrieveAsText(query, 4);

        // ④ 拼提示词 + 生成
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(SystemMessage.from(SYSTEM_PROMPT));

        StringBuilder userContent = new StringBuilder();
        if (!graphFacts.isEmpty()) {
            userContent.append("【图谱检索结果】\n").append(graphFacts).append("\n\n");
        }
        userContent.append("【知识库资料】\n").append(vectorChunks).append("\n\n");
        userContent.append("用户问题：").append(query);
        messages.add(UserMessage.from(userContent.toString()));

        return chatLanguageModel.generate(messages).content().text();
    }

    /**
     * 实体抽取：让 LLM 输出结构化 JSON，解析成 Map。
     *
     * 为什么用 LLM 而不是正则/关键词？
     *   用户问法千变万化（"明天从北京去上海""帮我看看 G3"），LLM 能理解语义抽出实体，
     *   正则只能处理固定句式。这正是 GraphRAG 论文里"实体/关系抽取"这一环。
     *
     * 抽取失败（LLM 没输出合法 JSON）时返回空 Map → 图谱这路跳过，退化为纯向量检索，不炸。
     */
    private Map<String, String> extractEntities(String query) {
        try {
            // generate(String) 直接返回 String（generate(List<ChatMessage>) 才返回 Response）
            String raw = chatLanguageModel.generate(EXTRACT_PROMPT + query);
            // LLM 偶尔会包一层 ```json ... ```，这里只取第一个 { 到最后一个 } 之间的内容
            int start = raw.indexOf('{');
            int end = raw.lastIndexOf('}');
            if (start < 0 || end < start) {
                return Map.of();
            }
            @SuppressWarnings("unchecked")
            Map<String, String> map = objectMapper.readValue(raw.substring(start, end + 1), Map.class);
            return map;
        } catch (Exception e) {
            return Map.of();
        }
    }

    /**
     * 按抽取到的实体，跑对应的图谱查询，拼成一段「图谱事实」文本。
     */
    private String buildGraphFacts(Map<String, String> e) {
        String trainName = e.get("trainName");
        String from = e.get("fromStation");
        String to = e.get("toStation");
        String city = e.get("cityName");

        StringBuilder sb = new StringBuilder();
        // 有车次名 → 查途经站
        if (trainName != null && !trainName.isBlank()) {
            sb.append(graphService.getTrainRoute(trainName)).append("\n");
        }
        // 有起终点 → 查直达车次 + 换乘路径
        if (from != null && !from.isBlank() && to != null && !to.isBlank()) {
            sb.append(graphService.findDirectTrains(from, to)).append("\n");
            sb.append(graphService.findPath(from, to)).append("\n");
        } else if (city != null && !city.isBlank()) {
            // 只有城市名 → 查该城车站
            sb.append(graphService.stationsOfCity(city)).append("\n");
        }
        return sb.toString().trim();
    }
}
