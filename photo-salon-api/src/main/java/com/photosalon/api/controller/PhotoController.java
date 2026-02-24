package com.photosalon.api.controller;

import com.photosalon.api.model.Customer;
import com.photosalon.api.model.Photo;
import com.photosalon.api.service.CustomerService;
import com.photosalon.api.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/photos")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PhotoController {
    private final PhotoService photoService;
    private final CustomerService customerService;

    private static final String UPLOAD_DIR = "uploads/";

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Photo> uploadPhoto(
            @RequestParam("file") MultipartFile file,
            @RequestParam("customerId") Long customerId) throws IOException {

        Customer customer = customerService.getByEmail(
                customerService.getByEmail("temp@example.com").getEmail() // заглушка
        );

        Files.createDirectories(Paths.get(UPLOAD_DIR));

        String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path path = Paths.get(UPLOAD_DIR + fileName);
        Files.write(path, file.getBytes());

        Photo photo = photoService.uploadPhoto(customer, file.getOriginalFilename(), file.getSize(), path.toString());
        return ResponseEntity.status(201).body(photo);
    }

    @GetMapping
    public ResponseEntity<List<Photo>> getPhotos(@RequestParam Long customerId) {
        return ResponseEntity.ok(photoService.getPhotosByCustomer(customerId));
    }
}