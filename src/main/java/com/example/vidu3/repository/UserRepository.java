package com.example.vidu3.repository;

import com.example.vidu3.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);

    @Query("""
        select u from User u
        where :keyword is null or :keyword = ''
           or lower(u.username) like lower(concat('%', cast(:keyword as string), '%'))
           or lower(u.email) like lower(concat('%', cast(:keyword as string), '%'))
           or lower(u.fullName) like lower(concat('%', cast(:keyword as string), '%'))
        """)
    Page<User> search(@Param("keyword") String keyword, Pageable pageable);

    @Query("select count(p) from Product p where p.user.id = :userId")
    long countProductsByUserId(@Param("userId") Long userId);
}
