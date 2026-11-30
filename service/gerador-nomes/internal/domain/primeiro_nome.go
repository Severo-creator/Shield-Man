package domain

// PrimeiroNome é um valor validado. Seu texto não pode ser alterado diretamente.
type PrimeiroNome struct {
	texto string
}

func NovoPrimeiroNome(texto string) (PrimeiroNome, error) {
	validado, err := validarTexto(texto, "primeiro nome")
	if err != nil {
		return PrimeiroNome{}, err
	}
	return PrimeiroNome{texto: validado}, nil
}

func (v PrimeiroNome) String() string { return v.texto }
