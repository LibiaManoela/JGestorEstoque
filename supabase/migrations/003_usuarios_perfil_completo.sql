alter table public.usuarios
  add column if not exists matricula text,
  add column if not exists equipe public.equipe_usuario,
  add column if not exists turno text,
  add column if not exists nivel_permissao text,
  add column if not exists pode_excluir_itens boolean,
  add column if not exists pode_aprovar_reposicao boolean,
  add column if not exists ativo boolean,
  add column if not exists avatar_cor text,
  add column if not exists idioma_preferido text,
  add column if not exists tema_preferido text,
  add column if not exists total_registros_criados integer,
  add column if not exists total_movimentacoes integer,
  add column if not exists observacoes text,
  add column if not exists ultimo_acesso_em timestamptz,
  add column if not exists criado_em timestamptz,
  add column if not exists atualizado_em timestamptz;

update public.usuarios
set equipe = 'Almoxarifado Central'::public.equipe_usuario
where equipe is null;

update public.usuarios
set turno = 'Comercial'
where turno is null or turno not in ('Manhã', 'Tarde', 'Noite', 'Comercial');

update public.usuarios
set nivel_permissao = 'OPERADOR'
where nivel_permissao is null
   or nivel_permissao not in ('OPERADOR', 'ESTOQUISTA', 'SUPERVISOR', 'ADMIN');

update public.usuarios
set pode_excluir_itens = false
where pode_excluir_itens is null;

update public.usuarios
set pode_aprovar_reposicao = false
where pode_aprovar_reposicao is null;

update public.usuarios
set ativo = true
where ativo is null;

update public.usuarios
set avatar_cor = '#1B4332'
where avatar_cor is null or avatar_cor !~ '^#[0-9A-Fa-f]{6}$';

update public.usuarios
set idioma_preferido = 'pt-BR'
where idioma_preferido is null or idioma_preferido not in ('pt-BR', 'en');

update public.usuarios
set tema_preferido = 'claro'
where tema_preferido is null or tema_preferido not in ('claro', 'escuro');

update public.usuarios
set total_registros_criados = greatest(coalesce(total_registros_criados, 0), 0),
    total_movimentacoes = greatest(coalesce(total_movimentacoes, 0), 0);

update public.usuarios
set criado_em = coalesce(criado_em, now()),
    atualizado_em = coalesce(atualizado_em, criado_em, now());

alter table public.usuarios
  alter column equipe set not null,
  alter column turno set default 'Comercial',
  alter column turno set not null,
  alter column nivel_permissao set default 'OPERADOR',
  alter column nivel_permissao set not null,
  alter column pode_excluir_itens set default false,
  alter column pode_excluir_itens set not null,
  alter column pode_aprovar_reposicao set default false,
  alter column pode_aprovar_reposicao set not null,
  alter column ativo set default true,
  alter column ativo set not null,
  alter column avatar_cor set default '#1B4332',
  alter column avatar_cor set not null,
  alter column idioma_preferido set default 'pt-BR',
  alter column idioma_preferido set not null,
  alter column tema_preferido set default 'claro',
  alter column tema_preferido set not null,
  alter column total_registros_criados set default 0,
  alter column total_registros_criados set not null,
  alter column total_movimentacoes set default 0,
  alter column total_movimentacoes set not null,
  alter column criado_em set default now(),
  alter column criado_em set not null,
  alter column atualizado_em set default now(),
  alter column atualizado_em set not null;

do $$
begin
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_nivel_permissao_check') then
    alter table public.usuarios
      add constraint usuarios_nivel_permissao_check
      check (nivel_permissao in ('OPERADOR', 'ESTOQUISTA', 'SUPERVISOR', 'ADMIN'));
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_turno_check') then
    alter table public.usuarios
      add constraint usuarios_turno_check
      check (turno in ('Manhã', 'Tarde', 'Noite', 'Comercial'));
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_avatar_cor_check') then
    alter table public.usuarios
      add constraint usuarios_avatar_cor_check
      check (avatar_cor ~ '^#[0-9A-Fa-f]{6}$');
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_idioma_preferido_check') then
    alter table public.usuarios
      add constraint usuarios_idioma_preferido_check
      check (idioma_preferido in ('pt-BR', 'en'));
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_tema_preferido_check') then
    alter table public.usuarios
      add constraint usuarios_tema_preferido_check
      check (tema_preferido in ('claro', 'escuro'));
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_total_registros_criados_check') then
    alter table public.usuarios
      add constraint usuarios_total_registros_criados_check
      check (total_registros_criados >= 0);
  end if;
  if not exists (select 1 from pg_constraint
                 where conrelid = 'public.usuarios'::regclass
                   and conname = 'usuarios_total_movimentacoes_check') then
    alter table public.usuarios
      add constraint usuarios_total_movimentacoes_check
      check (total_movimentacoes >= 0);
  end if;
end $$;

create or replace function public.atualizar_usuarios_atualizado_em()
returns trigger
language plpgsql
set search_path = public, pg_temp
as $$
begin
  new.atualizado_em = now();
  return new;
end;
$$;

drop trigger if exists usuarios_atualizado_em_trigger on public.usuarios;
create trigger usuarios_atualizado_em_trigger
  before update on public.usuarios
  for each row execute function public.atualizar_usuarios_atualizado_em();

create or replace function public.contabilizar_movimento_item_usuario()
returns trigger
language plpgsql
set search_path = public, pg_temp
as $$
begin
  if new.usuario_id is not null then
    if tg_op = 'INSERT' then
      update public.usuarios
      set total_registros_criados = total_registros_criados + 1
      where id = new.usuario_id;
    else
      update public.usuarios
      set total_movimentacoes = total_movimentacoes + 1
      where id = new.usuario_id;
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists itens_estoque_contabilizar_usuario_trigger on public.itens_estoque;
create trigger itens_estoque_contabilizar_usuario_trigger
  after insert or update on public.itens_estoque
  for each row execute function public.contabilizar_movimento_item_usuario();

drop policy if exists "Exclusao de usuarios pelo aplicativo" on public.usuarios;
revoke delete on table public.usuarios from anon;
