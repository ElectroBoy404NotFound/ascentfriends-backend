package me.nikunjdoke.nidofy.services;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.Message;
import me.nikunjdoke.nidofy.repositories.MessageRepository;
import me.nikunjdoke.nidofy.responses.MessageResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;

@Service
public class MessageService {
	private final MessageRepository messages;
	private final CurrentUser currentUser;

	public MessageService(MessageRepository messages, CurrentUser currentUser) {
		this.messages = messages;
		this.currentUser = currentUser;
	}

	/** Newest first, so page 0 is always the latest chatter. */
	@Transactional(readOnly = true)
	public PagedResponse<MessageResponse> list(int page, int size) {
		var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
				Sort.by(Sort.Direction.DESC, "createdAt", "id"));
		return PagedResponse.of(messages.findAll(pageable).map(MessageResponse::of));
	}

	@Transactional
	public MessageResponse post(String content) {
		Message m = new Message();
		m.setContent(content.trim());
		m.setAuthor(currentUser.getManaged());
		return MessageResponse.of(messages.save(m));
	}

	@Transactional
	public void delete(Long id) {
		Message m = messages.findById(id)
				.orElseThrow(() -> new NotFoundException("No message with id %d exists!".formatted(id)));
		currentUser.requireOwnerOrAdmin(m.getAuthor());
		messages.delete(m);
	}
}
