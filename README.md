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
```

`SUPABASE_PUBLISHABLE_KEY` é obrigatória. `SUPABASE_URL` pode ser omitida
somente se usar o projeto padrão definido no serviço. `SUPABASE_TABLE` é
opcional se sua tabela se chamar `itens_estoque`. Como alternativa à chave
publicável, o código também aceita a chave legada em `SUPABASE_ANON_KEY`.
Digite os nomes das variáveis sem espaços antes ou depois. Para chave
`sb_publishable_...`, o aplicativo envia o valor no cabeçalho `apikey`; não
configure `Authorization` nem acrescente `Bearer` à chave publicável.

Do painel do Supabase, use `SUPABASE_URL` e `SUPABASE_PUBLISHABLE_KEY`.
**Não configure `SUPABASE_SECRET_KEY`**: ela concede acesso privilegiado e não
deve ser distribuída em um aplicativo desktop. `SUPABASE_JWKS_URL` serve para
validar tokens JWT em servidores que implementam autenticação; este aplicativo
não usa essa configuração.

A tabela precisa conter as colunas `id`, `nome`, `sku`, `categoria`, `quantidade`,
`estoque_minimo` e `preco_unitario`. O `id` deve ser gerado pelo banco; os demais
campos devem aceitar os tipos correspondentes aos valores do formulário (texto,
inteiro e numérico).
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
│   │   ├── PrincipalController.java # Gerencia o menu lateral, troca de telas, loading e banners de rede
│   │   ├── CatalogoController.java  # Tabela principal, busca em tempo real, filtro por categoria e exclusão
│   │   ├── FormularioController.java # Cadastro (POST) e edição (PATCH) com feedback visual de erros
│   │   └── ReposicaoController.java # Filtra itens abaixo do mínimo e executa entradas rápidas (PATCH)
│   ├── model/
│   │   ├── ItemEstoque.java         # Modelo de domínio mapeado com anotações Jackson
│   ├── service/
│   │   └── EstoqueApiService.java   # Chamadas Supabase assíncronas e simulação de falha de rede
│   └── validation/
│       └── ValidadorEstoque.java    # Regras de negócio e validação desacopladas da interface
└── resources/
    ├── css/estilo.css               # Folha de estilo global da aplicação
    └── fxml/                        # Telas declarativas (principal, catálogo, formulário e reposição)
```

## Melhorias de interface

- Interface refinada com estilo consistente, cards, tabelas, formulários e espaçamentos.
- Alternância de tema claro/escuro no menu lateral; preferência armazenada localmente via Java Preferences.
- Confirmação de exclusão com nome do item, SKU, Cancelar e Excluir.
- Janela com tamanho mínimo ajustado para acomodar telas menores.
