package com.next.controller;

import com.next.common.JsonData;
import com.next.service.AnalyticsService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;

@Controller
@RequestMapping("/admin/analytics")
public class AnalyticsController {

    @Resource
    private AnalyticsService analyticsService;

    /** 仪表盘概览（4 张统计卡片） */
    @RequestMapping("/overview.json")
    @ResponseBody
    public JsonData overview(@RequestParam(defaultValue = "") String date) {
        if (date.isEmpty()) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        }
        return JsonData.success(analyticsService.getOverview(date));
    }

    /** 按小时统计（柱状图） */
    @RequestMapping("/byHour.json")
    @ResponseBody
    public JsonData byHour(@RequestParam(defaultValue = "") String date) {
        if (date.isEmpty()) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        }
        return JsonData.success(analyticsService.getOrdersByHour(date));
    }

    /** 按状态统计（饼图） */
    @RequestMapping("/byStatus.json")
    @ResponseBody
    public JsonData byStatus(@RequestParam(defaultValue = "") String date) {
        if (date.isEmpty()) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        }
        return JsonData.success(analyticsService.getOrdersByStatus(date));
    }

    /** 按出发站统计 TOP10（柱状图） */
    @RequestMapping("/byStation.json")
    @ResponseBody
    public JsonData byStation(@RequestParam(defaultValue = "") String date) {
        if (date.isEmpty()) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        }
        return JsonData.success(analyticsService.getOrdersByStation(date));
    }

    /** 省份拥堵图（中国地图热力图） */
    @RequestMapping("/provinceCongestion.json")
    @ResponseBody
    public JsonData provinceCongestion(@RequestParam(defaultValue = "") String date) {
        if (date.isEmpty()) {
            date = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        }
        return JsonData.success(analyticsService.getProvinceCongestion(date));
    }
}
