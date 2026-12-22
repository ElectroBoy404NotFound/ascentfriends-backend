package me.nikunjdoke.nidofy.repositories;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.StoredFile;

@Repository
public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {

	long countByUploadedByIdAndPendingTrue(Long userId);

	List<StoredFile> findByPendingTrueAndCreatedAtBefore(LocalDateTime cutoff);

	/** Atomic, so one upload can't be attached twice. Returns 1 on success, 0 otherwise. */
	@Modifying
	@Query("update StoredFile f set f.pending = false where f.id = :id and f.pending = true and f.uploadedBy.id = :userId")
	int claim(@Param("id") Long id, @Param("userId") Long userId);

	/** Deletes the row only if nothing has claimed it in the meantime. */
	@Modifying
	@Query("delete from StoredFile f where f.id = :id and f.pending = true")
	int deletePending(@Param("id") Long id);
}
