package com.xiaoyang.portalservice.flash.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.milvus.MilvusVectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Slf4j
@Configuration
public class VectorDataInit implements ApplicationRunner {

    @Autowired
    private MilvusVectorStore vectorStore;

    @Override
    public void run(ApplicationArguments args) {

        List<Document> documents = List.of(
                new Document("1", "杨山坤的联系方式：电话183-xxxx-0949，邮箱344xxx7928@qq.com。求职意向为应届生后端开发实习生。Gitee主页 https://gitee.com/XiaoYangiKKK，CSDN博客 https://blog.csdn.net/QQ3447387928", Map.of(
                        "type", "basic_info",
                        "name", "个人基本信息",
                        "company", "YangShanKun"
                )),
                new Document("2","杨山坤就读于重庆城市科技学院，软件工程专业，本科学历，在读时间为2026年9月至2028年6月", Map.of(
                        "type", "education",
                        "name", "教育背景",
                        "company", "YangShanKun"
                )),
                new Document("3","杨山坤掌握Java基础、面向对象、集合、多线程等核心知识。熟悉Spring、Spring MVC、Spring Boot、MyBatis / MyBatis-Plus。熟悉MySQL基础SQL编写，熟悉Redis缓存设计。熟悉HTML、CSS、JavaScript，了解Vue。掌握常见数据结构与排序算法，了解TCP/IP网络模型", Map.of(
                        "type", "skills",
                        "name", "专业技能",
                        "company", "YangShanKun"
                )),
                new Document("4","项目经历：抽奖鸭后端开发（2025.06 - 2025.08）。负责用户、活动、奖品、抽奖等核心模块。基于RabbitMQ解耦抽奖与中奖处理，设计状态回滚机制结合死信队列提高可靠性。使用技术：SpringBoot、MySQL、MyBatis、Redis、RabbitMQ。代码仓库：https://gitee.com/XiaoYangiKKK/Lottery-system",Map.of(
                        "type", "project",
                        "name", "抽奖鸭系统项目",
                        "company", "YangShanKun"
                )),
                new Document("5","项目经历：校园论坛后端开发（2026.07 - 2026.09）。基于Spring Boot + Vue开发的前后端分离系统，实现登录、发帖、评论、点赞等功能。使用Spring Boot + MyBatis-Plus完成核心业务开发并设计RESTful接口。使用技术：SpringBoot、MySQL、MyBatis-Plus、Redis。代码仓库：https://gitee.com/XiaoYangiKKK/forum-system",Map.of(
                        "type", "project",
                        "name", "校园论坛系统项目",
                        "company", "YangShanKun"
                )),
                new Document("6","杨山坤获得的荣誉包括：2025年12月获国家奖学金；2025年8月获中国机器人及人工智能大赛全国总决赛二等奖；2025年6月获码蹄杯程序设计大赛西南赛区银奖；2025年5月获蓝桥杯C/C++程序设计大学C组二等奖及全国大学生算法设计与编程挑战赛优秀奖",Map.of(
                        "type", "award",
                        "name", "荣誉奖项汇总",
                        "company", "YangShanKun"
                ))
        );

//        vectorStore.add(documents);
        log.info("Vector data initialized");
    }

}
