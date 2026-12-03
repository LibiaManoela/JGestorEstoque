create extension if not exists pgcrypto with schema extensions;

create table if not exists public.usuarios_credenciais_demo (
  usuario_id bigint primary key references public.usuarios(id) on delete cascade,
  login text not null,
  senha_hash text not null,
  criado_em timestamptz not null default now()
);

create unique index if not exists usuarios_credenciais_demo_login_idx
  on public.usuarios_credenciais_demo (lower(trim(login)));

alter table public.usuarios_credenciais_demo enable row level security;
revoke all on table public.usuarios_credenciais_demo from public, anon, authenticated;

create or replace function public.login_demo(p_login text, p_senha text)
returns jsonb
language plpgsql
security definer
set search_path = public, extensions, pg_temp
as $$
declare
  v_usuario_id bigint;
  v_usuario jsonb;
begin
  if p_login is null or p_senha is null
     or length(trim(p_login)) = 0 or length(p_senha) = 0 then
    return null;
  end if;

  select c.usuario_id
    into v_usuario_id
  from public.usuarios_credenciais_demo c
  join public.usuarios u on u.id = c.usuario_id
  where lower(trim(c.login)) = lower(trim(p_login))
    and c.senha_hash = extensions.crypt(p_senha, c.senha_hash)
    and u.ativo = true;

  if v_usuario_id is null then
    return null;
  end if;

  update public.usuarios as u
  set ultimo_acesso_em = now()
  where u.id = v_usuario_id
  returning to_jsonb(u) into v_usuario;

  return v_usuario;
end;
$$;

revoke all on function public.login_demo(text, text) from public;
grant execute on function public.login_demo(text, text) to anon, authenticated;

alter table public.movimentacoes_estoque
  add column if not exists operador_id bigint references public.usuarios(id) on delete set null;

create index if not exists movimentacoes_operador_id_idx
  on public.movimentacoes_estoque (operador_id);

create or replace function public.registrar_movimentacao_estoque()
returns trigger
language plpgsql
set search_path = public, pg_temp
as $$
declare
  v_origem text;
  v_tipo public.tipo_movimentacao_estoque;
  v_anterior integer;
  v_nova integer;
  v_delta integer;
  v_operador_header text;
  v_operador_id bigint;
begin
  v_operador_header := current_setting('request.headers', true)::jsonb ->> 'x-usuario-logado-id';
  if v_operador_header ~ '^[0-9]{1,19}$' then
    begin
      v_operador_id := v_operador_header::bigint;
    exception when numeric_value_out_of_range then
      v_operador_id := null;
    end;
  end if;

  if tg_op = 'DELETE' then
    v_origem := 'CATALOGO';
    v_tipo := 'SAIDA';
    v_anterior := coalesce(old.quantidade, 0);
    v_nova := 0;
    v_delta := -v_anterior;

    insert into public.movimentacoes_estoque (
      item_id, usuario_id, operador_id, tipo_movimentacao,
      quantidade_delta, quantidade_anterior, quantidade_nova, origem, motivo
    ) values (
      old.id, old.usuario_id, v_operador_id, v_tipo,
      v_delta, v_anterior, v_nova, v_origem,
      concat('Exclusão do item: ', old.nome, ' (SKU: ', old.sku, ')')
    );
    return old;
  end if;

  v_origem := coalesce(
    nullif(current_setting('request.headers', true), '')::jsonb ->> 'x-origem-movimento',
    'CATALOGO'
  );
  if v_origem not in ('CATALOGO', 'REPOSICAO', 'ENTRADA', 'SAIDA', 'AJUSTE') then
    v_origem := 'CATALOGO';
  end if;

  if tg_op = 'INSERT' then
    v_tipo := 'CRIACAO';
    v_anterior := 0;
    v_nova := coalesce(new.quantidade, 0);
    v_delta := v_nova;
  else
    if new.quantidade is not distinct from old.quantidade then
      return new;
    end if;
    v_anterior := coalesce(old.quantidade, 0);
    v_nova := coalesce(new.quantidade, 0);
    v_delta := v_nova - v_anterior;
    v_tipo := case
      when v_origem = 'REPOSICAO' then 'REPOSICAO'::public.tipo_movimentacao_estoque
      when v_origem = 'ENTRADA' then 'ENTRADA'::public.tipo_movimentacao_estoque
      when v_origem = 'SAIDA' then 'SAIDA'::public.tipo_movimentacao_estoque
      else 'AJUSTE'::public.tipo_movimentacao_estoque
    end;
  end if;

  insert into public.movimentacoes_estoque (
    item_id, usuario_id, operador_id, tipo_movimentacao,
    quantidade_delta, quantidade_anterior, quantidade_nova, origem
  ) values (
    new.id, new.usuario_id, v_operador_id, v_tipo,
    v_delta, v_anterior, v_nova, v_origem
  );
  return new;
end;
$$;
