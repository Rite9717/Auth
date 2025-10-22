package com.auth.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.auth.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {
		
	public Optional<User> findByEmail(String email);
	boolean existsByEmail(String email);
}
