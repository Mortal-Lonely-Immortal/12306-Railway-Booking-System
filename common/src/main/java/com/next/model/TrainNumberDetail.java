package com.next.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

// @Builder（建造者）：Lombok 注解，生成 builder() 静态方法 + TrainNumberDetailBuilder 内部类，支持链式调用 .xxx().build()
// @NoArgsConstructor（无参构造）：Lombok 注解，生成无参构造器，MyBatis 映射结果集时用
// @AllArgsConstructor（全参构造）：Lombok 注解，生成全字段构造器，@Builder 和 @NoArgsConstructor 共存时必须显式声明
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrainNumberDetail {
    private Integer id;

    private Integer trainNumberId;

    private Integer fromStationId;

    private Integer fromCityId;

    private Integer toStationId;

    private Integer toCityId;

    private Integer stationIndex;

    private Integer relativeMinute;

    private Integer waitMinute;

    private String money;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getTrainNumberId() {
        return trainNumberId;
    }

    public void setTrainNumberId(Integer trainNumberId) {
        this.trainNumberId = trainNumberId;
    }

    public Integer getFromStationId() {
        return fromStationId;
    }

    public void setFromStationId(Integer fromStationId) {
        this.fromStationId = fromStationId;
    }

    public Integer getFromCityId() {
        return fromCityId;
    }

    public void setFromCityId(Integer fromCityId) {
        this.fromCityId = fromCityId;
    }

    public Integer getToStationId() {
        return toStationId;
    }

    public void setToStationId(Integer toStationId) {
        this.toStationId = toStationId;
    }

    public Integer getToCityId() {
        return toCityId;
    }

    public void setToCityId(Integer toCityId) {
        this.toCityId = toCityId;
    }

    public Integer getStationIndex() {
        return stationIndex;
    }

    public void setStationIndex(Integer stationIndex) {
        this.stationIndex = stationIndex;
    }

    public Integer getRelativeMinute() {
        return relativeMinute;
    }

    public void setRelativeMinute(Integer relativeMinute) {
        this.relativeMinute = relativeMinute;
    }

    public Integer getWaitMinute() {
        return waitMinute;
    }

    public void setWaitMinute(Integer waitMinute) {
        this.waitMinute = waitMinute;
    }

    public String getMoney() {
        return money;
    }

    public void setMoney(String money) {
        this.money = money == null ? null : money.trim();
    }
}