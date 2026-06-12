package com.example.util

import com.example.model.MemberModel

/**
 * Calculates the total active singing seconds for a [member] up to time [t].
 */
fun calculateActiveSeconds(member: MemberModel, t: Float): Float {
    var sum = 0f
    member.clips.forEach { clip ->
        val intersection = kotlin.math.max(0f, kotlin.math.min(t, clip.start + clip.duration) - clip.start)
        sum += intersection
    }
    return sum
}

/**
 * Calculates the total active singing seconds across all [members] up to time [t].
 */
fun calculateTotalActiveSeconds(members: List<MemberModel>, t: Float): Float {
    var total = 0f
    members.forEach { m ->
        total += calculateActiveSeconds(m, t)
    }
    return total
}

/**
 * Returns true if the member has any clip active at time [t].
 */
fun isMemberActiveAtPlayhead(member: MemberModel, t: Float): Boolean {
    return member.clips.any { clip ->
        t >= clip.start && t <= (clip.start + clip.duration)
    }
}

/**
 * Returns true if the member has an adlib clip active at time [t].
 */
fun isMemberAdlibActiveAtPlayhead(member: MemberModel, t: Float): Boolean {
    return member.clips.any { clip ->
        clip.isAdlib && t >= clip.start && t <= (clip.start + clip.duration)
    }
}
