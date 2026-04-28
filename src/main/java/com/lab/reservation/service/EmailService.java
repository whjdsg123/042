package com.lab.reservation.service;

import com.lab.reservation.entity.Reservation;
import com.lab.reservation.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Async
    public void sendReservationCreatedEmail(User user, Reservation reservation) {
        String subject = "预约申请已提交 - " + reservation.getInstrument().getName();
        String content = buildReservationCreatedContent(user, reservation);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    @Async
    public void sendReservationApprovedEmail(User user, Reservation reservation) {
        String subject = "预约已批准 - " + reservation.getInstrument().getName();
        String content = buildReservationApprovedContent(user, reservation);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    @Async
    public void sendReservationRejectedEmail(User user, Reservation reservation, String reason) {
        String subject = "预约被拒绝 - " + reservation.getInstrument().getName();
        String content = buildReservationRejectedContent(user, reservation, reason);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    @Async
    public void sendReservationCancelledEmail(User user, Reservation reservation) {
        String subject = "预约已取消 - " + reservation.getInstrument().getName();
        String content = buildReservationCancelledContent(user, reservation);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    @Async
    public void sendCheckInReminderEmail(User user, Reservation reservation) {
        String subject = "预约提醒 - 请准时签到";
        String content = buildCheckInReminderContent(user, reservation);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    @Async
    public void sendReportReviewedEmail(User user, Reservation reservation, String status, String comments) {
        String subject = "实验报告审核结果 - " + reservation.getInstrument().getName();
        String content = buildReportReviewedContent(user, reservation, status, comments);
        sendHtmlEmail(user.getEmail(), subject, content);
    }

    private void sendHtmlEmail(String to, String subject, String content) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("邮件发送失败: " + e.getMessage());
        }
    }

    private void sendSimpleEmail(String to, String subject, String content) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
    }

    private String buildReservationCreatedContent(User user, Reservation reservation) {
        return String.format(
                "<html><body>" +
                "<h2>预约申请已提交</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的预约申请已成功提交，等待教师审批。</p>" +
                "<h3>预约详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>仪器型号</td><td>%s</td></tr>" +
                "<tr><td>预约地点</td><td>%s</td></tr>" +
                "<tr><td>预约时间</td><td>%s 至 %s</td></tr>" +
                "<tr><td>预约用途</td><td>%s</td></tr>" +
                "</table>" +
                "<p>请等待教师审批，审批结果将通过邮件通知您。</p>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getInstrument().getModel(),
                reservation.getInstrument().getLocation(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER),
                reservation.getPurpose() != null ? reservation.getPurpose() : "未填写"
        );
    }

    private String buildReservationApprovedContent(User user, Reservation reservation) {
        return String.format(
                "<html><body>" +
                "<h2>预约已批准</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的预约申请已被批准！</p>" +
                "<h3>预约详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>仪器型号</td><td>%s</td></tr>" +
                "<tr><td>预约地点</td><td>%s</td></tr>" +
                "<tr><td>预约时间</td><td>%s 至 %s</td></tr>" +
                "</table>" +
                "<p><strong>签到码：</strong>%s</p>" +
                "<p>请在预约开始前15分钟到达实验室，使用签到码进行签到。</p>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getInstrument().getModel(),
                reservation.getInstrument().getLocation(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER),
                reservation.getCheckInCode()
        );
    }

    private String buildReservationRejectedContent(User user, Reservation reservation, String reason) {
        return String.format(
                "<html><body>" +
                "<h2>预约被拒绝</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的预约申请被拒绝。</p>" +
                "<h3>预约详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>预约时间</td><td>%s 至 %s</td></tr>" +
                "</table>" +
                "<p><strong>拒绝原因：</strong>%s</p>" +
                "<p>如有疑问，请联系实验室管理员。</p>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER),
                reason != null ? reason : "未说明"
        );
    }

    private String buildReservationCancelledContent(User user, Reservation reservation) {
        return String.format(
                "<html><body>" +
                "<h2>预约已取消</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的预约已成功取消。</p>" +
                "<h3>取消的预约详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>预约时间</td><td>%s 至 %s</td></tr>" +
                "</table>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER)
        );
    }

    private String buildCheckInReminderContent(User user, Reservation reservation) {
        return String.format(
                "<html><body>" +
                "<h2>预约提醒</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的预约即将开始，请准时签到！</p>" +
                "<h3>预约详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>预约地点</td><td>%s</td></tr>" +
                "<tr><td>预约时间</td><td>%s 至 %s</td></tr>" +
                "</table>" +
                "<p><strong>签到码：</strong>%s</p>" +
                "<p>请在预约开始前15分钟到达实验室进行签到。</p>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getInstrument().getLocation(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER),
                reservation.getCheckInCode()
        );
    }

    private String buildReportReviewedContent(User user, Reservation reservation, String status, String comments) {
        return String.format(
                "<html><body>" +
                "<h2>实验报告审核结果</h2>" +
                "<p>尊敬的 %s 同学：</p>" +
                "<p>您的实验报告已审核完成。</p>" +
                "<h3>审核详情：</h3>" +
                "<table border='1' cellpadding='5' cellspacing='0'>" +
                "<tr><td>仪器名称</td><td>%s</td></tr>" +
                "<tr><td>实验时间</td><td>%s 至 %s</td></tr>" +
                "<tr><td>审核结果</td><td>%s</td></tr>" +
                "</table>" +
                "<p><strong>审核意见：</strong>%s</p>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                user.getName(),
                reservation.getInstrument().getName(),
                reservation.getStartTime().format(DATE_TIME_FORMATTER),
                reservation.getEndTime().format(DATE_TIME_FORMATTER),
                status,
                comments != null ? comments : "无"
        );
    }
}
