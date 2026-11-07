package com.xiaoyang.fileservice.service;

import com.xiaoyang.fileservice.domain.dto.FileDTO;
import com.xiaoyang.fileservice.domain.dto.SignDTO;
import org.springframework.web.multipart.MultipartFile;

public interface IFileService {
    FileDTO upload(MultipartFile file);

    SignDTO getSign();
}
