-- Migração: adiciona cadastro simples de usuários responsáveis e associação em itens_estoque.
-- Execute este script no SQL Editor do Supabase.

create table if not exists public.usuarios (
  id bigint generated always as identity primary key,
  nome text not null check (char_length(trim(nome)) >= 2),
  cargo text
);

create unique index if not exists usuarios_nome_unique_idx
  on public.usuarios (lower(trim(nome)));

alter table public.usuarios enable row level security;

grant select, insert, update, delete on table public.usuarios to anon;

do $$
begin
  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'usuarios' and policyname = 'Leitura de usuarios pelo aplicativo'
  ) then
    create policy "Leitura de usuarios pelo aplicativo"
      on public.usuarios for select to anon using (true);
  end if;

  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'usuarios' and policyname = 'Insercao de usuarios pelo aplicativo'
  ) then
    create policy "Insercao de usuarios pelo aplicativo"
      on public.usuarios for insert to anon with check (true);
  end if;

  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'usuarios' and policyname = 'Atualizacao de usuarios pelo aplicativo'
  ) then
    create policy "Atualizacao de usuarios pelo aplicativo"
      on public.usuarios for update to anon using (true) with check (true);
  end if;

  if not exists (
    select 1 from pg_policies
    where schemaname = 'public' and tablename = 'usuarios' and policyname = 'Exclusao de usuarios pelo aplicativo'
  ) then
    create policy "Exclusao de usuarios pelo aplicativo"
      on public.usuarios for delete to anon using (true);
  end if;
end $$;

alter table public.itens_estoque
  add column if not exists usuario_id bigint references public.usuarios(id) on delete set null;

create index if not exists itens_estoque_usuario_id_idx
  on public.itens_estoque (usuario_id);
