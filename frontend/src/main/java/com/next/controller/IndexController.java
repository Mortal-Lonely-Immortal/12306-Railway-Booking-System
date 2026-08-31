package com.next.controller;

import com.next.common.JsonData;
import com.next.dao.TrainStationMapper;
import com.next.dao.TrainUserMapper;
import com.next.model.TrainUser;
import com.next.service.TrainStationService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.ModelAndView;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class IndexController {

    @Resource
    private TrainStationService trainStationService;

    @Resource
    private TrainUserMapper trainUserMapper;

    @Resource
    private TrainStationMapper trainStationMapper;

    @RequestMapping("/")
    public ModelAndView index() {
        return new ModelAndView("pages/index");
    }

    @RequestMapping("/register.json")
    @ResponseBody
    public JsonData register(
            @RequestParam String loginType,
            @RequestParam String account,
            @RequestParam String password,
            @RequestParam String name,
            HttpServletRequest request) {

        TrainUser exist = null;
        if ("phone".equals(loginType)) {
            exist = trainUserMapper.selectByTelephone(account);
        } else if ("studentId".equals(loginType)) {
            exist = trainUserMapper.selectByStudentId(account);
        } else {
            return JsonData.fail("请选择手机号或学号注册");
        }
        if (exist != null) {
            return JsonData.fail("该账号已被注册");
        }

        String hashedPassword = new BCryptPasswordEncoder().encode(password);
        TrainUser.TrainUserBuilder builder = TrainUser.builder()
                .name(name).password(hashedPassword).status(1)
                .mail(account + "@test.com");
        if ("phone".equals(loginType)) {
            builder.telephone(account);
        } else {
            builder.studentId(account);
        }
        TrainUser newUser = builder.build();
        trainUserMapper.insertSelective(newUser);

        TrainUser sessionUser = trainUserMapper.selectByPrimaryKey(newUser.getId());
        sessionUser.setPassword(null);
        request.getSession().setAttribute("user", sessionUser);
        return JsonData.success(sessionUser);
    }

    @RequestMapping("/login.json")
    @ResponseBody
    public JsonData login(
            @RequestParam String loginType,
            @RequestParam String account,
            @RequestParam String password,
            HttpServletRequest request) {

        TrainUser user = null;
        if ("phone".equals(loginType)) {
            user = trainUserMapper.selectByTelephone(account);
        } else if ("studentId".equals(loginType)) {
            user = trainUserMapper.selectByStudentId(account);
        } else {
            return JsonData.fail("请选择手机号或学号登录");
        }

        if (user == null) {
            return JsonData.fail("账号不存在，请先注册");
        }
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String storedPassword = user.getPassword();
        boolean passwordMatch;

        if (storedPassword != null && storedPassword.startsWith("$2a$")) {
            // BCrypt 哈希
            passwordMatch = encoder.matches(password, storedPassword);
        } else {
            // 旧明文密码兼容：明文比对，成功后自动升级为 BCrypt
            passwordMatch = password.equals(storedPassword);
            if (passwordMatch) {
                trainUserMapper.updatePassword(user.getId(), encoder.encode(password));
            }
        }
        if (!passwordMatch) {
            return JsonData.fail("密码错误");
        }

        user.setPassword(null);
        request.getSession().setAttribute("user", user);
        return JsonData.success(user);
    }

    @RequestMapping("/logout.json")
    @ResponseBody
    public JsonData logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return JsonData.success();
    }

    @RequestMapping("/stationList.json")
    @ResponseBody
    public JsonData stationList() {
        return JsonData.success(trainStationService.getAll());
    }

    @RequestMapping("/stationTree.json")
    @ResponseBody
    public JsonData stationTree() {
        List<Map<String, Object>> flatRows = trainStationMapper.getAllWithProvince();
        Map<Integer, Map<String, Object>> provinceMap = new LinkedHashMap<>();
        for (Map<String, Object> row : flatRows) {
            Integer provinceId = (Integer) row.get("provinceId");
            Map<String, Object> provinceNode = provinceMap.computeIfAbsent(provinceId, k -> {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("id", provinceId);
                p.put("name", row.get("provinceName"));
                p.put("stations", new ArrayList<Map<String, Object>>());
                return p;
            });
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> stations = (List<Map<String, Object>>) provinceNode.get("stations");
            Map<String, Object> stationNode = new LinkedHashMap<>();
            stationNode.put("id", row.get("stationId"));
            stationNode.put("name", row.get("stationName"));
            stationNode.put("cityName", row.get("cityName"));
            stations.add(stationNode);
        }
        return JsonData.success(new ArrayList<>(provinceMap.values()));
    }

    @RequestMapping("/info.json")
    @ResponseBody
    public JsonData info(HttpServletRequest request) {
        TrainUser user = (TrainUser) request.getSession().getAttribute("user");
        if (user == null) {
            return JsonData.success(null);
        }
        // 同时返回 CSRF token，省去一次额外请求
        String token = (String) request.getSession().getAttribute("csrfToken");
        if (token == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            request.getSession().setAttribute("csrfToken", token);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("user", user);
        result.put("csrfToken", token);
        return JsonData.success(result);
    }

    @RequestMapping("/verify.json")
    @ResponseBody
    public JsonData verify(
            @RequestParam String realName,
            @RequestParam String idNumber,
            HttpServletRequest request) {

        TrainUser user = (TrainUser) request.getSession().getAttribute("user");
        if (user == null) {
            return JsonData.fail("请先登录");
        }

        if (realName.length() < 2 || realName.length() > 20) {
            return JsonData.fail("姓名格式不正确");
        }
        if (!idNumber.matches("\\d{17}[\\dXx]")) {
            return JsonData.fail("身份证号格式不正确");
        }

        user.setRealName(realName);
        user.setIdNumber(idNumber);
        user.setVerifyStatus(1);
        trainUserMapper.updateByPrimaryKeySelective(user);

        request.getSession().setAttribute("user", user);
        return JsonData.success(user);
    }

    @RequestMapping("/csrf.json")
    @ResponseBody
    public JsonData csrf(HttpServletRequest request) {
        TrainUser user = (TrainUser) request.getSession().getAttribute("user");
        if (user == null) {
            return JsonData.fail("未登录");
        }
        String token = (String) request.getSession().getAttribute("csrfToken");
        if (token == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            request.getSession().setAttribute("csrfToken", token);
        }
        return JsonData.success(token);
    }

    @RequestMapping("/verifyStatus.json")
    @ResponseBody
    public JsonData verifyStatus(HttpServletRequest request) {
        TrainUser user = (TrainUser) request.getSession().getAttribute("user");
        if (user == null) {
            return JsonData.success(null);
        }
        Map<String, Object> info = new HashMap<>();
        info.put("realName", user.getRealName());
        info.put("idNumber", user.getIdNumber() != null ? hideIdNumber(user.getIdNumber()) : null);
        info.put("verifyStatus", user.getVerifyStatus());
        return JsonData.success(info);
    }

    private String hideIdNumber(String idNumber) {
        if (idNumber == null || idNumber.length() < 7) {
            return idNumber;
        }
        return idNumber.substring(0, 3) + "****" + idNumber.substring(idNumber.length() - 3);
    }
}
