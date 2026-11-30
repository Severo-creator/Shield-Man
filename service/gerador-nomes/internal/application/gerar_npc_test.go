package application_test

import (
	"context"
	"errors"
	"testing"

	"shieldman/gerador-nomes/internal/application"
	"shieldman/gerador-nomes/internal/domain"
)

func TestExecutarMontaCatalogoENormalizaEntradas(t *testing.T) {
	npc, err := (application.GerarNPC{}).Executar(context.Background(), application.Pedido{
		PrimeirosNomes: []string{" Aria "}, Sobrenomes: []string{" Pedra "}, Ocupacoes: []string{" Ferreira "},
	})
	if err != nil {
		t.Fatal(err)
	}
	if npc.NomeCompleto() != "Aria Pedra" || npc.Ocupacao().String() != "Ferreira" {
		t.Fatalf("NPC inesperado: %v", npc)
	}
}

func TestExecutarRejeitaCatalogosIncompletosEItensInvalidos(t *testing.T) {
	for _, pedido := range []application.Pedido{
		{},
		{PrimeirosNomes: []string{"Aria"}},
		{PrimeirosNomes: []string{" "}, Ocupacoes: []string{"Ferreira"}},
		{PrimeirosNomes: []string{"Aria"}, Sobrenomes: []string{" "}, Ocupacoes: []string{"Ferreira"}},
		{PrimeirosNomes: []string{"Aria"}, Ocupacoes: []string{" "}},
	} {
		if _, err := (application.GerarNPC{}).Executar(context.Background(), pedido); err == nil {
			t.Fatal("entrada inválida aceita")
		}
	}
}

func TestExecutarRespeitaCancelamento(t *testing.T) {
	ctx, cancelar := context.WithCancel(context.Background())
	cancelar()
	if _, err := (application.GerarNPC{}).Executar(ctx, application.Pedido{}); !errors.Is(err, context.Canceled) {
		t.Fatal(err)
	}
}

func TestExecutarNaoReutilizaEstadoDePedidoAnterior(t *testing.T) {
	caso := application.GerarNPC{}
	_, err := caso.Executar(context.Background(), application.Pedido{PrimeirosNomes: []string{"Aria"}, Ocupacoes: []string{"Ferreira"}})
	if err != nil {
		t.Fatal(err)
	}
	_, err = caso.Executar(context.Background(), application.Pedido{PrimeirosNomes: []string{"Tor"}})
	if !errors.Is(err, domain.ErrSemOcupacoes) {
		t.Fatal("ocupação vazou do pedido anterior", err)
	}
}
