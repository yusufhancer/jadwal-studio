-- JadwalStudio v1.2.0 Migration: NIS/NIP Directory, Schedules, Group Progress & Warn, Teacher Classroom

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. Extend existing tables
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS role text NOT NULL DEFAULT 'student',
    ADD COLUMN IF NOT EXISTS identity_number text,
    ADD COLUMN IF NOT EXISTS class_name text;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'profiles_role_check') THEN
        ALTER TABLE public.profiles
            ADD CONSTRAINT profiles_role_check CHECK (role IN ('student', 'teacher'));
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS profiles_identity_number_unique_idx
    ON public.profiles (regexp_replace(identity_number, '\D', '', 'g'))
    WHERE identity_number IS NOT NULL AND btrim(identity_number) <> '';

ALTER TABLE public.tasks
    ADD COLUMN IF NOT EXISTS progress integer NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS reminder_offsets text NOT NULL DEFAULT '4320,1440,60';

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'tasks_progress_range_check') THEN
        ALTER TABLE public.tasks
            ADD CONSTRAINT tasks_progress_range_check CHECK (progress >= 0 AND progress <= 100);
    END IF;
END $$;

UPDATE public.tasks
SET progress = 100
WHERE status = 'Done' AND progress = 0;

UPDATE public.tasks
SET progress = 50
WHERE status IN ('In Progress', 'Review') AND progress = 0;

-- 2. Directory & schedule templates
CREATE TABLE IF NOT EXISTS public.school_directory (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    identity_number text UNIQUE NOT NULL,
    raw_identity text NOT NULL,
    role text NOT NULL CHECK (role IN ('student', 'teacher')),
    full_name text NOT NULL,
    class_or_subject text NOT NULL,
    gender text NOT NULL DEFAULT ''
);

ALTER TABLE public.school_directory ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow read school_directory" ON public.school_directory;
CREATE POLICY "Allow read school_directory"
    ON public.school_directory FOR SELECT
    USING (true);

CREATE TABLE IF NOT EXISTS public.school_schedule_templates (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    target_type text NOT NULL CHECK (target_type IN ('class', 'teacher')),
    target_key text NOT NULL,
    day text NOT NULL,
    start_time text NOT NULL,
    end_time text NOT NULL,
    subject_code text NOT NULL DEFAULT '',
    subject_name text NOT NULL,
    room text NOT NULL DEFAULT '',
    teacher_or_class text NOT NULL DEFAULT ''
);

CREATE UNIQUE INDEX IF NOT EXISTS school_schedule_templates_uniq_idx
    ON public.school_schedule_templates (target_type, target_key, day, start_time, end_time, subject_name);

ALTER TABLE public.school_schedule_templates ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Allow read school_schedule_templates" ON public.school_schedule_templates;
CREATE POLICY "Allow read school_schedule_templates"
    ON public.school_schedule_templates FOR SELECT
    TO authenticated
    USING (true);

-- 3. Group security helper functions (SECURITY DEFINER prevents circular RLS recursion)
CREATE OR REPLACE FUNCTION public.is_group_member_fn(p_group_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.group_members
        WHERE group_id = p_group_id AND user_id = p_uid
    );
$$;

CREATE OR REPLACE FUNCTION public.is_group_owner_fn(p_group_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.groups
        WHERE id = p_group_id AND owner_id = p_uid
    );
$$;

CREATE OR REPLACE FUNCTION public.can_access_task_fn(p_task_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.tasks t
        WHERE t.id = p_task_id
          AND (
              (t.group_id IS NULL AND t.created_by = p_uid)
              OR (t.group_id IS NOT NULL AND public.is_group_member_fn(t.group_id, p_uid))
          )
    );
$$;

CREATE OR REPLACE FUNCTION public.can_manage_task_fn(p_task_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.tasks t
        WHERE t.id = p_task_id
          AND (
              (t.group_id IS NULL AND t.created_by = p_uid)
              OR (t.group_id IS NOT NULL AND public.is_group_owner_fn(t.group_id, p_uid))
          )
    );
$$;

DROP POLICY IF EXISTS "Task members select" ON public.task_members;
CREATE POLICY "Task members select"
    ON public.task_members FOR SELECT
    TO authenticated
    USING (public.can_access_task_fn(task_id, auth.uid()));

DROP POLICY IF EXISTS "Task members write" ON public.task_members;
CREATE POLICY "Task members write"
    ON public.task_members FOR ALL
    TO authenticated
    USING (public.can_manage_task_fn(task_id, auth.uid()))
    WITH CHECK (public.can_manage_task_fn(task_id, auth.uid()));

DROP POLICY IF EXISTS "Task attachments select" ON public.attachments;
CREATE POLICY "Task attachments select"
    ON public.attachments FOR SELECT
    TO authenticated
    USING (public.can_access_task_fn(task_id, auth.uid()));

DROP POLICY IF EXISTS "Task attachments write" ON public.attachments;
CREATE POLICY "Task attachments write"
    ON public.attachments FOR ALL
    TO authenticated
    USING (public.can_access_task_fn(task_id, auth.uid()))
    WITH CHECK (public.can_access_task_fn(task_id, auth.uid()));

-- 4. Task Warnings (Ketua -> Anggota yang ditugaskan)
CREATE TABLE IF NOT EXISTS public.task_warnings (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id uuid NOT NULL REFERENCES public.tasks(id) ON DELETE CASCADE,
    group_id uuid NOT NULL REFERENCES public.groups(id) ON DELETE CASCADE,
    sender_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    target_user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    message text NOT NULL,
    read_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE public.task_warnings ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Warnings view in group" ON public.task_warnings;
CREATE POLICY "Warnings view in group"
    ON public.task_warnings FOR SELECT
    TO authenticated
    USING (public.is_group_member_fn(group_id, auth.uid()));

DROP POLICY IF EXISTS "Warnings send by group owner" ON public.task_warnings;
CREATE POLICY "Warnings send by group owner"
    ON public.task_warnings FOR INSERT
    TO authenticated
    WITH CHECK (sender_id = auth.uid() AND public.is_group_owner_fn(group_id, auth.uid()));

DROP POLICY IF EXISTS "Warnings mark read by target" ON public.task_warnings;
CREATE POLICY "Warnings mark read by target"
    ON public.task_warnings FOR UPDATE
    TO authenticated
    USING (target_user_id = auth.uid());

-- 5. Classroom Tables (Role Guru & Pengumpulan Siswa)
CREATE TABLE IF NOT EXISTS public.classrooms (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    name text NOT NULL,
    subject_name text NOT NULL DEFAULT '',
    description text NOT NULL DEFAULT '',
    invite_code text UNIQUE NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.classroom_members (
    classroom_id uuid NOT NULL REFERENCES public.classrooms(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    joined_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (classroom_id, student_id)
);

CREATE TABLE IF NOT EXISTS public.classroom_tasks (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    classroom_id uuid NOT NULL REFERENCES public.classrooms(id) ON DELETE CASCADE,
    title text NOT NULL,
    description text NOT NULL DEFAULT '',
    notes text NOT NULL DEFAULT '',
    deadline text NOT NULL,
    reminder_offsets text NOT NULL DEFAULT '4320,1440,60',
    attachments jsonb NOT NULL DEFAULT '[]'::jsonb,
    created_by uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.classroom_submissions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    classroom_task_id uuid NOT NULL REFERENCES public.classroom_tasks(id) ON DELETE CASCADE,
    student_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    submission_name text NOT NULL,
    notes text NOT NULL DEFAULT '',
    file_name text NOT NULL,
    file_url text NOT NULL,
    file_mime text NOT NULL DEFAULT 'application/octet-stream',
    file_size bigint NOT NULL DEFAULT 0,
    edit_count integer NOT NULL DEFAULT 0,
    submitted_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (classroom_task_id, student_id)
);

CREATE OR REPLACE FUNCTION public.is_teacher_user(p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.profiles
        WHERE id = p_uid AND role = 'teacher'
    );
$$;

CREATE OR REPLACE FUNCTION public.is_classroom_teacher(p_classroom_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.classrooms
        WHERE id = p_classroom_id AND teacher_id = p_uid
    );
$$;

CREATE OR REPLACE FUNCTION public.is_classroom_member(p_classroom_id uuid, p_uid uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.classroom_members
        WHERE classroom_id = p_classroom_id AND student_id = p_uid
    );
$$;

CREATE OR REPLACE FUNCTION public.classroom_id_for_task(p_task_id uuid)
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
AS $$
    SELECT classroom_id FROM public.classroom_tasks WHERE id = p_task_id LIMIT 1;
$$;

ALTER TABLE public.classrooms ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Classrooms select" ON public.classrooms;
CREATE POLICY "Classrooms select"
    ON public.classrooms FOR SELECT
    TO authenticated
    USING (teacher_id = auth.uid() OR public.is_classroom_member(id, auth.uid()));

DROP POLICY IF EXISTS "Classrooms insert teacher" ON public.classrooms;
CREATE POLICY "Classrooms insert teacher"
    ON public.classrooms FOR INSERT
    TO authenticated
    WITH CHECK (teacher_id = auth.uid() AND public.is_teacher_user(auth.uid()));

DROP POLICY IF EXISTS "Classrooms update teacher" ON public.classrooms;
CREATE POLICY "Classrooms update teacher"
    ON public.classrooms FOR UPDATE
    TO authenticated
    USING (teacher_id = auth.uid());

DROP POLICY IF EXISTS "Classrooms delete teacher" ON public.classrooms;
CREATE POLICY "Classrooms delete teacher"
    ON public.classrooms FOR DELETE
    TO authenticated
    USING (teacher_id = auth.uid());

ALTER TABLE public.classroom_members ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Classroom members select" ON public.classroom_members;
CREATE POLICY "Classroom members select"
    ON public.classroom_members FOR SELECT
    TO authenticated
    USING (student_id = auth.uid() OR public.is_classroom_teacher(classroom_id, auth.uid()));

DROP POLICY IF EXISTS "Classroom members insert self" ON public.classroom_members;
CREATE POLICY "Classroom members insert self"
    ON public.classroom_members FOR INSERT
    TO authenticated
    WITH CHECK (student_id = auth.uid());

DROP POLICY IF EXISTS "Classroom members delete" ON public.classroom_members;
CREATE POLICY "Classroom members delete"
    ON public.classroom_members FOR DELETE
    TO authenticated
    USING (student_id = auth.uid() OR public.is_classroom_teacher(classroom_id, auth.uid()));

ALTER TABLE public.classroom_tasks ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Classroom tasks select" ON public.classroom_tasks;
CREATE POLICY "Classroom tasks select"
    ON public.classroom_tasks FOR SELECT
    TO authenticated
    USING (
        public.is_classroom_teacher(classroom_id, auth.uid())
        OR public.is_classroom_member(classroom_id, auth.uid())
    );

DROP POLICY IF EXISTS "Classroom tasks write teacher" ON public.classroom_tasks;
CREATE POLICY "Classroom tasks write teacher"
    ON public.classroom_tasks FOR ALL
    TO authenticated
    USING (public.is_classroom_teacher(classroom_id, auth.uid()))
    WITH CHECK (public.is_classroom_teacher(classroom_id, auth.uid()) AND created_by = auth.uid());

ALTER TABLE public.classroom_submissions ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Submissions select" ON public.classroom_submissions;
CREATE POLICY "Submissions select"
    ON public.classroom_submissions FOR SELECT
    TO authenticated
    USING (
        student_id = auth.uid()
        OR public.is_classroom_teacher(public.classroom_id_for_task(classroom_task_id), auth.uid())
    );

DROP POLICY IF EXISTS "Submissions insert student" ON public.classroom_submissions;
CREATE POLICY "Submissions insert student"
    ON public.classroom_submissions FOR INSERT
    TO authenticated
    WITH CHECK (
        student_id = auth.uid()
        AND public.is_classroom_member(public.classroom_id_for_task(classroom_task_id), auth.uid())
    );

DROP POLICY IF EXISTS "Submissions update student" ON public.classroom_submissions;
CREATE POLICY "Submissions update student"
    ON public.classroom_submissions FOR UPDATE
    TO authenticated
    USING (student_id = auth.uid())
    WITH CHECK (student_id = auth.uid());

-- Enforce classroom submission deadline (Asia/Jakarta) & max 3 edits server-side
CREATE OR REPLACE FUNCTION public.enforce_classroom_submission_rules()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_deadline text;
    v_deadline_ts timestamptz;
BEGIN
    SELECT deadline INTO v_deadline
    FROM public.classroom_tasks
    WHERE id = NEW.classroom_task_id
    LIMIT 1;

    IF v_deadline IS NULL THEN
        RAISE EXCEPTION 'Tugas kelas tidak ditemukan.';
    END IF;

    IF btrim(v_deadline) ~ '^\d{4}-\d{2}-\d{2}\s+\d{1,2}:\d{2}' THEN
        v_deadline_ts := (
            to_timestamp(substring(btrim(v_deadline) FROM '^\d{4}-\d{2}-\d{2}\s+\d{1,2}:\d{2}'), 'YYYY-MM-DD HH24:MI')::timestamp
            AT TIME ZONE 'Asia/Jakarta'
        );
    ELSIF btrim(v_deadline) ~ '^\d{4}-\d{2}-\d{2}$' THEN
        v_deadline_ts := (
            (btrim(v_deadline) || ' 23:59:59')::timestamp
            AT TIME ZONE 'Asia/Jakarta'
        );
    END IF;

    IF v_deadline_ts IS NOT NULL AND now() > v_deadline_ts THEN
        RAISE EXCEPTION 'Deadline sudah lewat. Pengumpulan atau perubahan tugas tidak diperbolehkan.';
    END IF;

    IF TG_OP = 'INSERT' THEN
        NEW.edit_count := 0;
        NEW.submitted_at := COALESCE(NEW.submitted_at, now());
        NEW.updated_at := now();
    ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.edit_count >= 3 THEN
            RAISE EXCEPTION 'Batas maksimal ubah pengumpulan (3 kali) telah tercapai.';
        END IF;
        NEW.edit_count := OLD.edit_count + 1;
        NEW.submitted_at := OLD.submitted_at;
        NEW.updated_at := now();
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_enforce_classroom_submission_rules ON public.classroom_submissions;
CREATE TRIGGER trg_enforce_classroom_submission_rules
    BEFORE INSERT OR UPDATE ON public.classroom_submissions
    FOR EACH ROW
    EXECUTE FUNCTION public.enforce_classroom_submission_rules();

-- 6. Storage Bucket for Classroom Attachments & Submissions (max 25 MB, all file types)
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES ('classroom_files', 'classroom_files', true, 26214400, NULL)
ON CONFLICT (id) DO UPDATE
SET public = true,
    file_size_limit = 26214400,
    allowed_mime_types = NULL;

DROP POLICY IF EXISTS "Classroom files public read" ON storage.objects;
CREATE POLICY "Classroom files public read"
    ON storage.objects FOR SELECT
    USING (bucket_id = 'classroom_files');

DROP POLICY IF EXISTS "Classroom files auth upload" ON storage.objects;
CREATE POLICY "Classroom files auth upload"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (bucket_id = 'classroom_files');

DROP POLICY IF EXISTS "Classroom files auth update" ON storage.objects;
CREATE POLICY "Classroom files auth update"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (bucket_id = 'classroom_files' AND owner = auth.uid());

DROP POLICY IF EXISTS "Classroom files auth delete" ON storage.objects;
CREATE POLICY "Classroom files auth delete"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (bucket_id = 'classroom_files' AND owner = auth.uid());

-- 7. Triggers & Auth/Classroom RPCs
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_role text := COALESCE(NULLIF(NEW.raw_user_meta_data->>'role', ''), 'student');
    v_identity text := NULLIF(regexp_replace(COALESCE(NEW.raw_user_meta_data->>'identity_number', ''), '\D', '', 'g'), '');
    v_class text := NULLIF(btrim(COALESCE(NEW.raw_user_meta_data->>'class_name', '')), '');
BEGIN
    IF v_role NOT IN ('student', 'teacher') THEN
        v_role := 'student';
    END IF;

    INSERT INTO public.profiles (id, name, email, photo_url, role, identity_number, class_name)
    VALUES (
        NEW.id,
        COALESCE(NULLIF(NEW.raw_user_meta_data->>'name', ''), split_part(NEW.email, '@', 1)),
        NEW.email,
        NULL,
        v_role,
        v_identity,
        v_class
    )
    ON CONFLICT (id) DO UPDATE
    SET name = EXCLUDED.name,
        email = EXCLUDED.email,
        role = EXCLUDED.role,
        identity_number = COALESCE(EXCLUDED.identity_number, public.profiles.identity_number),
        class_name = COALESCE(EXCLUDED.class_name, public.profiles.class_name),
        updated_at = now();
    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION public.lookup_school_identity(p_identity text)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_clean text := regexp_replace(COALESCE(p_identity, ''), '\D', '', 'g');
    v_row public.school_directory%ROWTYPE;
BEGIN
    IF v_clean = '' THEN
        RETURN NULL;
    END IF;
    SELECT * INTO v_row
    FROM public.school_directory
    WHERE identity_number = v_clean
    LIMIT 1;

    IF NOT FOUND THEN
        RETURN NULL;
    END IF;

    RETURN json_build_object(
        'identity_number', v_row.identity_number,
        'raw_identity', v_row.raw_identity,
        'role', v_row.role,
        'full_name', v_row.full_name,
        'class_or_subject', v_row.class_or_subject,
        'gender', v_row.gender
    );
END;
$$;

GRANT EXECUTE ON FUNCTION public.lookup_school_identity(text) TO anon, authenticated;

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

    IF v_email IS NULL THEN
        RAISE EXCEPTION 'NIS / NIP belum terdaftar. Silakan daftar akun terlebih dahulu.';
    END IF;

    RETURN json_build_object(
        'email', v_email,
        'role', COALESCE(v_role, 'student')
    );
END;
$$;

GRANT EXECUTE ON FUNCTION public.resolve_login_email(text) TO anon, authenticated;

CREATE OR REPLACE FUNCTION public.join_classroom_by_code(p_code text)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_uid uuid := auth.uid();
    v_clean text := upper(btrim(COALESCE(p_code, '')));
    v_class public.classrooms%ROWTYPE;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Harus masuk akun terlebih dahulu.';
    END IF;

    IF v_clean LIKE '%/CLASS/%' THEN
        v_clean := split_part(v_clean, '/CLASS/', 2);
    END IF;

    SELECT * INTO v_class
    FROM public.classrooms
    WHERE upper(invite_code) = v_clean
    LIMIT 1;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Kode atau tautan kelas tidak ditemukan.';
    END IF;

    IF v_class.teacher_id = v_uid THEN
        RAISE EXCEPTION 'Anda adalah pengajar pemilik kelas ini.';
    END IF;

    INSERT INTO public.classroom_members (classroom_id, student_id)
    VALUES (v_class.id, v_uid)
    ON CONFLICT (classroom_id, student_id) DO NOTHING;

    RETURN json_build_object('id', v_class.id, 'name', v_class.name);
END;
$$;

GRANT EXECUTE ON FUNCTION public.join_classroom_by_code(text) TO authenticated;

CREATE OR REPLACE FUNCTION public.sync_school_schedule()
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_uid uuid := auth.uid();
    v_profile public.profiles%ROWTYPE;
    v_tpl RECORD;
    v_subject_id uuid;
    v_inserted integer := 0;
    v_target_type text;
    v_match_key text;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Harus masuk akun terlebih dahulu.';
    END IF;

    SELECT * INTO v_profile FROM public.profiles WHERE id = v_uid;
    IF NOT FOUND THEN
        RETURN json_build_object('inserted', 0, 'message', 'Profil tidak ditemukan.');
    END IF;

    v_target_type := CASE WHEN v_profile.role = 'teacher' THEN 'teacher' ELSE 'class' END;

    IF v_target_type = 'class' THEN
        v_match_key := upper(btrim(COALESCE(v_profile.class_name, '')));
        IF v_match_key = '' THEN
            RETURN json_build_object('inserted', 0, 'message', 'Kelas profil kosong.');
        END IF;

        FOR v_tpl IN
            SELECT * FROM public.school_schedule_templates
            WHERE target_type = 'class' AND upper(target_key) = v_match_key
        LOOP
            SELECT id INTO v_subject_id
            FROM public.subjects
            WHERE user_id = v_uid AND lower(name) = lower(v_tpl.subject_name)
            LIMIT 1;

            IF v_subject_id IS NULL THEN
                INSERT INTO public.subjects (user_id, name)
                VALUES (v_uid, v_tpl.subject_name)
                RETURNING id INTO v_subject_id;
            END IF;

            IF NOT EXISTS (
                SELECT 1 FROM public.schedules
                WHERE user_id = v_uid
                  AND subject_id = v_subject_id
                  AND day = v_tpl.day
                  AND start_time = v_tpl.start_time
                  AND end_time = v_tpl.end_time
            ) THEN
                INSERT INTO public.schedules (user_id, subject_id, day, start_time, end_time, room, teacher, note)
                VALUES (
                    v_uid,
                    v_subject_id,
                    v_tpl.day,
                    v_tpl.start_time,
                    v_tpl.end_time,
                    v_tpl.room,
                    v_tpl.teacher_or_class,
                    'Jadwal SMKN 8 (' || v_match_key || ')'
                );
                v_inserted := v_inserted + 1;
            END IF;
        END LOOP;
    ELSE
        -- Match teacher core name (strips titles) against template target_key
        v_match_key := regexp_replace(lower(COALESCE(v_profile.name, '')), '[^a-z ]', ' ', 'g');
        v_match_key := regexp_replace(v_match_key, '\b(drs|dra|dr|h|hj|s pd i|s pd|s kom|s ag|s t|s kep|ners|s s|s h|sh|m pd|m si|m kom|m eng|m t|m pssp|m par|mm|ba|gr|mpd|msi)\b', ' ', 'g');
        v_match_key := btrim(regexp_replace(v_match_key, '\s+', ' ', 'g'));

        IF v_match_key = '' THEN
            RETURN json_build_object('inserted', 0, 'message', 'Nama pengajar kosong.');
        END IF;

        FOR v_tpl IN
            SELECT * FROM public.school_schedule_templates
            WHERE target_type = 'teacher'
              AND (
                  lower(target_key) = v_match_key
                  OR position(v_match_key IN lower(target_key)) > 0
                  OR position(lower(target_key) IN v_match_key) > 0
              )
        LOOP
            SELECT id INTO v_subject_id
            FROM public.subjects
            WHERE user_id = v_uid AND lower(name) = lower(v_tpl.subject_name)
            LIMIT 1;

            IF v_subject_id IS NULL THEN
                INSERT INTO public.subjects (user_id, name)
                VALUES (v_uid, v_tpl.subject_name)
                RETURNING id INTO v_subject_id;
            END IF;

            IF NOT EXISTS (
                SELECT 1 FROM public.schedules
                WHERE user_id = v_uid
                  AND subject_id = v_subject_id
                  AND day = v_tpl.day
                  AND start_time = v_tpl.start_time
                  AND end_time = v_tpl.end_time
                  AND note = v_tpl.teacher_or_class
            ) THEN
                INSERT INTO public.schedules (user_id, subject_id, day, start_time, end_time, room, teacher, note)
                VALUES (
                    v_uid,
                    v_subject_id,
                    v_tpl.day,
                    v_tpl.start_time,
                    v_tpl.end_time,
                    v_tpl.room,
                    v_tpl.teacher_or_class,
                    v_tpl.teacher_or_class
                );
                v_inserted := v_inserted + 1;
            END IF;
        END LOOP;
    END IF;

    RETURN json_build_object('inserted', v_inserted);
END;
$$;

GRANT EXECUTE ON FUNCTION public.sync_school_schedule() TO authenticated;

-- 8. Updated get_app_state() returning role, NIS/NIP, progress, assigneeIds, warnings, and classrooms
CREATE OR REPLACE FUNCTION public.get_app_state()
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
AS $function$
DECLARE
    current_uid UUID := auth.uid();
    result JSON;
BEGIN
    SELECT json_build_object(
        'user', (
            SELECT json_build_object(
                'id', p.id,
                'name', p.name,
                'email', p.email,
                'photo', p.photo_url,
                'role', COALESCE(p.role, 'student'),
                'identity_number', COALESCE(p.identity_number, ''),
                'class_name', COALESCE(p.class_name, '')
            )
            FROM public.profiles p
            WHERE p.id = current_uid
        ),
        'subjects', COALESCE((
            SELECT json_agg(json_build_object('id', s.id, 'name', s.name))
            FROM public.subjects s
            WHERE s.user_id = current_uid
        ), '[]'::json),
        'groups', COALESCE((
            SELECT json_agg(json_build_object(
                'id', g.id,
                'name', g.name,
                'description', g.description,
                'owner_id', g.owner_id,
                'invite_code', g.invite_code,
                'members', (
                    SELECT COALESCE(json_agg(json_build_object(
                        'id', mp.id,
                        'name', mp.name,
                        'email', mp.email,
                        'photo', mp.photo_url,
                        'role', gm.role,
                        'class_name', COALESCE(mp.class_name, ''),
                        'identity_number', COALESCE(mp.identity_number, '')
                    )), '[]'::json)
                    FROM public.group_members gm
                    JOIN public.profiles mp ON mp.id = gm.user_id
                    WHERE gm.group_id = g.id
                )
            ))
            FROM public.groups g
            WHERE g.id IN (SELECT group_id FROM public.group_members WHERE user_id = current_uid)
        ), '[]'::json),
        'tasks', COALESCE((
            SELECT json_agg(json_build_object(
                'id', t.id,
                'title', t.title,
                'subject', COALESCE(sub.name, 'Umum'),
                'subject_id', t.subject_id,
                'group_id', t.group_id,
                'created_by', t.created_by,
                'created_at', t.created_at,
                'priority', t.priority,
                'status', t.status,
                'progress', COALESCE(t.progress, CASE WHEN t.status = 'Done' THEN 100 ELSE 0 END),
                'reminder_offsets', COALESCE(t.reminder_offsets, '4320,1440,60'),
                'deadline', t.deadline,
                'description', t.description,
                'notes', t.notes,
                'assigneeIds', COALESCE((
                    SELECT json_agg(tm.user_id)
                    FROM public.task_members tm
                    WHERE tm.task_id = t.id
                ), '[]'::json),
                'attachments', COALESCE((
                    SELECT json_agg(json_build_object(
                        'id', a.id,
                        'name', a.name,
                        'mime', a.mime,
                        'size', a.size
                    ))
                    FROM public.attachments a
                    WHERE a.task_id = t.id
                ), '[]'::json)
            ))
            FROM public.tasks t
            LEFT JOIN public.subjects sub ON sub.id = t.subject_id
            WHERE (t.group_id IS NULL AND t.created_by = current_uid)
               OR (t.group_id IS NOT NULL AND t.group_id IN (SELECT group_id FROM public.group_members WHERE user_id = current_uid))
        ), '[]'::json),
        'warnings', COALESCE((
            SELECT json_agg(json_build_object(
                'id', w.id,
                'task_id', w.task_id,
                'task_title', tk.title,
                'group_id', w.group_id,
                'group_name', COALESCE(gr.name, ''),
                'sender_id', w.sender_id,
                'sender_name', sp.name,
                'target_user_id', w.target_user_id,
                'target_user_name', tp.name,
                'message', w.message,
                'read_at', w.read_at,
                'created_at', w.created_at
            ) ORDER BY w.created_at DESC)
            FROM public.task_warnings w
            JOIN public.tasks tk ON tk.id = w.task_id
            JOIN public.profiles sp ON sp.id = w.sender_id
            JOIN public.profiles tp ON tp.id = w.target_user_id
            LEFT JOIN public.groups gr ON gr.id = w.group_id
            WHERE w.target_user_id = current_uid OR w.sender_id = current_uid
        ), '[]'::json),
        'schedules', COALESCE((
            SELECT json_agg(json_build_object(
                'id', sc.id,
                'subject', COALESCE(sub.name, 'Pelajaran'),
                'day', sc.day,
                'start_time', sc.start_time,
                'end_time', sc.end_time,
                'room', sc.room,
                'teacher', sc.teacher,
                'note', sc.note
            ))
            FROM public.schedules sc
            LEFT JOIN public.subjects sub ON sub.id = sc.subject_id
            WHERE sc.user_id = current_uid
        ), '[]'::json),
        'classrooms', COALESCE((
            SELECT json_agg(json_build_object(
                'id', c.id,
                'teacher_id', c.teacher_id,
                'teacher_name', COALESCE(tp.name, 'Pengajar'),
                'name', c.name,
                'subject_name', c.subject_name,
                'description', c.description,
                'invite_code', c.invite_code,
                'created_at', c.created_at,
                'member_count', (SELECT count(*) FROM public.classroom_members cm WHERE cm.classroom_id = c.id),
                'members', COALESCE((
                    SELECT json_agg(json_build_object(
                        'id', mp.id,
                        'name', mp.name,
                        'identity_number', COALESCE(mp.identity_number, ''),
                        'class_name', COALESCE(mp.class_name, ''),
                        'joined_at', cm.joined_at
                    ) ORDER BY mp.name ASC)
                    FROM public.classroom_members cm
                    JOIN public.profiles mp ON mp.id = cm.student_id
                    WHERE cm.classroom_id = c.id
                ), '[]'::json),
                'tasks', COALESCE((
                    SELECT json_agg(json_build_object(
                        'id', ct.id,
                        'classroom_id', ct.classroom_id,
                        'title', ct.title,
                        'description', ct.description,
                        'notes', ct.notes,
                        'deadline', ct.deadline,
                        'reminder_offsets', ct.reminder_offsets,
                        'attachments', ct.attachments,
                        'created_by', ct.created_by,
                        'created_at', ct.created_at,
                        'submission_count', (SELECT count(*) FROM public.classroom_submissions cs WHERE cs.classroom_task_id = ct.id),
                        'my_submission', (
                            SELECT json_build_object(
                                'id', ms.id,
                                'submission_name', ms.submission_name,
                                'notes', ms.notes,
                                'file_name', ms.file_name,
                                'file_url', ms.file_url,
                                'file_mime', ms.file_mime,
                                'file_size', ms.file_size,
                                'edit_count', ms.edit_count,
                                'submitted_at', ms.submitted_at,
                                'updated_at', ms.updated_at
                            )
                            FROM public.classroom_submissions ms
                            WHERE ms.classroom_task_id = ct.id AND ms.student_id = current_uid
                            LIMIT 1
                        ),
                        'submissions', CASE WHEN c.teacher_id = current_uid THEN COALESCE((
                            SELECT json_agg(json_build_object(
                                'id', s.id,
                                'student_id', s.student_id,
                                'student_name', sp.name,
                                'student_nis', COALESCE(sp.identity_number, ''),
                                'student_class', COALESCE(sp.class_name, ''),
                                'submission_name', s.submission_name,
                                'notes', s.notes,
                                'file_name', s.file_name,
                                'file_url', s.file_url,
                                'file_mime', s.file_mime,
                                'file_size', s.file_size,
                                'edit_count', s.edit_count,
                                'submitted_at', s.submitted_at,
                                'updated_at', s.updated_at
                            ) ORDER BY s.submitted_at DESC)
                            FROM public.classroom_submissions s
                            JOIN public.profiles sp ON sp.id = s.student_id
                            WHERE s.classroom_task_id = ct.id
                        ), '[]'::json) ELSE '[]'::json END
                    ) ORDER BY ct.deadline ASC)
                    FROM public.classroom_tasks ct
                    WHERE ct.classroom_id = c.id
                ), '[]'::json)
            ) ORDER BY c.created_at DESC)
            FROM public.classrooms c
            JOIN public.profiles tp ON tp.id = c.teacher_id
            WHERE c.teacher_id = current_uid
               OR public.is_classroom_member(c.id, current_uid)
        ), '[]'::json)
    ) INTO result;

    RETURN result;
END;
$function$;
