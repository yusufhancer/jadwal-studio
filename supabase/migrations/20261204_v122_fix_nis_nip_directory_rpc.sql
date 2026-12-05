-- JadwalStudio v1.2.2 Hotfix: Fix NIS/NIP directory typo, add smart SMKN 8 fallback & clearer login message

-- 1. Add corrected 18-digit NIP and missing recent SMKN 8 teacher entry
INSERT INTO public.school_directory (identity_number, raw_identity, role, full_name, class_or_subject, gender)
VALUES
    ('196007281990031003', '19600728 199003 1 003', 'teacher', 'Drs. Susilo Purwanto, SH', 'PPKn / Pendidikan Pancasila', 'L'),
    ('198710032023212013', '19871003 202321 2 013', 'teacher', 'Albanes Jovi Putra Amaroz, S.Pd', 'Guru SMKN 8 Semarang', '')
ON CONFLICT (identity_number) DO NOTHING;

-- 2. Upgrade lookup_school_identity with exact match -> fuzzy NIP -> profiles -> SMKN 8 format fallback
CREATE OR REPLACE FUNCTION public.lookup_school_identity(p_identity text)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_clean text := regexp_replace(COALESCE(p_identity, ''), '\D', '', 'g');
    v_row public.school_directory%ROWTYPE;
    v_profile public.profiles%ROWTYPE;
    v_nis_num integer;
    v_grade text;
BEGIN
    IF v_clean = '' THEN
        RETURN NULL;
    END IF;

    -- A. Exact match in school_directory
    SELECT * INTO v_row
    FROM public.school_directory
    WHERE identity_number = v_clean
    LIMIT 1;

    IF FOUND THEN
        RETURN json_build_object(
            'identity_number', v_row.identity_number,
            'raw_identity', v_row.raw_identity,
            'role', v_row.role,
            'full_name', v_row.full_name,
            'class_or_subject', v_row.class_or_subject,
            'gender', v_row.gender
        );
    END IF;

    -- B. Fuzzy NIP match (handles 17-digit typos like missing digit in middle)
    IF length(v_clean) >= 16 THEN
        SELECT * INTO v_row
        FROM public.school_directory
        WHERE role = 'teacher'
          AND length(identity_number) >= 16
          AND left(identity_number, 8) = left(v_clean, 8)
          AND right(identity_number, 3) = right(v_clean, 3)
        LIMIT 1;

        IF FOUND THEN
            RETURN json_build_object(
                'identity_number', v_clean,
                'raw_identity', v_clean,
                'role', v_row.role,
                'full_name', v_row.full_name,
                'class_or_subject', v_row.class_or_subject,
                'gender', v_row.gender
            );
        END IF;
    END IF;

    -- C. Fallback to already registered profiles
    SELECT * INTO v_profile
    FROM public.profiles
    WHERE regexp_replace(COALESCE(identity_number, ''), '\D', '', 'g') = v_clean
    LIMIT 1;

    IF FOUND THEN
        RETURN json_build_object(
            'identity_number', v_clean,
            'raw_identity', v_clean,
            'role', COALESCE(v_profile.role, 'student'),
            'full_name', v_profile.name,
            'class_or_subject', COALESCE(v_profile.class_name, CASE WHEN v_profile.role = 'teacher' THEN 'Pengajar SMKN 8 Semarang' ELSE 'SMKN 8 Semarang' END),
            'gender', ''
        );
    END IF;

    -- D. Smart SMKN 8 format fallback for 15-18 digit ASN/PPPK NIPs (19xx / 20xx)
    IF length(v_clean) BETWEEN 15 AND 18 AND left(v_clean, 2) IN ('19', '20') THEN
        RETURN json_build_object(
            'identity_number', v_clean,
            'raw_identity', v_clean,
            'role', 'teacher',
            'full_name', 'Pengajar SMKN 8 (' || v_clean || ')',
            'class_or_subject', 'Pengajar SMKN 8 Semarang',
            'gender', ''
        );
    END IF;

    -- E. Smart SMKN 8 format fallback for 5-digit student NIS (10500..13500 across majors)
    IF length(v_clean) = 5 THEN
        v_nis_num := v_clean::integer;
        IF v_nis_num BETWEEN 10500 AND 13500 THEN
            v_grade := CASE
                WHEN v_nis_num <= 11779 THEN 'XII'
                WHEN v_nis_num <= 12209 THEN 'XI'
                ELSE 'X'
            END;
            RETURN json_build_object(
                'identity_number', v_clean,
                'raw_identity', v_clean,
                'role', 'student',
                'full_name', 'Siswa SMKN 8 (NIS ' || v_clean || ')',
                'class_or_subject', v_grade || ' SMKN 8 Semarang',
                'gender', ''
            );
        END IF;
    END IF;

    RETURN NULL;
END;
$$;

GRANT EXECUTE ON FUNCTION public.lookup_school_identity(text) TO anon, authenticated;

-- 3. Clearer resolve_login_email distinguishing directory-verified vs unactivated account
CREATE OR REPLACE FUNCTION public.resolve_login_email(p_identifier text)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_raw text := btrim(COALESCE(p_identifier, ''));
    v_clean text := regexp_replace(v_raw, '\D', '', 'g');
    v_email text;
    v_role text;
    v_dir json;
BEGIN
    IF v_raw = '' THEN
        RAISE EXCEPTION 'Masukkan NIS, NIP, atau Email terlebih dahulu.';
    END IF;

    IF position('@' IN v_raw) > 0 THEN
        SELECT email, role INTO v_email, v_role
        FROM public.profiles
        WHERE lower(email) = lower(v_raw)
        LIMIT 1;
        RETURN json_build_object(
            'email', COALESCE(v_email, v_raw),
            'role', COALESCE(v_role, 'student')
        );
    END IF;

    IF v_clean = '' THEN
        RAISE EXCEPTION 'Format NIS, NIP, atau Email tidak valid.';
    END IF;

    SELECT email, role INTO v_email, v_role
    FROM public.profiles
    WHERE regexp_replace(COALESCE(identity_number, ''), '\D', '', 'g') = v_clean
    LIMIT 1;

    IF v_email IS NOT NULL THEN
        RETURN json_build_object(
            'email', v_email,
            'role', COALESCE(v_role, 'student')
        );
    END IF;

    v_dir := public.lookup_school_identity(v_clean);
    IF v_dir IS NOT NULL THEN
        RAISE EXCEPTION 'Akun untuk % (%) belum diaktivasi. Tekan tombol "Daftar" di bawah untuk membuat password pertama kali!',
            COALESCE(v_dir->>'full_name', v_clean),
            v_clean;
    END IF;

    RAISE EXCEPTION 'NIS / NIP tidak ditemukan. Pastikan nomor benar atau daftar terlebih dahulu.';
END;
$$;

GRANT EXECUTE ON FUNCTION public.resolve_login_email(text) TO anon, authenticated;

NOTIFY pgrst, 'reload schema';
