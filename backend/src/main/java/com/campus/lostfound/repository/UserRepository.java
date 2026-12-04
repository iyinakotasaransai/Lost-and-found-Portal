package com.campus.lostfound.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.campus.lostfound.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByCollegeEmail(String collegeEmail);

    Optional<User> findByRollNumber(String rollNumber);

    boolean existsByCollegeEmail(String collegeEmail);

    boolean existsByRollNumber(String rollNumber);
}
