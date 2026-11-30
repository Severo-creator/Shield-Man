package domain

import "math/rand/v2"

// Sorteador permite controlar os índices nos testes. IntN deve retornar de 0 até n-1.
type Sorteador interface {
	IntN(n int) int
}

type sorteadorAleatorio struct{}

func (sorteadorAleatorio) IntN(n int) int { return rand.IntN(n) }

// GeradorNPC combina uma opção de cada catálogo, sem acessar rede ou persistência.
type GeradorNPC struct {
	sorteador Sorteador
}

func NovoGeradorNPC() *GeradorNPC {
	return &GeradorNPC{sorteador: sorteadorAleatorio{}}
}

func NovoGeradorNPCComSorteador(sorteador Sorteador) (*GeradorNPC, error) {
	if sorteador == nil {
		return nil, ErrSorteioInvalido
	}
	return &GeradorNPC{sorteador: sorteador}, nil
}

func (g *GeradorNPC) Gerar(banco *BancoNomes) (NPC, error) {
	if banco == nil || banco.nome == "" {
		return NPC{}, ErrBancoInvalido
	}
	if len(banco.primeirosNomes) == 0 {
		return NPC{}, ErrSemPrimeirosNomes
	}
	if len(banco.ocupacoes) == 0 {
		return NPC{}, ErrSemOcupacoes
	}
	if g == nil || g.sorteador == nil {
		return NPC{}, ErrSorteioInvalido
	}
	primeiro, err := g.indice(len(banco.primeirosNomes))
	if err != nil {
		return NPC{}, err
	}
	var sobrenome *Sobrenome
	if len(banco.sobrenomes) > 0 {
		indice, err := g.indice(len(banco.sobrenomes))
		if err != nil {
			return NPC{}, err
		}
		valor := banco.sobrenomes[indice]
		sobrenome = &valor
	}
	ocupacao, err := g.indice(len(banco.ocupacoes))
	if err != nil {
		return NPC{}, err
	}
	return NovoNPC(banco.primeirosNomes[primeiro], sobrenome, banco.ocupacoes[ocupacao])
}

func (g *GeradorNPC) indice(quantidade int) (int, error) {
	indice := g.sorteador.IntN(quantidade)
	if indice < 0 || indice >= quantidade {
		return 0, ErrSorteioInvalido
	}
	return indice, nil
}
