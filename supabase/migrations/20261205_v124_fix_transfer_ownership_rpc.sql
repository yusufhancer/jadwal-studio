-- Migration v1.2.4: RPC SECURITY DEFINER untuk transfer kepemilikan kelompok secara atomik
-- Memperbaiki kegagalan RLS UPDATE pada public.groups ("Groups update owner" tidak punya WITH CHECK
-- dan tidak memperbarui role owner/member pada public.group_members).

CREATE OR REPLACE FUNCTION public.transfer_group_ownership(
    p_group_id uuid,
    p_new_owner_id uuid
)
RETURNS json
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid uuid := auth.uid();
    v_owner_id uuid;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Autentikasi diperlukan untuk mentransfer kepemilikan.';
    END IF;

    SELECT owner_id INTO v_owner_id
    FROM public.groups
    WHERE id = p_group_id;

    IF v_owner_id IS NULL THEN
        RAISE EXCEPTION 'Kelompok tidak ditemukan.';
    END IF;

    IF v_owner_id <> v_uid THEN
        RAISE EXCEPTION 'Hanya Ketua Kelompok (Owner) saat ini yang dapat mentransfer kepemilikan.';
    END IF;

    IF p_new_owner_id IS NULL OR p_new_owner_id = v_uid THEN
        RAISE EXCEPTION 'Pilih anggota lain sebagai pemilik baru kelompok.';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM public.group_members
        WHERE group_id = p_group_id
          AND user_id = p_new_owner_id
    ) THEN
        RAISE EXCEPTION 'Pengguna tujuan bukan anggota kelompok ini.';
    END IF;

    UPDATE public.groups
    SET owner_id = p_new_owner_id
    WHERE id = p_group_id;

    UPDATE public.group_members
    SET role = 'member'
    WHERE group_id = p_group_id
      AND role = 'owner';

    UPDATE public.group_members
    SET role = 'owner'
    WHERE group_id = p_group_id
      AND user_id = p_new_owner_id;

    RETURN json_build_object(
        'id', p_group_id,
        'owner_id', p_new_owner_id
    );
END;
$$;

REVOKE ALL ON FUNCTION public.transfer_group_ownership(uuid, uuid) FROM PUBLIC;
REVOKE ALL ON FUNCTION public.transfer_group_ownership(uuid, uuid) FROM anon;
GRANT EXECUTE ON FUNCTION public.transfer_group_ownership(uuid, uuid) TO authenticated;

NOTIFY pgrst, 'reload schema';
