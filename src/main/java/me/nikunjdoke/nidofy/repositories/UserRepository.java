package me.nikunjdoke.nidofy.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.User;

@Repository
public interface UserRepository extends CrudRepository<User, Long> {
	Optional<User> findByUsername(String username);
	Optional<User> findByEmail(String email);
	Optional<User> findByRollNumber(String rollNumber);
	
	List<User> findAllByEnabled(boolean enabled);
}
