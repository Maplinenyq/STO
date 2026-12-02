package com.sto.module.courseware.service;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FileStorageService {

    @Value("${sto.storage.root:./data/uploads}")
    private String root;

    public String save(Long courseId, MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "courseware" : file.getOriginalFilename();
        String extension = StringUtils.getFilenameExtension(original);
        try {
            Path directory = Paths.get(root, String.valueOf(courseId));
            Files.createDirectories(directory);
            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            file.transferTo(directory.resolve(fileName).toAbsolutePath());
            return courseId + "/" + fileName;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "课件保存失败", e);
        }
    }

    public Path resolve(String relativePath) {
        return Paths.get(root).resolve(relativePath).normalize();
    }
}
