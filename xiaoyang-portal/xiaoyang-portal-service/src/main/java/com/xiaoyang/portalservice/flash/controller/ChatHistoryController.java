package com.xiaoyang.portalservice.flash.controller;

import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.portalservice.flash.service.IChatHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author xiaoyang
 * @since 2026-11-12
 */
@RestController
@RequestMapping("/chat-history")
public class ChatHistoryController {

    @Autowired
    private IChatHistoryService chatHistoryService;

    @PostMapping("/test")
    public R<String> test(@RequestParam String input, @RequestParam String id) {
        return R.ok(chatHistoryService.test(input, id));
    }
}
