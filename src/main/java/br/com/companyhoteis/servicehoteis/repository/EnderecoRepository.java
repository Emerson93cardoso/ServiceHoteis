package br.com.companyhoteis.servicehoteis.repository;

import br.com.companyhoteis.servicehoteis.domain.Endereco;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EnderecoRepository {
    private static final String SELECT = """
            SELECT id, id_hotel AS idHotel, logradouro, numero, complemento, estado, uf, cep
            FROM endereco
            """;
    private final JdbcClient jdbc;

    public EnderecoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Endereco> listar(long hotelId) {
        return jdbc.sql(SELECT + "WHERE id_hotel = ? ORDER BY id")
                .param(hotelId).query(Endereco.class).list();
    }

    public Optional<Endereco> buscar(long id) {
        return jdbc.sql(SELECT + "WHERE id = ?").param(id).query(Endereco.class).optional();
    }

    public void salvar(Endereco endereco) {
        jdbc.sql("""
                INSERT INTO endereco (id_hotel, logradouro, numero, complemento, estado, uf, cep)
                VALUES (:idHotel, :logradouro, :numero, :complemento, :estado, :uf, :cep)
                """).paramSource(endereco).update();
    }

    public int atualizar(Endereco endereco) {
        // Older clients omit idHotel. The owner is never reassigned.
        return jdbc.sql("""
                UPDATE endereco SET logradouro = :logradouro, numero = :numero,
                    complemento = :complemento, estado = :estado, uf = :uf, cep = :cep
                WHERE id = :id AND (:idHotel IS NULL OR id_hotel = :idHotel)
                """).paramSource(endereco).update();
    }
}
