package com.xiaoyang.portalservice.user.config;

import com.xiaoyang.commondomain.constants.EmailConstants;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMailConfig {

    // 声明队列
    @Bean
    public Queue mailQueue() {
        return QueueBuilder.durable(EmailConstants.MAIL_QUEUE).build();
    }

    // 交换机
    @Bean
    public DirectExchange mailExchange() {
        return ExchangeBuilder.directExchange(EmailConstants.MAIL_EXCHANGE).durable(true).build();
    }

    // 绑定
    @Bean
    public Binding mailBinding(Queue mailQueue, DirectExchange mailExchange) {
        return BindingBuilder.bind(mailQueue).to(mailExchange).with(EmailConstants.MAIL_ROUTING_KEY);
    }
}