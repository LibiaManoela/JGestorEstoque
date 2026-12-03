# 📦 Gestor Estoque

Aplicação desktop desenvolvida em **JavaFX** para controle de materiais e insumos. Permite consultar, buscar, cadastrar, editar, excluir e repor itens, administrar usuários e consultar o histórico de movimentações. A comunicação com o Supabase é assíncrona para manter a interface responsiva.

---

## 🎯 Objetivos do Projeto

* **Centralizar o controle de inventário:** Visualizar códigos SKU, quantidades atuais, estoque mínimo e preços unitários em um único catálogo filtrável.
* **Prevenir rupturas de estoque:** Isolar itens em nível crítico (`quantidade <= estoque mínimo`) em um painel dedicado para reposição rápida.
* **Garantir integridade dos dados:** Validar regras de obrigatoriedade, formato e intervalos numéricos antes de qualquer envio pela rede.
* **Comunicação assíncrona resiliente:** Consumir endpoints REST sem travar a interface gráfica, oferecendo retorno visual de carregamento e recuperação de falhas de conexão.

---

## 🛠️ Tecnologias Utilizadas

* **Java 21:** Linguagem principal do projeto.
* **JavaFX 21 (FXML + CSS):** Construção das telas declarativas e estilização visual centralizada.
* **Java `HttpClient` (`sendAsync`):** Cliente HTTP nativo para requisições assíncronas (`GET`, `POST`, `PATCH`, `DELETE`) em segundo plano.
* **Jackson Databind:** Serialização e desserialização automática entre objetos Java e JSON.
* **Ikonli (Feather Icons):** Biblioteca de ícones vetoriais *outline* para manter consistência visual em qualquer resolução.
* **Apache Maven:** Gerenciamento de dependências, execução (`javafx:run`) e empacotamento (`javafx:jlink`).
* **Supabase (PostgREST):** Persistência dos itens de estoque em uma tabela PostgreSQL.

## ▶️ Executar o projeto

Requisitos: **JDK 21** e **Maven** instalados. Na pasta raiz do projeto:

```shell
mvn javafx:run
```

Configure primeiro a URL e a chave publicável do Supabase conforme a seção abaixo. O aplicativo inicia na tela de login demonstrativo.
Para compilar e gerar o JAR:

```shell
mvn clean package
```

O ícone da janela vem de `src/main/resources/icon.jpg` e é incluído nos recursos da aplicação. Para usar outra imagem, substitua esse arquivo mantendo o mesmo nome e gere novamente o pacote.

## ⚙️ Configuração do Supabase

A aplicação lê configurações primeiro das variáveis de ambiente e, quando
ausentes, do arquivo `config.properties`. No IntelliJ, abra
**Run > Edit Configurations > Environment variables** e informe:

```text
SUPABASE_URL=https://SEU_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_sua_chave_publica
SUPABASE_TABLE=itens_estoque
SUPABASE_USERS_TABLE=usuarios
```

`SUPABASE_PUBLISHABLE_KEY` é obrigatória. `SUPABASE_URL` pode ser omitida
somente se usar o projeto padrão definido no serviço. `SUPABASE_TABLE` é
opcional se sua tabela se chamar `itens_estoque`, e `SUPABASE_USERS_TABLE` é
opcional se a tabela se chamar `usuarios`. Como alternativa à chave
publicável, o código também aceita a chave legada em `SUPABASE_ANON_KEY`.
Digite os nomes das variáveis sem espaços antes ou depois. Para chave
`sb_publishable_...`, o aplicativo envia o valor no cabeçalho `apikey`; não
configure `Authorization` nem acrescente `Bearer` à chave publicável.

Para a aplicação empacotada no Windows, copie `config.properties.example` para
a pasta que contém `GestorEstoque.exe`, renomeie para `config.properties` e
preencha os valores. O aplicativo procura o arquivo junto ao executável; ao
executá-lo pela IDE, procura no diretório de trabalho. Variáveis de ambiente
definidas prevalecem sobre os valores do arquivo. O `.env` não é lido pelo
aplicativo. Não distribua um arquivo preenchido com o projeto nem o envie ao
Git: o `.gitignore` exclui `config.properties` e `.env`.

O arquivo facilita a configuração, mas não protege a chave: qualquer pessoa
com acesso ao computador e ao arquivo pode lê-la. Use somente uma chave
publicável, mantenha políticas RLS adequadas e nunca coloque uma chave
`secret` ou `service_role` nesse arquivo.

Do painel do Supabase, use `SUPABASE_URL` e `SUPABASE_PUBLISHABLE_KEY`.
**Não configure `SUPABASE_SECRET_KEY`**: ela concede acesso privilegiado e não
deve ser distribuída em um aplicativo desktop. `SUPABASE_JWKS_URL` serve para
validar tokens JWT em servidores que implementam autenticação; este aplicativo
não usa essa configuração.

A tabela `itens_estoque` precisa conter `id`, `nome`, `sku`, `categoria`, `quantidade`,
`estoque_minimo` e `preco_unitario`. A migração 001 adiciona `usuario_id` como vínculo opcional a `public.usuarios`;
itens criados pela tela atual não recebem usuário responsável, e os vínculos antigos são preservados na edição.
A tabela `usuarios` usa o perfil completo: `id bigint generated always as identity`, `nome`, `cargo`,
`matricula`, `equipe equipe_usuario`, turno, permissões granulares, status, preferências, contadores e auditoria.
As equipes oferecidas são Almoxarifado Central, Compras e Suprimentos, Expedição e Manutenção;
níveis de permissão aceitos: `OPERADOR`, `ESTOQUISTA`, `SUPERVISOR` e `ADMIN`. Usuários são desativados
pela flag `ativo`, preservando o histórico e os vínculos dos itens.
Execute, em ordem, `001_usuarios_responsavel.sql`, `002_equipe_usuario_enum.sql`,
`003_usuarios_perfil_completo.sql`, `004_movimentacoes_estoque.sql`,
`005_historico_movimentacoes.sql`, `006_login_demonstracao_e_operador.sql` e
`007_historico_item_snapshot.sql`
para criar/atualizar as tabelas, seus valores e políticas.
O banco atualiza `atualizado_em` e os contadores por meio de triggers para itens vinculados a um usuário.
O campo `ultimo_acesso_em` é atualizado no login demonstrativo; as flags de permissão são
gerenciáveis, mas ainda não são aplicadas às ações do aplicativo.
O `id` em ambas as tabelas deve ser gerado pelo banco; os demais campos devem aceitar os tipos correspondentes aos valores do formulário (texto, inteiro e numérico).

**Como aplicar as migrações:** no painel do Supabase, abra **SQL Editor > New query**,
cole o conteúdo do arquivo SQL e pressione **Run**. Faça isso uma vez para cada arquivo, na ordem indicada.
Se já executou o SQL de criação de `tipo_movimentacao_estoque` e `movimentacoes_estoque`, a migração
`004_movimentacoes_estoque.sql` é idempotente e pode ser executada para manter o histórico do esquema no projeto.
A migração `005_historico_movimentacoes.sql` cria
triggers que registram automaticamente criação, ajuste de quantidade, reposição e exclusão de itens. Os
registros antigos não são reconstruídos retroativamente: o histórico começa quando os triggers são instalados.
A migração `007_historico_item_snapshot.sql` salva o nome e o SKU diretamente em cada nova movimentação,
para que permaneçam visíveis mesmo após a exclusão do item. Ela recupera os dados de itens ainda cadastrados e,
nas exclusões antigas, tenta recuperá-los do motivo registrado. Movimentações antigas de itens já excluídos
podem não ter esses dados recuperáveis.
O menu **Movimentações** consulta o histórico existente e filtra os resultados localmente. O login demonstrativo
identifica o operador na interface e nas novas movimentações, mas não autentica as demais chamadas nem impede
que alguém com acesso à chave pública chame a API diretamente. Não use esse fluxo como controle de acesso em produção.
Os registros históricos anteriores à instalação dos triggers não terão operador associado.

**Criar credenciais para a apresentação:** depois de aplicar a migração 006, cadastre o usuário na tela **Usuários** e defina sua matrícula.
Depois, no **SQL Editor**, execute uma consulta como a abaixo, substituindo matrícula e senha pelos valores desejados.
O banco armazena somente o hash bcrypt da senha:

```sql
insert into public.usuarios_credenciais_demo (usuario_id, login, senha_hash)
select id, lower(trim(matricula)), extensions.crypt('SENHA_DE_APRESENTACAO', extensions.gen_salt('bf'))
from public.usuarios
where matricula = 'COL-042' and ativo = true
on conflict (usuario_id) do update
set login = excluded.login,
    senha_hash = excluded.senha_hash;
```

Use a matrícula (ou o login cadastrado) e a senha escolhida na tela de login. Para cadastrar novas contas,
repita o procedimento para o perfil correspondente. O login não é persistido no computador; ao reabrir o aplicativo,
será necessário entrar novamente. O serviço também aceita `SUPABASE_URL` terminando em `/rest/v1`; caso contrário,
adiciona esse caminho automaticamente. A chave é enviada no cabeçalho `apikey`.

Após entrar, o usuário da sessão é registrado como **operador** nas movimentações de estoque. Isso não altera o vínculo opcional de responsável do item. A tela de cadastro não pede um responsável; a edição mantém qualquer vínculo legado.

A chave publicável pode ser extraída do aplicativo e o cabeçalho usado para identificar o operador pode ser falsificado. O login demonstrativo não é autenticação segura nem proteção de acesso. As permissões de usuário também não estão aplicadas às ações. Use este fluxo apenas para apresentação; não exponha dados nem conceda escrita pública em produção. Para produção, implemente autenticação Supabase e políticas RLS por usuário em um backend confiável.

Se a API retornar `permission denied for table itens_estoque`, a chave e a
conexão foram aceitas, mas o papel `anon` não tem permissão para consultar a
tabela. Para liberar somente leitura durante um teste, revise as permissões e
políticas RLS no Supabase. Exemplo para tabela no schema `public`:

```sql
grant select on table public.itens_estoque to anon;

create policy "Leitura de itens pelo aplicativo"
on public.itens_estoque
for select
to anon
using (true);
```

Isso torna os dados legíveis publicamente. Não adicione políticas públicas de
escrita em produção; para escrita segura, o aplicativo precisa de autenticação
de usuários com políticas por usuário ou de um backend confiável.

---

## 🏗️ Arquitetura do Sistema

O projeto segue uma divisão modular clara, separando interface, controle de eventos, regras de validação e comunicação externa:

```text
src/main/
├── java/br/com/estoque/
│   ├── App.java                     # Inicialização JavaFX e ícone da janela
│   ├── Launcher.java                # Ponto de entrada configurado para executar/empacotar
│   ├── controller/
│   │   ├── PrincipalController.java # Gerencia o menu lateral, troca de telas, bloqueio global de requisições, loading e banners de rede
│   │   ├── LoginController.java     # Login demonstrativo antes de abrir o estoque
│   │   ├── CatalogoController.java  # Tabela principal, busca, filtro por categoria e exclusão
│   │   ├── FormularioController.java # Cadastro (POST) e edição (PATCH) com validação interativa
│   │   ├── ReposicaoController.java # Filtra itens abaixo do mínimo e executa reposições (PATCH)
│   │   ├── UsuariosController.java  # Lista e filtra usuários
│   │   ├── UsuarioPerfilController.java # Visualiza e edita o perfil e as preferências de um usuário
│   │   └── MovimentacoesController.java # Consulta e filtra o histórico de movimentações
│   ├── model/
│   │   ├── ItemEstoque.java         # Modelo de domínio mapeado com Jackson e vínculo opcional legado
│   │   ├── Usuario.java             # Perfil completo, permissões, preferências e auditoria
│   │   └── MovimentacaoEstoque.java # Registro histórico de alterações do estoque
│   ├── service/
│   │   └── EstoqueApiService.java   # Chamadas Supabase assíncronas para itens, usuários e histórico
│   ├── util/
│   │   └── FormatadorData.java       # Formatação e conversão de datas para exibição e filtros
│   └── validation/
│       └── ValidadorEstoque.java    # Regras de negócio, interpretação de preços e validação desacopladas da interface
└── resources/
    ├── css/estilo.css               # Folha de estilo global da aplicação (tema claro e escuro)
    ├── icon.jpg                     # Ícone da janela
    └── fxml/                        # Telas declarativas, incluindo login e histórico
supabase/
└── migrations/
    ├── 001_usuarios_responsavel.sql # Tabela inicial de usuários, FK usuario_id e políticas RLS
    ├── 002_equipe_usuario_enum.sql  # Tipo enum de equipe
    ├── 003_usuarios_perfil_completo.sql # Perfil, restrições e auditoria de usuários
    ├── 004_movimentacoes_estoque.sql # Tabela e enum do histórico de movimentações
    ├── 005_historico_movimentacoes.sql # Triggers para registrar operações de estoque
    ├── 006_login_demonstracao_e_operador.sql # Login de demonstração e operador no histórico
    └── 007_historico_item_snapshot.sql # Preserva nome e SKU no histórico após exclusão
```

## Melhorias de interface e usabilidade

- Interface refinada com estilo consistente, cards, tabelas, formulários e espaçamentos.
- Tela de login inicial para demonstração; sessão mantida em memória e encerrada ao sair ou fechar o aplicativo.
- Ícone próprio da aplicação na janela e na barra de tarefas.
- Alternância de tema claro/escuro no menu lateral (com contraste corrigido no cabeçalho das tabelas e destaque de erros no tema escuro); preferência armazenada localmente via Java Preferences.
- Tela de usuários com filtros e uma tela de perfil separada, com visualização e edição dos dados do colaborador.
- Histórico de movimentações filtrável por texto, tipo, usuário e período, incluindo quantidade anterior e nova; nome e SKU são preservados mesmo após exclusões, e as datas são exibidas em `dd/MM/yyyy HH:mm`.
- Validação amigável no formulário: limpeza imediata do erro ao editar, validação por campo ao sair do foco, normalização automática de SKU, aceitação de preços com `R$` e separador de milhar e foco/rolagem automática para o primeiro campo inválido. O cadastro não exige um usuário responsável pelo item.
- Bloqueio automático dos botões que disparam requisições enquanto há uma operação de rede em andamento, evitando envios duplicados.
- Confirmação de exclusão de item com nome, SKU, Cancelar e Excluir.
- Confirmação antes de sair da conta; as informações da sessão ficam no rodapé do menu lateral.
- Janela com tamanho mínimo ajustado para acomodar telas menores.

## Mensagens de erro da API

Quando a API rejeita uma operação, o aplicativo apresenta orientações adequadas ao tipo de falha, sem exibir o corpo técnico da resposta na interface. Erros HTTP comuns orientam a conferir credenciais (401), permissões/RLS (403), tabelas e migrations (404), dados em conflito (409) ou a disponibilidade do serviço (5xx). Falhas de conexão e timeout indicam verificar a internet e tentar novamente. Detalhes técnicos, incluindo a resposta da API, continuam disponíveis no console para diagnóstico.
