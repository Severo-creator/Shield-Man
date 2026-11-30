package domain

// Sobrenome é um valor validado. Seu texto não pode ser alterado diretamente.
type Sobrenome struct {
	texto string
}

func NovoSobrenome(texto string) (Sobrenome, error) {
	validado, err := validarTexto(texto, "sobrenome")
	if err != nil {
		return Sobrenome{}, err
	}
	return Sobrenome{texto: validado}, nil
}

func (v Sobrenome) String() string { return v.texto }
