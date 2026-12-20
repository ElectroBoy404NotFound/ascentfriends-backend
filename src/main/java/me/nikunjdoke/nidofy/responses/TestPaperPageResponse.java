package me.nikunjdoke.nidofy.responses;

import me.nikunjdoke.nidofy.models.PageKind;
import me.nikunjdoke.nidofy.models.TestPaperPage;

public record TestPaperPageResponse(Long id, PageKind kind, int pageNumber, FileResponse file) {
	public static TestPaperPageResponse of(TestPaperPage p) {
		return new TestPaperPageResponse(p.getId(), p.getKind(), p.getPageNumber(), FileResponse.of(p.getFile()));
	}
}
