package com.elderly.controller;

import com.elderly.common.BizException;
import com.elderly.common.Result;
import com.elderly.util.UploadPaths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传（图片 jpg/png/gif/webp、视频 mp4）
 */
@RestController
@RequestMapping("/api")
public class UploadController {

    /** 允许的图片扩展名 */
    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    /** 允许的视频扩展名 */
    private static final Set<String> VIDEO_EXTS = Set.of("mp4");

    /** 管理端单文件大小上限 100MB */
    private static final long MAX_ADMIN_SIZE = 100L * 1024 * 1024;

    /** 普通学员头像图片大小上限 5MB */
    private static final long MAX_USER_IMAGE_SIZE = 5L * 1024 * 1024;

    private final Path uploadDir;

    public UploadController(@Value("${upload.dir}") String uploadDir) {
        this.uploadDir = UploadPaths.resolve(uploadDir);
    }

    /** 上传文件，返回 {url:"/uploads/xxx"} */
    @PostMapping("/upload")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件不能为空");
        }
        boolean manager = isManager();
        String original = file.getOriginalFilename();
        String ext = (original == null || !original.contains("."))
                ? "" : original.substring(original.lastIndexOf('.') + 1).toLowerCase();

        String category;
        if (IMAGE_EXTS.contains(ext)) {
            category = "images";
            long limit = manager ? MAX_ADMIN_SIZE : MAX_USER_IMAGE_SIZE;
            if (file.getSize() > limit) {
                throw new BizException(manager ? "文件大小不能超过100MB" : "图片大小不能超过5MB");
            }
        } else if (VIDEO_EXTS.contains(ext)) {
            if (!manager) {
                throw new BizException("无权上传视频文件");
            }
            if (file.getSize() > MAX_ADMIN_SIZE) {
                throw new BizException("文件大小不能超过100MB");
            }
            category = "videos";
        } else {
            throw new BizException("仅支持图片(jpg/png/gif/webp)或视频(mp4)文件");
        }

        if (!matchesMagicBytes(file, ext)) {
            throw new BizException("文件内容与扩展名不匹配");
        }

        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path dir = uploadDir.resolve(category);
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new BizException("文件保存失败");
        }
        Map<String, String> data = new HashMap<>();
        data.put("url", "/uploads/" + category + "/" + filename);
        return Result.success(data);
    }

    private boolean isManager() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(a -> "ROLE_ADMIN".equals(a) || "ROLE_COURSE_MANAGER".equals(a));
    }

    /** 校验文件头魔数，防止伪造扩展名上传任意内容 */
    private boolean matchesMagicBytes(MultipartFile file, String ext) {
        byte[] head = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(head);
        } catch (IOException e) {
            return false;
        }
        if (read < 4) {
            return false;
        }
        return switch (ext) {
            case "jpg", "jpeg" -> (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF;
            case "png" -> read >= 8
                    && (head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E && head[3] == 0x47
                    && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A;
            case "gif" -> head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8';
            case "webp" -> read >= 12
                    && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                    && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P';
            case "mp4" -> read >= 8
                    && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
            default -> false;
        };
    }
}
