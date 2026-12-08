package odr_con.entity.reclamacoes;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tokens_acesso")
@Getter
@Setter
@NoArgsConstructor
public class TokenAcesso {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "reclamacao_id", nullable = false)
	private Long reclamacaoId;

	@Column(nullable = false, unique = true, length = 255)
	private String token;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	private LocalDateTime expiracao;

	@Column(nullable = false)
	private boolean ativo = true;

	@PrePersist
	void aoCriar() {
		if (criadoEm == null) criadoEm = LocalDateTime.now();
	}
}
