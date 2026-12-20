package me.nikunjdoke.nidofy.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.StoredFile;

@Repository
public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {
}
