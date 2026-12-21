package com.campus.lab.controller;

import com.campus.lab.service.AnnouncementService;
import com.campus.lab.service.LabService;
import com.campus.lab.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页与学生首页
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final LabService labService;
    private final AnnouncementService announcementService;
    private final SystemConfigService systemConfigService;

    /**
     * 主入口统一进入 Vue 单页应用；旧版 Thymeleaf 页面仅作为迁移参考保留。
     */
    @GetMapping("/")
    public String index() {
        return "redirect:/app/";
    }

    @GetMapping("/student/home")
    public String studentHome(Model model) {
        model.addAttribute("labs", labService.listAll());
        model.addAttribute("announcements", announcementService.latest());
        model.addAttribute("config", systemConfigService.get());
        return "student/home";
    }
}
