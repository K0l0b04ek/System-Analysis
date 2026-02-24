package com.photosalon.api.service;

import com.photosalon.api.model.Customer;
import com.photosalon.api.model.Photo;
import com.photosalon.api.repository.PhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PhotoService {
    private final PhotoRepository repository;

    public Photo uploadPhoto(Customer customer, String fileName, Long fileSize, String storagePath) {
        Photo photo = Photo.builder()
                .customer(customer)
                .originalName(fileName)
                .fileSize(fileSize)
                .filePath(storagePath)
                .build();
        return repository.save(photo);
    }

    public List<Photo> getPhotosByCustomer(Long customerId) {
        return repository.findByCustomerId(customerId);
    }
}