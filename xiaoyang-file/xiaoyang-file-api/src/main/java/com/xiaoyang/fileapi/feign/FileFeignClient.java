package com.xiaoyang.fileapi.feign;

import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.fileapi.domain.FileVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务Feign客户端
 */
@FeignClient(contextId = "FileFeignClient", value = "xiaoyang-file")
public interface FileFeignClient {

    @PostMapping("/upload")
    R<FileVO> upload(MultipartFile file);
}
