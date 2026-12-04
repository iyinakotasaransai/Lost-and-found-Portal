package com.campus.lostfound.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.campus.lostfound.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByCollegeEmail(String collegeEmail);

    Optional<User> findByCollegeEmailIgnoreCase(String collegeEmail);

    Optional<User> findByRollNumber(String rollNumber);

    Optional<User> findByRollNumberIgnoreCase(String rollNumber);

    boolean existsByCollegeEmail(String collegeEmail);

    boolean existsByCollegeEmailIgnoreCase(String collegeEmail);

    boolean existsByRollNumber(String rollNumber);

    boolean existsByRollNumberIgnoreCase(String rollNumber);
}
