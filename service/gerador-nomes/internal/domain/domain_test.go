package domain_test

import (
	"errors"
	"strings"
	"testing"

	"shieldman/gerador-nomes/internal/domain"
)

func TestTextosValidadosPreservamAcentosERemovemEspacosExternos(t *testing.T) {
	construtores := map[string]func(string) (string, error){
		"primeiro nome": func(s string) (string, error) { v, err := domain.NovoPrimeiroNome(s); return v.String(), err },
		"sobrenome":     func(s string) (string, error) { v, err := domain.NovoSobrenome(s); return v.String(), err },
		"ocupação":      func(s string) (string, error) { v, err := domain.NovaOcupacao(s); return v.String(), err },
	}
	for campo, construir := range construtores {
		t.Run(campo, func(t *testing.T) {
			texto, err := construir("  João da Silva  ")
			if err != nil || texto != "João da Silva" {
				t.Fatalf("valor inesperado: %q, %v", texto, err)
			}
			for _, entrada := range []struct {
				valor    string
				esperado error
			}{
				{"", domain.ErrTextoObrigatorio},
				{" \t\n", domain.ErrTextoObrigatorio},
				{strings.Repeat("é", domain.LimiteTexto+1), domain.ErrTextoMuitoLongo},
				{string([]byte{0xff}), domain.ErrTextoInvalido},
			} {
				if _, err := construir(entrada.valor); !errors.Is(err, entrada.esperado) {
					t.Fatalf("erro esperado %v, recebido %v", entrada.esperado, err)
				}
			}
			if _, err := construir(strings.Repeat("é", domain.LimiteTexto)); err != nil {
				t.Fatalf("o limite deve contar caracteres, não bytes: %v", err)
			}
		})
	}
}

func banco(t *testing.T) *domain.BancoNomes {
	t.Helper()
	b, err := domain.NovoBancoNomes("  NPCs da taverna  ")
	if err != nil {
		t.Fatal(err)
	}
	return b
}

func adicionar(t *testing.T, err error) {
	t.Helper()
	if err != nil {
		t.Fatal(err)
	}
}

func TestBancoPreservaEstadoQuandoCadastroOuRenomeacaoFalham(t *testing.T) {
	if _, err := domain.NovoBancoNomes(" "); !errors.Is(err, domain.ErrTextoObrigatorio) {
		t.Fatal(err)
	}
	b := banco(t)
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	adicionar(t, b.AdicionarSobrenome("Pedra"))
	adicionar(t, b.AdicionarOcupacao("Ferreira"))
	if err := b.AdicionarPrimeiroNome(" "); err == nil {
		t.Fatal("nome vazio aceito")
	}
	if err := b.AdicionarSobrenome(" "); err == nil {
		t.Fatal("sobrenome vazio aceito")
	}
	if err := b.AdicionarOcupacao(" "); err == nil {
		t.Fatal("ocupação vazia aceita")
	}
	if err := b.Renomear(" "); err == nil {
		t.Fatal("nome do banco vazio aceito")
	}
	if b.Nome() != "NPCs da taverna" || len(b.PrimeirosNomes()) != 1 || len(b.Sobrenomes()) != 1 || len(b.Ocupacoes()) != 1 {
		t.Fatal("cadastro inválido modificou o banco")
	}
	adicionar(t, b.Renomear("  NPCs da vila  "))
	if b.Nome() != "NPCs da vila" {
		t.Fatal("renomeação não aplicada")
	}
}

func TestColecoesSaoCopiasEPreservamOrdemERepeticoes(t *testing.T) {
	b := banco(t)
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	adicionar(t, b.AdicionarPrimeiroNome("Tor"))
	adicionar(t, b.AdicionarSobrenome("Pedra"))
	adicionar(t, b.AdicionarOcupacao("Ferreiro"))
	nomes := b.PrimeirosNomes()
	nomes[0], _ = domain.NovoPrimeiroNome("Alteração externa")
	sobrenomes := b.Sobrenomes()
	sobrenomes[0], _ = domain.NovoSobrenome("Outro")
	ocupacoes := b.Ocupacoes()
	ocupacoes[0], _ = domain.NovaOcupacao("Outra")
	if len(b.PrimeirosNomes()) != 3 || b.PrimeirosNomes()[0].String() != "Aria" || b.PrimeirosNomes()[2].String() != "Tor" ||
		b.Sobrenomes()[0].String() != "Pedra" || b.Ocupacoes()[0].String() != "Ferreiro" {
		t.Fatal("cópia retornada expôs o estado interno")
	}
}

type sequencia struct {
	valores []int
	proximo int
}

func (s *sequencia) IntN(_ int) int {
	valor := s.valores[s.proximo]
	s.proximo++
	return valor
}

func TestGeracaoCombinaAsOpcoesSelecionadasSemAlterarBanco(t *testing.T) {
	b := banco(t)
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	adicionar(t, b.AdicionarPrimeiroNome("Tor"))
	adicionar(t, b.AdicionarSobrenome("Pedra"))
	adicionar(t, b.AdicionarSobrenome("Silva"))
	adicionar(t, b.AdicionarOcupacao("Ferreiro"))
	adicionar(t, b.AdicionarOcupacao("Taverneiro"))
	g, err := domain.NovoGeradorNPCComSorteador(&sequencia{valores: []int{1, 0, 1}})
	if err != nil {
		t.Fatal(err)
	}
	npc, err := g.Gerar(b)
	if err != nil {
		t.Fatal(err)
	}
	sobrenome, possui := npc.Sobrenome()
	if npc.PrimeiroNome().String() != "Tor" || !possui || sobrenome.String() != "Pedra" ||
		npc.NomeCompleto() != "Tor Pedra" || npc.Ocupacao().String() != "Taverneiro" {
		t.Fatalf("NPC inesperado: %s, %s", npc.NomeCompleto(), npc.Ocupacao())
	}
	if len(b.PrimeirosNomes()) != 2 || len(b.Sobrenomes()) != 2 || len(b.Ocupacoes()) != 2 {
		t.Fatal("geração consumiu opções do banco")
	}
}

func TestGeracaoExigeNomeEOcupacaoEAceitaAusenciaDeSobrenome(t *testing.T) {
	g := domain.NovoGeradorNPC()
	if _, err := g.Gerar(nil); !errors.Is(err, domain.ErrBancoInvalido) {
		t.Fatal(err)
	}
	if _, err := g.Gerar(&domain.BancoNomes{}); !errors.Is(err, domain.ErrBancoInvalido) {
		t.Fatal(err)
	}
	b := banco(t)
	if _, err := g.Gerar(b); !errors.Is(err, domain.ErrSemPrimeirosNomes) {
		t.Fatal(err)
	}
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	if _, err := g.Gerar(b); !errors.Is(err, domain.ErrSemOcupacoes) {
		t.Fatal(err)
	}
	adicionar(t, b.AdicionarOcupacao("Mercadora"))
	npc, err := g.Gerar(b)
	if err != nil || npc.NomeCompleto() != "Aria" || npc.Ocupacao().String() != "Mercadora" {
		t.Fatalf("NPC sem sobrenome inválido: %s, %v", npc.NomeCompleto(), err)
	}
	if _, possui := npc.Sobrenome(); possui {
		t.Fatal("sobrenome criado sem cadastro")
	}
}

func TestNPCValidaValoresZeroECopiaSobrenomeRecebido(t *testing.T) {
	nome, _ := domain.NovoPrimeiroNome("Aria")
	sobrenome, _ := domain.NovoSobrenome("Pedra")
	ocupacao, _ := domain.NovaOcupacao("Mercadora")
	if _, err := domain.NovoNPC(domain.PrimeiroNome{}, nil, ocupacao); err == nil {
		t.Fatal("nome zero aceito")
	}
	if _, err := domain.NovoNPC(nome, nil, domain.Ocupacao{}); err == nil {
		t.Fatal("ocupação zero aceita")
	}
	if _, err := domain.NovoNPC(nome, &domain.Sobrenome{}, ocupacao); err == nil {
		t.Fatal("sobrenome zero aceito")
	}
	npc, err := domain.NovoNPC(nome, &sobrenome, ocupacao)
	if err != nil {
		t.Fatal(err)
	}
	sobrenome, _ = domain.NovoSobrenome("Silva")
	if npc.NomeCompleto() != "Aria Pedra" {
		t.Fatal("NPC reteve referência externa mutável")
	}
}

func TestSorteadorInvalidoRetornaErroSemPanic(t *testing.T) {
	b := banco(t)
	adicionar(t, b.AdicionarPrimeiroNome("Aria"))
	adicionar(t, b.AdicionarOcupacao("Mercadora"))
	if _, err := domain.NovoGeradorNPCComSorteador(nil); !errors.Is(err, domain.ErrSorteioInvalido) {
		t.Fatal(err)
	}
	for _, indices := range [][]int{{-1}, {1}, {0, 1}} {
		g, err := domain.NovoGeradorNPCComSorteador(&sequencia{valores: indices})
		if err != nil {
			t.Fatal(err)
		}
		if _, err := g.Gerar(b); !errors.Is(err, domain.ErrSorteioInvalido) {
			t.Fatalf("índice inválido não tratado: %v", err)
		}
	}
	if _, err := (&domain.GeradorNPC{}).Gerar(b); !errors.Is(err, domain.ErrSorteioInvalido) {
		t.Fatal(err)
	}
}
