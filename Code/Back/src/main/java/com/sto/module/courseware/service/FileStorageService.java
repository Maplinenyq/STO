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

    /** 删除已存储的课件文件（按相对路径）。 */
    public void delete(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "课件文件删除失败", e);
        }
    }

    /**
     * 将本地已有的课件文件复制到存储目录，返回相对路径（与 upload 落盘规则一致）。
     * 用于从 Class 目录扫描导入：文件源在工作区，复制一份到 data/uploads 统一管理。
     */
    public String saveFile(Long courseId, java.nio.file.Path source) throws IOException {
        String original = source.getFileName() == null ? "courseware" : source.getFileName().toString();
        String extension = StringUtils.getFilenameExtension(original);
        Path directory = Paths.get(root, String.valueOf(courseId));
        Files.createDirectories(directory);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = directory.resolve(fileName).toAbsolutePath();
        Files.copy(source, target);
        return courseId + "/" + fileName;
    }
}
