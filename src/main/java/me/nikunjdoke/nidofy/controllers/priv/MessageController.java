package me.nikunjdoke.nidofy.controllers.priv;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import me.nikunjdoke.nidofy.dtos.MessageRequest;
import me.nikunjdoke.nidofy.responses.MessageResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.services.MessageService;

@RestController
@RequestMapping("/messages")
public class MessageController {
	private final MessageService messages;

	public MessageController(MessageService messages) {
		this.messages = messages;
	}

	@GetMapping
	public PagedResponse<MessageResponse> list(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size) {
		return messages.list(page, size);
	}

	@PostMapping
	public ResponseEntity<MessageResponse> post(@Valid @RequestBody MessageRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(messages.post(request.content()));
	}

	@DeleteMapping("/{id}")
	public OkResponse delete(@PathVariable Long id) {
		messages.delete(id);
		return new OkResponse("Message deleted");
	}
}
