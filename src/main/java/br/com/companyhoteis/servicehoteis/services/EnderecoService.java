package br.com.companyhoteis.servicehoteis.services;

import br.com.companyhoteis.servicehoteis.domain.Endereco;
import br.com.companyhoteis.servicehoteis.repository.EnderecoRepository;
import br.com.companyhoteis.servicehoteis.repository.HotelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class EnderecoService {
    private final EnderecoRepository enderecos;
    private final HotelRepository hoteis;

    public EnderecoService(EnderecoRepository enderecos, HotelRepository hoteis) {
        this.enderecos = enderecos;
        this.hoteis = hoteis;
    }

    @Transactional
    public void salvar(Endereco endereco) {
        if (endereco.idHotel() == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Favor preencher Id Hotel");
        }
        if (hoteis.buscar(endereco.idHotel()).isEmpty()) {
            throw new ResponseStatusException(NOT_FOUND);
        }
        enderecos.salvar(endereco);
    }

    public void atualizar(Endereco endereco) {
        if (endereco.id() == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Favor preencher Id Endereço");
        }
        if (enderecos.atualizar(endereco) == 0) {
            throw new ResponseStatusException(NOT_FOUND);
        }
    }
}
