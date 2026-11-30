# Evidências da implantação

Estado: as duas migrações foram aplicadas no banco Neon, e a repetição confirmou zero novas migrações, mantendo o esquema na versão 2. A publicação da API no Render ainda está pendente. O repositório contém `Dockerfile`, health checks, tarefa de migração e `render.yaml`.

Evidência recebida: [execução das migrações no Neon](migracao-neon.md).

Depois de executar a implantação, registre nesta pasta evidências reais, com data e identificação do commit:

- Build/deploy no Render, com resultado final ou o erro encontrado.
- Resposta `UP` do health check e uma operação de cadastro/consulta.
- Geração indisponível com o Go ausente e os cadastros continuando disponíveis.
- URL pública, se estiver funcionando, ou os registros da tentativa de implantação.

Remova valores secretos dos registros antes de enviá-los ao GitHub. Mantenha as evidências da implantação separadas dos relatórios de testes locais.
