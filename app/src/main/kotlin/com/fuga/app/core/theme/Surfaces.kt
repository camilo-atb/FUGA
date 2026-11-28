package com.fuga.app.core.theme

/**
 * Surface roles of visual pass 1. A role says what a card is for, not how it looks. Since task 19.3 they map onto the
 * three surface types of the steering (section 5) through [kind]:
 *
 * - [Intention] is the Intention surface (`intencionContenedor`, 28 dp, at most one per screen).
 * - [Neutral] and [Setup] are the base surface (`superficie`, 20 dp, no border; Setup lost its primary-colored border).
 * - [State] is also drawn as a base surface for now; the detection state itself becomes a chip on Home in task 19.4
 *   (`StateChip` already exists).
 *
 * The third type, the row, has no role: lists use `ListRow` directly.
 */
enum class SurfaceRole { Neutral, State, Intention, Setup }

enum class SurfaceKind { Intention, Base }

fun SurfaceRole.kind(): SurfaceKind = if (this == SurfaceRole.Intention) SurfaceKind.Intention else SurfaceKind.Base
