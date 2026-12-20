package me.nikunjdoke.nidofy.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.Drawing;

@Repository
public interface DrawingRepository extends JpaRepository<Drawing, Long>, JpaSpecificationExecutor<Drawing> {
	Optional<Drawing> findByPreviewFileId(Long fileId);
}
