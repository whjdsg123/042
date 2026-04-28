package com.lab.reservation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "wechat.mp")
public class WeChatMpProperties {
    private String appId;
    private String appSecret;
    private String token;
    private String aesKey;
    private Map<String, String> templateId;
}
