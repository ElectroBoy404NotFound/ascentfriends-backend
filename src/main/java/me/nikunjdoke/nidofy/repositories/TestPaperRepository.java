package me.nikunjdoke.nidofy.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.TestPaper;

@Repository
public interface TestPaperRepository extends JpaRepository<TestPaper, Long>, JpaSpecificationExecutor<TestPaper> {
	/** Papers that cover the subject, as primary or extra. */
	@Query("select distinct p from TestPaper p left join p.extraSubjects s where p.subject.id = :subjectId or s.id = :subjectId")
	List<TestPaper> findBySubjectId(@Param("subjectId") Long subjectId);

	List<TestPaper> findByChaptersId(Long chapterId);

	@Query("select count(distinct p) from TestPaper p left join p.extraSubjects s where p.subject.id = :subjectId or s.id = :subjectId")
	long countBySubjectId(@Param("subjectId") Long subjectId);
}
