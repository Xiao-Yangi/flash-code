package com.xiaoyang.portalservice.user.mq;

import com.xiaoyang.commondomain.constants.CommonConstants;
import com.xiaoyang.commonemail.service.MailService;
import com.xiaoyang.commondomain.constants.EmailConstants;
import com.xiaoyang.portalservice.user.domain.dto.EmailMessageDTO;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmailConsumer {

    @Autowired
    private MailService mailService;

    @RabbitListener(queues = EmailConstants.MAIL_QUEUE)
    public void receiveEmail(EmailMessageDTO emailMessage) {
        String subject = CommonConstants.EMAIL_TITLE + "-登录验证码";
        mailService.sendHtmlMail(emailMessage.getEmail(), subject,
                mailService.buildVerificationCodeHtml(CommonConstants.EMAIL_TITLE, emailMessage.getCode()));
    }
}
