package com.xiaoyang.portalservice.flash.agent.node;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.commondomain.domain.ResultCode;
import com.xiaoyang.commondomain.exception.ServiceException;
import com.xiaoyang.fileapi.domain.FileVO;
import com.xiaoyang.fileapi.feign.FileFeignClient;
import com.xiaoyang.portalservice.flash.domain.entity.App;
import com.xiaoyang.portalservice.flash.domain.entity.SimpleMultipartFile;
import com.xiaoyang.portalservice.flash.mapper.AppMapper;
import com.xiaoyang.portalservice.flash.utils.SeleniumUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 应用截图agent
 */
@Slf4j
public class AppScreenshotAgent implements NodeAction {

    private FileFeignClient fileFeignClient;

    private AppMapper appMapper;

    public AppScreenshotAgent(FileFeignClient fileFeignClient, AppMapper appMapper) {
        this.fileFeignClient = fileFeignClient;
        this.appMapper = appMapper;
    }

    // 借助Selenium完成应用截图
    @Override
    public Map<String, Object> apply(OverAllState t) throws Exception {
        log.info("AppScreenshotAgent begin");
        Map<String, Object> result = new HashMap<>();

        try {
            Long appId = t.value("appId", Long.class).orElse(null);
            Boolean buildPreview = t.value("buildPreview", Boolean.class).orElse(null);
            if (!buildPreview) {
                throw new ServiceException("编译构建失败");
            }
            String previewUrl = t.value("previewUrl", String.class).orElse(null);
            String screenshotPath = SeleniumUtil.screenshot(previewUrl, SeleniumUtil.DEFAULT_COMPRESSION_QUALITY);
            if (screenshotPath == null || !new File(screenshotPath).isFile()) {
                throw new ServiceException("截图失败，未生成图片文件（检查容器内是否安装 chromium/chromedriver）");
            }
            MultipartFile file = new SimpleMultipartFile(
                    "AppHome",
                    new File(screenshotPath).getName(),
                    "image/jpeg",
                    new FileInputStream(screenshotPath)
            );
            R<FileVO> uploadResult = fileFeignClient.upload(file);
            if (uploadResult == null || uploadResult.getCode() != ResultCode.SUCCESS.getCode() || uploadResult.getData() == null) {
                throw new ServiceException("文件上传失败");
            }
            // 获取文件上传后的url
            String ossUrl = uploadResult.getData().getUrl();
            Files.deleteIfExists(Paths.get(screenshotPath)); // 删除临时文件
            // 存储数据库
            appMapper.update(new LambdaUpdateWrapper<App>()
                    .eq(App::getId, appId)
                    .set(App::getAppScreenshot, ossUrl));
            result.put("appScreenshot", true);
            result.put("status", "SUCCESS");
        } catch (Exception e) {
            result.put("appScreenshot", false);
            result.put("status", "FAILED");
            result.put("error", e.getMessage());
        }
        log.info("AppScreenshotAgent end");
        return result;
    }
}
