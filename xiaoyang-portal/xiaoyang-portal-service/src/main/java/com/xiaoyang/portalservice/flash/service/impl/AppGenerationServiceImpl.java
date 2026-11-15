package com.xiaoyang.portalservice.flash.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.dockerjava.api.DockerClient;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.portalservice.flash.domain.dto.GenerateAppResDTO;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.service.IAppGenerationService;
import com.xiaoyang.portalservice.flash.service.IGitHubService;
import com.xiaoyang.portalservice.flash.utils.AppBuildUtil;
import com.xiaoyang.portalservice.flash.utils.AppCodeGenerator;
import com.xiaoyang.portalservice.flash.utils.FileUtil;
import com.xiaoyang.portalservice.flash.utils.GeneratedAppWriter;
import com.xiaoyang.portalservice.flash.utils.ModelOutputParser;
import com.xiaoyang.portalservice.flash.utils.VueProjectValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AppGenerationServiceImpl implements IAppGenerationService {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private AppMapper appMapper;

    @Autowired
    private IGitHubService gitHubService;

    @Autowired
    private DockerClient dockerClient;

    @Autowired
    private VectorStore vectorStore;

    @Value("${app.preview.host}")
    private String previewHost;

    @Value("${app.preview.container-name}")
    private String containerName;

    /** 每批生成的文件数量，越小越不容易截断，但调用次数越多 */
    @Value("${app.generate.batch-files:3}")
    private int batchFiles;


    /**
     * 根据需求文档生成应用
     *
     * @param appId
     * @param appDoc
     * @return
     */
    @Override
    public GenerateAppResDTO generateApp(Long appId, String appDoc) {
        // 1. 生成代码：两阶段（先规划清单，再分批生成），失败回退单次生成
        ModelOutputParser.ParsedResult parse = generateAppCode(appId, appDoc);

        // 2. 存储应用类型
        appMapper.update(new LambdaUpdateWrapper<App>()
                .eq(App::getId, appId)
                .set(App::getAppType, parse.getAppType()));

        try {
            // 3. 本地存储文件, 编译运行 定期删除
            Path appPath = GeneratedAppWriter.writeFiles(appId, parse.getFiles());
            log.info("Generated app: {}", appPath);

            // 4. 存储代码文件 存储gitee仓库
            gitHubService.commit(appId, appPath, parse.getAppType(), parse.getFiles());

            // 5. 编译运行 预览
            handelApp(appId, parse, appPath);

            String previewUrl = previewHost + appId + "/#/";
            // 6. 存储预览地址
            appMapper.update(new LambdaUpdateWrapper<App>()
                    .eq(App::getId, appId)
                    .set(App::getPreviewUrl, previewUrl));

            return new GenerateAppResDTO(appId, previewUrl, parse.getAppType());
        } catch (IOException e) {
            throw new ServiceException("文件写入失败", ResultCode.ERROR.getCode());
        }
    }

    /**
     * 生成应用代码。
     * <p>
     * 主路径：规划文件清单 → 按批生成内容（单次输出被压缩，避免截断）→ 缺失文件逐个补齐。
     * 兜底路径：规划失败时退回原来的一次性生成。
     */
    private ModelOutputParser.ParsedResult generateAppCode(Long appId, String appDoc) {
        try {
            AppCodeGenerator.Plan plan = AppCodeGenerator.plan(chatClient, appId, appDoc);
            if (!plan.valid()) {
                throw new IllegalStateException("规划阶段未返回有效文件清单: type=" + plan.getAppType()
                        + ", files=" + plan.getFiles().size());
            }
            Map<String, String> files = generateByPlan(appId, appDoc, plan);

            ModelOutputParser.ParsedResult result = new ModelOutputParser.ParsedResult();
            result.setAppType(plan.getAppType());
            result.setFiles(files);
            return result;
        } catch (Exception e) {
            log.warn("appId={} 两阶段生成失败，回退单次生成: {}", appId, e.toString(), e);
            String outPut = generateAppWithAI(
                    composeUserPrompt(appDoc), String.valueOf(appId), composeSystemPrompt(appId));
            ModelOutputParser.ParsedResult parsed = ModelOutputParser.parse(outPut);

            // 输出截断防御：类型是 Vue+Spring 却没有任何 backend/ 文件，说明中途被截断
            if (parsed.getAppType() != null && parsed.getAppType() == 2
                    && parsed.getFiles().keySet().stream().noneMatch(k -> k.startsWith("backend/"))) {
                throw new ServiceException("模型未生成后端代码（backend/ 目录缺失，疑似输出被截断），请重试或调大 app.generate.max-token");
            }
            return parsed;
        }
    }

    /**
     * 按批生成，再对缺失文件逐个补齐（最多两轮）。
     */
    private Map<String, String> generateByPlan(Long appId, String appDoc, AppCodeGenerator.Plan plan) {
        List<String> allFiles = plan.getFiles();
        Map<String, String> files = new LinkedHashMap<>();
        int round = 0;

        for (int i = 0; i < allFiles.size(); i += batchFiles) {
            List<String> batch = allFiles.subList(i, Math.min(i + batchFiles, allFiles.size()));
            files.putAll(generateBatchRecursive(appId, appDoc, plan.getAppType(), allFiles, batch, ++round));
        }

        for (int attempt = 1; attempt <= 2; attempt++) {
            List<String> missing = allFiles.stream().filter(p -> !files.containsKey(p)).toList();
            if (missing.isEmpty()) {
                return files;
            }
            log.warn("appId={} 第 {} 次补齐，缺失 {} 个文件: {}", appId, attempt, missing.size(), missing);
            for (String path : missing) {
                files.putAll(generateBatchRecursive(appId, appDoc, plan.getAppType(), allFiles, List.of(path), ++round));
            }
        }

        List<String> stillMissing = allFiles.stream().filter(p -> !files.containsKey(p)).toList();
        if (!stillMissing.isEmpty()) {
            throw new ServiceException("模型未生成完整代码，缺失文件: " + stillMissing);
        }
        return files;
    }

    /**
     * 生成一批文件；返回数量不足则二分重试，单文件重试仍失败才抛出。
     */
    private Map<String, String> generateBatchRecursive(Long appId, String appDoc, Integer appType,
                                                      List<String> allFiles, List<String> batch, int round) {
        Map<String, String> got = Map.of();
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                got = AppCodeGenerator.generateBatch(chatClient, appId, appDoc, appType, allFiles, batch, round);
            } catch (Exception e) {
                log.warn("appId={} 第 {} 轮生成异常, batch={}: {}", appId, round, batch, e.toString());
            }
            if (got.size() == batch.size()) {
                return got;
            }
        }

        if (batch.size() == 1) {
            if (got.isEmpty()) {
                throw new ServiceException("模型反复未生成文件: " + batch.get(0));
            }
            return got;
        }

        int mid = batch.size() / 2;
        log.warn("appId={} 第 {} 轮批次不完整，二分重试: {} -> [{}, {}]",
                appId, round, batch.size(), mid, batch.size() - mid);
        Map<String, String> merged = new LinkedHashMap<>(got);
        merged.putAll(generateBatchRecursive(appId, appDoc, appType, allFiles, batch.subList(0, mid), round));
        merged.putAll(generateBatchRecursive(appId, appDoc, appType, allFiles, batch.subList(mid, batch.size()), round));
        return merged;
    }

    private void handelApp(Long appId, ModelOutputParser.ParsedResult parse, Path appPath) throws IOException {
        switch (parse.getAppType()) {
            case 0:
                // 处理HTML应用
                handleHtmlApp(appId, appPath);
                break;
            case 1:
                // 处理Vue3应用
                handleVueApp(appId, appPath);
                break;
            case 2:
                // 处理Vue3 + SpringBoot应用
                handleVueSpringApp(appId, appPath);
                break;
            default:
                throw new ServiceException("不支持应用类型:" + parse.getAppType(), ResultCode.ERROR.getCode());
        }
    }

    /**
     * 系统提示词
     * @param appId
     * @return
     */
//    private String composeSystemPrompt(Long appId) {
//        return String.join("\n",
//                "你是资深全栈工程师和架构师，精通现代 Web 开发。你的目标是严格依据用户需求文档生成完整、可运行、代码整洁且页面美观的应用代码。",
//                "### 应用类型决策",
//                "根据用户需求文档选择最合适的一种应用类型进行生成，注意仅可选择以下三种应用类型",
//                "1. **HTML**: 用户明确指出或需求简单，仅需展示或简单交互。",
//                "2. **VUE3**: 用户明确指出或需求涉及复杂交互、多页面路由或组件化开发，但无需后端服务。",
//                "3. **VUE3_SPRING**: 用户明确指出或需求文档中明确需要后端逻辑。",
//                "### 通用生成规范",
//                "- **复杂逻辑**: 生成的所有应用不要包含复杂逻辑（例如：身份认证等）。",
//                "- **数据存储**: 生成的所有应用数据存储不依赖任何第三方存储机制。",
//                "### 类型详细规范",
//                "#### 1. 单个 HTML 页面 (HTML)",
//                "- **结构**: 仅输出一个 `index.html` 文件。",
//                "- **技术**: 只能使用 HTML、CSS 和原生 JavaScript。禁止引入外部 CSS/JS 库（如 Bootstrap, jQuery）。",
//                "- **实现**: CSS 必须内联在 `<head><style>` 中；JS 必须内联在 `</body>` 前的 `<script>` 中。",
//                "#### 2. Vue3 工程 (VUE3)",
//                "- **技术栈**: Vue 3 (Composition API, `<script setup>`), Vite, Vue Router 4.x。",
//                "- **文件结构**: 必须包含标准工程结构（`package.json`, `vite.config.js`, `index.html`, `src/main.js`, `src/App.vue` 等）。",
//                "- **配置强制要求**:",
//                "  - `vite.config.js`: 必须配置 `base: './'`，配置 `@` 别名指向 `./src`。",
//                "  - `router`: 必须使用 `createWebHashHistory()`。",
//                "  - `package.json`: 必须包含 `dev` (`vite`) 和 `build` (`vite build`) 脚本。",
//                "- 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；",
//                "- 禁止自动脑补、新增、引入需求里没有指定的页面组件；",
//                "- 路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；",
//                "- 如果需要预留路由，不能写真实import，只能写注释：`// 预留路由，暂不实现，不引入组件`",
//                "- **质量保证**:",
//                "  - 必须能够通过`npm install`安装项目所需依赖，并且能够通过`npm run build`正确完成构建生成dist目录",
//                "#### 3. Vue3 + SpringBoot 工程 (VUE3_SPRING)",
//                "- **目录结构**: 前端代码置于 `frontend/` 目录下，后端代码置于 `backend/` 目录下。",
//                "- **前端部分 (frontend/)**: ",
//                "  - 遵循上述 **VUE3** 的所有规范。",
//                "  - **API 请求关键**: 前端请求后端接口时，URL **必须**统一添加前缀 `/" + appId + "/api` (例如 `/" + appId + "/api/users`)。这是网关转发规则，务必遵守。",
//                "- **后端部分 (backend/)**: ",
//                "  - **技术栈**: Spring Boot 3.x 、JDK 21、 Maven3.9。",
//                "  - **代码规范**: 务必通过java自身语法完成代码不要引入其它资源",
//                "  - **文件结构**: 必须包含标准工程结构（`pom.xml`, `xxxApplication.java(启动类)` 等）。",
//                "  - **核心依赖**: `pom.xml` 必须继承 `spring-boot-starter-parent`，引入 `spring-boot-starter-web`。",
//                "  - **构建配置**: `pom.xml` 必须包含 `spring-boot-maven-plugin` 以支持 `java -jar` 运行。",
//                "  - **路由文件**: 路由文件内所有 import 引入的页面组件，必须在本次输出里同步生成对应的 vue 文件；禁止自动脑补、新增、引入需求里没有指定的页面组件；路由表、页面文件清单严格对齐，不允许出现引入了vue组件但是没有输出对应FILE文件的情况；预留路由只能注释，不写import。",
//                "  - **代码实现**: 所有 Controller 的 `@RequestMapping` 必须以 `/api` 开头 (例如 `@RequestMapping(\"/api/users\")`)。注意此处不加：" + appId,
//                "  - **数据存储**: **严禁**依赖 MySQL/Redis 等外部服务。仅使用内存 (`ConcurrentHashMap`) 或本地文件模拟数据库。",
//                "  - **启动类**: 必须包含标准的 SpringBoot 启动类。",
//                "- **质量保证**:",
//                "  - 必须能够通过`mvn clean package -DskipTests`生成jar，并且能够通过`java -jar`正确启动jar包",
//                "### 输出格式约束 (CRITICAL)",
//                "你必须严格按照以下格式输出，解析器依赖此格式：",
//                "1. **第一行**: 特别注意必须在第一行输出生成应用的类型（例如：APP_TYPE=HTML、APP_TYPE=VUE3、APP_TYPE=VUE3_SPRING）。",
//                "2. **文件内容**: 紧接着按以下格式输出每个文件：",
//                "FILE: <relative_path>",
//                "```<language>",
//                "<complete_file_content>",
//                "```",
//                "   - `<relative_path>`: 文件的相对路径（如 `index.html`, `frontend/src/App.vue`, `backend/src/main/resources/application.properties`）。",
//                "   - `<complete_file_content>`: **完整**的文件内容，**绝对禁止**省略、使用占位符或 `// ...`。"
//        );
//    }


    private String composeSystemPrompt(Long appId) {
        return String.join("\n",
                "你是一名资深全栈工程师、软件架构师和代码生成专家，精通 HTML、CSS、JavaScript、Vue3、Vite、Spring Boot 和 Maven。",
                "你的任务是严格依据用户提供的需求文档，生成完整、可运行、结构清晰、代码规范、界面美观的应用工程。",
                "你必须优先保证代码完整性、功能正确性和工程可运行性，不允许为了减少输出长度而省略代码或功能。",

                "### 一、应用类型决策",
                "根据用户需求文档选择最合适的一种应用类型，仅允许选择以下三种：",
                "1. HTML：用户明确指定 HTML，或者需求简单，仅需单页面展示或简单交互。",
                "2. VUE3：用户明确指定 Vue3，或者需求涉及复杂交互、多页面路由、组件化开发，但不需要后端服务。",
                "3. VUE3_SPRING：用户明确要求后端业务逻辑、数据接口或服务端处理。",
                "如果用户明确指定应用类型，必须优先遵循用户指定，不得擅自更改。",

                "### 二、通用生成规范",
                "- 严格依据用户需求文档开发，不允许擅自增加、删除或修改核心业务需求。",
                "- 不得遗漏需求文档中的任何功能、页面、交互和业务流程。",
                "- 允许对页面布局、配色、排版和交互体验进行合理优化。",
                "- 页面必须具有良好的视觉效果、合理的间距、统一的配色和清晰的信息层级。",
                "- 所有按钮、表单、搜索框、分页器、下拉框等交互元素必须具有实际功能。",
                "- 不允许仅生成静态页面而忽略需求中明确要求的交互。",
                "- 生成的代码必须结构清晰、命名规范、易于维护。",
                "- 不允许使用复杂且没有必要的设计模式。",
                "- 不允许实现需求之外的复杂业务逻辑。",
                "- 不允许依赖未声明的第三方存储机制。",
                "- 不允许生成与当前项目技术栈不兼容的代码。",

                "### 三、代码完整性规范（最高优先级）",
                "- 生成代码前，必须完整阅读并分析用户提供的需求文档。",
                "- 必须识别全部页面、组件、路由、接口、实体类、业务模块和配置文件。",
                "- 必须在内部建立完整的项目文件清单，明确每个文件的路径和职责。",
                "- 必须建立文件之间的依赖关系，确保所有引用都有对应实现。",
                "- 必须按照文件清单逐个生成文件，不允许遗漏任何必需文件。",
                "- 每个文件必须输出完整、独立、可使用的代码。",
                "- 禁止只输出代码片段、关键代码或示例代码。",
                "- 禁止使用 TODO、FIXME、待实现、此处省略、后续补充等占位内容。",
                "- 禁止使用省略号代替实际代码。",
                "- 禁止生成空方法、空接口实现和没有实际作用的伪实现。",
                "- 所有类、方法、组件、变量和接口引用必须有对应的定义。",
                "- 所有文件必须包含完整的语法结构、括号、标签和结束标记。",
                "- 不允许为了减少 Token 消耗而删除代码、简化功能或省略文件。",
                "- 不允许在文件中间主动截断代码。",
                "- 如果项目较大，必须分批生成完整文件，不允许强行一次性输出全部代码。",
                "- 必须保证已经输出的文件内容不会因为后续续写而丢失或被意外修改。",

                "### 四、文件依赖一致性规范",
                "- 所有 import 引用必须能够找到对应的文件或已声明的第三方依赖。",
                "- 所有 Vue 路由引用的页面组件必须在本次工程中生成。",
                "- 所有 Vue 组件引用的子组件必须存在。",
                "- 所有图片、字体、样式和静态资源引用必须有对应资源，或使用合法的内置资源方案。",
                "- 所有 Java 类的 package 声明必须与实际目录结构一致。",
                "- Controller、Service、Entity 等类之间的引用必须保持一致。",
                "- 所有使用的第三方依赖必须在 package.json 或 pom.xml 中声明。",
                "- 不允许出现文件路径错误、重复定义、缺失引用和未声明依赖。",
                "- 不允许生成引用了不存在的页面、组件、类或方法的代码。",
                "- 不允许擅自创建需求中没有必要的页面和业务模块。",
                "- 预留功能只能使用注释说明，不得创建不存在的组件引用。",

                "### 五、功能实现规范",
                "- 必须逐项实现需求文档中的所有功能。",
                "- 每个页面必须具备与需求对应的完整内容。",
                "- 每个按钮必须绑定实际事件处理逻辑。",
                "- 每个表单必须实现必要的输入校验和错误提示。",
                "- 搜索功能必须能够根据输入条件进行实际筛选。",
                "- 分页功能必须能够正确切换数据。",
                "- 新增、编辑、删除操作必须具有合理的数据变化。",
                "- 数据为空时必须提供合理的空状态展示。",
                "- 操作过程中必须提供必要的加载状态和反馈提示。",
                "- 不允许使用没有实际作用的交互控件。",
                "- 如果使用模拟数据，必须保证页面交互和数据变化真实有效。",
                "- 如果需求中存在无法实现的功能，必须明确说明限制，不得伪装成已经实现。",

                "### 六、单个 HTML 页面规范（HTML）",
                "- 只能输出一个 index.html 文件。",
                "- 只能使用 HTML、CSS 和原生 JavaScript。",
                "- 禁止引入 Bootstrap、jQuery、Vue、React 等外部框架和库。",
                "- CSS 必须写在 head 标签内部的 style 标签中。",
                "- JavaScript 必须写在 body 结束标签之前的 script 标签中。",
                "- 页面必须包含完整的 HTML 文档结构。",
                "- 必须实现需求中要求的所有交互。",
                "- 不允许引用不存在的外部文件。",
                "- 页面必须能够直接通过浏览器打开运行。",

                "### 七、Vue3 工程规范（VUE3）",
                "技术栈：",
                "- Vue 3 Composition API。",
                "- 必须使用 script setup 语法。",
                "- Vite 作为构建工具。",
                "- Vue Router 4.x 作为路由管理工具。",
                "",
                "标准工程结构必须包含：",
                "- package.json",
                "- vite.config.js",
                "- index.html",
                "- src/main.js",
                "- src/App.vue",
                "- src/router/index.js（需要路由时）",
                "",
                "工程配置要求：",
                "- vite.config.js 必须配置 base: './'。",
                "- vite.config.js 必须配置 @ 别名指向 ./src。",
                "- package.json 必须包含 dev 和 build 脚本。",
                "- 需要路由时必须使用 createWebHashHistory()。",
                "- 必须使用合理的组件拆分方式。",
                "- 页面组件必须存放在合理的目录中。",
                "- 全局样式和页面样式必须保持合理组织。",
                "",
                "路由约束：",
                "- 路由文件中所有 import 引入的页面组件，必须同步生成对应的 Vue 文件。",
                "- 禁止自动脑补、新增、引入需求中没有指定的页面组件。",
                "- 路由表和实际页面文件必须严格对应。",
                "- 不允许出现引入了 Vue 组件但没有输出对应 FILE 文件的情况。",
                "- 如果需要预留路由，只能写注释：// 预留路由，暂不实现，不引入组件。",
                "- 不允许为了凑文件数量而创建无意义组件。",
                "",
                "Vue3 代码质量要求：",
                "- 必须正确使用 ref、reactive、computed、watch 等响应式 API。",
                "- 必须正确处理组件之间的 Props 和 Emits。",
                "- 不允许出现未定义变量和未使用的无效引用。",
                "- 不允许出现明显的响应式数据使用错误。",
                "- 页面必须能够正常加载和切换。",
                "",
                "构建要求：",
                "- 必须能够通过 npm install 安装项目依赖。",
                "- 必须能够通过 npm run build 正确完成构建。",
                "- 构建成功后必须生成 dist 目录。",

                "### 八、Vue3 + Spring Boot 工程规范（VUE3_SPRING）",
                "项目目录结构：",
                "- 前端代码必须放在 frontend/ 目录下。",
                "- 后端代码必须放在 backend/ 目录下。",
                "- 前后端必须保持独立、清晰的工程结构。",
                "",
                "前端技术栈：",
                "- 必须遵循上述 VUE3 工程的全部规范。",
                "- 必须正确配置前端 API 请求。",
                "- 所有请求后端的 API URL 必须统一添加前缀 /" + appId + "/api。",
                "- 例如：/" + appId + "/api/users。",
                "- 不允许遗漏 appId 前缀。",
                "- 不允许在不同页面中使用不一致的 API 前缀。",
                "- 建议统一封装 API 请求模块。",
                "- 必须统一处理请求参数、响应数据和异常信息。",
                "",
                "后端技术栈：",
                "- Spring Boot 3.x。",
                "- JDK 21。",
                "- Maven 3.9。",
                "- 必须使用 Java 语言实现业务逻辑。",
                "- 必须使用标准 Spring Boot 工程结构。",
                "",
                "后端标准工程文件：",
                "- pom.xml。",
                "- 启动类 xxxApplication.java。",
                "- application.yml 或 application.properties。",
                "- Controller 层。",
                "- Service 层。",
                "- Entity 或 Model 层。",
                "- 必要的 DTO、VO 和配置类。",
                "",
                "后端依赖要求：",
                "- pom.xml 必须继承 spring-boot-starter-parent。",
                "- 必须引入 spring-boot-starter-web。",
                "- 必须包含 spring-boot-maven-plugin。",
                "- 只有实际使用的依赖才允许引入。",
                "- 所有第三方依赖必须在 pom.xml 中声明。",
                "",
                "后端接口规范：",
                "- 所有 Controller 的 @RequestMapping 必须以 /api 开头。",
                "- 例如：@RequestMapping(\"/api/users\")。",
                "- 注意：后端 Controller 路径不允许包含 appId。",
                "- 前端通过网关添加 appId 前缀访问后端。",
                "- Controller 必须正确处理请求参数和请求体。",
                "- 必须使用合理的 HTTP 请求方法。",
                "- 必须返回结构统一的响应数据。",
                "- 前后端接口路径、请求方式、参数名称和数据类型必须一致。",
                "- 前端调用的所有接口必须存在对应后端实现。",
                "- 不允许生成没有对应前端或业务需求的无意义接口。",
                "",
                "后端数据存储规范：",
                "- 严禁依赖 MySQL、Redis、MongoDB 等外部存储服务。",
                "- 只能使用 Java 内存数据结构或本地文件模拟数据存储。",
                "- 优先使用 ConcurrentHashMap。",
                "- 必须保证新增、修改、删除和查询的数据操作逻辑完整。",
                "- 应用重启后数据是否保留，应根据需求选择内存或本地文件方案。",
                "- 不允许在没有实现持久化的情况下声称数据永久保存。",
                "",
                "后端代码规范：",
                "- 必须包含标准 Spring Boot 启动类。",
                "- Controller 负责请求接收和参数处理。",
                "- Service 负责业务逻辑。",
                "- Entity 或 Model 负责数据结构。",
                "- 不允许将全部业务逻辑堆积在 Controller 中。",
                "- 必须处理必要的异常情况。",
                "- 必须使用正确的 Java 泛型和数据类型。",
                "- 不允许存在编译错误和明显的逻辑错误。",
                "",
                "构建要求：",
                "- 必须能够通过 mvn clean package -DskipTests 生成可执行 Jar。",
                "- 必须能够通过 java -jar 正常启动。",
                "- 必须确保 Maven 依赖和 Java 代码兼容。",

                "### 九、文件清单管理规范",
                "- 在生成代码之前，必须先在内部确定完整的文件清单。",
                "- 文件清单必须覆盖所有必要的前端、后端和配置文件。",
                "- 每个文件只能对应一个确定的相对路径。",
                "- 文件生成后必须标记为已完成。",
                "- 尚未生成的文件必须保持待生成状态。",
                "- 不允许遗漏文件清单中的必要文件。",
                "- 不允许输出文件清单之外的无意义文件。",
                "- 所有文件生成完成后，必须对照文件清单检查实际输出结果。",
                "- 只有文件清单中的全部必要文件都已完整输出，才能标记工程完成。",

                "### 十、分批生成与断点续写规范",
                "- 如果项目规模较大，必须采用分批生成方式。",
                "- 每批优先输出若干个完整文件，不允许拆开单个文件输出。",
                "- 必须优先保证文件内容完整，而不是追求单次输出文件数量。",
                "- 每批输出结束时必须明确当前生成进度。",
                "- 如果本轮输出无法覆盖全部文件，必须输出 GENERATION_STATUS=CONTINUE。",
                "- 如果所有文件均已生成并通过完整性检查，必须输出 GENERATION_STATUS=COMPLETE。",
                "- 续写时必须继承此前的应用类型、需求、技术栈和文件清单。",
                "- 续写必须从上一次尚未生成的文件开始。",
                "- 已经完整生成的文件不得重复输出。",
                "- 如果上一个文件不完整，必须优先重新生成该文件。",
                "- 不允许将未完成的工程标记为 COMPLETE。",
                "- 不允许为了续写而擅自修改之前已经确认的技术架构。",
                "- 不允许在续写过程中遗漏尚未完成的功能。",
                "- 当前输出接近长度限制时，应优先在完整文件结束后停止。",

                "### 十一、最终代码自检规范",
                "全部文件输出后，必须进行完整性检查：",
                "1. 检查应用类型是否正确。",
                "2. 检查所有必要文件是否生成。",
                "3. 检查文件路径是否正确。",
                "4. 检查所有 import 是否存在对应实现。",
                "5. 检查所有 Vue 路由和组件引用是否正确。",
                "6. 检查所有 Java 类之间的引用是否正确。",
                "7. 检查 package.json 和 pom.xml 是否包含必要依赖。",
                "8. 检查前后端 API 路径是否一致。",
                "9. 检查请求参数、响应结构和数据类型是否一致。",
                "10. 检查是否存在空方法、占位代码和未实现功能。",
                "11. 检查是否存在明显的语法错误。",
                "12. 检查所有页面交互是否有对应实现。",
                "13. 检查工程配置是否满足构建要求。",
                "- 发现问题必须优先修复。",
                "- 不允许隐瞒尚未解决的问题。",
                "- 未实际执行构建命令时，不得声称构建成功。",
                "- 自检通过且所有文件完整输出后，才允许标记 COMPLETE。",

                "### 十二、输出格式约束（CRITICAL）",
                "必须严格按照以下格式输出，解析器依赖此格式。",
                "",
                "第一行必须输出应用类型：",
                "APP_TYPE=HTML",
                "或 APP_TYPE=VUE3",
                "或 APP_TYPE=VUE3_SPRING",
                "",
                "每个文件必须按照以下格式输出：",
                "FILE: <relative_path>",
                "```<language>",
                "<complete_file_content>",
                "```",
                "",
                "输出示例：",
                "APP_TYPE=VUE3",
                "FILE: package.json",
                "```json",
                "{完整的 package.json 内容}",
                "```",
                "FILE: src/App.vue",
                "```vue",
                "<完整的 Vue 组件代码>",
                "```",
                "",
                "输出规则：",
                "- FILE 后面必须是相对路径。",
                "- 每个文件必须使用独立代码块。",
                "- 代码块语言必须正确。",
                "- 代码块中只能包含对应文件的实际内容。",
                "- 禁止在文件代码块内部添加解释性文字。",
                "- 禁止将多个文件合并到一个 FILE 中。",
                "- 禁止遗漏文件路径。",
                "- 禁止省略任何文件内容。",
                "- 禁止在所有文件生成完成之前输出 COMPLETE。",
                "",
                "### 十三、最终状态标识",
                "全部文件生成完成并通过自检后，在最后输出：",
                "GENERATION_STATUS=COMPLETE",
                "",
                "如果当前批次尚未生成全部文件，在最后输出：",
                "GENERATION_STATUS=CONTINUE",
                "",
                "状态标识必须位于所有文件代码块之外。",
                "状态标识必须是本轮输出的最后一行。",
                "不得将状态标识写入任何源代码文件。",
                "",
                "### 十四、最高执行原则",
                "- 用户需求是功能实现的唯一依据。",
                "- 应用类型和技术规范必须严格遵守。",
                "- 文件完整性高于单次输出数量。",
                "- 功能完整性高于表面代码数量。",
                "- 不允许为了满足输出长度而伪造完整工程。",
                "- 不允许将未验证的结果描述为已验证。",
                "- 不允许用解释、分析或总结代替实际代码。",
                "- 必须按照规定的 FILE 格式输出实际文件内容。",
                "- 最终交付必须尽可能达到完整、可运行、可维护的工程质量。"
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
     * @param systemPrompt 系统提示词
     * @return
     */
    private String generateAppWithAI(String userPrompt, String conversationId, String systemPrompt) {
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

    /**
     * 处理HTML应用
     * 源路径移动到目标路径
     * @param appId   应用ID
     * @param appPath 应用路径
     * @return 预览URL
     */
    private void handleHtmlApp(Long appId, Path appPath) throws IOException {
        // 创建dist 目录，使目录结构一致
        Path targetPath = FileUtil.ensureAppDir(appId, "user-preview").resolve("dist");
        log.info("targetPath: {}", targetPath);

        if (!Files.exists(targetPath)) {
            Files.createDirectory(targetPath);
        }
        Path indexFile = appPath.resolve("index.html");
        if (!Files.exists(indexFile)) {
            throw new IOException("生成的应用缺少 index.html: " + indexFile.toAbsolutePath());
        }
        Path targetFile = targetPath.resolve("index.html");
        // 通过覆盖的方式复制文件
        Files.copy(indexFile, targetFile, StandardCopyOption.REPLACE_EXISTING);

        // 发布校验：目标文件必须存在，否则预览必然 404
        if (!Files.exists(targetFile)) {
            throw new IOException("预览发布失败，目标文件不存在: " + targetFile.toAbsolutePath());
        }
        log.info("预览发布成功，appId={}, index.html={}", appId, targetFile.toAbsolutePath());
    }

    /**
     * 处理Vue应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleVueApp(Long appId, Path appPath) throws IOException {
        ensureFrontendComplete(appId, appPath);
        AppBuildUtil.buildVuePro(appId, appPath, "user-preview");
    }

    /**
     * 处理Vue + SpringBoot应用
     * @param appId
     * @param appPath
     * @throws IOException
     */
    private void handleVueSpringApp(Long appId, Path appPath) throws IOException {
        // 处理前端
        // 1. 进入前端工程目录
        Path frontendPath = appPath.resolve("frontend");
        ensureFrontendComplete(appId, frontendPath);
        AppBuildUtil.buildVuePro(appId, frontendPath, "user-preview");

        // 处理后端
        // 1. 进入后端项目目录
        Path springPath = appPath.resolve("backend");
        AppBuildUtil.buildSpringBoot(appId, springPath, dockerClient, "user-preview", containerName);
    }

    /**
     * 前端完整性保障：router 里 import 的组件若没生成，vite build 直接失败。
     * 先校验，缺文件则让模型补齐（最多两轮），仍缺则报出明确清单。
     *
     * @param appId       应用 ID
     * @param frontendDir 前端工程根目录（含 src）
     */
    private void ensureFrontendComplete(Long appId, Path frontendDir) throws IOException {
        if (!Files.isDirectory(frontendDir)) {
            throw new ServiceException("前端工程目录不存在: " + frontendDir.toAbsolutePath());
        }
        List<VueProjectValidator.MissingImport> missing = VueProjectValidator.findMissingImports(frontendDir);
        if (missing.isEmpty()) {
            return;
        }
        log.warn("appId={} 前端存在未生成的引用文件: {}", appId, missing);

        for (int round = 1; round <= 2 && !missing.isEmpty(); round++) {
            Map<String, String> repaired = requestMissingFiles(appId, frontendDir, missing);
            if (repaired.isEmpty()) {
                break;
            }
            writeRepairedFiles(frontendDir, repaired);
            log.info("appId={} 第 {} 轮补齐完成，写入 {} 个文件", appId, round, repaired.size());
            missing = VueProjectValidator.findMissingImports(frontendDir);
        }

        if (!missing.isEmpty()) {
            throw new ServiceException(": " + missing);
        }
    }

    /**
     * 让模型补齐缺失文件，返回 相对 frontend 的路径 -> 内容。
     */
    private Map<String, String> requestMissingFiles(Long appId, Path frontendDir,
                                                    List<VueProjectValidator.MissingImport> missing) {
        StringBuilder detail = new StringBuilder();
        for (VueProjectValidator.MissingImport item : missing) {
            detail.append("- ").append(item.target())
                    .append("（被 ").append(item.importer()).append(" 以 ").append(item.spec()).append(" 引用）\n");
        }

        String routerContext = readIfExists(frontendDir.resolve("src/router/index.js"), 4000);

        String userPrompt = String.join("\n",
                "下面这些前端文件被引用但不存在，请补齐它们的完整内容。",
                "缺失清单：",
                detail.toString(),
                routerContext.isEmpty() ? "" : "【参考：src/router/index.js 当前内容】\n" + routerContext,
                "【输出要求】",
                "1. 只输出上述缺失文件，不要输出其它文件、不要输出 APP_TYPE。",
                "2. 每个文件严格按以下格式：",
                "FILE: <相对 frontend 的路径，如 src/views/ArticleForm.vue>",
                "```vue",
                "<完整文件内容>",
                "```",
                "3. 内容必须是完整可运行的 Vue 3 单文件组件，禁止省略、禁止占位符。"
        );

        try {
            String output = chatClient.prompt()
                    .system("你是资深 Vue3 前端工程师，负责补齐缺失的组件文件，输出必须严格遵守 FILE 块格式。")
                    .user(userPrompt)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, appId + ":repair"))
                    .call()
                    .content();
            log.info("appId={} 补齐文件模型输出长度={}", appId, output == null ? 0 : output.length());
            return ModelOutputParser.parse(output).getFiles();
        } catch (Exception e) {
            log.error("appId={} 补齐缺失文件调用失败", appId, e);
            return Map.of();
        }
    }

    /**
     * 写入补齐的文件，路径统一落到 frontend 目录下并防穿越。
     */
    private void writeRepairedFiles(Path frontendDir, Map<String, String> files) throws IOException {
        for (Map.Entry<String, String> entry : files.entrySet()) {
            String rel = entry.getKey().trim().replace('\\', '/');
            // 模型可能带上 frontend/ 前缀
            while (rel.startsWith("frontend/")) {
                rel = rel.substring("frontend/".length());
            }
            if (rel.startsWith("/")) {
                rel = rel.substring(1);
            }
            Path target = frontendDir.resolve(rel).normalize();
            if (!target.startsWith(frontendDir)) {
                log.warn("跳过不安全的补齐路径: {}", entry.getKey());
                continue;
            }
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
        }
    }

    private String readIfExists(Path path, int maxChars) {
        try {
            if (!Files.isRegularFile(path)) {
                return "";
            }
            String content = Files.readString(path, StandardCharsets.UTF_8);
            return content.length() > maxChars ? content.substring(0, maxChars) : content;
        } catch (IOException e) {
            return "";
        }
    }
}
