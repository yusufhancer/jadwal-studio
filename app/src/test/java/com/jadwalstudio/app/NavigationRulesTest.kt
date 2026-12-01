package com.jadwalstudio.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationRulesTest {
    private fun back(screen: Screen, group: Screen = Screen.TASKS, groups: Screen = Screen.TASKS,
                     add: Screen = Screen.TASKS, task: Screen = Screen.TASK_DETAIL) =
        backDestination(screen, task, group, groups, add)

    @Test fun groupOpenedFromTasksReturnsToTasks() {
        assertEquals(Screen.TASKS, back(Screen.GROUP_DETAIL, groupReturnDestination(Screen.TASKS)))
    }
    @Test fun groupOpenedFromDashboardReturnsToDashboard() {
        assertEquals(Screen.HOME, back(Screen.GROUP_DETAIL, groupReturnDestination(Screen.HOME)))
    }
    @Test fun createdGroupDoesNotReopenCreateForm() {
        assertEquals(Screen.GROUPS, back(Screen.GROUP_DETAIL, groupReturnDestination(Screen.CREATE_GROUP)))
    }
    @Test fun groupListAndAddChoiceRememberOrigins() {
        assertEquals(Screen.ADD_TASK_CHOICE, back(Screen.GROUPS, groups = Screen.ADD_TASK_CHOICE))
        assertEquals(Screen.TASK_DETAIL, back(Screen.ADD_TASK_CHOICE, add = Screen.TASK_DETAIL))
    }
    @Test fun nestedGroupPagesReturnToDetail() {
        listOf(Screen.GROUP_MEMBERS, Screen.GROUP_INVITE, Screen.GROUP_LOGS, Screen.ADD_TASK_GROUP, Screen.ALL_GROUP_TASKS).forEach {
            assertEquals(Screen.GROUP_DETAIL, back(it))
        }
    }
    @Test fun taskEditorReturnsToItsOrigin() {
        listOf(Screen.TASKS, Screen.TASK_DETAIL, Screen.GROUP_DETAIL).forEach {
            assertEquals(it, back(Screen.TASK_EDIT, task = it))
        }
    }
    @Test fun screenTransitionsMatchNavigationDirection() {
        assertEquals(ScreenTransitionKind.FADE, resolveScreenTransition(Screen.SPLASH, Screen.ONBOARDING, false))
        assertEquals(ScreenTransitionKind.FADE, resolveScreenTransition(Screen.SPLASH, Screen.HOME, false))
        assertEquals(ScreenTransitionKind.TAB_NEXT, resolveScreenTransition(Screen.HOME, Screen.TASKS, false))
        assertEquals(ScreenTransitionKind.TAB_NEXT, resolveScreenTransition(Screen.TASKS, Screen.SCHEDULE, false))
        assertEquals(ScreenTransitionKind.TAB_PREV, resolveScreenTransition(Screen.SCHEDULE, Screen.HOME, false))
        assertEquals(ScreenTransitionKind.FORWARD, resolveScreenTransition(Screen.TASKS, Screen.TASK_DETAIL, false))
        assertEquals(ScreenTransitionKind.BACK, resolveScreenTransition(Screen.TASK_DETAIL, Screen.TASKS, true))
        assertEquals(ScreenTransitionKind.BACK, resolveScreenTransition(Screen.REGISTER, Screen.LOGIN, false))
        assertEquals(Screen.LOGIN, back(Screen.FORGOT_PASSWORD))
    }

    @Test fun teacherAndClassroomNavigationReturnsCleanly() {
        assertEquals(Screen.TEACHER_HOME, backDestination(Screen.TEACHER_CLASSES, Screen.TASK_DETAIL, Screen.TASKS, Screen.TASKS, Screen.TASKS, isTeacher = true))
        assertEquals(Screen.TEACHER_SCHEDULE, backDestination(Screen.ADD_EVENT, Screen.TASK_DETAIL, Screen.TASKS, Screen.TASKS, Screen.TASKS, isTeacher = true))
        assertEquals(Screen.CLASSROOM_DETAIL, backDestination(Screen.CREATE_CLASSROOM_TASK, Screen.TASK_DETAIL, Screen.TASKS, Screen.TASKS, Screen.TASKS, classroomOrigin = Screen.TEACHER_HOME, isTeacher = true))
        assertEquals(Screen.CLASSROOM_DETAIL, backDestination(Screen.CLASSROOM_TASK_DETAIL, Screen.TASK_DETAIL, Screen.TASKS, Screen.TASKS, Screen.TASKS, classroomOrigin = Screen.TASKS, isTeacher = false))
        assertEquals(Screen.TASKS, backDestination(Screen.CLASSROOM_DETAIL, Screen.TASK_DETAIL, Screen.TASKS, Screen.TASKS, Screen.TASKS, classroomOrigin = Screen.TASKS, isTeacher = false))
        assertEquals(ScreenTransitionKind.TAB_NEXT, resolveScreenTransition(Screen.TEACHER_HOME, Screen.TEACHER_CLASSES, false))
        assertEquals(ScreenTransitionKind.TAB_PREV, resolveScreenTransition(Screen.TEACHER_SCHEDULE, Screen.TEACHER_HOME, false))
    }
}
