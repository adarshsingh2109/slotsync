package com.slotsync.repository;

import com.slotsync.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResourceRepository extends JpaRepository<Resource, Long> {

    boolean existsByName(String name);

    List<Resource> findByActiveTrue();
}