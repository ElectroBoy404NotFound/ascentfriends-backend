package me.nikunjdoke.nidofy.dtos;

import java.util.List;

import me.nikunjdoke.nidofy.models.MaterialCategory;

/** JSON body: metadata plus ids from POST /uploads. List order = file order. */
public record MaterialCreateRequest(String title, String description, String textContent, MaterialCategory category,
		List<Long> fileIds, List<Long> chapterIds) {
}
