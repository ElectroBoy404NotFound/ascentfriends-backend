package me.nikunjdoke.nidofy.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.TestPaper;

@Repository
public interface TestPaperRepository extends JpaRepository<TestPaper, Long>, JpaSpecificationExecutor<TestPaper> {
	List<TestPaper> findBySubjectId(Long subjectId);

	long countBySubjectId(Long subjectId);
}
