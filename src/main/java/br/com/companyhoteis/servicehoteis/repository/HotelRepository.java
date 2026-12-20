package br.com.companyhoteis.servicehoteis.repository;

import br.com.companyhoteis.servicehoteis.domain.Hotel;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class HotelRepository {
    private final JdbcClient jdbc;

    public HotelRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void salvar(Hotel hotel) {
        jdbc.sql("INSERT INTO hotel (nome, email, telefone) VALUES (:nome, :email, :telefone)")
                .paramSource(hotel).update();
    }

    public List<Hotel> listar() {
        return jdbc.sql("SELECT id, nome, email, telefone FROM hotel ORDER BY id")
                .query(Hotel.class).list();
    }

    public Optional<Hotel> buscar(long id) {
        return jdbc.sql("SELECT id, nome, email, telefone FROM hotel WHERE id = ?")
                .param(id).query(Hotel.class).optional();
    }
}
