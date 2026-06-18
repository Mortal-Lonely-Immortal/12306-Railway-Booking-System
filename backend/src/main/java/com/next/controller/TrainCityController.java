package com.next.controller;

import com.next.common.JsonData;
import com.next.param.TrainCityParam;
import com.next.service.TrainCityService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;

/**
 * 火车城市控制器（Train = 火车，City = 城市，Controller = 控制器）
 *
 * 负责城市管理的增删改查，所有接口都挂在 /admin/train/city 路径下。
 *
 * 方法分两类：
 *   .page → 返回页面（ModelAndView），浏览器打开直接看
 *   .json → 返回 JSON 数据（@ResponseBody），前端 AJAX 异步调用
 */
@Controller                                                       // @Controller：声明为 Spring MVC 控制器 Bean
@RequestMapping("/admin/train/city")                              // @RequestMapping：类级别的路径前缀，下面所有方法的 URL 都以此为根
public class TrainCityController {

    @Resource                                                     // @Resource：Spring 自动注入 TrainCityService 的实例（IoC/DI）
    private TrainCityService trainCityService;                    // private = 私有，TrainCityService = 类型，trainCityService = 引用变量（绳子）

    /**
     * 城市列表页（page = 页面）
     * 访问 /admin/train/city/list.page → 返回 trainCity.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 /admin/train/city/list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包在一起返回
        return new ModelAndView("trainCity");                    // "trainCity" → Spring 解析为 /WEB-INF/views/trainCity.jsp
    }

    /**
     * 城市列表数据（list = 列表，json = JSON 格式返回）
     * 前端 DataTables/AJAX 通过此接口异步拉取城市列表数据，不刷新整个页面
     */
    @RequestMapping("/list.json")                                // 映射 URL 路径 /admin/train/city/list.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON 写入 HTTP 响应体，不跳页面
    public JsonData list() {                                     // JsonData = 项目统一 JSON 返回格式（ret/code/msg/data）
        return JsonData.success(trainCityService.getAll());      // success(数据) → 把城市列表装进 data 字段返回前端
    }

    /**
     * 新增城市（save = 保存/新增）
     * Spring 自动将请求参数绑定到 TrainCityParam 对象的各字段上
     */
    @RequestMapping("/save.json")
    @ResponseBody
    public JsonData save(TrainCityParam param) {                 // TrainCityParam = 城市参数对象（封装前端传来的城市字段）
        trainCityService.save(param);                            // 调 Service 层保存城市，Service 内部调 Mapper 写数据库
        return JsonData.success();                               // 保存成功，返回无数据的成功状态
    }

    /**
     * 更新城市（update = 更新/修改）
     * 和 save 共用同一个 TrainCityParam，通过 param 里的 id 字段区分是新增还是修改
     */
    @RequestMapping("/update.json")
    @ResponseBody
    public JsonData update(TrainCityParam param) {
        trainCityService.update(param);                          // 调 Service 层更新城市信息
        return JsonData.success();
    }

    // ★ 补漏：原 Controller 缺删除接口，trainCity.jsp 的删除按钮调不到后端，这里补上
    /**
     * 删除城市（delete = 删除）
     *
     * @RequestParam("id")：从 URL 查询参数 ?id=xxx 中取值，绑定到 Integer id 参数上
     *   @RequestParam（请求参数注解）：告诉 Spring "这个参数的值从请求的 Query String 里取"
     */
    @RequestMapping("/delete.json")                                // 映射 URL 路径 /admin/train/city/delete.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON（不跳页）
    public JsonData delete(@RequestParam("id") Integer id) {       // @RequestParam("id") → 从 ?id=3 中取 id 值
        trainCityService.delete(id);                               // 调 Service 层删除（Service 内部先查存在再删）
        return JsonData.success();                                 // 返回空数据的成功状态
    }

}
