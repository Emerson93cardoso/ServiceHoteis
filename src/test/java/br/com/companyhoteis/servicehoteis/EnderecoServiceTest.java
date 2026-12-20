package br.com.companyhoteis.servicehoteis;

import br.com.companyhoteis.servicehoteis.domain.Endereco;
import br.com.companyhoteis.servicehoteis.domain.Hotel;
import br.com.companyhoteis.servicehoteis.repository.EnderecoRepository;
import br.com.companyhoteis.servicehoteis.repository.HotelRepository;
import br.com.companyhoteis.servicehoteis.services.EnderecoService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class EnderecoServiceTest {
    private final EnderecoRepository enderecos = mock(EnderecoRepository.class);
    private final HotelRepository hoteis = mock(HotelRepository.class);
    private final EnderecoService service = new EnderecoService(enderecos, hoteis);

    private Endereco endereco(Long id, Long hotel) {
        return new Endereco(id, hotel, "Rua A", 1, "B", "Bahia", "BA", "01234567");
    }

    @Test
    void requiresHotelForCreationAndAddressIdForUpdate() {
        assertThatThrownBy(() -> service.salvar(endereco(null, null)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400");
        assertThatThrownBy(() -> service.atualizar(endereco(null, 1L)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400");
        verifyNoInteractions(hoteis, enderecos);
    }

    @Test
    void rejectsUnknownHotel() {
        when(hoteis.buscar(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.salvar(endereco(null, 7L)))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
        verifyNoInteractions(enderecos);
    }

    @Test
    void savesForExistingHotel() {
        when(hoteis.buscar(7L)).thenReturn(Optional.of(new Hotel(7L, "Sol", "sol@example.org", "123")));
        Endereco input = endereco(null, 7L);
        service.salvar(input);
        verify(enderecos).salvar(input);
    }

    @Test
    void reportsMissingUpdateTarget() {
        Endereco input = endereco(3L, 7L);
        when(enderecos.atualizar(input)).thenReturn(0);
        assertThatThrownBy(() -> service.atualizar(input))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
    }
}
