package domain

// NPC é o resultado da geração. O sobrenome é opcional.
type NPC struct {
	primeiroNome PrimeiroNome
	sobrenome    *Sobrenome
	ocupacao     Ocupacao
}

func NovoNPC(primeiroNome PrimeiroNome, sobrenome *Sobrenome, ocupacao Ocupacao) (NPC, error) {
	// Também rejeita valores zero dos tipos, que Go permite criar sem construtor.
	if _, err := validarTexto(primeiroNome.String(), "primeiro nome"); err != nil {
		return NPC{}, err
	}
	if _, err := validarTexto(ocupacao.String(), "ocupação"); err != nil {
		return NPC{}, err
	}
	var copia *Sobrenome
	if sobrenome != nil {
		if _, err := validarTexto(sobrenome.String(), "sobrenome"); err != nil {
			return NPC{}, err
		}
		valor := *sobrenome
		copia = &valor
	}
	return NPC{primeiroNome: primeiroNome, sobrenome: copia, ocupacao: ocupacao}, nil
}

func (n NPC) PrimeiroNome() PrimeiroNome { return n.primeiroNome }
func (n NPC) Ocupacao() Ocupacao         { return n.ocupacao }

func (n NPC) Sobrenome() (Sobrenome, bool) {
	if n.sobrenome == nil {
		return Sobrenome{}, false
	}
	return *n.sobrenome, true
}

func (n NPC) NomeCompleto() string {
	if n.sobrenome == nil {
		return n.primeiroNome.String()
	}
	return n.primeiroNome.String() + " " + n.sobrenome.String()
}
