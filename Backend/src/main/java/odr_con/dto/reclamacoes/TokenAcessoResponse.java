package odr_con.dto.reclamacoes;

import java.time.LocalDateTime;

import odr_con.entity.reclamacoes.TokenAcesso;

public record TokenAcessoResponse(Long id, Long reclamacaoId, String token, LocalDateTime criadoEm,
		LocalDateTime expiracao, boolean ativo) {
	public static TokenAcessoResponse from(TokenAcesso token) {
		return new TokenAcessoResponse(token.getId(), token.getReclamacaoId(), token.getToken(),
				token.getCriadoEm(), token.getExpiracao(), token.isAtivo());
	}
}
