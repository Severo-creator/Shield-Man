// Exemplo de console do domínio. O servidor gRPC será um adaptador separado.
package main

import (
	"fmt"
	"os"
	"shieldman/gerador-nomes/internal/domain"
)

func executar() error {
	banco, err := domain.NovoBancoNomes("NPCs da taverna")
	if err != nil {
		return err
	}
	for _, nome := range []string{"Aria", "Tor", "Elara"} {
		if err := banco.AdicionarPrimeiroNome(nome); err != nil {
			return err
		}
	}
	for _, sobrenome := range []string{"Pedra", "Silva", "Ventobravo"} {
		if err := banco.AdicionarSobrenome(sobrenome); err != nil {
			return err
		}
	}
	for _, ocupacao := range []string{"Ferreiro", "Taverneiro", "Mercadora"} {
		if err := banco.AdicionarOcupacao(ocupacao); err != nil {
			return err
		}
	}
	npc, err := domain.NovoGeradorNPC().Gerar(banco)
	if err != nil {
		return err
	}
	fmt.Printf("Banco: %s\nNPC: %s\nOcupação: %s\n", banco.Nome(), npc.NomeCompleto(), npc.Ocupacao())
	return nil
}

func main() {
	if err := executar(); err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
}
