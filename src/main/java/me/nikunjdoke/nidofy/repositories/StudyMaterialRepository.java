package me.nikunjdoke.nidofy.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.StudyMaterial;

@Repository
public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long>, JpaSpecificationExecutor<StudyMaterial> {
	List<StudyMaterial> findByChapterId(Long chapterId);

	long countByChapterId(Long chapterId);
}
