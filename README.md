# 📦 Gestor Estoque

Aplicação desktop desenvolvida em **JavaFX** para controle de materiais e insumos. O sistema permite consultar, buscar, cadastrar, editar, excluir e repor itens de estoque de forma rápida, comunicando-se com uma API REST de forma assíncrona para manter a interface sempre fluida e responsiva.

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

## ⚙️ Configuração do Supabase

A aplicação lê configurações do ambiente do processo. No IntelliJ, abra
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
opcional se a tabela de responsáveis se chamar `usuarios`. Como alternativa à chave
publicável, o código também aceita a chave legada em `SUPABASE_ANON_KEY`.
Digite os nomes das variáveis sem espaços antes ou depois. Para chave
`sb_publishable_...`, o aplicativo envia o valor no cabeçalho `apikey`; não
configure `Authorization` nem acrescente `Bearer` à chave publicável.

Do painel do Supabase, use `SUPABASE_URL` e `SUPABASE_PUBLISHABLE_KEY`.
**Não configure `SUPABASE_SECRET_KEY`**: ela concede acesso privilegiado e não
deve ser distribuída em um aplicativo desktop. `SUPABASE_JWKS_URL` serve para
validar tokens JWT em servidores que implementam autenticação; este aplicativo
não usa essa configuração.

A tabela `itens_estoque` precisa conter as colunas `id`, `nome`, `sku`, `categoria`, `quantidade`,
`estoque_minimo`, `preco_unitario` e `usuario_id` (chave estrangeira opcional para `public.usuarios(id)` com `on delete set null`).
A tabela `usuarios` precisa conter `id`, `nome` e `cargo` (opcional).
O `id` em ambas as tabelas deve ser gerado pelo banco; os demais campos devem aceitar os tipos correspondentes aos valores do formulário (texto, inteiro e numérico).
O script SQL completo para criar a tabela `usuarios`, a coluna `usuario_id` e as políticas RLS encontra-se em `supabase/migrations/001_usuarios_responsavel.sql`.
O serviço também aceita `SUPABASE_URL` terminando em `/rest/v1`; caso contrário,
adiciona esse caminho automaticamente. A chave é enviada no cabeçalho `apikey`.

O nome da tabela pode ser diferente, mas nesse caso defina `SUPABASE_TABLE` com
o nome real. A chave publicável é acessível aos usuários do aplicativo; proteja
os dados com políticas RLS e **nunca use uma chave `secret` ou `service_role`**.
Como o aplicativo ainda não tem autenticação de usuário, não conceda acesso
público de escrita em produção.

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
│   ├── App.java                     # Ponto de entrada da aplicação JavaFX
│   ├── controller/
│   │   ├── PrincipalController.java # Gerencia o menu lateral, troca de telas, bloqueio global de requisições, loading e banners de rede
│   │   ├── CatalogoController.java  # Tabela principal, busca por nome/SKU/responsável, filtro por categoria e exclusão
│   │   ├── FormularioController.java # Cadastro (POST) e edição (PATCH) com seleção de responsável e validação interativa
│   │   ├── ReposicaoController.java # Filtra itens abaixo do mínimo, exibe responsável e executa entradas rápidas (PATCH)
│   │   └── UsuariosController.java  # Cadastro e exclusão de usuários responsáveis pelos registros
│   ├── model/
│   │   ├── ItemEstoque.java         # Modelo de domínio mapeado com anotações Jackson (incluindo vínculo com responsável)
│   │   └── Usuario.java             # Modelo de usuário responsável (id, nome, cargo)
│   ├── service/
│   │   └── EstoqueApiService.java   # Chamadas Supabase assíncronas (itens + join de usuários) e simulação de falha de rede
│   └── validation/
│       └── ValidadorEstoque.java    # Regras de negócio, interpretação de preços e validação desacopladas da interface
└── resources/
    ├── css/estilo.css               # Folha de estilo global da aplicação (tema claro e escuro)
    └── fxml/                        # Telas declarativas (principal, catálogo, formulário, reposição e usuários)
supabase/
└── migrations/
    └── 001_usuarios_responsavel.sql # Migração SQL para tabela de usuários, FK usuario_id e políticas RLS
```

## Melhorias de interface e usabilidade

- Interface refinada com estilo consistente, cards, tabelas, formulários e espaçamentos.
- Alternância de tema claro/escuro no menu lateral (com contraste corrigido no cabeçalho das tabelas e destaque de erros no tema escuro); preferência armazenada localmente via Java Preferences.
- Tela dedicada de Usuários para cadastrar/excluir responsáveis, com associação direta nos formulários e coluna Responsável nas tabelas de catálogo e reposição.
- Validação amigável no formulário: limpeza imediata do erro ao editar, validação por campo ao sair do foco, normalização automática de SKU, aceitação de preços com `R$` e separador de milhar, dica visível quando não há usuários cadastrados e foco/rolagem automática para o primeiro campo inválido.
- Bloqueio automático dos botões que disparam requisições enquanto há uma operação de rede em andamento, evitando envios duplicados.
- Confirmação de exclusão com nome do item, SKU, Cancelar e Excluir (e aviso de desassociação ao excluir usuário).
- Janela com tamanho mínimo ajustado para acomodar telas menores.
