package com.fundoonotes.repository;

import com.fundoonotes.entity.Label;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabelRepository extends JpaRepository<Label, Long> {
    List<Label> findByUserIdOrderByNameAsc(Long userId);
    Optional<Label> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndName(Long userId, String name);
    List<Label> findByUserId(Long userId);
}
