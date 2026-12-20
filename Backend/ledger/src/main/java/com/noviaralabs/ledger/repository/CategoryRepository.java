package com.noviaralabs.ledger.repository;

import com.noviaralabs.ledger.entity.TransactionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<TransactionCategory, Long> {
    List<TransactionCategory> findByUserIdOrderByNameAsc(Long userId);

    Optional<TransactionCategory> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);
}
