package odr_con.controller.reclamacoes;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import odr_con.dto.reclamacoes.AtualizarReclamacaoRequest;
import odr_con.dto.reclamacoes.AtendimentoReclamacaoRequest;
import odr_con.dto.reclamacoes.CadastroReclamacaoRequest;
import odr_con.dto.reclamacoes.CadastroReclamacaoResponse;
import odr_con.dto.reclamacoes.ReclamacaoResponse;
import odr_con.service.reclamacoes.ReclamacaoService;

@RestController
@RequestMapping("/api/reclamacoes")
public class ReclamacaoController {
	private final ReclamacaoService reclamacaoService;

	public ReclamacaoController(ReclamacaoService reclamacaoService) {
		this.reclamacaoService = reclamacaoService;
	}

	@PostMapping
	public ResponseEntity<CadastroReclamacaoResponse> cadastrar(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CadastroReclamacaoRequest request) {
		Object uid = jwt.getClaim("uid");
		if (!(uid instanceof Number id)) {
			throw new org.springframework.web.server.ResponseStatusException(
					HttpStatus.UNAUTHORIZED, "Token sem identificador de usuário");
		}
		return ResponseEntity.status(HttpStatus.CREATED).body(reclamacaoService.cadastrar(request, id.longValue()));
	}

	@GetMapping("/acompanhar/{token}")
	public ReclamacaoResponse buscarPorToken(@PathVariable String token) {
		return reclamacaoService.buscarPorToken(token);
	}

	@GetMapping
	public List<ReclamacaoResponse> listar() {
		return reclamacaoService.listar();
	}

	@GetMapping("/{id}")
	public ReclamacaoResponse buscarPorId(@PathVariable Long id) {
		return reclamacaoService.buscarPorId(id);
	}

	@PutMapping("/{id}")
	public ReclamacaoResponse atualizar(@PathVariable Long id,
			@Valid @RequestBody AtualizarReclamacaoRequest request) {
		return reclamacaoService.atualizar(id, request);
	}

	@PutMapping("/{id}/atendimento")
	public ReclamacaoResponse atualizarAtendimento(@PathVariable Long id,
			@Valid @RequestBody AtendimentoReclamacaoRequest request) {
		return reclamacaoService.atualizarAtendimento(id, request);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> excluir(@PathVariable Long id) {
		reclamacaoService.excluir(id);
		return ResponseEntity.noContent().build();
	}
}
