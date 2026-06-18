package com.next.controller;

import com.next.common.JsonData;
import com.next.param.TrainStationParam;
import com.next.service.TrainStationService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;

/**
 * 车站控制器（Train = 火车，Station = 车站，Controller = 控制器）
 *
 * 负责车站管理的增删改查，所有接口挂在 /admin/train/station 下。
 */
@Controller
@RequestMapping("/admin/train/station")
public class TrainStationController {

    @Resource
    private TrainStationService trainStationService;

    @RequestMapping("/list.page")
    public ModelAndView page() {
        return new ModelAndView("trainStation");
    }

    @RequestMapping("/list.json")
    @ResponseBody
    public JsonData list() {
        return JsonData.success(trainStationService.getAll());
    }

    @RequestMapping("/save.json")
    @ResponseBody
    public JsonData save(TrainStationParam param) {
        trainStationService.save(param);
        return JsonData.success();
    }

    @RequestMapping("/update.json")
    @ResponseBody
    public JsonData update(TrainStationParam param) {
        trainStationService.update(param);
        return JsonData.success();
    }

    @RequestMapping("/delete.json")
    @ResponseBody
    public JsonData delete(@RequestParam("id") Integer id) {
        trainStationService.delete(id);
        return JsonData.success();
    }

}
