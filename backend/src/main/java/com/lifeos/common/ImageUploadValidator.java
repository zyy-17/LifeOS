package com.lifeos.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
public class ImageUploadValidator {
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");

    private final Path uploadRoot;

    public ImageUploadValidator(@Value("${lifeos.upload.dir:D:/agy/data/lifeos/uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String saveAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的图片文件");
        }
        if (file.getSize() > MAX_BYTES) {
            throw BusinessException.badRequest("图片大小不能超过 2MB");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw BusinessException.badRequest("仅支持 JPG、PNG、WebP 格式图片");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!matchesMagicHeader(bytes, ext)) {
                throw BusinessException.badRequest("图片文件内容与格式不匹配，上传已拦截");
            }
            Path avatarDir = uploadRoot.resolve("avatars").normalize();
            Files.createDirectories(avatarDir);
            String safeName = UUID.randomUUID().toString().replace("-", "") + "." + (ext.equals("jpeg") ? "jpg" : ext);
            Path target = avatarDir.resolve(safeName).normalize();
            if (!target.startsWith(avatarDir)) {
                throw BusinessException.badRequest("非法文件路径");
            }
            Files.write(target, bytes);
            return "/uploads/avatars/" + safeName;
        } catch (IOException e) {
            throw BusinessException.badRequest("保存图片失败: " + e.getMessage());
        }
    }

    private boolean matchesMagicHeader(byte[] data, String ext) {
        if (data.length < 12) {
            return false;
        }
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            return (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF;
        }
        if ("png".equals(ext)) {
            return (data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47
                    && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A;
        }
        if ("webp".equals(ext)) {
            return data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                    && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P';
        }
        return false;
    }

    public Path getUploadRoot() {
        return uploadRoot;
    }
}
