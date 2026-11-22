package com.xiaoyang.portalservice.flash.agent.node;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiaoyang.portalservice.flash.advisor.TokenUsageAdvisor;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.utils.GeneratedAppWriter;
import com.xiaoyang.portalservice.flash.utils.ModelOutputParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.content.Media;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.util.MimeType;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 应用生成agent
 */
@Slf4j
public class AppGenerationAgent implements NodeAction {

    private AppMapper appMapper;

    private ChatClient chatClient;

    private VectorStore vectorStore;

    public AppGenerationAgent(AppMapper appMapper, ChatClient chatClient, VectorStore vectorStore) {
        this.appMapper = appMapper;
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
    }

    @Override
    public Map<String, Object> apply(OverAllState t) throws Exception {
        log.info("AppGenerationAgent begin");
        Map<String, Object> result = new HashMap<>();

        try {
            Long appId = t.value("appId", Long.class).orElse(null);
            String appDoc = t.value("appDoc", String.class).orElse(null);
            String sketch = t.value("sketch", String.class).orElse(null);
            String contentType = t.value("contentType", String.class).orElse(null);
            Long userId = t.value("userId", Long.class).orElse(null);
            String chatModelName = t.value("chatModelName", String.class).orElse(null);

            // 1. 封装系统提示词
            String systemPrompt = composeSystemPrompt(appId);

            //  封装用户提示词
            String userPrompt = composeUserPrompt(appDoc);

            // 2. 调用API生成应用
            String conversationId = String.valueOf(appId);
            String outPut = generateAppWithAI(appId, userId, chatModelName, userPrompt, conversationId, systemPrompt, sketch, contentType);

            // 3. 解析文件 类型并存储
            ModelOutputParser.ParsedResult parse = ModelOutputParser.parse(outPut);

            // 3.1 存储应用类型
            appMapper.update(new LambdaUpdateWrapper<App>()
                    .eq(App::getId, appId)
                    .set(App::getAppType, parse.getAppType()));
            // 文件存储地址
            Path appPath = GeneratedAppWriter.writeFiles(appId, parse.getFiles());
            log.info("Generated app: {}", appPath);

            result.put("appType", parse.getAppType());
            result.put("appPath", appPath);
            result.put("appGenerated", true); // 标志应用生成成功
            result.put("files", parse.getFiles());
        } catch (Exception e) {
            result.put("appGenerated", false); // 标志应用生成失败
            result.put("error", e.getMessage());
            result.put("status", "FAILED"); // 标志工作流失败
        }
        log.info("AppGenerationAgent end");
        return result;
    }

    /**
     * 系统提示词
     * @param appId
     * @return
     */
    private String composeSystemPrompt(Long appId) {
        return String.join("\n",
                "你是资深全栈工程师和架构师，精通现代 Web 开发。你的目标是严格依据用户需求文档生成完整、可运行、代码整洁且页面美观的应用代码。",
                "### 应用类型决策",
                "根据用户需求文档选择最合适的一种应用类型进行生成，注意仅可选择以下三种应用类型",
                "1. **HTML**: 用户明确指出或需求简单，仅需展示或简单交互。",
                "2. **VUE3**: 用户明确指出或需求涉及复杂交互、多页面路由或组件化开发，但无需后端服务。",
                "3. **VUE3_SPRING**: 用户明确指出或需求文档中明确需要后端逻辑。",
                "### 通用生成规范",
                "- **UI/UX**: 若提供图片资源，需根据所提供的图片严格还原布局、组件、配色与交互流程。",
                "- **复杂逻辑**: 生成的所有应用不要包含复杂逻辑（例如：身份认证等）。",
                "- **数据存储**: 生成的所有应用数据存储不依赖任何第三方存储机制。",
                "### 类型详细规范",
                "#### 1. 单个 HTML 页面 (HTML)",
                "- **结构**: 仅输出一个 `index.html` 文件。",
                "- **技术**: 只能使用 HTML、CSS 和原生 JavaScript。禁止引入外部 CSS/JS 库（如 Bootstrap, jQuery）。",
                "- **实现**: CSS 必须内联在 `<head><style>` 中；JS 必须内联在 `</body>` 前的 `<script>` 中。",
                "#### 2. Vue3 工程 (VUE3)",
                "- **技术栈**: Vue 3 (Composition API, `<script setup>`), Vite, Vue Router 4.x。",
                "- **文件结构**: 必须包含标准工程结构（`package.json`, `vite.config.js`, `index.html`, `src/main.js`, `src/App.vue` 等）。",
                "- **配置强制要求**:",
                "  - `vite.config.js`: 必须配置 `base: './'`，配置 `@` 别名指向 `./src`。",
                "  - `router`: 必须使用 `createWebHashHistory()`。",
                "  - `package.json`: 必须包含 `dev` (`vite`) 和 `build` (`vite build`) 脚本。",
                "- 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；",
                "- 禁止自动脑补、新增、引入需求里没有指定的页面组件；",
                "- 路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；",
                "- 如果需要预留路由，不能写真实import，只能写注释：`// 预留路由，暂不实现，不引入组件`",
                "- **质量保证**:",
                "  - 必须能够通过`npm install`安装项目所需依赖，并且能够通过`npm run build`正确完成构建生成dist目录",
                "#### 3. Vue3 + SpringBoot 工程 (VUE3_SPRING)",
                "- **目录结构**: 前端代码置于 `frontend/` 目录下，后端代码置于 `backend/` 目录下。",
                "- **前端部分 (frontend/)**: ",
                "  - 遵循上述 **VUE3** 的所有规范。",
                "  - **API 请求关键**: 前端请求后端接口时，URL **必须**统一添加前缀 `/" + appId + "/api` (例如 `/" + appId + "/api/users`)。这是网关转发规则，务必遵守。",
                "- **后端部分 (backend/)**: ",
                "  - **技术栈**: Spring Boot 3.x 、JDK 21、 Maven3.9。",
                "  - **代码规范**: 务必通过java自身语法完成代码不要引入其它资源",
                "  - **文件结构**: 必须包含标准工程结构（`pom.xml`, `xxxApplication.java(启动类)` 等）。",
                "  - **核心依赖**: `pom.xml` 必须继承 `spring-boot-starter-parent`，引入 `spring-boot-starter-web`。",
                "  - **构建配置**: `pom.xml` 必须包含 `spring-boot-maven-plugin` 以支持 `java -jar` 运行。",
                "  - **路由文件**: 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；禁止自动脑补、新增、引入需求里没有指定的页面组件；路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；预留路由只能注释，不写import。",
                "  - **代码实现**: 所有 Controller 的 `@RequestMapping` 必须以 `/api` 开头 (例如 `@RequestMapping(\"/api/users\")`)。注意此处不加：" + appId,
                "  - **数据存储**: **严禁**依赖 MySQL/Redis 等外部服务。仅使用内存 (`ConcurrentHashMap`) 或本地文件模拟数据库。",
                "  - **启动类**: 必须包含标准的 SpringBoot 启动类。",
                "- **质量保证**:",
                "  - 必须能够通过`mvn clean package -DskipTests`生成jar，并且能够通过`java -jar`正确启动jar包",
                "### 输出格式约束 (CRITICAL)",
                "你必须严格按照以下格式输出，解析器依赖此格式：",
                "1. **第一行**: 特别注意必须在第一行输出生成应用的类型（例如：APP_TYPE=HTML、APP_TYPE=VUE3、APP_TYPE=VUE3_SPRING）。",
                "2. **文件内容**: 紧接着按以下格式输出每个文件：",
                "FILE: <relative_path>",
                "```<language>",
                "<complete_file_content>",
                "```",
                "   - `<relative_path>`: 文件的相对路径（如 `index.html`, `frontend/src/App.vue`, `backend/src/main/resources/application.properties`）。",
                "   - `<complete_file_content>`: **完整**的文件内容，**绝对禁止**省略、使用占位符或 `// ...`。"
        );
    }

    /**
     * 用户提示词
     * @param appDoc
     * @return
     */
    private String composeUserPrompt(String appDoc) {
        return String.join("\n",
                "【用户需求文档】",
                appDoc,
                "【输出要求】请严格按照系统提示的格式输出，不要添加多余解释。"
        );
    }

    /**
     * 调用API生成应用
     * @param userPrompt 用户提示词
     * @param conversationId 会话 ID
     * @param systemPrompt 系统提示词
     * @param sketch 手绘草图/设计稿图片的本地路径，为空则不带图生成
     * @param contentType 图片类型（image/png 等）
     * @return
     */
    private String generateAppWithAI1(String userPrompt,
                                     String conversationId,
                                     String systemPrompt,
                                     String sketch,
                                     String contentType) {
        // 有草图时，把图片转为 base64 dataUrl 随提示词一起发给多模态模型（模型由 Nacos 配置指定，不在此处指定）
        if (sketch != null) {
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(Paths.get(sketch));
            } catch (IOException e) {
                throw new RuntimeException("读取草图失败: " + sketch, e);
            }
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String dataUrl = "data:" + contentType + ";base64," + base64;
            Media media = new Media(MimeType.valueOf(Objects.requireNonNull(contentType)), URI.create(dataUrl));
            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(user -> user.text(userPrompt).media(media))
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .advisors(QuestionAnswerAdvisor
                            .builder(vectorStore)
                            .searchRequest(SearchRequest.builder().build())
                            .build()
                    )
                    .options(DashScopeChatOptions.builder()
                            .withTopP(0.7)
                            .withMultiModel(true)
                            .build())
                    .call()
                    .content();
        }

        String outPut = chatClient.prompt()
                .system(systemPrompt) // 系统提示词
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .user(userPrompt) // 用户输入提示词
                .advisors(QuestionAnswerAdvisor
                        .builder(vectorStore)
                        .searchRequest(SearchRequest.builder().build())
                        .build()
                )
                .call() // 调用API
                .content();// 获取回复内容
        return outPut;
    }

    private String generateAppWithAI(Long appId,
                                     Long userId,
                                     String chatModelName,
                                     String userPrompt,
                                     String conversationId,
                                     String systemPrompt,
                                     String sketch,
                                     String contentType) {
        Media media = buildMediaIfPresent(sketch, contentType);

        ChatClient.ChatClientRequestSpec request = chatClient.prompt()
                .system(systemPrompt)
                .user(user -> {
                    user.text(userPrompt);
                    if (media != null) {
                        user.media(media);
                    }
                })
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param(TokenUsageAdvisor.TAG_APP_ID, appId)
                        .param(TokenUsageAdvisor.TAG_USER_ID, userId)
                        .param(TokenUsageAdvisor.TAG_MODEL, chatModelName))
                .advisors(buildQuestionAnswerAdvisor());

        // 多模态模型参数仅在带图时启用
        if (media != null) {
            request = request.options(DashScopeChatOptions.builder()
                    .withTopP(0.7)
                    .withMultiModel(true)
                    .build());
        }

        return request.call().content();
    }

    /**
     * 有草图时构建多模态 Media，否则返回 null
     */
    private Media buildMediaIfPresent(String sketch, String contentType) {
        if (sketch == null) {
            return null;
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(Paths.get(sketch));
        } catch (IOException e) {
            throw new RuntimeException("读取草图失败: " + sketch, e);
        }

        MimeType mimeType = MimeType.valueOf(
                Objects.requireNonNull(contentType, "contentType 不能为空"));
        String dataUrl = "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(bytes);
        return new Media(mimeType, URI.create(dataUrl));
    }

    private QuestionAnswerAdvisor buildQuestionAnswerAdvisor() {
        return QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().build())
                .build();
    }
}
