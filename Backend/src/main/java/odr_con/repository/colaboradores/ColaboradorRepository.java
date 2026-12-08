package odr_con.repository.colaboradores;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import odr_con.entity.colaboradores.Colaborador;

public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {
	Optional<Colaborador> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByChaveAcesso(String chaveAcesso);
}
