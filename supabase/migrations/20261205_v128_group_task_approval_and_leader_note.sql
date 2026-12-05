-- JadwalStudio v1.2.8 Migration:
-- 1. Tambah kolom approval_status, leader_note, submitted_by, submitted_at, reviewed_at di public.tasks
-- 2. Trigger normalisasi status submit 100% (pending) pada tugas kelompok
-- 3. RPC SECURITY DEFINER review_group_task (accept, deny -> 0%, cancel/batal -> pending, note)
-- 4. Update get_app_state() mengembalikan field review & leader_note

ALTER TABLE public.tasks
    ADD COLUMN IF NOT EXISTS approval_status text NOT NULL DEFAULT 'none',
    ADD COLUMN IF NOT EXISTS leader_note text NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS submitted_by uuid REFERENCES auth.users(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS submitted_at timestamptz,
    ADD COLUMN IF NOT EXISTS reviewed_at timestamptz;

ALTER TABLE public.tasks
    DROP CONSTRAINT IF EXISTS tasks_approval_status_check;

ALTER TABLE public.tasks
    ADD CONSTRAINT tasks_approval_status_check
    CHECK (approval_status IN ('none', 'pending', 'approved', 'rejected'));

-- Tugas kelompok lama yang sudah 100% sebelum v1.2.8 dianggap sudah diterima agar tidak mendadak stuck pending.
UPDATE public.tasks
SET approval_status = 'approved'
WHERE group_id IS NOT NULL
  AND progress >= 100
  AND approval_status = 'none';

CREATE OR REPLACE FUNCTION public.sync_group_task_approval_meta()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.group_id IS NOT NULL THEN
        IF NEW.progress < 100 AND NEW.approval_status IN ('pending', 'approved') THEN
            NEW.approval_status := 'none';
        END IF;

        IF NEW.approval_status = 'pending' AND NEW.progress >= 100 THEN
            IF TG_OP = 'INSERT' OR COALESCE(OLD.approval_status, 'none') <> 'pending' OR OLD.submitted_at IS NULL THEN
                NEW.submitted_at := now();
            END IF;
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_tasks_group_submission_meta ON public.tasks;
CREATE TRIGGER trg_tasks_group_submission_meta
BEFORE INSERT OR UPDATE ON public.tasks
FOR EACH ROW
EXECUTE FUNCTION public.sync_group_task_approval_meta();

CREATE OR REPLACE FUNCTION public.review_group_task(
    p_task_id uuid,
    p_action text,
    p_leader_note text DEFAULT NULL
)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid uuid := auth.uid();
    v_task public.tasks%ROWTYPE;
    v_owner_id uuid;
    v_action text := lower(COALESCE(p_action, ''));
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Autentikasi diperlukan.';
    END IF;

    SELECT * INTO v_task
    FROM public.tasks
    WHERE id = p_task_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Tugas tidak ditemukan.';
    END IF;

    IF v_task.group_id IS NULL THEN
        RAISE EXCEPTION 'Review hanya berlaku untuk tugas kelompok.';
    END IF;

    SELECT g.owner_id INTO v_owner_id
    FROM public.groups g
    WHERE g.id = v_task.group_id;

    IF v_owner_id IS DISTINCT FROM v_uid THEN
        RAISE EXCEPTION 'Hanya Ketua Kelompok yang dapat mereview tugas atau mengubah Note Ketua.';
    END IF;

    IF v_action = 'accept' THEN
        IF v_task.progress < 100 THEN
            RAISE EXCEPTION 'Tugas belum mencapai progres 100%%.';
        END IF;
        UPDATE public.tasks
        SET approval_status = 'approved',
            progress = 100,
            status = 'Done',
            leader_note = COALESCE(p_leader_note, leader_note),
            reviewed_at = now(),
            updated_at = now()
        WHERE id = p_task_id
        RETURNING * INTO v_task;
    ELSIF v_action = 'cancel' THEN
        IF v_task.approval_status <> 'approved' THEN
            RAISE EXCEPTION 'Hanya tugas berstatus Diterima yang bisa dibatalkan ke Pending.';
        END IF;
        UPDATE public.tasks
        SET approval_status = 'pending',
            progress = 100,
            status = 'Done',
            leader_note = COALESCE(p_leader_note, leader_note),
            reviewed_at = now(),
            updated_at = now()
        WHERE id = p_task_id
        RETURNING * INTO v_task;
    ELSIF v_action = 'deny' THEN
        UPDATE public.tasks
        SET approval_status = 'rejected',
            progress = 0,
            status = 'To Do',
            leader_note = COALESCE(p_leader_note, leader_note),
            reviewed_at = now(),
            updated_at = now()
        WHERE id = p_task_id
        RETURNING * INTO v_task;
    ELSIF v_action = 'note' THEN
        UPDATE public.tasks
        SET leader_note = COALESCE(p_leader_note, leader_note),
            updated_at = now()
        WHERE id = p_task_id
        RETURNING * INTO v_task;
    ELSE
        RAISE EXCEPTION 'Aksi review tidak dikenal: %', p_action;
    END IF;

    RETURN json_build_object(
        'id', v_task.id,
        'progress', v_task.progress,
        'status', v_task.status,
        'approval_status', v_task.approval_status,
        'leader_note', COALESCE(v_task.leader_note, ''),
        'reviewed_at', v_task.reviewed_at
    );
END;
$$;

REVOKE ALL ON FUNCTION public.review_group_task(uuid, text, text) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.review_group_task(uuid, text, text) FROM anon;
GRANT EXECUTE ON FUNCTION public.review_group_task(uuid, text, text) TO authenticated;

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
                'updated_at', t.updated_at,
                'priority', t.priority,
                'status', t.status,
                'progress', COALESCE(t.progress, CASE WHEN t.status = 'Done' THEN 100 ELSE 0 END),
                'approval_status', COALESCE(t.approval_status, 'none'),
                'leader_note', COALESCE(t.leader_note, ''),
                'submitted_by', COALESCE(t.submitted_by::text, ''),
                'submitted_by_name', COALESCE((SELECT sp.name FROM public.profiles sp WHERE sp.id = t.submitted_by), ''),
                'submitted_at', t.submitted_at,
                'reviewed_at', t.reviewed_at,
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
                        'size', a.size,
                        'storage_path', a.storage_path,
                        'url', 'https://ppdsgwcdbdhplokzzkxu.supabase.co/storage/v1/object/public/attachments/' || a.storage_path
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

NOTIFY pgrst, 'reload schema';
