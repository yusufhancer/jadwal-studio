package com.jadwalstudio.app

enum class ScreenTransitionKind {
    FADE,
    TAB_NEXT,
    TAB_PREV,
    FORWARD,
    BACK
}

internal fun groupReturnDestination(origin: Screen): Screen = when (origin) {
    Screen.HOME, Screen.TASKS, Screen.GROUPS -> origin
    Screen.CREATE_GROUP -> Screen.GROUPS
    else -> Screen.TASKS
}

internal fun backDestination(
    screen: Screen,
    taskOrigin: Screen,
    groupOrigin: Screen,
    groupsOrigin: Screen,
    addTaskOrigin: Screen
): Screen = when (screen) {
    Screen.LOGIN, Screen.REGISTER, Screen.FORGOT_PASSWORD -> Screen.LOGIN
    Screen.OTP_RECOVERY -> Screen.FORGOT_PASSWORD
    Screen.RESET_PASSWORD -> Screen.LOGIN
    Screen.TASK_EDIT -> taskOrigin
    Screen.TASK_DETAIL -> Screen.TASKS
    Screen.ADD_TASK_CHOICE -> addTaskOrigin
    Screen.ADD_TASK_INDIVIDUAL -> Screen.ADD_TASK_CHOICE
    Screen.ADD_TASK_GROUP, Screen.GROUP_MEMBERS, Screen.GROUP_INVITE, Screen.GROUP_LOGS, Screen.ALL_GROUP_TASKS -> Screen.GROUP_DETAIL
    Screen.GROUP_DETAIL -> groupOrigin
    Screen.CREATE_GROUP -> Screen.GROUPS
    Screen.GROUPS -> groupsOrigin
    Screen.ADD_SCHEDULE, Screen.ADD_EVENT -> Screen.SCHEDULE
    Screen.TRANSFER_OWNERSHIP -> Screen.GROUP_DETAIL
    else -> Screen.HOME
}

private val tabOrder = mapOf(
    Screen.HOME to 0,
    Screen.TASKS to 1,
    Screen.SCHEDULE to 2
)

internal fun resolveScreenTransition(
    from: Screen,
    to: Screen,
    navigatingBack: Boolean
): ScreenTransitionKind {
    val fromTab = tabOrder[from]
    val toTab = tabOrder[to]
    return when {
        from == Screen.SPLASH -> ScreenTransitionKind.FADE
        fromTab != null && toTab != null ->
            if (toTab >= fromTab) ScreenTransitionKind.TAB_NEXT else ScreenTransitionKind.TAB_PREV
        navigatingBack -> ScreenTransitionKind.BACK
        from == Screen.REGISTER && to == Screen.LOGIN -> ScreenTransitionKind.BACK
        to == Screen.LOGIN && from !in setOf(Screen.SPLASH, Screen.ONBOARDING, Screen.REGISTER) ->
            ScreenTransitionKind.FADE
        else -> ScreenTransitionKind.FORWARD
    }
}
