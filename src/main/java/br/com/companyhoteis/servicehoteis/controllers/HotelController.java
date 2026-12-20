package br.com.companyhoteis.servicehoteis.controllers;

import br.com.companyhoteis.servicehoteis.domain.Endereco;
import br.com.companyhoteis.servicehoteis.domain.Hotel;
import br.com.companyhoteis.servicehoteis.repository.EnderecoRepository;
import br.com.companyhoteis.servicehoteis.repository.HotelRepository;
import br.com.companyhoteis.servicehoteis.services.EnderecoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/hotel")
public class HotelController {
    public record ListaHoteis(List<Hotel> hoteis) {}
    public record ListaEnderecos(List<Endereco> enderecos) {}

    private final HotelRepository hoteis;
    private final EnderecoRepository enderecos;
    private final EnderecoService service;

    public HotelController(HotelRepository hoteis, EnderecoRepository enderecos, EnderecoService service) {
        this.hoteis = hoteis;
        this.enderecos = enderecos;
        this.service = service;
    }

    @PostMapping
    public void salvar(@Valid @RequestBody Hotel hotel) {
        hoteis.salvar(hotel);
    }

    @GetMapping("/listar")
    public ListaHoteis listar() {
        return new ListaHoteis(hoteis.listar());
    }

    @GetMapping("/{id}")
    public Hotel buscar(@PathVariable long id) {
        return hoteis.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/{id}/enderecos")
    public ListaEnderecos enderecos(@PathVariable long id) {
        return new ListaEnderecos(enderecos.listar(id));
    }

    @GetMapping("/{id}/listar-enderecos")
    public List<Endereco> listarEnderecos(@PathVariable long id) {
        return enderecos.listar(id);
    }

    @GetMapping("/{id}/get-endereco")
    public Endereco endereco(@PathVariable long id) {
        return enderecos.buscar(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping("/endereco")
    @ResponseStatus(HttpStatus.CREATED)
    public void salvarEndereco(@Valid @RequestBody Endereco endereco) {
        service.salvar(endereco);
    }

    @PostMapping("/editar-endereco")
    @ResponseStatus(HttpStatus.CREATED)
    public void atualizar(@Valid @RequestBody Endereco endereco) {
        service.atualizar(endereco);
    }
}
