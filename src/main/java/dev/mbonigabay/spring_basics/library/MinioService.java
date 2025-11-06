package dev.mbonigabay.spring_basics.library;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.Result;
import io.minio.http.Method;
import io.minio.messages.Item;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@Slf4j
class MinioService {

    @Autowired
    private final MinioClient minioClient;
    private static final String BUCKET_NAME = "library-books";

    public MinioService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    /**
     * Ensures the necessary MinIO bucket exists upon service startup.
     */
    @PostConstruct
    public void initialize() {
        try {
            boolean found = minioClient.bucketExists(
                    BucketExistsArgs.builder().bucket(BUCKET_NAME).build()
            );

            if (!found) {
                // Make a new bucket if it doesn't exist.
                minioClient.makeBucket(
                        MakeBucketArgs.builder().bucket(BUCKET_NAME).build()
                );
//                log.info("MinIO Bucket '{}' created successfully.", BUCKET_NAME);
            } else {
//                log.info("MinIO Bucket '{}' already exists.", BUCKET_NAME);
            }
        } catch (Exception e) {
//            log.error("Error during MinIO initialization for bucket '{}'", BUCKET_NAME, e);
            // In a real application, you might want a more robust failure mechanism
        }
    }

    /**
     * Uploads a file to the MinIO bucket.
     * @param file The file to upload.
     * @return The name of the file stored.
     */
    public String uploadFile(MultipartFile file) {
        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(BUCKET_NAME)
                            .object(fileName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );
//            log.info("File uploaded successfully: {}", fileName);
            return fileName;
        } catch (Exception e) {
//            log.error("Error uploading file: {}", fileName, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload file to MinIO.", e);
        }
    }

    /**
     * Lists all object names (book titles) in the bucket.
     * @return A list of file names.
     */
    public List<String> listFileNames() {
        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder().bucket(BUCKET_NAME).build()
            );

            // Stream the results and map to object names
            return StreamSupport.stream(results.spliterator(), false)
                    .map(itemResult -> {
                        try {
                            return itemResult.get().objectName();
                        } catch (Exception e) {
//                            log.warn("Error getting object name from result.", e);
                            return null;
                        }
                    })
                    .filter(name -> name != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
//            log.error("Error listing files from MinIO.", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to list files from MinIO.", e);
        }
    }

    /**
     * Downloads a file from the MinIO bucket.
     * @param fileName The name of the file to download.
     * @return An InputStream of the file content.
     */
    public InputStream downloadFile(String fileName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(BUCKET_NAME)
                            .object(fileName)
                            .build()
            );
        } catch (Exception e) {
//            log.error("File not found or error accessing MinIO for file: {}", fileName, e);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found: " + fileName, e);
        }
    }

    /**
     * Generates a temporary URL for public access (optional, but useful for browsers).
     * @param fileName The name of the file.
     * @param expirySeconds Expiration time in seconds.
     * @return A presigned URL string.
     */
    public String getPresignedUrl(String fileName, int expirySeconds) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(BUCKET_NAME)
                            .object(fileName)
                            .expiry(expirySeconds)
                            .build()
            );
        } catch (Exception e) {
//            log.error("Error generating presigned URL for file: {}", fileName, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate URL.", e);
        }
    }
}