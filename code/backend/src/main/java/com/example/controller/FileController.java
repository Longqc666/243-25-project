package com.example.controller;

import cn.hutool.core.io.FileUtil;
import com.example.common.Result;
import com.example.exception.CustomException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 文件相关操作接口。
 *
 * <p>上传只接受 jpg/jpeg/png，单文件不超过 2MB；先按扩展名和文件头双重校验，
 * 落盘用随机文件名，避免原名里的路径字符和重名覆盖。</p>
 */
@RestController
@RequestMapping("/files")
public class FileController {

    /** 本地磁盘文件的存储路径 */
    private static final String filePath = System.getProperty("user.dir") + "/files/";

    private static final long MAX_SIZE = 2L * 1024 * 1024;
    private static final int MAX_FILE_NAME_LENGTH = 120;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    @Value("${fileBaseUrl}")
    private String fileBaseUrl;

    /**
     * 文件上传
     */
    @PostMapping("/upload")
    public Result upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new CustomException("请选择要上传的图片", "400");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new CustomException("图片不能超过 2MB", "400");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (extension == null) {
            throw new CustomException("图片只支持 jpg/jpeg/png 格式", "400");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!isJpeg(bytes) && !isPng(bytes)) {
                throw new CustomException("文件内容不是有效的 jpg/png 图片", "400");
            }
            if (!FileUtil.isDirectory(filePath)) {
                FileUtil.mkdir(filePath);
            }
            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            FileUtil.writeBytes(bytes, filePath + fileName);
            return Result.success(fileBaseUrl + "/files/download/" + fileName);
        } catch (IOException e) {
            throw new CustomException("图片保存失败，请重试", "500");
        }
    }

    /**
     * 文件下载
     */
    @GetMapping("/download/{fileName}")
    public void download(@PathVariable String fileName, HttpServletResponse response) {
        if (fileName == null || fileName.isEmpty() || fileName.length() > MAX_FILE_NAME_LENGTH
                || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        // 设置下载文件http响应头
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        // 拼接完整的文件存储路径
        String realFilePath = filePath + fileName;
        if (!FileUtil.exist(realFilePath)) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            byte[] bytes = FileUtil.readBytes(realFilePath);
            ServletOutputStream os = response.getOutputStream();
            // 将文件字节数组写出到文件流
            os.write(bytes);
            os.flush();
            os.close();
        } catch (IOException e) {
            System.out.println("文件下载错误");
        }
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return null;
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return null;
        }
        String extension = originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(extension) ? extension : null;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                && (bytes[4] & 0xFF) == 0x0D && (bytes[5] & 0xFF) == 0x0A
                && (bytes[6] & 0xFF) == 0x1A && (bytes[7] & 0xFF) == 0x0A;
    }

}
