package com.teum.spring.controller;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PageController {
    private static final Set<String> PAGES=Set.of("index","explore","place","detail","result","saved",
         "login","signup","mypage","onboarding","reset-password");
    @GetMapping("/")
    public String home(HttpServletResponse res) {
        res.setHeader("Cache-Control","no-store");
        return "index";
    }
    @GetMapping("/{page:[a-z-]+}.html")
    public String page(@PathVariable("page") String page,HttpServletResponse res) {
        if(!PAGES.contains(page)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        res.setHeader("Cache-Control","no-store");
        return page;
    }
}
