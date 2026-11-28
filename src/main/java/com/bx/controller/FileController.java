package com.bx.controller;

import com.bx.common.BusinessException;
import com.bx.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传接口
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");
    private static final long MAX_SIZE = 5L * 1024 * 1024;

    @Value("${file.upload-path:./uploads}")
    private String uploadPath;

    /** 存储根目录的绝对路径（transferTo 相对路径会按临时目录解析，必须显式转绝对） */
    private Path root() {
        return Paths.get(uploadPath).toAbsolutePath().normalize();
    }

    @PostMapping("/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        // 文件不能为空
        if (file == null || file.isEmpty()) {
            throw new BusinessException("文件不能为空");
        }
        // 大小不超过 5MB
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("图片不能超过5MB");
        }
        // 只允许 jpg/jpeg/png 三种后缀
        String original = file.getOriginalFilename();
        if (original == null) {
            throw new BusinessException("文件格式不正确");
        }
        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException("只支持jpg/jpeg/png格式的图片");
        }
        // 后缀只查文件名，这里再校验文件头魔数，防改后缀传任意文件
        if (!isRealImage(file)) {
            throw new BusinessException("文件内容不是有效的图片");
        }

        // 新文件名：UUID 去横线，按日期分目录
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        Path dir = root().resolve(dateDir);
        Path dest = dir.resolve(fileName);
        try {
            Files.createDirectories(dir);
            file.transferTo(dest.toFile());
            return Result.ok("/uploads/" + dateDir + "/" + fileName);
        } catch (IOException e) {
            // 失败后清理已落盘的文件，不留垃圾
            try {
                Files.deleteIfExists(dest);
            } catch (IOException ignored) {
            }
            throw new BusinessException(500, "上传失败，请稍后再试");
        }
    }

    /** 校验文件头魔数：JPEG(FF D8 FF) / PNG(89 50 4E 47) */
    private boolean isRealImage(MultipartFile file) {
        byte[] head = new byte[8];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(head, 0, head.length);
            if (read < 4) {
                return false;
            }
        } catch (IOException e) {
            return false;
        }
        boolean jpeg = (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
        boolean png = (head[0] & 0xFF) == 0x89 && (head[1] & 0xFF) == 0x50
                && (head[2] & 0xFF) == 0x4E && (head[3] & 0xFF) == 0x47;
        return jpeg || png;
    }
}
