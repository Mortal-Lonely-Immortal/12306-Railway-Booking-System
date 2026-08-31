package com.next.rag.service;

import com.next.dao.TrainCityMapper;
import com.next.dao.TrainNumberMapper;
import com.next.dao.TrainStationMapper;
import com.next.model.TrainCity;
import com.next.model.TrainStation;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 图谱服务（Graph = 图，这里指 Neo4j 知识图谱）
 *
 * 干什么的？
 *   两件事：① 把 MySQL 里的车站/城市/省份/车次数据「建」成 Neo4j 图谱（build）；
 *          ② 用 Cypher 做多跳关系「查询」（查车次途经站、两站直达车次、换乘路径等）。
 *
 * 图模型（节点 = 实体，边 = 关系）：
 *   (Station)-[:IN_CITY]->(City)-[:IN_PROVINCE]->(Province)   车站归属城市、城市归属省份
 *   (Train)-[:STOPS_AT {seq,relativeMinute,waitMinute}]->(Station)  车次停靠某站（seq=站序）
 *
 * 为什么叫「多跳查询」？
 *   普通 SQL 查「G3 途经哪些城市」要 JOIN 车次表、停靠表、城市表三张表；
 *   图谱里就是顺着 STOPS_AT → IN_CITY 两条边走两步（两跳），Cypher 一行表达，语义更直观。
 *
 * 和 RagService 的分工：
 *   RagService 管「向量检索」（文字相似度），这个类管「关系推理」（图谱遍历），
 *   两者在 GraphRagService 里合并成 GraphRAG（图谱 + 向量混合检索）。
 */
@Service
public class GraphService {

    /** 建图时分批的大小：~7.6 万条停靠记录一次 UNWIND 事务太大，切成 5000 一批 */
    private static final int BATCH_SIZE = 5000;

    private final Driver driver;
    private final TrainCityMapper trainCityMapper;
    private final TrainStationMapper trainStationMapper;
    private final TrainNumberMapper trainNumberMapper;

    public GraphService(Driver driver,
                        TrainCityMapper trainCityMapper,
                        TrainStationMapper trainStationMapper,
                        TrainNumberMapper trainNumberMapper) {
        this.driver = driver;
        this.trainCityMapper = trainCityMapper;
        this.trainStationMapper = trainStationMapper;
        this.trainNumberMapper = trainNumberMapper;
    }

    /**
     * 全量重建图谱：清空 → 建约束索引 → 建省/市/站 → 建车次/停靠边。
     *
     * @return 各节点/边类型的计数（如 Province=32, Station=3369, STOPS_AT=76000）
     */
    public Map<String, Long> build() {
        // ① 清空旧图谱（DETACH DELETE = 连带删除所有关系，否则有关系的节点删不掉）
        run("MATCH (n) DETACH DELETE n", Map.of());

        // ② 建唯一约束 + 索引（幂等，已存在则跳过；约束/索引属于 schema，清空数据不会删掉它们）
        ensureSchema();

        // ③ 建 省/市/站 节点 + 归属边。分三小步，因为数据源不同：
        //   城市、车站从「全量表」取（保证每个站都有名字和城市，不漏）；
        //   省份只有「部分城市」有（train_city.province_id 很多是 NULL，这是数据缺口）。
        //   —— 之前用 getAllWithProvince（INNER JOIN）一把建，会把「城市没省份」的车站整批丢掉，
        //      而车次停靠里又引用了它们，导致建出大量「只有 id 没名字」的幽灵车站。改成三小步根治。

        // ③a 城市节点：全量 train_city 表（先建城市，车站才有得连）
        run("UNWIND $rows AS row MERGE (c:City {id: row.id}) ON CREATE SET c.name = row.name",
            Map.of("rows", toCityRows(trainCityMapper.getAll())));

        // ③b 车站节点 + IN_CITY 边：全量 train_station 表（cityId 非空才连城市，FOREACH 做条件分支）
        run("UNWIND $rows AS row " +
            "MERGE (s:Station {id: row.id}) ON CREATE SET s.name = row.name " +
            "FOREACH (x IN CASE WHEN row.cityId IS NOT NULL THEN [1] ELSE [] END | " +
            "  MERGE (c:City {id: row.cityId}) MERGE (s)-[:IN_CITY]->(c))",
            Map.of("rows", toStationRows(trainStationMapper.getAll())));

        // ③c 省份节点 + IN_PROVINCE 边：只建「有省份」的城市（getAllWithProvince 恰好只含这些）
        run("UNWIND $rows AS row " +
            "MERGE (p:Province {id: row.provinceId}) ON CREATE SET p.name = row.provinceName, p.shortName = row.provinceShortName " +
            "MERGE (c:City {id: row.cityId}) ON CREATE SET c.name = row.cityName " +
            "MERGE (c)-[:IN_PROVINCE]->(p)",
            Map.of("rows", trainStationMapper.getAllWithProvince()));

        // ④ 建 车次 节点 + STOPS_AT 边（分批发，避免单事务过大）
        List<Map<String, Object>> stopRows = trainNumberMapper.getAllTrainStops();
        for (List<Map<String, Object>> batch : chunk(stopRows, BATCH_SIZE)) {
            run("UNWIND $rows AS row " +
                "MERGE (t:Train {id: row.trainId}) " +
                "  ON CREATE SET t.name = row.trainName, t.type = row.type " +
                "MERGE (s:Station {id: row.stationId}) " +
                "CREATE (t)-[:STOPS_AT {seq: row.seq, relativeMinute: row.relativeMinute, waitMinute: row.waitMinute}]->(s)",
                Map.of("rows", batch));
        }

        return getStats();
    }

    /**
     * 统计图谱里各类型节点/边的数量（用于验证建图结果）。
     */
    public Map<String, Long> getStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        // labels(n)[0] 取节点的第一个标签（每个节点只有一个标签）
        for (Record r : query("MATCH (n) RETURN labels(n)[0] AS label, count(*) AS count", Map.of())) {
            stats.put(r.get("label").asString(), r.get("count").asLong());
        }
        for (Record r : query("MATCH ()-[rel]->() RETURN type(rel) AS type, count(*) AS count", Map.of())) {
            stats.put(r.get("type").asString(), r.get("count").asLong());
        }
        return stats;
    }

    /**
     * 查某车次的途经站（按站序），并带出每站所属城市和省份。
     *
     * 用 OPTIONAL MATCH 而不是 MATCH：
     *   有些城市没配省份（train_city.province_id 为 NULL），用 MATCH 会把这些站整个过滤掉；
     *   OPTIONAL MATCH 匹配不到就置 null，站照样返回，只是省份显示"未知"。
     */
    public String getTrainRoute(String trainName) {
        List<Record> rows = query(
            "MATCH (t:Train {name: $name})-[r:STOPS_AT]->(s:Station) " +
            "OPTIONAL MATCH (s)-[:IN_CITY]->(c:City) " +
            "OPTIONAL MATCH (c)-[:IN_PROVINCE]->(p:Province) " +
            "RETURN r.seq AS seq, s.name AS station, c.name AS city, p.name AS province, r.relativeMinute AS minute " +
            "ORDER BY r.seq",
            Map.of("name", trainName));
        if (rows.isEmpty()) {
            return "未找到车次 " + trainName;
        }
        StringBuilder sb = new StringBuilder("车次 ").append(trainName)
                .append(" 途经 ").append(rows.size()).append(" 站（按站序）：");
        for (Record r : rows) {
            String city = r.get("city").isNull() ? "未知" : r.get("city").asString();
            String province = r.get("province").isNull() ? "未知" : r.get("province").asString();
            sb.append("\n").append(r.get("seq").asInt() + 1).append(". ")
              .append(r.get("station").asString())
              .append("（").append(province).append("/").append(city).append("）")
              .append("，发车后 ").append(r.get("minute").asInt()).append(" 分钟");
        }
        return sb.toString();
    }

    /**
     * 查两站之间的直达车次（同一趟车既停 A 又停 B，且 A 的站序在 B 之前）。
     *
     * 关键在 WHERE a.seq < b.seq：保证方向正确，否则会把「上海→北京」的反向车也查出来。
     */
    public String findDirectTrains(String fromStation, String toStation) {
        List<Record> rows = query(
            "MATCH (t:Train)-[a:STOPS_AT]->(s1:Station {name: $from}), " +
            "      (t:Train)-[b:STOPS_AT]->(s2:Station {name: $to}) " +
            "WHERE a.seq < b.seq " +
            "RETURN DISTINCT t.name AS train ORDER BY train",
            Map.of("from", fromStation, "to", toStation));
        if (rows.isEmpty()) {
            return fromStation + " → " + toStation + " 无直达车次";
        }
        StringBuilder sb = new StringBuilder(fromStation).append(" → ").append(toStation)
                .append(" 的直达车次（").append(rows.size()).append(" 趟）：");
        for (Record r : rows) {
            sb.append(r.get("train").asString()).append("、");
        }
        sb.setLength(sb.length() - 1);   // 去掉末尾多余的顿号
        return sb.toString();
    }

    /**
     * 查某城市下的所有车站。
     */
    public String stationsOfCity(String cityName) {
        List<Record> rows = query(
            "MATCH (c:City {name: $name})<-[:IN_CITY]-(s:Station) RETURN s.name AS station ORDER BY station",
            Map.of("name", cityName));
        if (rows.isEmpty()) {
            return "未找到城市 " + cityName;
        }
        StringBuilder sb = new StringBuilder("城市 ").append(cityName)
                .append(" 的车站（").append(rows.size()).append(" 个）：");
        for (Record r : rows) {
            sb.append(r.get("station").asString()).append("、");
        }
        sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    /**
     * 查两站之间的可达路径（含换乘），用 shortestPath 找最短的换乘路线。
     *
     * 路径在 STOPS_AT 边上做无向遍历：站→车→站→车→站，
     * 节点列表里 Station 和 Train 交替出现，按顺序拼成「北京 -(G3)-> 济南西 -(G5)-> 上海」。
     */
    public String findPath(String fromStation, String toStation) {
        List<Record> rows = query(
            "MATCH (a:Station {name: $from}), (b:Station {name: $to}) " +
            "MATCH p = shortestPath((a)-[:STOPS_AT*..4]-(b)) " +
            "RETURN [n IN nodes(p) WHERE n:Train | n.name] AS trains, " +
            "       [n IN nodes(p) WHERE n:Station | n.name] AS stations",
            Map.of("from", fromStation, "to", toStation));
        if (rows.isEmpty()) {
            return fromStation + " → " + toStation + " 无可达路径";
        }
        Record r = rows.get(0);
        List<String> trains = r.get("trains").asList(v -> v.asString());
        List<String> stations = r.get("stations").asList(v -> v.asString());

        StringBuilder sb = new StringBuilder(fromStation).append(" → ").append(toStation).append(" 的路径：");
        for (int i = 0; i < stations.size(); i++) {
            sb.append(stations.get(i));
            if (i < trains.size()) {
                sb.append(" -(").append(trains.get(i)).append(")-> ");
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------
    // 私有辅助：Cypher 执行、分批
    // ------------------------------------------------------------------

    /** 建约束 + 索引（幂等）。IF NOT EXISTS = 已存在就跳过，重复 build 不报错。 */
    private void ensureSchema() {
        run("CREATE CONSTRAINT province_id IF NOT EXISTS FOR (p:Province) REQUIRE p.id IS UNIQUE", Map.of());
        run("CREATE CONSTRAINT city_id IF NOT EXISTS FOR (c:City) REQUIRE c.id IS UNIQUE", Map.of());
        run("CREATE CONSTRAINT station_id IF NOT EXISTS FOR (s:Station) REQUIRE s.id IS UNIQUE", Map.of());
        run("CREATE CONSTRAINT train_id IF NOT EXISTS FOR (t:Train) REQUIRE t.id IS UNIQUE", Map.of());
        run("CREATE INDEX station_name IF NOT EXISTS FOR (s:Station) ON (s.name)", Map.of());
        run("CREATE INDEX city_name IF NOT EXISTS FOR (c:City) ON (c.name)", Map.of());
        run("CREATE INDEX train_name IF NOT EXISTS FOR (t:Train) ON (t.name)", Map.of());
    }

    /** 执行一条写 Cypher（auto-commit 单事务），Session 用完即关（try-with-resources 自动 close）。 */
    private void run(String cypher, Map<String, Object> params) {
        try (Session session = driver.session()) {
            session.run(cypher, params).consume();
        }
    }

    /** 执行一条读 Cypher，返回结果记录列表。 */
    private List<Record> query(String cypher, Map<String, Object> params) {
        try (Session session = driver.session()) {
            return session.run(cypher, params).list();
        }
    }

    /** 把一个长列表切成 size 一批的若干子列表（建图分批用）。 */
    private static <T> List<List<T>> chunk(List<T> list, int size) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            chunks.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return chunks;
    }

    /**
     * 把 TrainCity 实体列表转成 Cypher 参数用的 Map 列表（每条 {id, name}）。
     *
     * 为什么转 Map？
     *   Neo4j driver 的 UNWIND 参数只认 Map/基本类型，不认自定义实体类（TrainCity），
     *   所以要把字段手动塞进 HashMap，交给 Cypher 按 row.id / row.name 取。
     */
    private List<Map<String, Object>> toCityRows(List<TrainCity> cities) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TrainCity c : cities) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            rows.add(m);
        }
        return rows;
    }

    /** 同 toCityRows，把 TrainStation 转成 {id, name, cityId} 的 Map 列表。 */
    private List<Map<String, Object>> toStationRows(List<TrainStation> stations) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (TrainStation s : stations) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("cityId", s.getCityId());
            rows.add(m);
        }
        return rows;
    }
}
