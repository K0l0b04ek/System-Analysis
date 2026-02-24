package com.photosalon.api.repository;

import com.photosalon.api.model.Photo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findByCustomerId(Long customerId);
}