package odr_con.service.reclamacoes;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import odr_con.dto.reclamacoes.TokenAcessoResponse;
import odr_con.entity.reclamacoes.TokenAcesso;
import odr_con.repository.reclamacoes.TokenAcessoRepository;

@Service
public class TokenAcessoService {
	private static final SecureRandom RANDOM = new SecureRandom();
	private final TokenAcessoRepository repository;

	public TokenAcessoService(TokenAcessoRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public String criar(Long reclamacaoId) {
		String token;
		do {
			StringBuilder digits = new StringBuilder(16);
			for (int i = 0; i < 16; i++) digits.append(RANDOM.nextInt(10));
			token = digits.toString();
		} while (repository.existsByToken(token));
		TokenAcesso registro = new TokenAcesso();
		registro.setReclamacaoId(reclamacaoId);
		registro.setToken(token);
		repository.save(registro);
		return token;
	}

	@Transactional(readOnly = true)
	public List<TokenAcessoResponse> listar() {
		return repository.findAllByOrderByCriadoEmDesc().stream().map(TokenAcessoResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public TokenAcessoResponse buscar(Long id) {
		return TokenAcessoResponse.from(repository.findById(id).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de acesso não encontrado")));
	}

	@Transactional(readOnly = true)
	public TokenAcessoResponse buscarPorReclamacao(Long reclamacaoId) {
		return TokenAcessoResponse.from(repository.findByReclamacaoIdAndAtivoTrue(reclamacaoId).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de acesso ativo não encontrado")));
	}

	@Transactional
	public TokenAcessoResponse revogar(Long id) {
		TokenAcesso token = repository.findById(id).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de acesso não encontrado"));
		token.setAtivo(false);
		return TokenAcessoResponse.from(repository.save(token));
	}

	@Transactional(readOnly = true)
	public Long obterReclamacaoIdAtiva(String valor) {
		TokenAcesso token = repository.findByTokenAndAtivoTrue(valor).orElseThrow(() ->
				new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de acesso não encontrado"));
		if (token.getExpiracao() != null && token.getExpiracao().isBefore(LocalDateTime.now())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de acesso não encontrado");
		}
		return token.getReclamacaoId();
	}

	@Transactional(readOnly = true)
	public String buscarTokenAtivo(Long reclamacaoId) {
		return repository.findByReclamacaoIdAndAtivoTrue(reclamacaoId).map(TokenAcesso::getToken).orElse(null);
	}
}
