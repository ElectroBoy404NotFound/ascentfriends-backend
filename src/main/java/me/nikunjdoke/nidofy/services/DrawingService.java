package me.nikunjdoke.nidofy.services;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import me.nikunjdoke.nidofy.dtos.DrawingRequest;
import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.AuditAction;
import me.nikunjdoke.nidofy.models.Drawing;
import me.nikunjdoke.nidofy.models.DrawingVisibility;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.DrawingRepository;
import me.nikunjdoke.nidofy.responses.DrawingResponse;
import me.nikunjdoke.nidofy.responses.PagedResponse;

@Service
public class DrawingService {
	private static final int MAX_CANVAS_CHARS = 5_000_000;

	public enum Scope {
		/** my drawings only */
		MINE,
		/** every SHARED drawing (mine included) */
		SHARED,
		/** everything I'm allowed to see: mine + shared */
		ALL
	}

	private final DrawingRepository drawings;
	private final FileStorageService storage;
	private final CurrentUser currentUser;
	private final AuditService audit;
	private final ObjectMapper objectMapper;

	public DrawingService(DrawingRepository drawings, FileStorageService storage, CurrentUser currentUser, AuditService audit,
			ObjectMapper objectMapper) {
		this.drawings = drawings;
		this.storage = storage;
		this.currentUser = currentUser;
		this.audit = audit;
		this.objectMapper = objectMapper;
	}

	@Transactional(readOnly = true)
	public PagedResponse<DrawingResponse> list(Scope scope, int page, int size) {
		long me = currentUser.get().getId();
		Specification<Drawing> spec = (root, query, cb) -> {
			List<Predicate> ps = new ArrayList<>();
			Join<Drawing, User> owner = root.join("owner", JoinType.LEFT);
			Predicate mine = cb.equal(owner.get("id"), me);
			Predicate shared = cb.equal(root.get("visibility"), DrawingVisibility.SHARED);
			switch (scope) {
			case MINE -> ps.add(mine);
			case SHARED -> ps.add(shared);
			case ALL -> ps.add(cb.or(mine, shared));
			}
			return cb.and(ps.toArray(new Predicate[0]));
		};
		Page<Drawing> result = drawings.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
				Sort.by(Sort.Direction.DESC, "updatedAt", "id")));
		return PagedResponse.of(result.map(d -> DrawingResponse.of(d, false)));
	}

	@Transactional(readOnly = true)
	public DrawingResponse get(Long id) {
		Drawing d = find(id);
		requireCanView(d);
		return DrawingResponse.of(d, true);
	}

	@Transactional
	public DrawingResponse create(DrawingRequest r) {
		validateCanvas(r.canvasData());
		User me = currentUser.getManaged();
		Drawing d = new Drawing();
		d.setOwner(me);
		d.setTitle(r.title().trim());
		d.setCanvasData(r.canvasData());
		d.setWidth(r.width());
		d.setHeight(r.height());
		d.setVisibility(r.visibility() == null ? DrawingVisibility.PRIVATE : r.visibility());
		if (r.previewImage() != null && !r.previewImage().isBlank())
			d.setPreviewFile(storePreview(r.previewImage(), me));
		d = drawings.save(d);
		audit.log(AuditAction.DRAWING_CREATED, "Drawing", d.getId(), "title=%s visibility=%s".formatted(d.getTitle(), d.getVisibility()));
		return DrawingResponse.of(d, true);
	}

	@Transactional
	public DrawingResponse update(Long id, DrawingRequest r) {
		Drawing d = find(id);
		currentUser.requireOwnerOrAdmin(d.getOwner());
		validateCanvas(r.canvasData());
		d.setTitle(r.title().trim());
		d.setCanvasData(r.canvasData());
		d.setWidth(r.width());
		d.setHeight(r.height());
		if (r.visibility() != null)
			d.setVisibility(r.visibility());
		if (r.previewImage() != null && !r.previewImage().isBlank()) {
			StoredFile old = d.getPreviewFile();
			d.setPreviewFile(storePreview(r.previewImage(), currentUser.getManaged()));
			if (old != null)
				storage.deleteFilesAfterCommit(List.of(old.getStoragePath()));
		}
		d = drawings.save(d);
		audit.log(AuditAction.DRAWING_UPDATED, "Drawing", id, "title=%s visibility=%s".formatted(d.getTitle(), d.getVisibility()));
		return DrawingResponse.of(d, true);
	}

	@Transactional
	public void delete(Long id) {
		Drawing d = find(id);
		currentUser.requireOwnerOrAdmin(d.getOwner());
		String title = d.getTitle();
		StoredFile preview = d.getPreviewFile();
		drawings.delete(d);
		if (preview != null)
			storage.deleteFilesAfterCommit(List.of(preview.getStoragePath()));
		audit.log(AuditAction.DRAWING_DELETED, "Drawing", id, "title=" + title);
	}

	/** Private drawings are invisible (404) to everybody but the owner and admins. */
	private void requireCanView(Drawing d) {
		if (d.getVisibility() == DrawingVisibility.PRIVATE && !currentUser.isOwnerOrAdmin(d.getOwner()))
			throw new NotFoundException("No drawing with id %d exists!".formatted(d.getId()));
	}

	private Drawing find(Long id) {
		return drawings.findById(id).orElseThrow(() -> new NotFoundException("No drawing with id %d exists!".formatted(id)));
	}

	private void validateCanvas(String canvasData) {
		if (canvasData.length() > MAX_CANVAS_CHARS)
			throw new InvalidRequestException("The drawing data is too large!");
		try {
			objectMapper.readTree(canvasData);
		} catch (JsonProcessingException e) {
			throw new InvalidRequestException("'canvasData' must be valid JSON!");
		}
	}

	private StoredFile storePreview(String previewImage, User owner) {
		String b64 = previewImage.trim();
		if (b64.startsWith("data:")) {
			int comma = b64.indexOf(',');
			if (comma < 0 || !b64.substring(0, comma).toLowerCase().contains("image/png"))
				throw new InvalidRequestException("'previewImage' must be a PNG!");
			b64 = b64.substring(comma + 1);
		}
		if (b64.length() > FileStorageService.MAX_PREVIEW_BYTES * 4 / 3 + 100)
			throw new InvalidRequestException("The preview image is too large (max 5 MB)!");
		byte[] bytes;
		try {
			bytes = Base64.getMimeDecoder().decode(b64);
		} catch (IllegalArgumentException e) {
			throw new InvalidRequestException("'previewImage' is not valid base64!");
		}
		return storage.storeBytes(bytes, "drawing-preview.png", FileStorageService.Category.DRAWING, FileStorageService.MAX_PREVIEW_BYTES, owner);
	}
}
