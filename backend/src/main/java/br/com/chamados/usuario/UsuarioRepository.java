package br.com.chamados.usuario;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCpf(String cpf);

    boolean existsByCpf(String cpf);

    boolean existsByPerfil(Perfil perfil);

    long countByPerfilAndAtivoTrue(Perfil perfil);

    List<Usuario> findByPerfilInAndAtivoTrueOrderByNome(Collection<Perfil> perfis);

    @Query("""
            select u from Usuario u
            where :busca = '' or lower(u.nome) like lower(concat('%', :busca, '%')) or u.cpf like concat('%', :busca, '%')
            """)
    Page<Usuario> buscar(String busca, Pageable pageable);
}
