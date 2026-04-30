package com.example.codereview.repository;

import com.example.codereview.entity.AnalysisResultEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisResultRepository extends JpaRepository<AnalysisResultEntity, String> {
    
    Optional<AnalysisResultEntity> findFirstByRepositoryUrlOrderByCreatedAtDesc(String repositoryUrl);
    
    List<AnalysisResultEntity> findByRepositoryUrlOrderByCreatedAtDesc(String repositoryUrl, Pageable pageable);
    
    List<AnalysisResultEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
