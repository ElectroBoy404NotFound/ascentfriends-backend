package me.nikunjdoke.nidofy.dtos;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import me.nikunjdoke.nidofy.models.PageKind;

public record TestPaperPagesRequest(@NotNull PageKind kind, @NotEmpty List<Long> fileIds) {
}
