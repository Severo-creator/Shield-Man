package grpcadapter

import (
	"context"
	"errors"
	"log"

	pb "shieldman/gerador-nomes/gen/nomes/v1"
	"shieldman/gerador-nomes/internal/application"
	"shieldman/gerador-nomes/internal/domain"

	"google.golang.org/grpc"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/health"
	healthpb "google.golang.org/grpc/health/grpc_health_v1"
	"google.golang.org/grpc/reflection"
	"google.golang.org/grpc/status"
)

const Servico = "shieldman.nomes.v1.GeradorNPC"

type Geracao interface {
	Executar(context.Context, application.Pedido) (domain.NPC, error)
}

type Servidor struct {
	pb.UnimplementedGeradorNPCServer
	geracao Geracao
}

func NovoServidor(geracao Geracao) *Servidor { return &Servidor{geracao: geracao} }

func (s *Servidor) Gerar(ctx context.Context, pedido *pb.GerarNPCPedido) (*pb.GerarNPCResposta, error) {
	if pedido == nil {
		return nil, status.Error(codes.InvalidArgument, "Informe as listas para gerar o NPC.")
	}
	npc, err := s.geracao.Executar(ctx, application.Pedido{
		PrimeirosNomes: pedido.GetPrimeirosNomes(), Sobrenomes: pedido.GetSobrenomes(), Ocupacoes: pedido.GetOcupacoes(),
	})
	if err != nil {
		return nil, converterErro(err)
	}
	resposta := &pb.GerarNPCResposta{
		PrimeiroNome: npc.PrimeiroNome().String(), Ocupacao: npc.Ocupacao().String(), NomeCompleto: npc.NomeCompleto(),
	}
	if sobrenome, existe := npc.Sobrenome(); existe {
		valor := sobrenome.String()
		resposta.Sobrenome = &valor
	}
	return resposta, nil
}

func converterErro(err error) error {
	if errors.Is(err, context.Canceled) || errors.Is(err, context.DeadlineExceeded) {
		return status.FromContextError(err).Err()
	}
	for _, invalido := range []error{domain.ErrTextoObrigatorio, domain.ErrTextoMuitoLongo,
		domain.ErrTextoInvalido, domain.ErrSemPrimeirosNomes, domain.ErrSemOcupacoes} {
		if errors.Is(err, invalido) {
			return status.Error(codes.InvalidArgument, err.Error())
		}
	}
	log.Printf("Falha interna ao gerar NPC: %v", err)
	return status.Error(codes.Internal, "Não foi possível gerar o NPC.")
}

// NovoGRPC registra o contrato, health check e reflection para clientes de teste.
func NovoGRPC(geracao Geracao) (*grpc.Server, *health.Server) {
	servidor := grpc.NewServer(grpc.MaxRecvMsgSize(4<<20), grpc.UnaryInterceptor(recuperarPanic))
	pb.RegisterGeradorNPCServer(servidor, NovoServidor(geracao))
	saude := health.NewServer()
	saude.SetServingStatus("", healthpb.HealthCheckResponse_SERVING)
	saude.SetServingStatus(Servico, healthpb.HealthCheckResponse_SERVING)
	healthpb.RegisterHealthServer(servidor, saude)
	reflection.Register(servidor)
	return servidor, saude
}

func recuperarPanic(ctx context.Context, req any, info *grpc.UnaryServerInfo, handler grpc.UnaryHandler) (resposta any, err error) {
	defer func() {
		if recuperado := recover(); recuperado != nil {
			log.Printf("Panic interceptado em %s: %v", info.FullMethod, recuperado)
			resposta, err = nil, status.Error(codes.Internal, "Não foi possível concluir a operação.")
		}
	}()
	return handler(ctx, req)
}
