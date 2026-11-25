package com.xiaoyang.fileservice.controller;

import com.xiaoyang.commoncore.utils.BeanCopyUtil;
import com.xiaoyang.commondomain.domain.R;
import com.xiaoyang.fileapi.domain.FileVO;
import com.xiaoyang.fileapi.feign.FileFeignClient;
import com.xiaoyang.fileservice.domain.dto.FileDTO;
import com.xiaoyang.fileservice.domain.dto.SignDTO;
import com.xiaoyang.fileservice.domain.vo.SignVO;
import com.xiaoyang.fileservice.service.IFileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
public class FileController implements FileFeignClient {

    @Autowired
    private IFileService fileService;

    /**
     * 上传文件
     * @param file
     * @return
     */
    @Override
    public R<FileVO> upload(MultipartFile file) {
        FileDTO fileDTO = fileService.upload(file);
        FileVO fileVO = new FileVO();
        BeanCopyUtil.copyProperties(fileDTO, fileVO);
        return R.ok(fileVO);
    }

    /**
     * 获取签名
     * @return
     */
    @GetMapping("/sign")
    public R<SignVO> getSign() {
        SignDTO signDTO = fileService.getSign();
        SignVO signVO = new SignVO();
        BeanCopyUtil.copyProperties(signDTO, signVO);
        return R.ok(signVO);
    }
}
