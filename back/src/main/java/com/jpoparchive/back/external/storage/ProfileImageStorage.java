package com.jpoparchive.back.external.storage;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.storage.service.R2StorageService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


// 프로필 이미지 저장소
@Slf4j
@Service
public class ProfileImageStorage {

    private final Map<String, byte[]> memory =
            new ConcurrentHashMap<>();

    private final R2StorageService storage;

    private static final String PREFIX = "profiles/";

    private static final int MAX_SIZE =
            5 * 1024 * 1024;


    public ProfileImageStorage(
            Environment environment,
            ObjectProvider<R2StorageService> storageProvider,
            @Value("${app.r2.enabled:false}") boolean r2Enabled
    ) {

        // R2 활성화 시 공통 저장소 사용
        if (r2Enabled) {

            this.storage = storageProvider.getObject();
            return;
        }

        // 개발 및 테스트 환경에서는 메모리 저장 허용
        if (environment.acceptsProfiles(
                Profiles.of("(dev | test) & !prod")
        )) {

            this.storage = null;
            return;
        }

        // 운영 환경에서는 R2 설정 필수
        throw new IllegalStateException(
                "R2 저장소 설정을 확인해주세요."
        );
    }


    // 사진 저장
    public void put(
            String key,
            byte[] bytes,
            String contentType
    ) {

        if (storage == null) {

            memory.put(key, bytes);
            return;
        }

        try {

            storage.upload(
                    PREFIX + key,
                    bytes,
                    contentType
            );

        } catch (SdkException e) {

            log.error("프로필 사진 저장 실패: {}", key, e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );
        }
    }


    // 사진 조회
    public byte[] get(String key) {

        if (storage == null) {

            byte[] bytes = memory.get(key);

            if (bytes == null) {

                throw new BusinessException(
                        ErrorCode.NOT_FOUND
                );
            }

            return bytes;
        }

        try (var response =
                     storage.download(PREFIX + key)) {

            byte[] bytes =
                    response.readNBytes(MAX_SIZE + 1);

            if (bytes.length > MAX_SIZE) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST
                );
            }

            return bytes;

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {

                throw new BusinessException(
                        ErrorCode.NOT_FOUND
                );
            }

            log.error("프로필 사진 조회 실패: {}", key, e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );

        } catch (IOException | SdkException e) {

            log.error("프로필 사진 조회 실패: {}", key, e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );
        }
    }


    // 사진 삭제
    public void delete(String key) {

        if (storage == null) {

            memory.remove(key);
            return;
        }

        storage.delete(PREFIX + key);
    }
}