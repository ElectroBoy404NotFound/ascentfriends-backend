package me.nikunjdoke.nidofy.dtos;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;

public record MaterialFilesRequest(@NotEmpty List<Long> fileIds) {
}
