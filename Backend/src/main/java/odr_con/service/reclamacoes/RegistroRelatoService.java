package odr_con.service.reclamacoes;

import java.time.Year;
import java.util.Objects;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import odr_con.dto.reclamacoes.ConfirmarRelatoRequest;
import odr_con.dto.reclamacoes.ConfirmarRelatoResponse;
import odr_con.dto.reclamacoes.ReclamacaoResponse;
import odr_con.entity.priscila.ConversaPriscila;
import odr_con.entity.reclamacoes.Reclamacao;
import odr_con.repository.priscila.ConversaPriscilaRepository;
import odr_con.repository.reclamacoes.ReclamacaoRepository;

@Service
public class RegistroRelatoService {
	private final ConversaPriscilaRepository conversaRepository;
	private final ReclamacaoRepository reclamacaoRepository;

	public RegistroRelatoService(
			ConversaPriscilaRepository conversaRepository,
			ReclamacaoRepository reclamacaoRepository) {
		this.conversaRepository = conversaRepository;
		this.reclamacaoRepository = reclamacaoRepository;
	}

	@Transactional
	public ConfirmarRelatoResponse registrar(Long usuarioId, ConfirmarRelatoRequest request) {
		if (usuarioId == null) throw new IllegalArgumentException("usuarioId é obrigatório nesta rota");
		return registrarParaUsuario(usuarioId, request);
	}

	@Transactional
	public ConfirmarRelatoResponse registrarAnonimo(ConfirmarRelatoRequest request) {
		return registrarParaUsuario(null, request);
	}

	@Transactional(readOnly = true)
	public List<ReclamacaoResponse> listarDoUsuario(Long usuarioId) {
		if (usuarioId == null) throw new IllegalArgumentException("usuarioId é obrigatório nesta rota");
		return reclamacaoRepository.findByUsuarioIdOrderByCriadoEmDesc(usuarioId)
				.stream().map(ReclamacaoResponse::from).toList();
	}

	private ConfirmarRelatoResponse registrarParaUsuario(Long usuarioId, ConfirmarRelatoRequest request) {
		var conversaEncontrada = usuarioId == null
				? conversaRepository.findAnonymousByIdForUpdate(request.conversationId())
				: conversaRepository.findByIdAndUsuarioIdForUpdate(request.conversationId(), usuarioId);
		ConversaPriscila conversa = conversaEncontrada
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversa não encontrada"));
		if (!"ready_for_review".equals(conversa.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"O relato ainda não está pronto para confirmação");
		}

		var resumo = request.summary();
		var existente = reclamacaoRepository.findByConversationId(request.conversationId());
		if (existente.isPresent()) {
			if (!Objects.equals(usuarioId, existente.get().getUsuarioId())) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversa não encontrada");
			}
			Reclamacao reclamacaoExistente = existente.get();
			String codigo = garantirCodigoAcesso(reclamacaoExistente);
			return new ConfirmarRelatoResponse(reclamacaoExistente.getProtocolo(), "registered",
					codigo);
		}

		Reclamacao reclamacao = Reclamacao.builder()
				.usuarioId(usuarioId)
				.tipoRegistro(resumo.category().trim())
				.textoOriginal(resumo.description().trim())
				.empresa(resumo.company().trim())
				.solucaoSolicitada(resumo.requestedSolution().trim())
				.conversationId(conversa.getId())
				.status("REGISTRADA")
				.build();
		Reclamacao salva = reclamacaoRepository.saveAndFlush(reclamacao);
		String codigo = formatarCodigo(salva.getId());
		salva.setProtocolo(codigo);
		salva.setTokenAcesso(codigo);
		reclamacaoRepository.save(salva);
		return new ConfirmarRelatoResponse(codigo, "registered", codigo);
	}

	private String garantirCodigoAcesso(Reclamacao reclamacao) {
		String codigo = reclamacao.getProtocolo();
		if (codigo == null || codigo.isBlank()) {
			codigo = formatarCodigo(reclamacao.getId());
			reclamacao.setProtocolo(codigo);
		}
		if (reclamacao.getTokenAcesso() == null || reclamacao.getTokenAcesso().isBlank()) {
			reclamacao.setTokenAcesso(codigo);
		}
		reclamacaoRepository.save(reclamacao);
		return codigo;
	}

	private String formatarCodigo(Long id) {
		return String.format(java.util.Locale.ROOT, "ODR-%d-%06d", Year.now().getValue(), id);
	}
}
