package com.next.common;

/**
 * Elasticsearch 常量
 *
 * Elasticsearch（简称 ES）是什么？
 *   Elasticsearch 是一个搜索引擎（搜索数据的专用工具，类似百度但搜的是自己系统的数据）。
 *   用户输入"北京→上海"，MySQL 逐条比对太慢，ES 建好索引后毫秒级返回结果。
 *   项目中车次信息存 MySQL，搜索时同步到 ES，由 ES 承担搜索功能。
 *
 * ES 名词和 MySQL 名词的对应关系（类比理解）：
 *   MySQL 的"数据库"  ≈  ES 的"索引（Index）"
 *   MySQL 的"表"      ≈  ES 的"类型（Type）"（ES 7.x 版本后逐步废弃 type）
 *   MySQL 的"字段"    ≈  ES 的"列（Column）"/ 属性
 *
 * 这个接口只定义常量，不写方法。
 * 接口里的字段默认是 public static final，不用手动写：
 *   String INDEX = "..." 等价于 public static final String INDEX = "..."
 */
public interface TrainEsConstant {

    /** ES 索引名（类比 MySQL 库名），存车次数据的索引 */
    String INDEX = "index-station-number";

    /** ES 文档类型（类比 MySQL 表名），老版本 ES 的概念，统一用 "doc" */
    String TYPE = "_doc";

    /** ES 中车次编号的字段名，对应 train_seat 表的 train_number_id 字段 */
    String COLUMN_TRAIN_NUMBER = "train_number";

}