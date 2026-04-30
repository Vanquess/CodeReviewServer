package com.example.codereview.repository;

import com.example.codereview.entity.RepositoryConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RepositoryConfigRepository extends JpaRepository<RepositoryConfigEntity, String> {
}
