FROM golang:1.27.4 AS ferramentas-proto
RUN apt-get update \
    && apt-get install -y --no-install-recommends protobuf-compiler \
    && rm -rf /var/lib/apt/lists/*
RUN go install google.golang.org/protobuf/cmd/protoc-gen-go@v1.36.12 \
    && go install google.golang.org/grpc/cmd/protoc-gen-go-grpc@v1.6.2

FROM ferramentas-proto AS build
WORKDIR /app
COPY service/gerador-nomes/go.mod service/gerador-nomes/go.sum ./
RUN go mod download
COPY service/gerador-nomes/ ./
COPY protos/ /protos/
RUN protoc --proto_path=/protos \
    --go_out=. --go_opt=module=shieldman/gerador-nomes \
    --go-grpc_out=. --go-grpc_opt=module=shieldman/gerador-nomes \
    shieldman/nomes/v1/gerador_npc.proto

FROM build AS testes
CMD ["go", "test", "-race", "./..."]

FROM build AS binarios
RUN CGO_ENABLED=0 go build -trimpath -o /out/gerador-nomes ./cmd/servidor \
    && CGO_ENABLED=0 go build -trimpath -o /out/cliente-nomes ./cmd/cliente

FROM scratch AS runtime
COPY --from=binarios /out/gerador-nomes /gerador-nomes
COPY --from=binarios /out/cliente-nomes /cliente-nomes
USER 65532:65532
EXPOSE 50051
ENTRYPOINT ["/gerador-nomes"]
