package com.next.controller;

import com.next.common.JsonData;
import com.next.model.TrainTraveller;
import com.next.service.TrainTravellerService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;

// ★★★★★ 补漏说明 ★★★★★
// 原文件只有 page() 一个方法（空壳），trainTraveller.jsp 的 Vue 组件需要调
// list/save/update/delete 四个 JSON 接口才能正常工作，全部在这里补上。
// 同时把原来直接注入 Mapper 改成了注入 Service（Controller → Service → Mapper 是标准三层调用链）。
// ★★★★★★★★★★★★★★

/**
 * 乘客管理控制器（Train = 火车，Traveller = 乘客/乘车人，Controller = 控制器）
 *
 * 负责乘客的增删改查，所有接口挂在 /admin/train/traveller 下。
 * 乘客指购票时填写的乘车人（姓名、身份证号、证件类型等），和用户账号（买票的人）是分开的概念——
 * 一个用户可以给多个乘客买票，买票时从已保存的乘客列表里选。
 *
 * 方法分两类：
 *   .page → 返回页面（ModelAndView），浏览器渲染 JSP
 *   .json → 返回 JSON 数据（@ResponseBody），前端 Vue 异步调用
 */
@Controller                                                       // @Controller：声明为 Spring MVC 控制器 Bean
@RequestMapping("/admin/train/traveller")                        // @RequestMapping：类级别路径前缀，本类所有 URL 都以此为根
public class TrainTravellerController {

    // ★ 补漏：原文件注入的是 TrainTravellerMapper（数据访问层），Controller 不应该直接调 Mapper，
    // 改成注入 TrainTravellerService（业务逻辑层），这是标准的三层架构调用顺序
    @Resource                                                     // @Resource：Spring 自动注入 TrainTravellerService 实例（IoC/DI）
    private TrainTravellerService trainTravellerService;          // 乘客 Service（操作 train_traveller 表）

    /**
     * 乘客管理列表页（list = 列表，page = 页面）
     * 访问 /admin/train/traveller/list.page → 返回 trainTraveller.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 /admin/train/traveller/list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包盒
        return new ModelAndView("trainTraveller");               // "trainTraveller" → Spring 视图解析器拼接为 /WEB-INF/views/trainTraveller.jsp
    }

    // ★ 补漏：原文件没有这个接口。前端 Vue 页面 mounted 后调 list.json 拉乘客列表数据
    /**
     * 乘客列表数据（list = 列表，json = JSON 格式返回）
     * 前端 Vue 通过 fetch('/admin/train/traveller/list.json') 异步拉取，不刷新整个页面
     */
    @RequestMapping("/list.json")                                // 映射 URL 路径 /admin/train/traveller/list.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON 写入 HTTP 响应体，不跳页
    public JsonData list() {                                     // JsonData = 项目统一 JSON 返回格式（ret/code/msg/data）
        return JsonData.success(trainTravellerService.getAll()); // success(数据) → 把乘客列表装进 data 字段返回前端
    }

    // ★ 补漏：原文件没有。前端弹窗表单提交时调 save.json
    /**
     * 新增乘客（save = 保存/新增）
     *
     * Spring 自动将请求参数绑定到 TrainTraveller 对象的各字段上。
     * TrainTraveller 是 Model 类（对应 train_traveller 表），这里直接当入参用。
     * 和 TrainCityParam 那种单独建 Param 类的做法不同——TrainTraveller 没配单独的 Param 类，直接复用 Model。
     */
    @RequestMapping("/save.json")                                // 映射 URL 路径 /admin/train/traveller/save.json
    @ResponseBody
    public JsonData save(TrainTraveller param) {                 // TrainTraveller = 乘客 Model，Spring 自动绑定前端传来的 name/idNumber 等字段
        trainTravellerService.save(param);                       // 调 Service 层保存乘客
        return JsonData.success();                               // 返回空数据的成功状态
    }

    // ★ 补漏：原文件没有。前端弹窗编辑确认后调 update.json
    /**
     * 更新乘客（update = 更新/修改）
     *
     * 和 save 共用 TrainTraveller 入参。Service 层通过 param.id 判断——id 有值就是更新，
     * selectByPrimaryKey 查一下存在不存在，再 updateByPrimaryKeySelective 更新。
     */
    @RequestMapping("/update.json")                              // 映射 URL 路径 /admin/train/traveller/update.json
    @ResponseBody
    public JsonData update(TrainTraveller param) {
        trainTravellerService.update(param);                     // 调 Service 层更新乘客信息
        return JsonData.success();
    }

    // ★ 补漏：原文件没有。前端删除确认后调 delete.json?id=xxx
    /**
     * 删除乘客（delete = 删除）
     *
     * @RequestParam("id")：从 URL 查询参数（Query String）?id=3 中取值，绑定到 Long id 参数上。
     *   为什么是 Long？—— train_traveller 表主键是 BIGINT 类型，对应 Java 的 Long，不能用 Integer（会溢出）。
     *   用 @RequestParam 是因为删除只传一个 id，不需要整个对象，比 POST body 更直接。
     */
    @RequestMapping("/delete.json")                              // 映射 URL 路径 /admin/train/traveller/delete.json
    @ResponseBody
    public JsonData delete(@RequestParam("id") Long id) {        // @RequestParam("id") → 从 ?id=5 中取 id 值
        trainTravellerService.delete(id);                        // 调 Service 层删除乘客（先查存在再删）
        return JsonData.success();
    }
}