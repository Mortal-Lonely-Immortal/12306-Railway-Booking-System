package com.next.service;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.net.InetSocketAddress;
import java.util.List;

/**
 * Canal 客户端 Service — 连接 Canal Server，接收 MySQL binlog 变更事件并分发给对应的处理器
 *
 * <p><b>完整链路：</b><br>
 * MySQL binlog → Canal Server → CanalClientService.subscribe → handleEntry() →<br>
 *   train_number 变更 → TrainNumberService.handle() → Redis + ES<br>
 *   train_seat 变更   → TrainSeatService.handle()   → Redis</p>
 *
 * <p><b>线程模型：</b><br>
 * @PostConstruct 时启动一个守护线程（daemon thread），循环拉取 Canal 消息。
 * 同一个线程串行处理，不需要考虑并发——Canal 保证 binlog 顺序推送。</p>
 */
@Service
@Slf4j
public class CanalClientService {

    private static final String CANAL_HOST = "127.0.0.1";
    private static final int CANAL_PORT = 11111;
    private static final String CANAL_DESTINATION = "example";
    private static final int BATCH_SIZE = 100;

    @Resource
    private TrainNumberService trainNumberService;

    @Resource
    private TrainSeatService trainSeatService;

    private volatile boolean running = true;
    private Thread canalThread;

    /**
     * 启动守护线程连接 Canal Server，循环拉取 binlog 事件
     */
    @PostConstruct
    public void start() {
        canalThread = new Thread(() -> {
            int retryDelay = 5000;
            while (running) {
                CanalConnector connector = null;
                try {
                    connector = CanalConnectors.newSingleConnector(
                            new InetSocketAddress(CANAL_HOST, CANAL_PORT),
                            CANAL_DESTINATION, "", ""
                    );
                    connector.connect();
                    // 订阅 train_number（test1 库）和 train_seat（db_seat_1~5 库）
                    connector.subscribe("test1\\.train_number,db_seat_\\d+\\.train_seat_\\d+");
                    log.info("Canal connected, subscribed to train_number and train_seat tables");

                    while (running) {
                        Message msg = connector.getWithoutAck(BATCH_SIZE);
                        long batchId = msg.getId();
                        if (batchId == -1) {
                            Thread.sleep(100);
                            continue;
                        }
                        processEntries(msg.getEntries());
                        connector.ack(batchId);
                    }
                } catch (Exception e) {
                    log.error("Canal connection error, will retry in {}ms", retryDelay, e);
                    quietSleep(retryDelay);
                } finally {
                    if (connector != null) {
                        try { connector.disconnect(); } catch (Exception ignored) {}
                    }
                }
            }
            log.info("Canal client stopped");
        }, "canal-client-thread");
        canalThread.setDaemon(false);
        canalThread.start();
        log.info("Canal client thread started");
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (canalThread != null) {
            canalThread.interrupt();
        }
    }

    private void processEntries(List<CanalEntry.Entry> entries) {
        for (CanalEntry.Entry entry : entries) {
            if (entry.getEntryType() != CanalEntry.EntryType.ROWDATA) {
                continue;
            }
            try {
                handleEntry(entry);
            } catch (Exception e) {
                log.error("handle entry error, header:{}", entry.getHeader(), e);
            }
        }
    }

    private void handleEntry(CanalEntry.Entry entry) throws Exception {
        CanalEntry.Header header = entry.getHeader();
        String tableName = header.getTableName();
        CanalEntry.EventType eventType = header.getEventType();

        CanalEntry.RowChange rowChange = CanalEntry.RowChange.parseFrom(entry.getStoreValue());
        List<CanalEntry.RowData> rowDatas = rowChange.getRowDatasList();

        for (CanalEntry.RowData rowData : rowDatas) {
            List<CanalEntry.Column> columns = (eventType == CanalEntry.EventType.DELETE)
                    ? rowData.getBeforeColumnsList()
                    : rowData.getAfterColumnsList();

            if (tableName.startsWith("train_seat")) {
                trainSeatService.handle(columns, eventType);
            } else if ("train_number".equals(tableName)) {
                trainNumberService.handle(columns, eventType);
            }
        }
    }

    private void quietSleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
