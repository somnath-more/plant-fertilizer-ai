package com.plant_fetlilizer_ai.image_storage_service.controller;

import com.plant_fetlilizer_ai.image_storage_service.service.ImageStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
@Slf4j
public class ImageController {

    @Autowired
    private ImageStorageService storageService;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> upload(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("Uploading image: {}", file.getOriginalFilename());

        String imageUrl = storageService.uploadImage(file);
        log.info("Image uploaded successfully: {}", imageUrl);
        return ResponseEntity.ok(Map.of("url", imageUrl));
    }
}