package com.next.controller;

import com.next.common.JsonData;
import com.next.model.TrainUser;
import com.next.service.TrainUserService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;

// ★★★★★ 补漏说明 ★★★★★
// 原文件只有 page() 一个方法（空壳），trainUser.jsp 的 Vue 组件需要调
// list/save/update/delete 四个 JSON 接口才能正常工作，全部在这里补上。
// 同时把原来直接注入 Mapper 改成了注入 Service（Controller → Service → Mapper 是标准三层调用链）。
// ★★★★★★★★★★★★★★

/**
 * 用户管理控制器（TrainUser = 火车票系统注册用户，Controller = 控制器）
 *
 * 负责用户的增删改查，所有接口挂在 /admin/train/user 下。
 * 用户指注册购票账号的人（手机号、邮箱、密码），和乘客（乘车人）是两个概念——
 * 一个用户可以给多个乘客买票。
 *
 * 方法分两类：
 *   .page → 返回页面（ModelAndView），浏览器渲染 JSP
 *   .json → 返回 JSON 数据（@ResponseBody），前端 Vue 异步调用
 */
@Controller                                                       // @Controller：声明为 Spring MVC 控制器 Bean
@RequestMapping("/admin/train/user")                               // @RequestMapping：类级别路径前缀，本类所有 URL 都以此为根
public class TrainUserController {

    // ★ 补漏：原文件注入的是 TrainUserMapper（数据访问层），Controller 不应该直接调 Mapper，
    // 改成注入 TrainUserService（业务逻辑层），这是标准的三层架构调用顺序
    @Resource                                                     // @Resource：Spring 自动注入 TrainUserService 实例（IoC/DI）
    private TrainUserService trainUserService;                     // 用户 Service（操作 train_user 表）

    /**
     * 用户管理列表页（list = 列表，page = 页面）
     * 访问 /admin/train/user/list.page → 返回 trainUser.jsp 视图
     */
    @RequestMapping("/list.page")                                // 映射 URL 路径 /admin/train/user/list.page
    public ModelAndView page() {                                 // ModelAndView = 视图名 + 数据打包盒
        return new ModelAndView("trainUser");                    // "trainUser" → Spring 视图解析器拼接为 /WEB-INF/views/trainUser.jsp
    }

    // ★ 补漏：原文件没有这个接口。前端 Vue 页面 mounted 后调 list.json 拉用户列表数据
    /**
     * 用户列表数据（list = 列表，json = JSON 格式返回）
     * 前端 Vue 通过 fetch('/admin/train/user/list.json') 异步拉取，不刷新整个页面
     */
    @RequestMapping("/list.json")                                // 映射 URL 路径 /admin/train/user/list.json
    @ResponseBody                                                  // @ResponseBody：返回值序列化为 JSON 写入 HTTP 响应体，不跳页
    public JsonData list() {                                     // JsonData = 项目统一 JSON 返回格式（ret/code/msg/data）
        return JsonData.success(trainUserService.getAll());      // success(数据) → 把用户列表装进 data 字段返回前端
    }

    // ★ 补漏：原文件没有。前端弹窗表单提交时调 save.json
    /**
     * 新增用户（save = 保存/新增）
     *
     * Spring 自动将请求参数绑定到 TrainUser 对象的各字段上。
     * TrainUser 是 Model 类（对应 train_user 表），这里直接当入参用。
     */
    @RequestMapping("/save.json")                                // 映射 URL 路径 /admin/train/user/save.json
    @ResponseBody
    public JsonData save(TrainUser param) {                      // TrainUser = 用户 Model，Spring 自动绑定前端传来的 name/telephone 等字段
        trainUserService.save(param);                            // 调 Service 层保存用户
        return JsonData.success();                               // 返回空数据的成功状态
    }

    // ★ 补漏：原文件没有。前端弹窗编辑确认后调 update.json
    /**
     * 更新用户（update = 更新/修改）
     *
     * 和 save 共用 TrainUser 入参。Service 层通过 param.id 判断——id 有值就是更新，
     * selectByPrimaryKey 查一下存在不存在，再 updateByPrimaryKeySelective 更新。
     */
    @RequestMapping("/update.json")                              // 映射 URL 路径 /admin/train/user/update.json
    @ResponseBody
    public JsonData update(TrainUser param) {
        trainUserService.update(param);                          // 调 Service 层更新用户信息
        return JsonData.success();
    }

    // ★ 补漏：原文件没有。前端删除确认后调 delete.json?id=xxx
    /**
     * 删除用户（delete = 删除）
     *
     * @RequestParam("id")：从 URL 查询参数（Query String）?id=3 中取值，绑定到 Long id 参数上。
     *   为什么是 Long？—— train_user 表主键是 BIGINT 类型，对应 Java 的 Long，不能用 Integer（会溢出）。
     *   用 @RequestParam 是因为删除只传一个 id，不需要整个对象，比 POST body 更直接。
     */
    @RequestMapping("/delete.json")                              // 映射 URL 路径 /admin/train/user/delete.json
    @ResponseBody
    public JsonData delete(@RequestParam("id") Long id) {        // @RequestParam("id") → 从 ?id=5 中取 id 值
        trainUserService.delete(id);                             // 调 Service 层删除用户（先查存在再删）
        return JsonData.success();
    }
}
