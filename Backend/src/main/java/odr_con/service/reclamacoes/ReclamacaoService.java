package odr_con.service.reclamacoes;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import odr_con.dto.reclamacoes.AtualizarReclamacaoRequest;
import odr_con.dto.reclamacoes.AtendimentoReclamacaoRequest;
import odr_con.dto.reclamacoes.CadastroReclamacaoRequest;
import odr_con.dto.reclamacoes.CadastroReclamacaoResponse;
import odr_con.dto.reclamacoes.ReclamacaoResponse;
import odr_con.entity.reclamacoes.Reclamacao;
import odr_con.exception.reclamacoes.ReclamacaoNaoEncontradaException;
import odr_con.exception.reclamacoes.TokenAcessoNaoEncontradoException;
import odr_con.exception.reclamacoes.UsuarioDaReclamacaoNaoEncontradoException;
import odr_con.repository.reclamacoes.ReclamacaoRepository;
import odr_con.repository.usuario.UsuarioRepository;

@Service
public class ReclamacaoService {
	private static final Set<String> STATUS_PERMITIDOS = Set.of("REGISTRADA", "PENDENTE", "EM_ANALISE",
			"AGUARDANDO_CLIENTE", "CONCLUIDA", "CANCELADA");
	private final ReclamacaoRepository reclamacaoRepository;
	private final UsuarioRepository usuarioRepository;
	private final TokenAcessoService tokenAcessoService;

	public ReclamacaoService(ReclamacaoRepository reclamacaoRepository, UsuarioRepository usuarioRepository,
			TokenAcessoService tokenAcessoService) {
		this.reclamacaoRepository = reclamacaoRepository;
		this.usuarioRepository = usuarioRepository;
		this.tokenAcessoService = tokenAcessoService;
	}

	@Transactional
	public CadastroReclamacaoResponse cadastrar(CadastroReclamacaoRequest request, Long usuarioAutenticadoId) {
		validarUsuario(usuarioAutenticadoId);
		if (request.usuarioId() != null && !request.usuarioId().equals(usuarioAutenticadoId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O usuário do token não corresponde ao relato");
		}
		Reclamacao reclamacao = Reclamacao.builder()
				.usuarioId(usuarioAutenticadoId)
				.tipoRegistro(request.tipoRegistro().trim())
				.textoOriginal(request.textoOriginal())
				.status("PENDENTE")
				.build();
		Reclamacao salva = reclamacaoRepository.save(reclamacao);
		String tokenAcesso = tokenAcessoService.criar(salva.getId());
		salva.setTokenAcesso(tokenAcesso);
		reclamacaoRepository.save(salva);
		return CadastroReclamacaoResponse.from(salva, tokenAcesso);
	}

	@Transactional(readOnly = true)
	public ReclamacaoResponse buscarPorToken(String token) {
		Long reclamacaoId;
		try {
			reclamacaoId = tokenAcessoService.obterReclamacaoIdAtiva(token);
		} catch (ResponseStatusException ex) {
			throw new TokenAcessoNaoEncontradoException();
		}
		Reclamacao reclamacao = obterPorId(reclamacaoId);
		return ReclamacaoResponse.from(reclamacao);
	}

	@Transactional(readOnly = true)
	public List<ReclamacaoResponse> listar() {
		return reclamacaoRepository.findAll().stream().map(ReclamacaoResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public ReclamacaoResponse buscarPorId(Long id) {
		return ReclamacaoResponse.from(obterPorId(id));
	}

	@Transactional
	public ReclamacaoResponse atualizar(Long id, AtualizarReclamacaoRequest request) {
		validarUsuario(request.usuarioId());
		Reclamacao reclamacao = obterPorId(id);
		reclamacao.setUsuarioId(request.usuarioId());
		reclamacao.setTipoRegistro(request.tipoRegistro().trim());
		reclamacao.setTextoOriginal(request.textoOriginal());
		reclamacao.setStatus(normalizarStatus(request.status()));
		return ReclamacaoResponse.from(reclamacaoRepository.save(reclamacao));
	}

	@Transactional
	public ReclamacaoResponse atualizarAtendimento(Long id, AtendimentoReclamacaoRequest request) {
		Reclamacao reclamacao = obterPorId(id);
		String status = normalizarStatus(request.status());
		String solucao = request.solucaoColaborador() == null ? null : request.solucaoColaborador().trim();
		if ("CONCLUIDA".equals(status) && (solucao == null || solucao.isBlank())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Informe a solução do colaborador antes de concluir a reclamação");
		}
		reclamacao.setStatus(status);
		reclamacao.setSolucaoColaborador(solucao == null || solucao.isBlank() ? null : solucao);
		return ReclamacaoResponse.from(reclamacaoRepository.save(reclamacao));
	}

	@Transactional
	public void excluir(Long id) {
		Reclamacao reclamacao = obterPorId(id);
		reclamacaoRepository.delete(reclamacao);
	}

	private Reclamacao obterPorId(Long id) {
		return reclamacaoRepository.findById(id).orElseThrow(() -> new ReclamacaoNaoEncontradaException(id));
	}

	private void validarUsuario(Long usuarioId) {
		if (usuarioId != null && !usuarioRepository.existsById(usuarioId)) {
			throw new UsuarioDaReclamacaoNaoEncontradoException(usuarioId);
		}
	}

	private String normalizarStatus(String status) {
		String normalizado = status.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
		if (!STATUS_PERMITIDOS.contains(normalizado)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Status inválido. Use REGISTRADA, PENDENTE, EM_ANALISE, AGUARDANDO_CLIENTE, CONCLUIDA ou CANCELADA");
		}
		return normalizado;
	}
}
