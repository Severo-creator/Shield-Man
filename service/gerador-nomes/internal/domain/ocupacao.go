package domain

// Ocupacao é um valor validado. Seu texto não pode ser alterado diretamente.
type Ocupacao struct {
	texto string
}

func NovaOcupacao(texto string) (Ocupacao, error) {
	validado, err := validarTexto(texto, "ocupação")
	if err != nil {
		return Ocupacao{}, err
	}
	return Ocupacao{texto: validado}, nil
}

func (v Ocupacao) String() string { return v.texto }
