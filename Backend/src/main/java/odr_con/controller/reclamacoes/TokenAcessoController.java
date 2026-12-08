package odr_con.controller.reclamacoes;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import odr_con.dto.reclamacoes.TokenAcessoResponse;
import odr_con.service.reclamacoes.TokenAcessoService;

@RestController
@RequestMapping("/api/tokens-acesso")
public class TokenAcessoController {
	private final TokenAcessoService service;

	public TokenAcessoController(TokenAcessoService service) {
		this.service = service;
	}

	@GetMapping
	public List<TokenAcessoResponse> listar() {
		return service.listar();
	}

	@GetMapping("/{id}")
	public TokenAcessoResponse buscar(@PathVariable Long id) {
		return service.buscar(id);
	}

	@GetMapping("/reclamacao/{reclamacaoId}")
	public TokenAcessoResponse buscarPorReclamacao(@PathVariable Long reclamacaoId) {
		return service.buscarPorReclamacao(reclamacaoId);
	}

	@PatchMapping("/{id}/revogar")
	public TokenAcessoResponse revogar(@PathVariable Long id) {
		return service.revogar(id);
	}
}
