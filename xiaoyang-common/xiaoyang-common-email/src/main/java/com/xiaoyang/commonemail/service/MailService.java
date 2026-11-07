package com.xiaoyang.commonemail.service;

import com.xiaoyang.commondomain.constants.EmailConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
public class MailService {

    @Value(value = "${spring.mail.username}")
    private String from;

    @Autowired
    private JavaMailSender mailSender;

    /**
     * 发送邮件
     * @param to : 收件人邮箱
     * @param subject : 邮件标题
     * @param context : 邮件内容
     * @return
     */
    public Boolean sendSampleMail(String to, String subject, String context) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(context);
        try {
            mailSender.send(message);
        } catch (Exception e) {
            log.error("向{}发送邮件失败！", to, e);
            return false;
        }
        return true;
    }

    /**
     * 发送HTML邮件
     * @param to : 收件人邮箱
     * @param subject : 邮件标题
     * @param html : 邮件内容(HTML)
     * @return
     */
    public Boolean sendHtmlMail(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("向{}发送HTML邮件成功！", to);
        } catch (Exception e) {
            log.error("向{}发送HTML邮件失败！", to, e);
            return false;
        }
        return true;
    }

    /**
     * 构建验证码邮件HTML内容
     * @param code : 验证码
     * @return
     */
    public String buildVerificationCodeHtml(String title, String code) {
        return "<div style=\"background:#f4f6fb;padding:32px 16px;font-family:'Microsoft YaHei',Arial,sans-serif;\">"
                + "<div style=\"max-width:480px;margin:0 auto;background:#ffffff;border-radius:12px;overflow:hidden;box-shadow:0 4px 16px rgba(0,0,0,0.08);\">"
                + "<div style=\"background:linear-gradient(135deg,#4f8cff,#6c5ce7);padding:28px 24px;text-align:center;\">"
                + "<div style=\"color:#ffffff;font-size:20px;font-weight:bold;letter-spacing:1px;\">" + title + "</div>"
                + "<div style=\"color:rgba(255,255,255,0.85);font-size:13px;margin-top:6px;\">邮箱验证码登录</div>"
                + "</div>"
                + "<div style=\"padding:32px 24px 8px;text-align:center;\">"
                + "<div style=\"color:#333333;font-size:15px;\">您的登录验证码为</div>"
                + "<div style=\"margin:20px 0;font-size:36px;font-weight:bold;letter-spacing:8px;color:#4f8cff;\">" + code + "</div>"
                + "<div style=\"color:#999999;font-size:12px;line-height:1.8;\">验证码 " + EmailConstants.USER_EMAIL_CODE_EXPIRE_TIME + " 分钟内有效，请勿转发或泄露给他人</div>"
                + "</div>"
                + "<div style=\"padding:16px 24px 28px;border-top:1px solid #f0f0f0;margin-top:16px;text-align:center;\">"
                + "<div style=\"color:#bbbbbb;font-size:12px;\">若非本人操作，请忽略本邮件</div>"
                + "</div>"
                + "</div>"
                + "</div>";
    }
}
