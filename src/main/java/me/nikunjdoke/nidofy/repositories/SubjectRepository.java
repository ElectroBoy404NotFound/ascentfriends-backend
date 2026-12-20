package me.nikunjdoke.nidofy.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.Subject;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
	boolean existsByNameIgnoreCase(String name);

	boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
