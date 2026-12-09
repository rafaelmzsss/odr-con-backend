package odr_con.controller.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.validation.Valid;
import odr_con.dto.auth.AuthResponse;
import odr_con.dto.auth.CadastroAuthRequest;
import odr_con.dto.auth.EsqueciSenhaRequest;
import odr_con.dto.auth.LoginAuthRequest;
import odr_con.service.auth.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
	private final AuthService authService;
	@Value("${app.auth.cookie-secure:true}") private boolean cookieSecure;
	@Value("${app.auth.cookie-same-site:None}") private String cookieSameSite;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	public ResponseEntity<AuthResponse> cadastrar(@Valid @RequestBody CadastroAuthRequest request) {
		return autenticar(authService.cadastrar(request), HttpStatus.CREATED);
	}

	@PostMapping("/login")
	public ResponseEntity<AuthResponse> entrar(@Valid @RequestBody LoginAuthRequest request) {
		return autenticar(authService.entrar(request), HttpStatus.OK);
	}

	@GetMapping("/csrf")
	public java.util.Map<String, String> csrf(CsrfToken token) {
		return java.util.Map.of("token", token.getToken());
	}

	@GetMapping("/session")
	public AuthResponse.UsuarioAuth sessao(@AuthenticationPrincipal Jwt jwt) {
		return new AuthResponse.UsuarioAuth(jwt.getClaimAsString("role"),
				jwt.getClaimAsString("fullName"), jwt.getSubject());
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> sair() {
		ResponseCookie cookie = ResponseCookie.from("ODR_SESSION", "").httpOnly(true).secure(cookieSecure)
				.sameSite(cookieSameSite).path("/api").maxAge(0).build();
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
	}

	private ResponseEntity<AuthResponse> autenticar(AuthResponse response, HttpStatus status) {
		ResponseCookie cookie = ResponseCookie.from("ODR_SESSION", response.accessToken()).httpOnly(true)
				.secure(cookieSecure).sameSite(cookieSameSite).path("/api")
				.maxAge(java.time.Duration.ofSeconds(authService.tokenTtlSeconds())).build();
		return ResponseEntity.status(status).header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response);
	}

	@PostMapping("/password/forgot")
	public ResponseEntity<RecuperacaoResposta> solicitarRecuperacao(
			@Valid @RequestBody EsqueciSenhaRequest request) {
		// Resposta constante para não confirmar se o e-mail está cadastrado.
		return ResponseEntity.accepted().body(new RecuperacaoResposta("not_configured",
				"A recuperação de senha ainda não está configurada. Nenhum e-mail foi enviado."));
	}

	public record RecuperacaoResposta(String status, String message) {
	}
}
