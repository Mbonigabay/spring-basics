package dev.mbonigabay.spring_basics.library;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.InputStream;
import java.util.List;

@RestController
@RequestMapping("/books")
class BookController {

    private final MinioService minioService;

    public BookController(MinioService minioService) {
        this.minioService = minioService;
    }

    /**
     * Endpoint to upload a new book (file).
     * Usage: POST /books/upload with a 'file' parameter in the request body.
     */
    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Please select a file to upload.");
        }
        String fileName = minioService.uploadFile(file);
        return ResponseEntity.ok("Book uploaded successfully with name: " + fileName);
    }

    /**
     * Endpoint to list all books (file names).
     * Usage: GET /books
     */
    @GetMapping
    public ResponseEntity<List<String>> listFiles() {
        List<String> fileNames = minioService.listFileNames();
        return ResponseEntity.ok(fileNames);
    }

    /**
     * Endpoint to download a specific book (file).
     * Usage: GET /books/{fileName}
     */
    @GetMapping("/{fileName}")
    public ResponseEntity<InputStreamResource> downloadFile(@PathVariable String fileName) {
        try {
            InputStream inputStream = minioService.downloadFile(fileName);

            // Set headers for file download
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(new InputStreamResource(inputStream));

        } catch (ResponseStatusException e) {
            // Re-throw ResponseStatusException to be handled by Spring's error mechanism
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "An unknown error occurred during download.", e);
        }
    }

    /**
     * Endpoint to get a temporary, publicly accessible URL for a book.
     * Usage: GET /books/url/{fileName}
     */
    @GetMapping("/url/{fileName}")
    public ResponseEntity<String> getFileUrl(@PathVariable String fileName) {
        // URL expires in 1 hour (3600 seconds)
        String url = minioService.getPresignedUrl(fileName, 3600);
        return ResponseEntity.ok(url);
    }
}