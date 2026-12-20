package me.nikunjdoke.nidofy.services;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import me.nikunjdoke.nidofy.exceptions.InvalidRequestException;
import me.nikunjdoke.nidofy.exceptions.NotFoundException;
import me.nikunjdoke.nidofy.models.StoredFile;
import me.nikunjdoke.nidofy.models.User;
import me.nikunjdoke.nidofy.repositories.StoredFileRepository;

/**
 * Stores uploads on disk under ${uploads.targetdirectory}. File names on disk are random UUIDs, the extension must be on a
 * whitelist, and the real content (magic bytes) must match that extension - the client supplied Content-Type is ignored.
 */
@Service
public class FileStorageService {
	private static final Logger LOGGER = LoggerFactory.getLogger(FileStorageService.class);

	public static final long MAX_IMAGE_BYTES = 15L * 1024 * 1024;
	public static final long MAX_DOCUMENT_BYTES = 25L * 1024 * 1024;
	public static final long MAX_PREVIEW_BYTES = 5L * 1024 * 1024;
	public static final int MAX_FILES_PER_REQUEST = 20;

	public enum Category {
		MATERIAL("materials"), TESTPAPER("testpapers"), DRAWING("drawings");

		final String dir;

		Category(String dir) {
			this.dir = dir;
		}
	}

	private enum Sniff {
		JPEG, PNG, WEBP, GIF, PDF, ZIP, OLE, TEXT
	}

	private record Allowed(String contentType, Sniff sniff, boolean image) {
	}

	private static final String OOXML = "application/vnd.openxmlformats-officedocument.";
	private static final Map<String, Allowed> ALLOWED = Map.ofEntries(
			Map.entry("jpg", new Allowed("image/jpeg", Sniff.JPEG, true)),
			Map.entry("jpeg", new Allowed("image/jpeg", Sniff.JPEG, true)),
			Map.entry("png", new Allowed("image/png", Sniff.PNG, true)),
			Map.entry("webp", new Allowed("image/webp", Sniff.WEBP, true)),
			Map.entry("gif", new Allowed("image/gif", Sniff.GIF, true)),
			Map.entry("pdf", new Allowed("application/pdf", Sniff.PDF, false)),
			Map.entry("txt", new Allowed("text/plain", Sniff.TEXT, false)),
			Map.entry("md", new Allowed("text/plain", Sniff.TEXT, false)),
			Map.entry("csv", new Allowed("text/csv", Sniff.TEXT, false)),
			Map.entry("doc", new Allowed("application/msword", Sniff.OLE, false)),
			Map.entry("docx", new Allowed(OOXML + "wordprocessingml.document", Sniff.ZIP, false)),
			Map.entry("ppt", new Allowed("application/vnd.ms-powerpoint", Sniff.OLE, false)),
			Map.entry("pptx", new Allowed(OOXML + "presentationml.presentation", Sniff.ZIP, false)),
			Map.entry("xls", new Allowed("application/vnd.ms-excel", Sniff.OLE, false)),
			Map.entry("xlsx", new Allowed(OOXML + "spreadsheetml.sheet", Sniff.ZIP, false)));

	private final Path root;
	private final StoredFileRepository repo;

	public FileStorageService(@Value("${uploads.targetdirectory:./uploads/}") String dir, StoredFileRepository repo) {
		this.repo = repo;
		this.root = Paths.get(dir).toAbsolutePath().normalize();
		try {
			Files.createDirectories(root);
		} catch (IOException e) {
			throw new IllegalStateException("Cannot create uploads directory " + root, e);
		}
		LOGGER.info("Uploads directory: {}", root);
	}

	// ------------------------------------------------------------------ storing

	/** Stores any allowed document or image (used for study materials). */
	public StoredFile storeAny(MultipartFile file, Category category, User uploader) {
		return store(file, category, false, file.getSize() > 0 && isImageName(file.getOriginalFilename()) ? MAX_IMAGE_BYTES : MAX_DOCUMENT_BYTES, uploader);
	}

	/** Stores an image only (used for test paper pages). */
	public StoredFile storeImage(MultipartFile file, Category category, User uploader) {
		return store(file, category, true, MAX_IMAGE_BYTES, uploader);
	}

	/** Stores raw bytes (used for drawing previews). */
	public StoredFile storeBytes(byte[] data, String originalName, Category category, long maxBytes, User uploader) {
		return storeStream(new ByteArrayInputStream(data), originalName, data.length, category, true, maxBytes, uploader);
	}

	private StoredFile store(MultipartFile file, Category category, boolean imagesOnly, long maxBytes, User uploader) {
		if (file == null || file.isEmpty())
			throw new InvalidRequestException("Uploaded file is empty!");
		try (InputStream in = file.getInputStream()) {
			return storeStream(in, file.getOriginalFilename(), file.getSize(), category, imagesOnly, maxBytes, uploader);
		} catch (IOException e) {
			throw new IllegalStateException("Could not read the uploaded file", e);
		}
	}

	private StoredFile storeStream(InputStream in, String rawName, long declaredSize, Category category, boolean imagesOnly, long maxBytes,
			User uploader) {
		String originalName = sanitizeName(rawName);
		String ext = extensionOf(originalName);
		Allowed allowed = ALLOWED.get(ext);
		if (allowed == null)
			throw new InvalidRequestException("Files of type '." + ext + "' are not allowed!");
		if (imagesOnly && !allowed.image())
			throw new InvalidRequestException("Only image files (jpg, png, webp, gif) are allowed here!");
		if (declaredSize > maxBytes)
			throw new InvalidRequestException("'%s' is too large (max %d MB)!".formatted(originalName, maxBytes / (1024 * 1024)));

		String relative = category.dir + "/" + UUID.randomUUID() + "." + ext;
		Path target = resolve(relative);
		try {
			Files.createDirectories(target.getParent());
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			try (InputStream digesting = new DigestInputStream(in, md)) {
				Files.copy(digesting, target);
			}
			long size = Files.size(target);
			if (size == 0 || size > maxBytes || !contentMatches(target, allowed.sniff())) {
				Files.deleteIfExists(target);
				if (size > maxBytes)
					throw new InvalidRequestException("'%s' is too large (max %d MB)!".formatted(originalName, maxBytes / (1024 * 1024)));
				throw new InvalidRequestException("'%s' is empty or its content doesn't match its file type!".formatted(originalName));
			}

			// if the surrounding DB transaction fails, don't leave the file lying around
			if (TransactionSynchronizationManager.isSynchronizationActive()) {
				TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
					@Override
					public void afterCompletion(int status) {
						if (status != STATUS_COMMITTED)
							deleteQuietly(relative);
					}
				});
			}

			StoredFile sf = new StoredFile();
			sf.setOriginalName(originalName);
			sf.setStoragePath(relative);
			sf.setContentType(allowed.contentType());
			sf.setSizeBytes(size);
			sf.setSha256(HexFormat.of().formatHex(md.digest()));
			sf.setUploadedBy(uploader);
			return repo.save(sf);
		} catch (IOException e) {
			deleteQuietly(relative);
			throw new IllegalStateException("Could not store the uploaded file", e);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	// ------------------------------------------------------------------ reading / deleting

	public Resource load(StoredFile f) {
		Path p = resolve(f.getStoragePath());
		if (!Files.isReadable(p))
			throw new NotFoundException("The file is missing from storage!");
		return new FileSystemResource(p);
	}

	/** Deletes the given files from disk once the current transaction commits (or right away if there is none). */
	public void deleteFilesAfterCommit(Collection<String> relativePaths) {
		if (relativePaths == null || relativePaths.isEmpty())
			return;
		var copy = java.util.List.copyOf(relativePaths);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					copy.forEach(FileStorageService.this::deleteQuietly);
				}
			});
		} else {
			copy.forEach(this::deleteQuietly);
		}
	}

	private void deleteQuietly(String relative) {
		try {
			Files.deleteIfExists(resolve(relative));
		} catch (Exception e) {
			LOGGER.warn("Could not delete stored file {}: {}", relative, e.getMessage());
		}
	}

	// ------------------------------------------------------------------ helpers

	private Path resolve(String relative) {
		Path p = root.resolve(relative).normalize();
		if (!p.startsWith(root))
			throw new InvalidRequestException("Invalid file path!");
		return p;
	}

	public static boolean isInline(String contentType) {
		return contentType.startsWith("image/") || contentType.equals("application/pdf") || contentType.equals("text/plain");
	}

	private static boolean isImageName(String name) {
		Allowed a = ALLOWED.get(extensionOf(sanitizeName(name)));
		return a != null && a.image();
	}

	private static String sanitizeName(String raw) {
		String n = raw == null ? "file" : raw;
		int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
		if (slash >= 0)
			n = n.substring(slash + 1);
		n = n.replaceAll("[\\p{Cntrl}]", "").trim();
		if (n.isEmpty())
			n = "file";
		return n.length() > 200 ? n.substring(n.length() - 200) : n;
	}

	private static String extensionOf(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	private static boolean contentMatches(Path p, Sniff sniff) throws IOException {
		byte[] h = new byte[12];
		int n;
		try (InputStream in = Files.newInputStream(p)) {
			n = in.readNBytes(h, 0, h.length);
		}
		return switch (sniff) {
		case JPEG -> n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
		case PNG -> n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G' && h[4] == 0x0D && h[5] == 0x0A
				&& h[6] == 0x1A && h[7] == 0x0A;
		case WEBP -> n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F' && h[8] == 'W' && h[9] == 'E' && h[10] == 'B'
				&& h[11] == 'P';
		case GIF -> n >= 4 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
		case PDF -> n >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
		case ZIP -> n >= 4 && h[0] == 'P' && h[1] == 'K' && h[2] == 3 && h[3] == 4;
		case OLE -> n >= 4 && (h[0] & 0xFF) == 0xD0 && (h[1] & 0xFF) == 0xCF && (h[2] & 0xFF) == 0x11 && (h[3] & 0xFF) == 0xE0;
		case TEXT -> isText(p);
		};
	}

	private static boolean isText(Path p) throws IOException {
		byte[] buf = new byte[8192];
		int n;
		try (InputStream in = Files.newInputStream(p)) {
			n = in.readNBytes(buf, 0, buf.length);
		}
		for (int i = 0; i < n; i++)
			if (buf[i] == 0)
				return false;
		return true;
	}
}
