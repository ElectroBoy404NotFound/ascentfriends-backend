package me.nikunjdoke.nidofy.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.DrawingVisibility;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.repositories.DrawingRepository;
import me.nikunjdoke.nidofy.repositories.StoredFileRepository;

/** Decides whether the current user may download a stored file. */
@Service
public class FileService {
	private final StoredFileRepository files;
	private final DrawingRepository drawings;
	private final CurrentUser currentUser;

	public FileService(StoredFileRepository files, DrawingRepository drawings, CurrentUser currentUser) {
		this.files = files;
		this.drawings = drawings;
		this.currentUser = currentUser;
	}

	/** Any logged-in user may fetch any file, except previews of other people's private drawings. */
	@Transactional(readOnly = true)
	public StoredFile getForDownload(Long id) {
		currentUser.get();
		StoredFile f = files.findById(id).orElseThrow(() -> new NotFoundException("No file with id %d exists!".formatted(id)));
		if (f.isPending() && !currentUser.isOwnerOrAdmin(f.getUploadedBy()))
			throw new NotFoundException("No file with id %d exists!".formatted(id));
		drawings.findByPreviewFileId(id).ifPresent(d -> {
			if (d.getVisibility() == DrawingVisibility.PRIVATE && !currentUser.isOwnerOrAdmin(d.getOwner()))
				throw new NotFoundException("No file with id %d exists!".formatted(id));
		});
		return f;
	}
}
