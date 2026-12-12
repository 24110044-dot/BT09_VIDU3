package com.example.vidu3.repository;

import com.example.vidu3.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @EntityGraph(attributePaths = "user")
    @Query("""
        select p from Product p
        where (:includeHidden = true or p.hidden = false)
          and (:keyword is null or :keyword = ''
           or lower(p.name) like lower(concat('%', cast(:keyword as string), '%'))
           or lower(p.description) like lower(concat('%', cast(:keyword as string), '%')))
        """)
    Page<Product> search(@Param("keyword") String keyword, @Param("includeHidden") boolean includeHidden,
                         Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Optional<Product> findWithUserById(Long id);

    List<Product> findByUserId(Long userId);
    long countByUserId(Long userId);
    long countByHiddenFalse();
}
