do $$
begin
  if not exists (
    select 1
    from pg_type t
    join pg_namespace n on n.oid = t.typnamespace
    where t.typname = 'equipe_usuario' and n.nspname = 'public'
  ) then
    create type public.equipe_usuario as enum (
      'Almoxarifado Central',
      'Compras e Suprimentos',
      'Expedição',
      'Manutenção'
    );
  end if;
end $$;

alter type public.equipe_usuario add value if not exists 'Almoxarifado Central';
alter type public.equipe_usuario add value if not exists 'Compras e Suprimentos';
alter type public.equipe_usuario add value if not exists 'Expedição';
alter type public.equipe_usuario add value if not exists 'Manutenção';
