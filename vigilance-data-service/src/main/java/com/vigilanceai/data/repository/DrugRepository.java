package com.vigilanceai.data.repository;

import com.vigilanceai.data.entity.Drug;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DrugRepository extends JpaRepository<Drug, Long> {

    Optional<Drug> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
