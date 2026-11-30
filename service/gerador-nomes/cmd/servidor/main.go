package main

import (
	"context"
	"flag"
	"fmt"
	"log"
	"net"
	"os"
	"os/signal"
	"syscall"
	"time"

	grpcadapter "shieldman/gerador-nomes/internal/adapter/grpc"
	"shieldman/gerador-nomes/internal/application"

	"google.golang.org/grpc"
	"google.golang.org/grpc/credentials/insecure"
	healthpb "google.golang.org/grpc/health/grpc_health_v1"
)

func main() {
	verificar := flag.Bool("healthcheck", false, "Verificar a saúde do servidor local e encerrar")
	flag.Parse()
	if err := executar(*verificar); err != nil {
		log.Print(err)
		os.Exit(1)
	}
}

func executar(verificar bool) error {
	endereco := os.Getenv("GRPC_ADDR")
	if endereco == "" {
		endereco = ":50051"
	}
	if verificar {
		_, porta, err := net.SplitHostPort(endereco)
		if err != nil {
			return err
		}
		return verificarSaude(net.JoinHostPort("127.0.0.1", porta))
	}
	listener, err := net.Listen("tcp", endereco)
	if err != nil {
		return fmt.Errorf("não foi possível ouvir em %s: %w", endereco, err)
	}
	defer listener.Close()
	servidor, saude := grpcadapter.NovoGRPC(application.GerarNPC{})
	ctx, cancelar := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer cancelar()
	falha := make(chan error, 1)
	go func() { falha <- servidor.Serve(listener) }()
	log.Printf("GeradorNPC gRPC disponível em %s", endereco)
	select {
	case err := <-falha:
		return err
	case <-ctx.Done():
		saude.Shutdown()
		encerrado := make(chan struct{})
		go func() { servidor.GracefulStop(); close(encerrado) }()
		timer := time.NewTimer(5 * time.Second)
		defer timer.Stop()
		select {
		case <-encerrado:
		case <-timer.C:
			servidor.Stop()
		}
		log.Print("Servidor gRPC encerrado.")
		return nil
	}
}

func verificarSaude(endereco string) error {
	conn, err := grpc.NewClient(endereco, grpc.WithTransportCredentials(insecure.NewCredentials()))
	if err != nil {
		return err
	}
	defer conn.Close()
	ctx, cancelar := context.WithTimeout(context.Background(), 3*time.Second)
	defer cancelar()
	resposta, err := healthpb.NewHealthClient(conn).Check(ctx, &healthpb.HealthCheckRequest{Service: grpcadapter.Servico})
	if err != nil {
		return err
	}
	if resposta.GetStatus() != healthpb.HealthCheckResponse_SERVING {
		return fmt.Errorf("serviço indisponível: %s", resposta.GetStatus())
	}
	return nil
}
