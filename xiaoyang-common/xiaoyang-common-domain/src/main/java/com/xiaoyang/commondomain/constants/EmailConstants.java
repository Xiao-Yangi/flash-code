package com.xiaoyang.commondomain.constants;

public class EmailConstants {

    // 用户邮箱登录验证码key
    public static final String USER_EMAIL_KEY = "user:email:login:";

    public static final String USER_EMAIL_LIMIT = "user:email:limit:";

    // 用户邮箱登录验证码有效期5分钟
    public static final long USER_EMAIL_CODE_EXPIRE_TIME = 5;

    // 默认短信验证码长度
    public static final int DEFAULT_SMS_LENGTH = 6;

    // 邮件队列名
    public static final String MAIL_QUEUE = "mail.queue";

    public static final String MAIL_EXCHANGE = "mail.exchange";

    public static final String MAIL_ROUTING_KEY = "mail.send";
}
