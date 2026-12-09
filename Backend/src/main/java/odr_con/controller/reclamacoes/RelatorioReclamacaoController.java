package odr_con.controller.reclamacoes;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import odr_con.service.reclamacoes.RelatorioReclamacaoService;

@RestController
@RequestMapping("/api")
public class RelatorioReclamacaoController {
	private final RelatorioReclamacaoService service;
	public RelatorioReclamacaoController(RelatorioReclamacaoService service) { this.service = service; }

	@GetMapping("/reclamacoes/acompanhar/{token}/relatorio")
	public ResponseEntity<byte[]> porToken(@PathVariable String token) { return pdf(service.porToken(token), "relatorio-atendimento.pdf"); }

	@GetMapping("/reports/{protocolo}/relatorio")
	public ResponseEntity<byte[]> porProtocolo(@PathVariable String protocolo, @AuthenticationPrincipal Jwt jwt) {
		Object uid = jwt.getClaim("uid");
		if (!(uid instanceof Number id)) throw new org.springframework.web.server.ResponseStatusException(
				org.springframework.http.HttpStatus.UNAUTHORIZED);
		return pdf(service.porProtocolo(protocolo, id.longValue()), "relatorio-" + protocolo + ".pdf");
	}

	private ResponseEntity<byte[]> pdf(byte[] bytes, String filename) {
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
				.body(bytes);
	}
}
