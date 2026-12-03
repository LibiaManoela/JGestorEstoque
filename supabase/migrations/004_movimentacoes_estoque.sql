do $$
begin
  if not exists (
    select 1
    from pg_type t
    join pg_namespace n on n.oid = t.typnamespace
    where t.typname = 'tipo_movimentacao_estoque' and n.nspname = 'public'
  ) then
    create type public.tipo_movimentacao_estoque as enum (
      'CRIACAO',
      'ENTRADA',
      'REPOSICAO',
      'SAIDA',
      'AJUSTE'
    );
  end if;
end $$;

alter type public.tipo_movimentacao_estoque add value if not exists 'CRIACAO';
alter type public.tipo_movimentacao_estoque add value if not exists 'ENTRADA';
alter type public.tipo_movimentacao_estoque add value if not exists 'REPOSICAO';
alter type public.tipo_movimentacao_estoque add value if not exists 'SAIDA';
alter type public.tipo_movimentacao_estoque add value if not exists 'AJUSTE';

create table if not exists public.movimentacoes_estoque (
  id bigint generated always as identity primary key,
  item_id bigint references public.itens_estoque(id) on delete set null,
  usuario_id bigint references public.usuarios(id) on delete set null,
  tipo_movimentacao public.tipo_movimentacao_estoque not null,
  quantidade_delta integer not null,
  quantidade_anterior integer not null check (quantidade_anterior >= 0),
  quantidade_nova integer not null check (quantidade_nova >= 0),
  origem text not null default 'CATALOGO',
  motivo text,
  criado_em timestamptz not null default now()
);

create index if not exists movimentacoes_item_id_idx
  on public.movimentacoes_estoque (item_id);

create index if not exists movimentacoes_usuario_id_idx
  on public.movimentacoes_estoque (usuario_id);

create index if not exists movimentacoes_criado_em_idx
  on public.movimentacoes_estoque (criado_em desc);

alter table public.movimentacoes_estoque enable row level security;
grant select, insert on table public.movimentacoes_estoque to anon;

do $$
begin
  if not exists (
    select 1 from pg_policies
    where schemaname = 'public'
      and tablename = 'movimentacoes_estoque'
      and policyname = 'Leitura de movimentacoes pelo aplicativo'
  ) then
    create policy "Leitura de movimentacoes pelo aplicativo"
      on public.movimentacoes_estoque for select to anon using (true);
  end if;

  if not exists (
    select 1 from pg_policies
    where schemaname = 'public'
      and tablename = 'movimentacoes_estoque'
      and policyname = 'Insercao de movimentacoes pelo aplicativo'
  ) then
    create policy "Insercao de movimentacoes pelo aplicativo"
      on public.movimentacoes_estoque for insert to anon with check (true);
  end if;
end $$;
