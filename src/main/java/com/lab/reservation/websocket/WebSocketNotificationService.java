package com.lab.reservation.websocket;

import com.alibaba.fastjson.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class WebSocketNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketNotificationService.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private WebSocketSessionManager sessionManager;

    @Async
    public void sendReservationCreated(String username, Long reservationId, String instrumentName,
                                        String startTime, String endTime) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);
        data.put("startTime", startTime);
        data.put("endTime", endTime);

        sendNotification(username, "reservation_created", "预约申请已提交",
                "您对 " + instrumentName + " 的预约申请已提交，等待教师审批", data);
    }

    @Async
    public void sendReservationApproved(String username, Long reservationId, String instrumentName,
                                          String startTime, String endTime, String checkInCode) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);
        data.put("startTime", startTime);
        data.put("endTime", endTime);
        data.put("checkInCode", checkInCode);

        sendNotification(username, "reservation_approved", "预约已批准",
                "您对 " + instrumentName + " 的预约已批准！签到码：" + checkInCode, data);
    }

    @Async
    public void sendReservationRejected(String username, Long reservationId, String instrumentName,
                                          String reason) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);
        data.put("reason", reason);

        sendNotification(username, "reservation_rejected", "预约被拒绝",
                "您对 " + instrumentName + " 的预约被拒绝。原因：" + (reason != null ? reason : "未说明"), data);
    }

    @Async
    public void sendReservationCancelled(String username, Long reservationId, String instrumentName) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);

        sendNotification(username, "reservation_cancelled", "预约已取消",
                "您对 " + instrumentName + " 的预约已取消", data);
    }

    @Async
    public void sendReservationExpired(String username, Long reservationId, String instrumentName) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);

        sendNotification(username, "reservation_expired", "预约已过期",
                "您对 " + instrumentName + " 的预约因未签到已过期", data);
    }

    @Async
    public void sendCheckInSuccess(String username, Long reservationId, String instrumentName) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);

        sendNotification(username, "check_in_success", "签到成功",
                "您已成功签到 " + instrumentName, data);
    }

    @Async
    public void sendCheckInReminder(String username, Long reservationId, String instrumentName,
                                      String startTime, String checkInCode) {
        JSONObject data = new JSONObject();
        data.put("reservationId", reservationId);
        data.put("instrumentName", instrumentName);
        data.put("startTime", startTime);
        data.put("checkInCode", checkInCode);

        sendNotification(username, "check_in_reminder", "签到提醒",
                "您的预约 " + instrumentName + " 即将开始，签到码：" + checkInCode, data);
    }

    @Async
    public void sendReportReviewed(String username, Long reportId, String instrumentName,
                                     String status, String comments) {
        JSONObject data = new JSONObject();
        data.put("reportId", reportId);
        data.put("instrumentName", instrumentName);
        data.put("status", status);
        data.put("comments", comments);

        String title = "已通过".equals(status) ? "报告审核通过" : "报告审核未通过";
        sendNotification(username, "report_reviewed", title,
                "您关于 " + instrumentName + " 的实验报告审核结果：" + status, data);
    }

    @Async
    public void sendViolationRecord(String username, String violationType, String description) {
        JSONObject data = new JSONObject();
        data.put("violationType", violationType);
        data.put("description", description);

        sendNotification(username, "violation_record", "违规记录",
                "系统检测到您有新的违规记录：" + description, data);
    }

    @Async
    public void sendCustomNotification(String username, String type, String title, String message, JSONObject data) {
        sendNotification(username, type, title, message, data);
    }

    @Async
    public void broadcastNotification(String type, String title, String message, JSONObject data) {
        for (String username : sessionManager.getAllSessions().keySet()) {
            sendNotification(username, type, title, message, data);
        }
    }

    private void sendNotification(String username, String type, String title, String message, JSONObject data) {
        WebSocketSession session = sessionManager.getSession(username);
        if (session == null || !session.isOpen()) {
            logger.debug("用户 {} 未连接 WebSocket，无法发送通知", username);
            return;
        }

        JSONObject notification = new JSONObject();
        notification.put("type", type);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("timestamp", LocalDateTime.now().format(FORMATTER));
        notification.put("read", false);

        if (data != null) {
            notification.put("data", data);
        }

        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(notification.toJSONString()));
            }
            logger.debug("已向用户 {} 发送通知: {}", username, type);
        } catch (IOException e) {
            logger.error("发送 WebSocket 通知失败", e);
        }
    }
}
