package com.maker.lease.web.app.service;

import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.minio.MinioProperties;
import com.maker.lease.common.result.ResultCodeEnum;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.errors.ErrorResponseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AvatarStorage {
    private final ObjectProvider<MinioClient> clients;
    private final ObjectProvider<MinioProperties> settings;
    private static final String AVATAR_POLICY = """
            {
              "Version":"2012-10-17",
              "Statement":[{
                "Effect":"Allow",
                "Principal":{"AWS":["*"]},
                "Action":["s3:GetObject"],
                "Resource":["arn:aws:s3:::%s/avatars/*"]
              }]
            }
            """;

    private synchronized void prepareBucket(MinioClient client, String bucket) throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            try {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            } catch (ErrorResponseException exception) {
                if (!"BucketAlreadyOwnedByYou".equals(exception.errorResponse().code())) {
                    throw exception;
                }
            }
        }
        client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket)
                .config(AVATAR_POLICY.formatted(bucket)).build());
    }

    public byte[] read(Long userId, UUID imageId) {
        String object = "avatars/" + userId + "/" + imageId + ".jpg";
        try (var input = clients.getObject().getObject(GetObjectArgs.builder()
                .bucket(settings.getObject().getBucketName()).object(object).build())) {
            return input.readAllBytes();
        } catch (Exception exception) {
            log.warn("头像读取失败，用户 ID {}", userId, exception);
            throw new LeaseException(ResultCodeEnum.DATA_ERROR.getCode(), "头像读取失败");
        }
    }

    public String upload(Long userId, MultipartFile file) {
        byte[] image = normalize(file);
        MinioProperties properties = settings.getIfAvailable();
        if (properties == null || properties.getBucketName() == null || properties.getBucketName().isBlank()) {
            throw new LeaseException(ResultCodeEnum.FILE_UPLOAD_ERROR.getCode(), "头像存储服务尚未配置");
        }
        String object = "avatars/" + userId + "/" + UUID.randomUUID() + ".jpg";
        String url = baseUrl(properties) + object;
        if (url.length() > 255) {
            throw new LeaseException(ResultCodeEnum.FILE_UPLOAD_ERROR);
        }
        try {
            MinioClient client = clients.getObject();
            prepareBucket(client, properties.getBucketName());
            client.putObject(PutObjectArgs.builder().bucket(properties.getBucketName())
                    .object(object).contentType("image/jpeg")
                    .stream(new ByteArrayInputStream(image), image.length, -1).build());
            return url;
        } catch (Exception exception) {
            log.warn("头像上传失败，用户 ID {}", userId, exception);
            throw new LeaseException(ResultCodeEnum.FILE_UPLOAD_ERROR);
        }
    }

    public void discard(Long userId, String url) {
        if (url == null) {
            return;
        }
        try {
            MinioProperties properties = settings.getObject();
            String base = baseUrl(properties);
            String prefix = base + "avatars/" + userId + "/";
            if (url.startsWith(prefix) && url.substring(prefix.length()).matches("[a-f0-9-]{36}\\.jpg")) {
                clients.getObject().removeObject(RemoveObjectArgs.builder().bucket(properties.getBucketName())
                        .object(url.substring(base.length())).build());
            }
        } catch (Exception exception) {
            log.warn("旧头像清理失败，用户 ID {}", userId, exception);
        }
    }

    private String baseUrl(MinioProperties properties) {
        return properties.getEndpoint().replaceAll("/+$", "") + "/" + properties.getBucketName() + "/";
    }

    private byte[] normalize(MultipartFile file) {
        if (file.getSize() > 1024 * 1024) {
            throw new LeaseException(ResultCodeEnum.FILE_SIZE_EXCEEDED_ERROR);
        }
        try (var input = new MemoryCacheImageInputStream(file.getInputStream())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw invalidImage();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                String format = reader.getFormatName();
                int size = reader.getWidth(0);
                if (!("JPEG".equalsIgnoreCase(format) || "PNG".equalsIgnoreCase(format))
                        || size > 1024 || size != reader.getHeight(0)) {
                    throw invalidImage();
                }
                BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = image.createGraphics();
                try {
                    graphics.drawImage(reader.read(0), 0, 0, Color.WHITE, null);
                } finally {
                    graphics.dispose();
                }
                var output = new ByteArrayOutputStream();
                ImageIO.write(image, "jpg", output);
                return output.toByteArray();
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw invalidImage();
        }
    }

    private LeaseException invalidImage() {
        return new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "请选择有效的正方形头像图片");
    }
}
