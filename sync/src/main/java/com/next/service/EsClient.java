package com.next.service;

// @Slf4j（日志门面注解）：Lombok 注解，给类注入一个 log 变量，等价于手写 LoggerFactory.getLogger(this.class)
import lombok.extern.slf4j.Slf4j;
// HttpHost（HTTP 主机）：Apache HTTP Client 类，封装 ES 服务器的 IP + 端口 + 协议
import org.apache.http.HttpHost;
// RequestConfig（请求配置）：Apache HTTP Client 类，设连接超时/读超时
import org.apache.http.client.config.RequestConfig;
// BasicHeader（基础请求头）：HTTP 头部的键值对，如 "Accept: application/json"
import org.apache.http.message.BasicHeader;
// BulkRequest / BulkResponse（批量请求/响应）：ES 批量写入 API，一次发多条 index/update/delete
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
// GetRequest / GetResponse（获取请求/响应）：ES 按 ID 查询单条文档，相当于 SQL 的 SELECT * WHERE id=
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
// MultiGetRequest / MultiGetResponse（批量获取）：ES 按多个 ID 一次查多条，相当于 SQL 的 SELECT * WHERE id IN (...)
import org.elasticsearch.action.get.MultiGetRequest;
import org.elasticsearch.action.get.MultiGetResponse;
// IndexRequest / IndexResponse（索引请求/响应）：ES 写入/创建一条文档，相当于 SQL 的 INSERT
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
// UpdateRequest / UpdateResponse（更新请求/响应）：ES 部分更新文档，相当于 SQL 的 UPDATE SET ... WHERE id=
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateResponse;
// RestClient（REST 客户端）：ES 低级 HTTP 客户端，RestHighLevelClient 的底层依赖
import org.elasticsearch.client.RestClient;
// RestClientBuilder（客户端构建器）：Builder 模式构建 RestClient，链式调用设各种参数
import org.elasticsearch.client.RestClientBuilder;
// RestHighLevelClient（高级 REST 客户端）：封装了低级客户端，用对象方法调 ES API，不用手拼 JSON 字符串
// RequestOptions（请求选项）：ES 7.x 高级客户端 CRUD 方法的第二个参数，封装 HTTP 请求头
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestHighLevelClient;
// ApplicationListener（应用事件监听器）：Spring 接口，监听 Spring 容器生命周期事件
import org.springframework.context.ApplicationListener;
// ContextRefreshedEvent（容器刷新完成事件）：Spring 容器初始化完毕后广播的事件
import org.springframework.context.event.ContextRefreshedEvent;
// @Service（服务层注解）：注册为 Spring Bean，标记为业务逻辑层组件
import org.springframework.stereotype.Service;

/**
 * Elasticsearch 客户端封装（Es = Elasticsearch，Client = 客户端）
 *
 * <p><b>干什么的？</b><br>
 * 封装 ES 的 Java REST 客户端，提供 index / update / get / multiGet / bulk 五个操作。
 * 上层 Service 通过这个类读写 ES 索引，不直接碰 RestHighLevelClient。</p>
 *
 * <p><b>sync 模块为什么需要 ES？</b><br>
 * Canal 监听 binlog 拿到 MySQL 数据变更 → sync 服务更新 Redis 缓存 → 同时同步到 ES 索引。
 * 车次余票变化后，ES 里的索引文档也要跟着更新，保证搜索结果的实时性。</p>
 *
 * <p><b>为什么 implements ApplicationListener（应用事件监听器）？</b><br>
 * Spring 容器启动完成后自动调 onApplicationEvent() 初始化 ES 连接，
 * 不需要在 Controller 里手动调 connect()。</p>
 */
@Service
@Slf4j
public class EsClient implements ApplicationListener<ContextRefreshedEvent> {

    // ==================== 超时常量 ====================

    /** TCP 连接超时（毫秒），100ms 连不上 ES 就报错——ES 通常在本地或同机房，1ms 内就该通，100ms 不通说明没启动 */
    private final static int CONNECT_TIMEOUT = 100;

    /** 等响应的超时（毫秒），60 秒没收到 ES 响应就报错——ES 批量写入可能很慢，留够时间 */
    private final static int SOCKET_TIMEOUT = 60 * 1000;

    /** 从连接池获取连接的超时——和 SOCKET_TIMEOUT 保持一致 */
    private final static int REQUEST_TIMEOUT = SOCKET_TIMEOUT;

    // ==================== 字段 ====================

    /**
     * ES 高级客户端（RestHighLevelClient = REST 风格的高级客户端）
     *
     * <p>所有 CRUD 操作都通过它发请求。线程安全，全局一个实例即可。</p>
     */
    private RestHighLevelClient restHighLevelClient;

    /**
     * 请求选项（RequestOptions = ES 请求选项）
     *
     * <p>ES 7.x 的 RestHighLevelClient CRUD 方法第二个参数只接受 RequestOptions，
     * 不接受 Header[]。在 initClient() 里把 BasicHeader 包进 RequestOptions，之后所有方法共用。</p>
     */
    private RequestOptions requestOptions;

    // ==================== Spring 生命周期 ====================

    /**
     * Spring 容器启动完成时自动调用（on = 当...时，Application = 应用，Event = 事件）
     *
     * <p>ContextRefreshedEvent（容器刷新完成事件）：Spring 容器把所有的 Bean 都初始化完之后广播的事件。
     * 实现 ApplicationListener&lt;ContextRefreshedEvent&gt; 后，Spring 自动调这个方法。</p>
     *
     * <p>逻辑：try 连 ES → 失败则 sleep(1000) 等 1 秒重试一次。
     * 加 sleep 是因为 ES 进程可能还在启动中，马上重试大概率还是失败。</p>
     */
    @Override
    public void onApplicationEvent(ContextRefreshedEvent contextRefreshedEvent) {
        try {
            initClient();                       // 正常初始化
        } catch (Exception e) {
            log.error("es client init exception", e);
            try {
                Thread.sleep(1000);             // 等 1 秒再试——可能 ES 还没完全启动
            } catch (Exception e1) {
                // 线程被中断时忽略（InterruptedException = 中断异常），继续重试
            }
            initClient();                       // 重试——第二次还失败就让它炸，启动失败总比静默不连好
        }
    }

    // ==================== 初始化 ====================

    /**
     * 初始化 ES 连接（Init = Initialize = 初始化，Client = 客户端）
     *
     * <p>步骤：</p>
     * <ol>
     *   <li>建 HTTP 请求头数组，声明 Accept: application/json（告诉 ES 返回 JSON 格式）</li>
     *   <li>RestClient.builder(HttpHost) 建底层 HTTP 客户端 → 连 127.0.0.1:9200</li>
     *   <li>设超时参数（连接超时 / 等响应超时 / 从连接池获取连接超时）</li>
     *   <li>包一层 RestHighLevelClient（高级 API，用对象调不用手拼 JSON 字符串）</li>
     * </ol>
     */
    private void initClient() {
        log.info("es client init start");

        // ① 建请求头数组——底层 HTTP 客户端用
        BasicHeader[] basicHeaders = new BasicHeader[]{
                new BasicHeader("Accept", "application/json; charset=UTF-8")
        };

        // ② 把 BasicHeader 包进 RequestOptions——RestHighLevelClient 的 CRUD 方法只接受 RequestOptions
        //    toBuilder().addHeader() → build()：Builder 模式，在默认配置基础上追加自定义请求头，最后锁死
        RequestOptions.Builder optionsBuilder = RequestOptions.DEFAULT.toBuilder();
        for (BasicHeader header : basicHeaders) {
            optionsBuilder.addHeader(header.getName(), header.getValue());
        }
        requestOptions = optionsBuilder.build();

        // ③ RestClient.builder(HttpHost)：建底层 HTTP 客户端
        //    HttpHost（HTTP 主机）：封装 IP + 端口 + 协议，127.0.0.1:9200 是 ES 默认地址
        RestClientBuilder builder = RestClient.builder(new HttpHost("127.0.0.1", 9200, "http"));

        // ④ setDefaultHeaders：设底层 HTTP 头
        //    setRequestConfigCallback（请求配置回调）：Lambda 表达式设超时参数
        builder.setDefaultHeaders(basicHeaders)
                .setRequestConfigCallback((RequestConfig.Builder configBuilder) -> {
                    configBuilder.setConnectTimeout(CONNECT_TIMEOUT);
                    configBuilder.setSocketTimeout(SOCKET_TIMEOUT);
                    configBuilder.setConnectionRequestTimeout(REQUEST_TIMEOUT);
                    return configBuilder;
                });

        // ⑤ 构建 RestHighLevelClient（高级 REST 客户端）
        restHighLevelClient = new RestHighLevelClient(builder);
        log.info("es client init end");
    }

    // ==================== CRUD 操作 ====================

    /**
     * 索引文档（Index = 写入/创建一条文档，相当于 SQL 的 INSERT）
     *
     * <p>sync 模块典型场景：Canal 监听到 MySQL 新增车次 → 调 index() 写入 ES 索引。</p>
     *
     * @param indexRequest  ES 索引请求（含索引名、文档 ID、文档 JSON 体）
     * @return              ES 返回的写入响应
     * @throws Exception    ES 操作失败时往上抛，调用方决定怎么处理
     */
    public IndexResponse index(IndexRequest indexRequest) throws Exception {
        try {
            return restHighLevelClient.index(indexRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.index exception, indexRequest:{}", indexRequest, e);
            throw e;    // 记录日志后继续往上抛，不吞异常——调用方需要感知写入失败
        }
    }

    /**
     * 更新文档（Update = 部分更新，相当于 SQL 的 UPDATE SET ... WHERE id=）
     *
     * <p>sync 模块典型场景：车次表某字段变更 → 调 update() 局部更新 ES 文档，不用整条替换。</p>
     *
     * @param updateRequest  ES 更新请求（含索引名、文档 ID、要更新的字段）
     * @return               ES 返回的更新响应
     * @throws Exception     ES 操作失败时往上抛
     */
    public UpdateResponse update(UpdateRequest updateRequest) throws Exception {
        try {
            return restHighLevelClient.update(updateRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.update exception, updateRequest:{}", updateRequest, e);
            throw e;
        }
    }

    /**
     * 查询单条文档（Get = 获取，相当于 SQL 的 SELECT * WHERE id=）
     *
     * <p>按文档 ID 精确查一条。本项目里站间车次映射的文档 ID = fromStationId_toStationId（如 "1_3"），
     * Get 直接按这个 ID 拿数据，不走全文搜索。</p>
     *
     * @param getRequest  ES 查询请求（含索引名、文档 ID）
     * @return            ES 返回的文档，不存在时 getResponse.isExists() = false
     * @throws Exception  ES 操作失败时往上抛
     */
    public GetResponse get(GetRequest getRequest) throws Exception {
        try {
            return restHighLevelClient.get(getRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.get exception, getRequest:{}", getRequest, e);
            throw e;
        }
    }

    /**
     * 批量查询多条文档（MultiGet = 一次查多个 ID，相当于 SQL 的 SELECT * WHERE id IN (...)）
     *
     * <p>一次请求拿回多条文档，减少网络往返次数（Round Trip）。</p>
     *
     * @param multiGetRequest  ES 批量查询请求（含索引名 + 多个文档 ID）
     * @return                 ES 返回的多条文档响应
     * @throws Exception       ES 操作失败时往上抛
     */
    public MultiGetResponse multiGet(MultiGetRequest multiGetRequest) throws Exception {
        try {
            return restHighLevelClient.multiGet(multiGetRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.multiGet exception, multiGetRequest:{}", multiGetRequest, e);
            throw e;
        }
    }

    /**
     * 批量写入/更新（Bulk = 批量，一次发多条 index/update/delete 操作，提高吞吐）
     *
     * <p>sync 模块的核心方法——Canal 拿到一批 binlog 变更后，调 bulk() 一次性同步到 ES。
     * 比逐条调 index() 快几倍到几十倍（减少网络往返次数）。</p>
     *
     * <p>Bulk 请求格式是 NDJSON（换行分隔 JSON）：
     * 一行操作元数据（索引名、文档 ID），一行文档体，交替排列。
     * 每条操作独立执行，某条失败不影响其他条——返回的 BulkResponse 里能看到每条的状态。</p>
     *
     * @param bulkRequest  ES 批量请求（内含多个 IndexRequest / UpdateRequest / DeleteRequest）
     * @return             ES 批量响应（每条子请求的独立执行结果）
     * @throws Exception   ES 操作失败时往上抛
     */
    public BulkResponse bulk(BulkRequest bulkRequest) throws Exception {
        try {
            return restHighLevelClient.bulk(bulkRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.bulk exception, bulkRequest:{}", bulkRequest, e);
            throw e;
        }
    }

}
