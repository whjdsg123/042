package com.lab.reservation.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.lab.reservation.config.WeChatMpProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class WeChatService {

    private static final Logger logger = LoggerFactory.getLogger(WeChatService.class);

    private static final String ACCESS_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String TEMPLATE_SEND_URL = "https://api.weixin.qq.com/cgi-bin/message/template/send?access_token=%s";
    private static final String USER_INFO_URL = "https://api.weixin.qq.com/cgi-bin/user/info?access_token=%s&openid=%s&lang=zh_CN";

    private static final String ACCESS_TOKEN_KEY = "wechat:mp:access_token";
    private static final String OPENID_MAP_KEY = "wechat:mp:openid:";

    @Autowired
    private WeChatMpProperties weChatMpProperties;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private RestTemplate restTemplate;

    @PostConstruct
    public void init() {
        restTemplate = new RestTemplate();
    }

    public String getAccessToken() {
        String cachedToken = redisTemplate.opsForValue().get(ACCESS_TOKEN_KEY);
        if (cachedToken != null && !cachedToken.isEmpty()) {
            return cachedToken;
        }

        return refreshAccessToken();
    }

    private synchronized String refreshAccessToken() {
        String cachedToken = redisTemplate.opsForValue().get(ACCESS_TOKEN_KEY);
        if (cachedToken != null && !cachedToken.isEmpty()) {
            return cachedToken;
        }

        String url = String.format(ACCESS_TOKEN_URL, weChatMpProperties.getAppId(), weChatMpProperties.getAppSecret());

        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JSONObject jsonObject = JSON.parseObject(response.getBody());

            if (jsonObject.containsKey("access_token")) {
                String accessToken = jsonObject.getString("access_token");
                int expiresIn = jsonObject.getIntValue("expires_in");

                redisTemplate.opsForValue().set(ACCESS_TOKEN_KEY, accessToken, expiresIn - 300, TimeUnit.SECONDS);
                logger.info("微信 access_token 刷新成功");
                return accessToken;
            } else {
                logger.error("获取微信 access_token 失败: {}", response.getBody());
                throw new RuntimeException("获取微信 access_token 失败: " + jsonObject.getString("errmsg"));
            }
        } catch (Exception e) {
            logger.error("调用微信接口获取 access_token 异常", e);
            throw new RuntimeException("获取微信 access_token 失败", e);
        }
    }

    @Async
    public void sendTemplateMessage(String openId, String templateKey, Map<String, Object> data, String url) {
        String templateId = weChatMpProperties.getTemplateId().get(templateKey);
        if (templateId == null || templateId.isEmpty()) {
            logger.warn("未配置模板ID: {}", templateKey);
            return;
        }

        sendTemplateMessage(openId, templateId, data, url);
    }

    @Async
    public void sendTemplateMessage(String openId, String templateId, Map<String, Object> data, String url) {
        String accessToken = getAccessToken();
        String requestUrl = String.format(TEMPLATE_SEND_URL, accessToken);

        Map<String, Object> params = new HashMap<>();
        params.put("touser", openId);
        params.put("template_id", templateId);
        if (url != null && !url.isEmpty()) {
            params.put("url", url);
        }
        params.put("data", buildTemplateData(data));

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> request = new HttpEntity<>(JSON.toJSONString(params), headers);

            ResponseEntity<String> response = restTemplate.postForEntity(requestUrl, request, String.class);
            JSONObject jsonObject = JSON.parseObject(response.getBody());

            if (jsonObject.getIntValue("errcode") == 0) {
                logger.info("微信模板消息发送成功, openId: {}", openId);
            } else {
                logger.error("微信模板消息发送失败: {} - {}", jsonObject.getIntValue("errcode"), jsonObject.getString("errmsg"));

                if (jsonObject.getIntValue("errcode") == 40001 || jsonObject.getIntValue("errcode") == 42001) {
                    redisTemplate.delete(ACCESS_TOKEN_KEY);
                }
            }
        } catch (Exception e) {
            logger.error("发送微信模板消息异常", e);
        }
    }

    @Async
    public void sendReservationCreatedMessage(String openId, String studentName, String instrumentName,
                                               String startTime, String endTime, String location) {
        Map<String, Object> data = new HashMap<>();
        data.put("first", "您的预约申请已提交，请等待审批");
        data.put("keyword1", studentName);
        data.put("keyword2", instrumentName);
        data.put("keyword3", startTime + " 至 " + endTime);
        data.put("keyword4", location);
        data.put("remark", "请等待教师审批，审批结果将通过消息通知您");

        sendTemplateMessage(openId, "reservation-created", data, null);
    }

    @Async
    public void sendReservationApprovedMessage(String openId, String studentName, String instrumentName,
                                                 String startTime, String endTime, String checkInCode) {
        Map<String, Object> data = new HashMap<>();
        data.put("first", "恭喜！您的预约申请已被批准");
        data.put("keyword1", studentName);
        data.put("keyword2", instrumentName);
        data.put("keyword3", startTime + " 至 " + endTime);
        data.put("keyword4", checkInCode);
        data.put("remark", "请在预约开始前15分钟到达实验室使用签到码签到");

        sendTemplateMessage(openId, "reservation-approved", data, null);
    }

    @Async
    public void sendReservationRejectedMessage(String openId, String studentName, String instrumentName,
                                                 String startTime, String reason) {
        Map<String, Object> data = new HashMap<>();
        data.put("first", "抱歉，您的预约申请被拒绝");
        data.put("keyword1", studentName);
        data.put("keyword2", instrumentName);
        data.put("keyword3", startTime);
        data.put("keyword4", reason != null ? reason : "未说明原因");
        data.put("remark", "如有疑问，请联系实验室管理员");

        sendTemplateMessage(openId, "reservation-rejected", data, null);
    }

    @Async
    public void sendCheckInReminderMessage(String openId, String studentName, String instrumentName,
                                             String startTime, String location, String checkInCode) {
        Map<String, Object> data = new HashMap<>();
        data.put("first", "预约提醒：您的实验即将开始");
        data.put("keyword1", studentName);
        data.put("keyword2", instrumentName);
        data.put("keyword3", startTime);
        data.put("keyword4", location);
        data.put("remark", "签到码：" + checkInCode + "，请准时到达实验室签到");

        sendTemplateMessage(openId, "check-in-reminder", data, null);
    }

    @Async
    public void sendReportReviewedMessage(String openId, String studentName, String instrumentName,
                                            String status, String comments) {
        Map<String, Object> data = new HashMap<>();
        data.put("first", "您的实验报告已审核完成");
        data.put("keyword1", studentName);
        data.put("keyword2", instrumentName);
        data.put("keyword3", status);
        data.put("keyword4", comments != null ? comments : "无");
        data.put("remark", "感谢您使用实验室预约系统");

        sendTemplateMessage(openId, "report-reviewed", data, null);
    }

    public void bindOpenId(String username, String openId) {
        redisTemplate.opsForValue().set(OPENID_MAP_KEY + username, openId);
        logger.info("用户 {} 绑定微信 openId: {}", username, openId);
    }

    public String getOpenIdByUsername(String username) {
        return redisTemplate.opsForValue().get(OPENID_MAP_KEY + username);
    }

    public void unbindOpenId(String username) {
        redisTemplate.delete(OPENID_MAP_KEY + username);
        logger.info("用户 {} 解绑微信", username);
    }

    public JSONObject getUserInfo(String openId) {
        String accessToken = getAccessToken();
        String url = String.format(USER_INFO_URL, accessToken, openId);

        try {
            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            return JSON.parseObject(response.getBody());
        } catch (Exception e) {
            logger.error("获取微信用户信息异常", e);
            return null;
        }
    }

    private Map<String, Map<String, String>> buildTemplateData(Map<String, Object> data) {
        Map<String, Map<String, String>> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            Map<String, String> valueMap = new HashMap<>();
            valueMap.put("value", entry.getValue().toString());
            result.put(entry.getKey(), valueMap);
        }
        return result;
    }
}
