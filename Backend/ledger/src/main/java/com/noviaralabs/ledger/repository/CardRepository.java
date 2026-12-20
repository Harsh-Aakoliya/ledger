package com.noviaralabs.ledger.repository;

import com.noviaralabs.ledger.entity.UserCard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CardRepository extends JpaRepository<UserCard, Long> {
    @Query("select distinct c from UserCard c left join fetch c.categories where c.userId = :userId order by c.name asc")
    List<UserCard> findByUserIdWithCategories(@Param("userId") Long userId);

    @Query("select c from UserCard c left join fetch c.categories where c.id = :id and c.userId = :userId")
    Optional<UserCard> findByIdAndUserIdWithCategories(@Param("id") Long id, @Param("userId") Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);
}
