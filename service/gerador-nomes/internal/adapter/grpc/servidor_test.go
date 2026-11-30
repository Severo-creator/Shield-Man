package grpcadapter_test

import (
	"context"
	"errors"
	"fmt"
	"net"
	"strings"
	"sync"
	"testing"
	"time"

	pb "shieldman/gerador-nomes/gen/nomes/v1"
	grpcadapter "shieldman/gerador-nomes/internal/adapter/grpc"
	"shieldman/gerador-nomes/internal/application"
	"shieldman/gerador-nomes/internal/domain"

	"google.golang.org/grpc"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/credentials/insecure"
	healthpb "google.golang.org/grpc/health/grpc_health_v1"
	reflectionpb "google.golang.org/grpc/reflection/grpc_reflection_v1"
	"google.golang.org/grpc/status"
	"google.golang.org/grpc/test/bufconn"
	"google.golang.org/protobuf/encoding/protojson"
)

func conectar(t *testing.T, caso grpcadapter.Geracao) (pb.GeradorNPCClient, *grpc.ClientConn) {
	t.Helper()
	listener := bufconn.Listen(1 << 20)
	servidor, _ := grpcadapter.NovoGRPC(caso)
	go func() { _ = servidor.Serve(listener) }()
	conn, err := grpc.NewClient("passthrough:///teste", grpc.WithContextDialer(func(ctx context.Context, _ string) (net.Conn, error) {
		return listener.DialContext(ctx)
	}), grpc.WithTransportCredentials(insecure.NewCredentials()))
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { _ = conn.Close(); servidor.Stop(); _ = listener.Close() })
	return pb.NewGeradorNPCClient(conn), conn
}

func contexto(t *testing.T) context.Context {
	t.Helper()
	ctx, cancelar := context.WithTimeout(context.Background(), 5*time.Second)
	t.Cleanup(cancelar)
	return ctx
}

func TestGerarViaGRPCPreservaConteudoEAusenciaDeSobrenome(t *testing.T) {
	cliente, _ := conectar(t, application.GerarNPC{})
	for _, comSobrenome := range []bool{true, false} {
		pedido := &pb.GerarNPCPedido{PrimeirosNomes: []string{" Aria "}, Ocupacoes: []string{" Ferreira "}}
		if comSobrenome {
			pedido.Sobrenomes = []string{" Pedra "}
		}
		r, err := cliente.Gerar(contexto(t), pedido)
		if err != nil {
			t.Fatal(err)
		}
		esperado := "Aria"
		if comSobrenome {
			esperado = "Aria Pedra"
		}
		if r.GetPrimeiroNome() != "Aria" || r.GetOcupacao() != "Ferreira" || r.GetNomeCompleto() != esperado {
			t.Fatal(r)
		}
		if (r.Sobrenome != nil) != comSobrenome {
			t.Fatal("presença de sobrenome incorreta")
		}
		json, err := protojson.Marshal(r)
		if err != nil {
			t.Fatal(err)
		}
		if strings.Contains(string(json), "sobrenome") != comSobrenome {
			t.Fatal("JSON não preservou campo opcional", string(json))
		}
	}
}

func TestEntradasInvalidasRetornamInvalidArgument(t *testing.T) {
	cliente, _ := conectar(t, application.GerarNPC{})
	for _, pedido := range []*pb.GerarNPCPedido{
		{},
		{PrimeirosNomes: []string{"Aria"}},
		{PrimeirosNomes: []string{" "}, Ocupacoes: []string{"Ferreira"}},
		{PrimeirosNomes: []string{"Aria"}, Sobrenomes: []string{" "}, Ocupacoes: []string{"Ferreira"}},
		{PrimeirosNomes: []string{"Aria"}, Ocupacoes: []string{" "}},
		{PrimeirosNomes: []string{strings.Repeat("é", 151)}, Ocupacoes: []string{"Ferreira"}},
	} {
		_, err := cliente.Gerar(contexto(t), pedido)
		if status.Code(err) != codes.InvalidArgument {
			t.Fatalf("esperado INVALID_ARGUMENT, recebido %v", err)
		}
	}
}

type casoFunc func(context.Context, application.Pedido) (domain.NPC, error)

func (f casoFunc) Executar(ctx context.Context, p application.Pedido) (domain.NPC, error) {
	return f(ctx, p)
}

func TestErrosInternosEPanicsNaoExpoemDetalhes(t *testing.T) {
	for _, caso := range []casoFunc{
		func(context.Context, application.Pedido) (domain.NPC, error) {
			return domain.NPC{}, errors.New("detalhe privado")
		},
		func(context.Context, application.Pedido) (domain.NPC, error) { panic("detalhe privado") },
	} {
		cliente, _ := conectar(t, caso)
		_, err := cliente.Gerar(contexto(t), &pb.GerarNPCPedido{})
		if status.Code(err) != codes.Internal || strings.Contains(err.Error(), "detalhe privado") {
			t.Fatal(err)
		}
	}
}

func TestHealthEReflectionEstaoDisponiveis(t *testing.T) {
	_, conn := conectar(t, application.GerarNPC{})
	r, err := healthpb.NewHealthClient(conn).Check(contexto(t), &healthpb.HealthCheckRequest{Service: grpcadapter.Servico})
	if err != nil || r.GetStatus() != healthpb.HealthCheckResponse_SERVING {
		t.Fatalf("health: %v, %v", r, err)
	}
	stream, err := reflectionpb.NewServerReflectionClient(conn).ServerReflectionInfo(contexto(t))
	if err != nil {
		t.Fatal(err)
	}
	defer stream.CloseSend()
	if err := stream.Send(&reflectionpb.ServerReflectionRequest{MessageRequest: &reflectionpb.ServerReflectionRequest_ListServices{ListServices: ""}}); err != nil {
		t.Fatal(err)
	}
	lista, err := stream.Recv()
	if err != nil {
		t.Fatal(err)
	}
	for _, servico := range lista.GetListServicesResponse().GetService() {
		if servico.GetName() == grpcadapter.Servico {
			return
		}
	}
	t.Fatal("GeradorNPC ausente da reflection")
}

func TestRequisicoesConcorrentesNaoMisturamCatalogos(t *testing.T) {
	cliente, _ := conectar(t, application.GerarNPC{})
	var grupo sync.WaitGroup
	erros := make(chan error, 12)
	ctx := contexto(t)
	for i := range 12 {
		grupo.Add(1)
		go func() {
			defer grupo.Done()
			nome := fmt.Sprintf("Nome %d", i)
			ocupacao := fmt.Sprintf("Ocupação %d", i)
			r, err := cliente.Gerar(ctx, &pb.GerarNPCPedido{PrimeirosNomes: []string{nome}, Ocupacoes: []string{ocupacao}})
			if err != nil {
				erros <- err
				return
			}
			if r.GetNomeCompleto() != nome || r.GetOcupacao() != ocupacao {
				erros <- fmt.Errorf("catálogos misturados: %v", r)
			}
		}()
	}
	grupo.Wait()
	close(erros)
	for err := range erros {
		t.Error(err)
	}
}

func TestCancelamentoEPrazoSaoPreservados(t *testing.T) {
	for _, entrada := range []struct {
		err    error
		codigo codes.Code
	}{
		{context.Canceled, codes.Canceled}, {context.DeadlineExceeded, codes.DeadlineExceeded},
	} {
		cliente, _ := conectar(t, casoFunc(func(context.Context, application.Pedido) (domain.NPC, error) { return domain.NPC{}, entrada.err }))
		_, err := cliente.Gerar(contexto(t), &pb.GerarNPCPedido{})
		if status.Code(err) != entrada.codigo {
			t.Fatal(err)
		}
	}
}
