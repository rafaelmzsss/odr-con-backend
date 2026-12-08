package odr_con.service.colaboradores;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import odr_con.dto.auth.AuthResponse;
import odr_con.dto.colaboradores.LoginColaboradorRequest;
import odr_con.repository.colaboradores.ColaboradorRepository;

@Service
public class ColaboradorAuthService {
	private final ColaboradorRepository repository;
	private final JwtEncoder jwtEncoder;
	private final long tokenTtlSeconds;

	public ColaboradorAuthService(ColaboradorRepository repository, JwtEncoder jwtEncoder,
			@Value("${app.jwt.ttl-seconds:3600}") long tokenTtlSeconds) {
		this.repository = repository;
		this.jwtEncoder = jwtEncoder;
		this.tokenTtlSeconds = tokenTtlSeconds;
	}

	@Transactional(readOnly = true)
	public AuthResponse entrar(LoginColaboradorRequest request) {
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		var colaborador = repository.findByEmail(email)
				.filter(candidato -> candidato.isAtivo())
				.filter(candidato -> MessageDigest.isEqual(
						candidato.getChaveAcesso().getBytes(StandardCharsets.UTF_8),
						request.chaveAcesso().getBytes(StandardCharsets.UTF_8)))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
						"E-mail ou chave de acesso inválidos"));

		Instant agora = Instant.now();
		String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(),
				JwtClaimsSet.builder().issuer("odr-con-backend").issuedAt(agora)
						.expiresAt(agora.plusSeconds(tokenTtlSeconds))
						.subject(colaborador.getEmail()).claim("uid", colaborador.getId())
						.claim("roles", List.of("ROLE_COLABORADOR")).build())).getTokenValue();
		return new AuthResponse(accessToken, new AuthResponse.UsuarioAuth("colaborador",
				colaborador.getNome(), colaborador.getEmail()));
	}
}
