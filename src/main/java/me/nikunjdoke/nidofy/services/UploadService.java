package me.nikunjdoke.nidofy.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.StoredFileRepository;
import me.nikunjdoke.nidofy.responses.FileResponse;

/** Files uploaded ahead of the form submit. */
@Service
public class UploadService {
	private static final int MAX_PENDING_PER_USER = 300;

	private final StoredFileRepository files;
	private final FileStorageService storage;
	private final CurrentUser currentUser;

	public UploadService(StoredFileRepository files, FileStorageService storage, CurrentUser currentUser) {
		this.files = files;
		this.storage = storage;
		this.currentUser = currentUser;
	}

	@Transactional
	public FileResponse upload(MultipartFile file, boolean material) {
		User me = currentUser.getManaged();
		if (files.countByUploadedByIdAndPendingTrue(me.getId()) >= MAX_PENDING_PER_USER)
			throw new InvalidRequestException("Too many unsaved uploads. Save or remove some first!");
		StoredFile f = material ? storage.storeAny(file, FileStorageService.Category.MATERIAL, me)
				: storage.storeImage(file, FileStorageService.Category.TESTPAPER, me);
		f.setPending(true);
		return FileResponse.of(f);
	}

	@Transactional
	public void discard(Long id) {
		User me = currentUser.getManaged();
		StoredFile f = files.findById(id)
				.filter(x -> x.isPending() && x.getUploadedBy() != null && x.getUploadedBy().getId() == me.getId())
				.orElseThrow(() -> new NotFoundException("No unsaved upload with id %d exists!".formatted(id)));
		String path = f.getStoragePath();
		if (files.deletePending(id) == 1)
			storage.deleteFilesAfterCommit(List.of(path));
	}

	/** Removes uploads that were never saved (closed tab, lost connection...). Runs hourly. */
	@Scheduled(fixedDelay = 60 * 60 * 1000, initialDelay = 60 * 1000)
	@Transactional
	public void purgeAbandoned() {
		List<String> paths = new ArrayList<>();
		for (StoredFile f : files.findByPendingTrueAndCreatedAtBefore(LocalDateTime.now().minusHours(24))) {
			if (files.deletePending(f.getId()) == 1)
				paths.add(f.getStoragePath());
		}
		storage.deleteFilesAfterCommit(paths);
	}
}
