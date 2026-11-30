# Evidências da implantação

Estado: as duas migrações foram aplicadas no banco Neon, e a repetição confirmou zero novas migrações, mantendo o esquema na versão 2. A API está publicada no Render e foi verificada pela URL pública.

Evidência recebida: [execução das migrações no Neon](migracao-neon.md).

Verificação HTTP realizada: [API pública no Render, saúde e funcionamento sem Go](render.md).

Registros complementares que podem ser acrescentados à evidência da URL pública:

- Build/deploy no Render, com resultado final ou o erro encontrado.
- Criação de um cadastro, redeploy e recuperação do mesmo identificador para demonstrar persistência.

Remova valores secretos dos registros antes de enviá-los ao GitHub. Mantenha as evidências da implantação separadas dos relatórios de testes locais.
