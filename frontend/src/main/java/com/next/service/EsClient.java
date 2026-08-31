package com.next.service;

// @Slf4j（日志注解）：Lombok，编译时注入 log 变量，可用 log.info() / log.error()
import lombok.extern.slf4j.Slf4j;
// HttpHost（HTTP 主机）：Apache HTTP Client 类，封装 ES 服务器的 IP + 端口 + 协议
import org.apache.http.HttpHost;
// RequestConfig（请求配置）：Apache HTTP Client 类，设连接超时/读超时
import org.apache.http.client.config.RequestConfig;
// BasicHeader（基础请求头）：HTTP 头部的键值对，如 "Accept: application/json"
import org.apache.http.message.BasicHeader;
// BulkRequest / BulkResponse（批量请求/响应）：ES 批量写入 API
import org.elasticsearch.action.bulk.BulkRequest;
import org.elasticsearch.action.bulk.BulkResponse;
// GetRequest / GetResponse（获取请求/响应）：ES 按 ID 查询单条文档
import org.elasticsearch.action.get.GetRequest;
import org.elasticsearch.action.get.GetResponse;
import org.elasticsearch.action.get.MultiGetRequest;
import org.elasticsearch.action.get.MultiGetResponse;
// MultiGetRequest / MultiGetResponse（批量获取）：ES 按多个 ID 一次查多条文档
// IndexRequest / IndexResponse（索引请求/响应）：ES 写入/更新单条文档
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
// UpdateRequest / UpdateResponse（更新请求/响应）：ES 部分更新文档
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateResponse;
import org.elasticsearch.client.RequestOptions;
// RestClient（REST 客户端）：ES 低级 HTTP 客户端，RestHighLevelClient 的底层依赖
import org.elasticsearch.client.RestClient;
// RestClientBuilder（客户端构建器）：Builder 模式构建 RestClient
import org.elasticsearch.client.RestClientBuilder;
// RestHighLevelClient（高级 REST 客户端）：封装了低级客户端，用对象方法调 ES API，不用手拼 JSON
import org.elasticsearch.client.RestHighLevelClient;
import java.io.IOException;
import org.elasticsearch.client.Request;
// ApplicationListener（应用事件监听器）：Spring 接口，监听 Spring 容器生命周期事件
import org.springframework.context.ApplicationListener;
// ContextRefreshedEvent（容器刷新完成事件）：Spring 容器初始化完毕后广播的事件
import org.springframework.context.event.ContextRefreshedEvent;
// @Service（服务层注解）：注册为 Spring Bean
import org.springframework.stereotype.Service;

/**
 * Elasticsearch 客户端封装（Es = Elasticsearch，Client = 客户端）
 *
 * 干什么的？
 *   封装 ES 的 Java REST 客户端，提供 index / update / get / multiGet / bulk 五个操作。
 *   上层 TrainNumberService 调这个类读写 ES 里的车次余票索引，不直接碰 RestHighLevelClient。
 *
 * 为什么 implements ApplicationListener？
 *   Spring 容器启动完成后 connect es ——自动调 onApplicationEvent() 初始化连接，
 *   不需要在 Controller 里手动调 connect()。
 *
 * 注意：RestHighLevelClient 在 ES 7.x 中已标记废弃（ES 8.x 移除了），
 * 但参考项目用的是 ES 6.x/7.x 版本，所以保留此实现。
 */
@Service
@Slf4j
public class EsClient implements ApplicationListener<ContextRefreshedEvent> {

    // ==================== 超时常量 ====================

    /** TCP 连接超时（毫秒），100ms 连不上 ES 就报错 */
    private final static int CONNECT_TIMEOUT = 100;

    /** 等响应的超时（毫秒），60 秒没收到 ES 响应就报错 */
    private final static int SOCKET_TIMEOUT = 60 * 1000;

    /** 从连接池获取连接的超时——和 SOCKET_TIMEOUT 保持一致 */
    private final static int REQUEST_TIMEOUT = SOCKET_TIMEOUT;

    // ==================== 字段 ====================

    /** ES 高级客户端——所有 CRUD 操作都通过它发请求 */
    private RestHighLevelClient restHighLevelClient;

    /** 默认请求选项——封装 ES 请求的 HTTP 头，每条请求都带这个 */
    private RequestOptions requestOptions;

    /** 最多等 ES 启动的秒数 */
    private static final int MAX_WAIT_SECONDS = 60;
    /** 重试间隔（秒） */
    private static final int RETRY_INTERVAL_SECONDS = 3;

    // ==================== Spring 生命周期 ====================

    /**
     * Spring 容器刷新完成时，循环等待 ES 就绪后再初始化客户端。
     * ES 没启动完就不往下走，避免容器启动到一半因为连不上 ES 而崩溃。
     */
    @Override
    public void onApplicationEvent(ContextRefreshedEvent contextRefreshedEvent) {
        int waited = 0;
        while (waited < MAX_WAIT_SECONDS) {
            try {
                initClient();
                log.info("es client ready, waited {}s", waited);
                return;
            } catch (Exception e) {
                waited += RETRY_INTERVAL_SECONDS;
                log.warn("es not ready yet, retrying in {}s (waited {}s / {}s)",
                        RETRY_INTERVAL_SECONDS, waited, MAX_WAIT_SECONDS);
                try {
                    Thread.sleep(RETRY_INTERVAL_SECONDS * 1000L);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        log.error("es still not ready after {}s, giving up — service will start without ES", MAX_WAIT_SECONDS);
    }

    // ==================== 初始化 ====================

    private void initClient() {
        BasicHeader[] basicHeaders = new BasicHeader[]{
                new BasicHeader("Accept", "application/json; charset=UTF-8")
        };

        RequestOptions.Builder optionsBuilder = RequestOptions.DEFAULT.toBuilder();
        for (BasicHeader header : basicHeaders) {
            optionsBuilder.addHeader(header.getName(), header.getValue());
        }
        requestOptions = optionsBuilder.build();

        RestClientBuilder builder = RestClient.builder(new HttpHost("127.0.0.1", 9200, "http"));
        builder.setDefaultHeaders(basicHeaders)
                .setRequestConfigCallback((RequestConfig.Builder configBuilder) -> {
                    configBuilder.setConnectTimeout(CONNECT_TIMEOUT);
                    configBuilder.setSocketTimeout(SOCKET_TIMEOUT);
                    configBuilder.setConnectionRequestTimeout(REQUEST_TIMEOUT);
                    return configBuilder;
                });

        restHighLevelClient = new RestHighLevelClient(builder);
        // ES 6.2.4 没有 ping() 方法（6.5+ 才有），用 HEAD / 请求验证连接
        try {
            restHighLevelClient.getLowLevelClient().performRequest(new Request("HEAD", "/"));
        } catch (IOException e) {
            throw new RuntimeException("es ping failed", e);
        }
    }

    // ==================== CRUD 操作 ====================

    /**
     * 索引文档（Index = 写入/创建一条文档，相当于 SQL 的 INSERT）
     *
     * @param indexRequest  ES 索引请求（含索引名、文档 ID、文档 JSON 体）
     * @return              ES 返回的响应
     * @throws Exception    ES 操作失败时往上抛，调用方决定怎么处理
     */
    public IndexResponse index(IndexRequest indexRequest) throws Exception {
        try {
            return restHighLevelClient.index(indexRequest, requestOptions);
        } catch (Exception e) {
            log.error("es.index exception, indexRequest:{}", indexRequest, e);
            throw e;    // 记录日志后继续往上抛，不吞异常
        }
    }

    /**
     * 更新文档（Update = 部分更新，相当于 SQL 的 UPDATE SET ... WHERE id=）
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
