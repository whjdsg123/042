package com.lab.reservation.service;

import com.lab.reservation.entity.User;
import com.lab.reservation.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@Service
public class PasswordResetService {

    private static final Logger logger = LoggerFactory.getLogger(PasswordResetService.class);
    private static final String RESET_CODE_PREFIX = "reset:code:";
    private static final int CODE_LENGTH = 6;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${reset.password.code-expiration-minutes:30}")
    private int codeExpirationMinutes;

    public void sendResetCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("邮箱 " + email + " 未注册"));

        String code = generateCode();
        String key = RESET_CODE_PREFIX + email;

        redisTemplate.opsForValue().set(key, code, codeExpirationMinutes, TimeUnit.MINUTES);

        sendResetEmail(user.getName(), email, code);

        logger.info("已向 {} 发送密码重置验证码", email);
    }

    public boolean verifyCode(String email, String code) {
        String key = RESET_CODE_PREFIX + email;
        String storedCode = redisTemplate.opsForValue().get(key);

        if (storedCode == null) {
            throw new RuntimeException("验证码已过期或不存在");
        }

        return storedCode.equals(code);
    }

    @Transactional
    public void resetPassword(String email, String code, String newPassword) {
        if (!verifyCode(email, code)) {
            throw new RuntimeException("验证码不正确");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        if (newPassword == null || newPassword.length() < 6) {
            throw new RuntimeException("密码长度至少为6位");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        String key = RESET_CODE_PREFIX + email;
        redisTemplate.delete(key);

        logger.info("用户 {} 密码重置成功", user.getUsername());
    }

    private String generateCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private void sendResetEmail(String name, String email, String code) {
        String subject = "密码重置验证码";
        String content = buildResetEmailContent(name, code);
        sendEmail(email, subject, content);
    }

    private String buildResetEmailContent(String name, String code) {
        return String.format(
                "<html><body>" +
                "<h2>密码重置</h2>" +
                "<p>尊敬的 %s：</p>" +
                "<p>您正在进行密码重置操作，验证码如下：</p>" +
                "<div style=\"font-size: 32px; font-weight: bold; letter-spacing: 8px; color: #1890ff; background: #f0f7ff; padding: 20px; text-align: center; border-radius: 8px;\">%s</div>" +
                "<p><strong>注意：</strong></p>" +
                "<ul>" +
                "<li>验证码有效期为 %d 分钟</li>" +
                "<li>如果您没有进行此操作，请忽略此邮件</li>" +
                "<li>请勿将验证码透露给他人</li>" +
                "</ul>" +
                "<p>实验室预约系统</p>" +
                "</body></html>",
                name,
                code,
                codeExpirationMinutes
        );
    }

    private void sendEmail(String to, String subject, String content) {
        try {
            org.springframework.mail.javamail.JavaMailSender mailSender = null;
            try {
                java.lang.reflect.Field field = emailService.getClass().getDeclaredField("mailSender");
                field.setAccessible(true);
                mailSender = (org.springframework.mail.javamail.JavaMailSender) field.get(emailService);

                java.lang.reflect.Field fromField = emailService.getClass().getDeclaredField("fromEmail");
                fromField.setAccessible(true);
                String fromEmail = (String) fromField.get(emailService);

                javax.mail.internet.MimeMessage message = mailSender.createMimeMessage();
                org.springframework.mail.javamail.MimeMessageHelper helper = new org.springframework.mail.javamail.MimeMessageHelper(message, true, "UTF-8");
                helper.setFrom(fromEmail);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(content, true);
                mailSender.send(message);
            } catch (Exception e) {
                logger.error("发送邮件失败", e);
            }
        } catch (Exception e) {
            logger.error("发送密码重置邮件失败", e);
        }
    }
}
