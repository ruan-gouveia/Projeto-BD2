package br.edu.ifpb.es.daw.service;

import br.edu.ifpb.es.daw.config.CacheNames;
import br.edu.ifpb.es.daw.dto.FilmeRequestDTO;
import br.edu.ifpb.es.daw.dto.FilmeResponseDTO;
import br.edu.ifpb.es.daw.dto.FilmesPageResponseDTO;
import br.edu.ifpb.es.daw.entities.Administrador;
import br.edu.ifpb.es.daw.entities.Filme;
import br.edu.ifpb.es.daw.entities.Genero;
import br.edu.ifpb.es.daw.exception.ConflitoDeEdicaoException;
import br.edu.ifpb.es.daw.exception.RecursoNaoEncontradoException;
import br.edu.ifpb.es.daw.repository.AdministradorRepository;
import br.edu.ifpb.es.daw.repository.FilmeRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.Objects;

@Service
public class FilmeService {

    private final FilmeRepository filmeRepository;
    private final AdministradorRepository administradorRepository;
    private final GeneroService generoService;

    public FilmeService(FilmeRepository filmeRepository, AdministradorRepository administradorRepository, GeneroService generoService) {
        this.filmeRepository = filmeRepository;
        this.administradorRepository = administradorRepository;
        this.generoService = generoService;
    }

    @Cacheable(
            cacheNames = CacheNames.FILMES_LISTA,
            key = "#pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort",
            sync = true)
    @Transactional(readOnly = true)
    public FilmesPageResponseDTO listarTodos(Pageable pageable) {
        Page<FilmeResponseDTO> page = filmeRepository.findAll(pageable)
                .map(FilmeResponseDTO::new);
        return new FilmesPageResponseDTO(
                page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Cacheable(cacheNames = CacheNames.FILMES, key = "#id", sync = true)
    @Transactional(readOnly = true)
    public FilmeResponseDTO buscarPorId(Long id) {
        return filmeRepository.findById(id)
                .map(FilmeResponseDTO::new)
                .orElse(FilmeResponseDTO.AUSENTE);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.FILMES, key = "#id"),
            @CacheEvict(cacheNames = CacheNames.FILMES_LISTA, allEntries = true)
    })
    @Transactional
    public FilmeResponseDTO atualizar(Long id, FilmeRequestDTO dto) {
        Filme filme = filmeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filme não encontrado"));

        if (dto.versao() == null) {
            throw new IllegalArgumentException("O campo 'versao' é obrigatório na atualização");
        }
        if (!Objects.equals(filme.getVersao(), dto.versao())) {
            throw new ConflitoDeEdicaoException(
                    "Conflito de edição: outro administrador já atualizou este conteúdo. "
                            + "Recarregue os dados e tente novamente.");
        }

        filme.setTitulo(dto.titulo());
        filme.setDescricao(dto.descricao());
        filme.setUrlFilme(dto.urlFilme());
        filme.setDuracao(dto.duracaoMinutos());

        if (dto.generosIds() != null && !dto.generosIds().isEmpty()) {
            filme.setGeneros(generoService.buscarEntidadesPorIds(dto.generosIds()));
        }

        Filme salvo = filmeRepository.saveAndFlush(filme);
        return new FilmeResponseDTO(salvo);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.FILMES_LISTA, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.FILMES, key = "#result.idConteudo()")
    })
    @Transactional
    public FilmeResponseDTO salvar(FilmeRequestDTO dto) {

        Administrador adm = administradorRepository.findById(dto.idAdministrador())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Administrador não encontrado!"));

        Filme filme = new Filme();
        filme.setTitulo(dto.titulo());
        filme.setDescricao(dto.descricao());
        filme.setTipo("FILME");
        filme.setUrlFilme(dto.urlFilme());
        filme.setDuracao(dto.duracaoMinutos());
        filme.setAdministrador(adm);

        if (dto.generosIds() != null && !dto.generosIds().isEmpty()) {
            List<Genero> generos = generoService.buscarEntidadesPorIds(dto.generosIds());
            filme.setGeneros(generos);
        }

        Filme filmeSalvo = filmeRepository.save(filme);
        return new FilmeResponseDTO(filmeSalvo);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.FILMES, key = "#id"),
            @CacheEvict(cacheNames = CacheNames.FILMES_LISTA, allEntries = true)
    })
    @Transactional
    public void deletar(Long id) {
        Filme filme = filmeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Filme não encontrado para deleção."));
        filmeRepository.delete(filme);
    }
}