package com.example.volunteer.controller;

import com.example.volunteer.common.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/upload")
public class UploadController {
    @PostMapping
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) throws Exception {
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String suffix = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        String filename = UUID.randomUUID().toString().replace("-", "") + suffix;
        Path dir = Paths.get(System.getProperty("user.dir"), "uploads");
        Files.createDirectories(dir);
        file.transferTo(dir.resolve(filename).toFile());
        Map<String, Object> data = new HashMap<>();
        data.put("url", "/api/files/" + filename);
        data.put("filename", filename);
        return Result.ok(data);
    }
}
