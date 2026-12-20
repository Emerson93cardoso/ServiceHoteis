CREATE TABLE hotel (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    telefone VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE endereco (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_hotel BIGINT NOT NULL,
    logradouro VARCHAR(255) NOT NULL,
    numero INT NOT NULL,
    complemento VARCHAR(255) NOT NULL,
    estado VARCHAR(255) NOT NULL,
    uf VARCHAR(255) NOT NULL,
    cep VARCHAR(255) NOT NULL,
    INDEX idx_endereco_hotel (id_hotel, id),
    CONSTRAINT fk_endereco_hotel FOREIGN KEY (id_hotel) REFERENCES hotel(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
