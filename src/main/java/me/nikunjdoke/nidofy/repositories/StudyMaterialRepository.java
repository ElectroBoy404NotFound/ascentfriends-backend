package me.nikunjdoke.nidofy.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.StudyMaterial;

@Repository
public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long>, JpaSpecificationExecutor<StudyMaterial> {
	/** Materials filed under the chapter, as primary or extra. */
	@Query("select distinct m from StudyMaterial m left join m.extraChapters c where m.chapter.id = :chapterId or c.id = :chapterId")
	List<StudyMaterial> findByChapterId(@Param("chapterId") Long chapterId);

	@Query("select count(distinct m) from StudyMaterial m left join m.extraChapters c where m.chapter.id = :chapterId or c.id = :chapterId")
	long countByChapterId(@Param("chapterId") Long chapterId);
}
