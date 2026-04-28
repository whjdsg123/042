package com.lab.reservation.controller;

import com.lab.reservation.service.WeChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/wechat")
public class WeChatController {

    @Autowired
    private WeChatService weChatService;

    @PostMapping("/bind")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> bindWeChat(
            @AuthenticationPrincipal String username,
            @RequestBody BindRequest request) {
        try {
            weChatService.bindOpenId(username, request.getOpenId());
            return ResponseEntity.ok().body("微信绑定成功");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("绑定失败: " + e.getMessage());
        }
    }

    @PostMapping("/unbind")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> unbindWeChat(@AuthenticationPrincipal String username) {
        try {
            weChatService.unbindOpenId(username);
            return ResponseEntity.ok().body("微信解绑成功");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("解绑失败: " + e.getMessage());
        }
    }

    @GetMapping("/status")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getBindStatus(@AuthenticationPrincipal String username) {
        String openId = weChatService.getOpenIdByUsername(username);
        Map<String, Object> result = new HashMap<>();
        result.put("bound", openId != null && !openId.isEmpty());
        result.put("openId", openId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/qrcode/bind")
    @PreAuthorize("hasRole('STUDENT') or hasRole('TEACHER') or hasRole('ADMIN')")
    public ResponseEntity<?> getBindQRCode(@AuthenticationPrincipal String username) {
        String bindUrl = String.format("https://open.weixin.qq.com/connect/oauth2/authorize?appid=%s&redirect_uri=%s&response_type=code&scope=snsapi_base&state=%s#wechat_redirect",
                "YOUR_APP_ID",
                "YOUR_REDIRECT_URI",
                username);

        Map<String, String> result = new HashMap<>();
        result.put("bindUrl", bindUrl);
        result.put("message", "请在微信中打开此链接完成绑定");
        return ResponseEntity.ok(result);
    }

    public static class BindRequest {
        private String openId;
        private String code;

        public String getOpenId() {
            return openId;
        }

        public void setOpenId(String openId) {
            this.openId = openId;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }
    }
}
