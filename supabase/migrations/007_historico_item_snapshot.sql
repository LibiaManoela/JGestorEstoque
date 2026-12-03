alter table public.movimentacoes_estoque
  add column if not exists item_nome text,
  add column if not exists item_sku text;

update public.movimentacoes_estoque m
set item_nome = i.nome,
    item_sku = i.sku
from public.itens_estoque i
where m.item_id = i.id
  and (m.item_nome is null or m.item_sku is null);

with dados_exclusao as (
  select id, regexp_match(motivo, '^Exclusão do item: (.*) \(SKU: (.*)\)$') as campos
  from public.movimentacoes_estoque
  where motivo like 'Exclusão do item: %'
)
update public.movimentacoes_estoque m
set item_nome = coalesce(m.item_nome, d.campos[1]),
    item_sku = coalesce(m.item_sku, d.campos[2])
from dados_exclusao d
where m.id = d.id
  and d.campos is not null;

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
      item_id, item_nome, item_sku, usuario_id, operador_id, tipo_movimentacao,
      quantidade_delta, quantidade_anterior, quantidade_nova, origem, motivo
    ) values (
      old.id, old.nome, old.sku, old.usuario_id, v_operador_id, v_tipo,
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
    item_id, item_nome, item_sku, usuario_id, operador_id, tipo_movimentacao,
    quantidade_delta, quantidade_anterior, quantidade_nova, origem
  ) values (
    new.id, new.nome, new.sku, new.usuario_id, v_operador_id, v_tipo,
    v_delta, v_anterior, v_nova, v_origem
  );
  return new;
end;
$$;
