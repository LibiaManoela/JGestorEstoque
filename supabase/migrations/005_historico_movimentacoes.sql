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
begin
  if tg_op = 'DELETE' then
    v_origem := 'CATALOGO';
    v_tipo := 'SAIDA';
    v_anterior := coalesce(old.quantidade, 0);
    v_nova := 0;
    v_delta := -v_anterior;

    insert into public.movimentacoes_estoque (
      item_id,
      usuario_id,
      tipo_movimentacao,
      quantidade_delta,
      quantidade_anterior,
      quantidade_nova,
      origem,
      motivo
    ) values (
      old.id,
      old.usuario_id,
      v_tipo,
      v_delta,
      v_anterior,
      v_nova,
      v_origem,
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
    item_id,
    usuario_id,
    tipo_movimentacao,
    quantidade_delta,
    quantidade_anterior,
    quantidade_nova,
    origem
  ) values (
    new.id,
    new.usuario_id,
    v_tipo,
    v_delta,
    v_anterior,
    v_nova,
    v_origem
  );
  return new;
end;
$$;

drop trigger if exists itens_estoque_registrar_movimentacao_trigger on public.itens_estoque;
create trigger itens_estoque_registrar_movimentacao_trigger
  after insert or update of quantidade on public.itens_estoque
  for each row execute function public.registrar_movimentacao_estoque();

drop trigger if exists itens_estoque_registrar_exclusao_trigger on public.itens_estoque;
create trigger itens_estoque_registrar_exclusao_trigger
  before delete on public.itens_estoque
  for each row execute function public.registrar_movimentacao_estoque();
