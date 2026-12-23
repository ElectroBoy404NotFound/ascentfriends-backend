package me.nikunjdoke.nidofy.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import me.nikunjdoke.nidofy.models.Message;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
	@Override
	@EntityGraph(attributePaths = "author")
	Page<Message> findAll(Pageable pageable);
}
