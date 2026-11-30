package main

import (
	"context"
	"flag"
	"fmt"
	"io"
	"os"
	"time"

	"google.golang.org/grpc"
	"google.golang.org/grpc/credentials/insecure"
	"google.golang.org/protobuf/encoding/protojson"
	pb "shieldman/gerador-nomes/gen/nomes/v1"
)

func main() {
	endereco := flag.String("endereco", "127.0.0.1:50051", "Endereço do servidor gRPC")
	arquivo := flag.String("arquivo", "", "Arquivo JSON do pedido; vazio lê a entrada padrão")
	flag.Parse()
	if err := executar(*endereco, *arquivo); err != nil {
		fmt.Fprintln(os.Stderr, err)
		os.Exit(1)
	}
}

func executar(endereco, arquivo string) error {
	var entrada io.Reader = os.Stdin
	if arquivo != "" {
		f, err := os.Open(arquivo)
		if err != nil {
			return err
		}
		defer f.Close()
		entrada = f
	}
	dados, err := io.ReadAll(io.LimitReader(entrada, (4<<20)+1))
	if err != nil {
		return err
	}
	if len(dados) > 4<<20 {
		return fmt.Errorf("pedido excede 4 MiB")
	}
	pedido := new(pb.GerarNPCPedido)
	if err := protojson.Unmarshal(dados, pedido); err != nil {
		return fmt.Errorf("JSON inválido: %w", err)
	}
	conn, err := grpc.NewClient(endereco, grpc.WithTransportCredentials(insecure.NewCredentials()))
	if err != nil {
		return err
	}
	defer conn.Close()
	ctx, cancelar := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancelar()
	resposta, err := pb.NewGeradorNPCClient(conn).Gerar(ctx, pedido)
	if err != nil {
		return err
	}
	json, err := (protojson.MarshalOptions{Multiline: true, Indent: "  "}).Marshal(resposta)
	if err != nil {
		return err
	}
	fmt.Println(string(json))
	return nil
}
