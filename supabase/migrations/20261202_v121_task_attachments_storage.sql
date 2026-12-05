-- JadwalStudio v1.2.1 Migration: Return storage_path and public url on task attachments in get_app_state()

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
