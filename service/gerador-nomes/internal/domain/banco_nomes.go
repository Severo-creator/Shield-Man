package domain

// BancoNomes é um catálogo de opções para gerar NPCs, não uma conexão com banco SQL.
// As listas pertencem ao banco e são devolvidas como cópias.
type BancoNomes struct {
	nome           string
	primeirosNomes []PrimeiroNome
	sobrenomes     []Sobrenome
	ocupacoes      []Ocupacao
}

func NovoBancoNomes(nome string) (*BancoNomes, error) {
	texto, err := validarTexto(nome, "nome do banco")
	if err != nil {
		return nil, err
	}
	return &BancoNomes{nome: texto}, nil
}

func (b *BancoNomes) Nome() string { return b.nome }

func (b *BancoNomes) Renomear(nome string) error {
	texto, err := validarTexto(nome, "nome do banco")
	if err != nil {
		return err
	}
	b.nome = texto
	return nil
}

func (b *BancoNomes) AdicionarPrimeiroNome(texto string) error {
	nome, err := NovoPrimeiroNome(texto)
	if err != nil {
		return err
	}
	b.primeirosNomes = append(b.primeirosNomes, nome)
	return nil
}

func (b *BancoNomes) AdicionarSobrenome(texto string) error {
	nome, err := NovoSobrenome(texto)
	if err != nil {
		return err
	}
	b.sobrenomes = append(b.sobrenomes, nome)
	return nil
}

func (b *BancoNomes) AdicionarOcupacao(texto string) error {
	ocupacao, err := NovaOcupacao(texto)
	if err != nil {
		return err
	}
	b.ocupacoes = append(b.ocupacoes, ocupacao)
	return nil
}

func (b *BancoNomes) PrimeirosNomes() []PrimeiroNome {
	return append([]PrimeiroNome(nil), b.primeirosNomes...)
}

func (b *BancoNomes) Sobrenomes() []Sobrenome {
	return append([]Sobrenome(nil), b.sobrenomes...)
}

func (b *BancoNomes) Ocupacoes() []Ocupacao {
	return append([]Ocupacao(nil), b.ocupacoes...)
}
