package br.edu.ifpb.es.daw.dto;

import java.util.List;

public record FilmesPageResponseDTO(
        List<FilmeResponseDTO> content,
        int number,
        int size,
        long totalElements,
        int totalPages
) {}
