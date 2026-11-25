package com.vidyalayaa.app.data.repo

import com.vidyalayaa.app.data.model.Me

/**
 * Decides which workspace `/me` describes.
 *
 * The API only returns an active `school` when the request carries a valid
 * `X-School-Id` header, or when the account belongs to exactly one school.
 * Multi-school accounts therefore need an explicit selection instead of being
 * mistaken for accounts without any school.
 */
sealed interface WorkspaceSelection {
    /** A workspace is resolved and can be opened immediately. */
    data class Active(val me: Me) : WorkspaceSelection

    /** The account has memberships but no stored choice (or a new choice is needed). */
    data class Choose(val me: Me) : WorkspaceSelection

    /** Persist this school and reload `/me` with `X-School-Id`. */
    data class Select(val schoolId: String) : WorkspaceSelection

    /** The account genuinely has no school membership. */
    data class Empty(val me: Me) : WorkspaceSelection
}

fun decideWorkspace(me: Me, storedSchoolId: String): WorkspaceSelection {
    if (me.school != null || me.isSuperAdmin) return WorkspaceSelection.Active(me)
    if (me.memberships.isEmpty()) return WorkspaceSelection.Empty(me)
    val stored = storedSchoolId.trim()
    if (stored.isEmpty() && me.memberships.size > 1) return WorkspaceSelection.Choose(me)
    val chosen = me.memberships.firstOrNull { it.schoolId == stored }
        ?: me.memberships.first()
    return WorkspaceSelection.Select(chosen.schoolId)
}
