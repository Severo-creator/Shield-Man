package application

import (
	"context"

	"shieldman/gerador-nomes/internal/domain"
)

type Pedido struct {
	PrimeirosNomes []string
	Sobrenomes     []string
	Ocupacoes      []string
}

// GerarNPC monta um catálogo independente para cada pedido. Não compartilha dados
// entre chamadas e não depende do transporte gRPC.
type GerarNPC struct{}

func (GerarNPC) Executar(ctx context.Context, pedido Pedido) (domain.NPC, error) {
	if err := ctx.Err(); err != nil {
		return domain.NPC{}, err
	}
	banco, err := domain.NovoBancoNomes("Catálogo da requisição")
	if err != nil {
		return domain.NPC{}, err
	}
	for _, grupo := range []struct {
		valores   []string
		adicionar func(string) error
	}{
		{pedido.PrimeirosNomes, banco.AdicionarPrimeiroNome},
		{pedido.Sobrenomes, banco.AdicionarSobrenome},
		{pedido.Ocupacoes, banco.AdicionarOcupacao},
	} {
		for _, valor := range grupo.valores {
			if err := ctx.Err(); err != nil {
				return domain.NPC{}, err
			}
			if err := grupo.adicionar(valor); err != nil {
				return domain.NPC{}, err
			}
		}
	}
	return domain.NovoGeradorNPC().Gerar(banco)
}
