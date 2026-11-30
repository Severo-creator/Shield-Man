package domain

import (
	"errors"
	"fmt"
	"strings"
	"unicode/utf8"
)

const LimiteTexto = 150

var (
	ErrTextoObrigatorio  = errors.New("texto obrigatório")
	ErrTextoMuitoLongo   = errors.New("texto excede o limite de caracteres")
	ErrTextoInvalido     = errors.New("texto não é UTF-8 válido")
	ErrBancoInvalido     = errors.New("banco de nomes inválido")
	ErrSemPrimeirosNomes = errors.New("cadastre pelo menos um primeiro nome")
	ErrSemOcupacoes      = errors.New("cadastre pelo menos uma ocupação")
	ErrSorteioInvalido   = errors.New("o sorteador devolveu um índice inválido")
)

func validarTexto(valor, campo string) (string, error) {
	if !utf8.ValidString(valor) {
		return "", fmt.Errorf("%s: %w", campo, ErrTextoInvalido)
	}
	texto := strings.TrimSpace(valor)
	if texto == "" {
		return "", fmt.Errorf("%s: %w", campo, ErrTextoObrigatorio)
	}
	if utf8.RuneCountInString(texto) > LimiteTexto {
		return "", fmt.Errorf("%s: %w (máximo %d)", campo, ErrTextoMuitoLongo, LimiteTexto)
	}
	return texto, nil
}
