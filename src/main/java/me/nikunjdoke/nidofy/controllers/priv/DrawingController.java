package me.nikunjdoke.nidofy.controllers.priv;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import me.nikunjdoke.nidofy.dtos.DrawingRequest;
import me.nikunjdoke.nidofy.responses.DrawingResponse;
import me.nikunjdoke.nidofy.responses.OkResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;
import me.nikunjdoke.nidofy.services.DrawingService;

@RestController
@RequestMapping("/drawings")
public class DrawingController {
	private final DrawingService drawings;

	public DrawingController(DrawingService drawings) {
		this.drawings = drawings;
	}

	/** scope = MINE | SHARED | ALL (default ALL = mine + everything shared) */
	@GetMapping
	public PagedResponse<DrawingResponse> list(@RequestParam(defaultValue = "ALL") DrawingService.Scope scope,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return drawings.list(scope, page, size);
	}

	@GetMapping("/{id}")
	public DrawingResponse get(@PathVariable Long id) {
		return drawings.get(id);
	}

	@PostMapping
	public ResponseEntity<DrawingResponse> create(@Valid @RequestBody DrawingRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(drawings.create(request));
	}

	@PutMapping("/{id}")
	public DrawingResponse update(@PathVariable Long id, @Valid @RequestBody DrawingRequest request) {
		return drawings.update(id, request);
	}

	@DeleteMapping("/{id}")
	public OkResponse delete(@PathVariable Long id) {
		drawings.delete(id);
		return new OkResponse("Drawing deleted");
	}
}
