-- Настройка проекта Supabase для лабораторных работ №2 и №3.
-- Выполните в Supabase Dashboard → SQL Editor.
--
-- Дополнительно в Dashboard:
--  1. Authentication → Providers → Email: отключите «Confirm email» (иначе сессия не выдаётся сразу после регистрации).
--  2. Authentication → Providers → Google: включите и укажите Client ID / Secret (для «Войти через Google»).
--  3. Authentication → URL Configuration → Redirect URLs: добавьте drivenext://auth-callback
--  4. Project Settings → API: скопируйте Project URL и anon public key в local.properties:
--       SUPABASE_URL=https://<project>.supabase.co
--       SUPABASE_ANON_KEY=<anon public key>

-- Профиль пользователя (по одной строке на аккаунт).
create table if not exists public.profiles (
    id                  uuid primary key references auth.users (id) on delete cascade,
    email               text        not null,
    last_name           text        not null,
    first_name          text        not null,
    middle_name         text,
    birth_date          date        not null,
    gender              text        not null check (gender in ('male', 'female')),
    license_number      text        not null check (char_length(license_number) = 10),
    license_issue_date  date        not null,
    avatar_path         text,
    license_photo_path  text        not null,
    passport_photo_path text        not null,
    created_at          timestamptz not null default now()
);

alter table public.profiles enable row level security;

create policy "profiles_select_own" on public.profiles
    for select using (auth.uid() = id);
create policy "profiles_insert_own" on public.profiles
    for insert with check (auth.uid() = id);
create policy "profiles_update_own" on public.profiles
    for update using (auth.uid() = id) with check (auth.uid() = id);

-- Закрытое хранилище для фото профиля, прав и паспорта: путь вида <user_id>/<файл>.jpg
insert into storage.buckets (id, name, public)
values ('user-documents', 'user-documents', false)
on conflict (id) do nothing;

create policy "documents_insert_own" on storage.objects
    for insert to authenticated
    with check (bucket_id = 'user-documents' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "documents_update_own" on storage.objects
    for update to authenticated
    using (bucket_id = 'user-documents' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "documents_select_own" on storage.objects
    for select to authenticated
    using (bucket_id = 'user-documents' and (storage.foldername(name))[1] = auth.uid()::text);

-- =====================================================================
-- Лабораторная работа №3: каталог автомобилей
-- =====================================================================
create table if not exists public.cars (
    id             bigint generated always as identity primary key,
    brand          text    not null,
    model          text    not null,
    price_per_day  integer not null check (price_per_day > 0),
    transmission   text    not null,
    fuel           text    not null,
    color          text    not null default '#2B1B41',
    seats          integer not null default 5,
    year           integer,
    created_at     timestamptz not null default now()
);

alter table public.cars enable row level security;

-- Каталог доступен для чтения всем (в том числе до входа в аккаунт).
drop policy if exists "cars_select_all" on public.cars;
create policy "cars_select_all" on public.cars
    for select to anon, authenticated using (true);

insert into public.cars (brand, model, price_per_day, transmission, fuel, color, seats, year)
select * from (values
    ('Mercedes-Benz', 'S 500 Sedan',     2500, 'A/T', 'Бензин',    '#1B1B1F', 5, 2023),
    ('Mercedes-Benz', 'E 200 Sedan',     1900, 'A/T', 'Бензин',    '#8E9AAF', 5, 2022),
    ('BMW',           '530i Sedan',      2200, 'A/T', 'Бензин',    '#2F4B7C', 5, 2023),
    ('BMW',           'X5 xDrive40i',    3200, 'A/T', 'Бензин',    '#4A4E69', 5, 2022),
    ('Audi',          'A6 Sedan',        2100, 'A/T', 'Бензин',    '#B8B8C0', 5, 2022),
    ('Audi',          'Q7',              3000, 'A/T', 'Дизель',    '#1B1B1F', 7, 2023),
    ('Toyota',        'Camry',           1500, 'A/T', 'Бензин',    '#C0392B', 5, 2021),
    ('Toyota',        'RAV4',            1700, 'A/T', 'Гибрид',    '#E4E4E8', 5, 2023),
    ('Volkswagen',    'Polo',             900, 'M/T', 'Бензин',    '#2E86AB', 5, 2020),
    ('Skoda',         'Octavia',         1100, 'A/T', 'Бензин',    '#3D7A5F', 5, 2021),
    ('Kia',           'K5',              1400, 'A/T', 'Бензин',    '#6B46A8', 5, 2022),
    ('Tesla',         'Model 3',         2800, 'A/T', 'Электро',   '#D8D5E0', 5, 2023)
) as v(brand, model, price_per_day, transmission, fuel, color, seats, year)
where not exists (select 1 from public.cars);

-- =====================================================================
-- Лабораторная работа №4: детали автомобиля и бронирования
-- =====================================================================
alter table public.cars add column if not exists address     text    not null default 'Авиамоторная ул., 8, стр. 2';
alter table public.cars add column if not exists description text;
alter table public.cars add column if not exists deposit     integer not null default 15000;

update public.cars
set description = brand || ' ' || model || ' (' || year || ' г.) — комфортный автомобиль для города и поездок за город. '
               || 'Коробка передач: ' || transmission || ', топливо: ' || lower(fuel) || ', мест: ' || seats || '. '
               || 'Автомобиль проходит регулярное обслуживание и передаётся чистым, с полным баком. '
               || 'В стоимость аренды включён базовый пакет страховки.'
where description is null;

create table if not exists public.bookings (
    id              bigint generated always as identity primary key,
    user_id         uuid        not null references auth.users (id) on delete cascade,
    car_id          bigint      not null references public.cars (id),
    start_at        timestamptz not null,
    end_at          timestamptz not null check (end_at > start_at),
    address         text        not null,
    rent_total      integer     not null,
    insurance_total integer     not null,
    total           integer     not null,
    deposit         integer     not null default 0,
    status          text        not null default 'approved' check (status in ('approved', 'cancelled')),
    created_at      timestamptz not null default now()
);

alter table public.bookings enable row level security;

drop policy if exists "bookings_select_own" on public.bookings;
create policy "bookings_select_own" on public.bookings
    for select to authenticated using (auth.uid() = user_id);
drop policy if exists "bookings_insert_own" on public.bookings;
create policy "bookings_insert_own" on public.bookings
    for insert to authenticated with check (auth.uid() = user_id);
drop policy if exists "bookings_update_own" on public.bookings;
create policy "bookings_update_own" on public.bookings
    for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- (Необязательно) Демо-данные: завершённые бронирования для показа списка. Подставьте свой user id
-- (Authentication → Users) и выполните:
-- insert into public.bookings (user_id, car_id, start_at, end_at, address, rent_total, insurance_total, total, deposit)
-- select '<USER_ID>'::uuid, id, now() - interval '12 days', now() - interval '9 days',
--        address, price_per_day * 3, 900, price_per_day * 3 + 900, deposit
-- from public.cars where brand = 'BMW' limit 1;

-- Лабораторная работа 5
create table if not exists public.car_listings (
    id uuid primary key, owner_id uuid not null references auth.users(id),
    address text not null, year integer not null, brand text not null, model text not null,
    transmission text not null, mileage integer not null check (mileage >= 0),
    description text not null
);
alter table public.car_listings enable row level security;
drop policy if exists listing_owner on public.car_listings;
create policy listing_owner on public.car_listings for all to authenticated
using (owner_id = auth.uid()) with check (owner_id = auth.uid());
grant select,insert,update on public.car_listings to authenticated;

alter table public.cars add column if not exists listing_id uuid unique references public.car_listings(id);
alter table public.cars add column if not exists mileage integer;
alter table public.cars add column if not exists photo_paths text[];

insert into storage.buckets(id, name, public) values ('car-photos','car-photos',false)
on conflict(id) do nothing;
drop policy if exists listing_photos on storage.objects;
create policy listing_photos on storage.objects for all to authenticated
using (bucket_id = 'car-photos' and (storage.foldername(name))[1] = auth.uid()::text)
with check (bucket_id = 'car-photos' and (storage.foldername(name))[1] = auth.uid()::text);

create or replace function public.publish_car_listing(listing_id uuid, photo_paths text[])
returns void language plpgsql security definer set search_path = '' as $$
declare
    draft public.car_listings;
begin
    select * into strict draft from public.car_listings d
    where d.id = $1 and d.owner_id = auth.uid() for update;
    if coalesce(cardinality($2),0) not between 1 and 5 or exists (
        select 1 from unnest($2) with ordinality as p(path, n)
        where p.path is distinct from (draft.owner_id::text || '/' || draft.id::text || '/' || (p.n-1)::text || '.jpg')
        or not exists (select 1 from storage.objects o where o.bucket_id='car-photos' and o.name=p.path)
    ) then raise exception 'Проверьте фотографии автомобиля'; end if;
    insert into public.cars(listing_id,brand,model,year,address,transmission,mileage,description,
                            photo_paths,price_per_day,fuel)
    values (draft.id,draft.brand,draft.model,draft.year,draft.address,draft.transmission,draft.mileage,
            draft.description,$2,3000,'Не указан')
    on conflict on constraint cars_listing_id_key do nothing;
end;
$$;
revoke all on function public.publish_car_listing(uuid,text[]) from public;
grant execute on function public.publish_car_listing(uuid,text[]) to authenticated;

-- Чтение снимков из опубликованных объявлений для пользователей каталога.
drop policy if exists catalog_photo_read on storage.objects;
create policy catalog_photo_read on storage.objects for select to authenticated
using (bucket_id = 'car-photos' and exists (
    select 1 from public.cars c where storage.objects.name = any(c.photo_paths)
));
