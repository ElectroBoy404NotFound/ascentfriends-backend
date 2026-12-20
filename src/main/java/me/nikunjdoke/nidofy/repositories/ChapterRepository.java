package me.nikunjdoke.nidofy.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.Chapter;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, Long> {
	List<Chapter> findBySubjectIdOrderByChapterNumberAscTitleAsc(Long subjectId);

	long countBySubjectId(Long subjectId);

	boolean existsBySubjectIdAndChapterNumber(Long subjectId, int chapterNumber);

	boolean existsBySubjectIdAndChapterNumberAndIdNot(Long subjectId, int chapterNumber, Long id);

	@Query("select coalesce(max(c.chapterNumber), 0) from Chapter c where c.subject.id = :subjectId")
	int findMaxChapterNumber(@Param("subjectId") Long subjectId);
}
