package com.vidyalayaa.app.ui.calendar

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.vidyalayaa.app.AppContainer
import com.vidyalayaa.app.data.model.Me

/**
 * Calendar screen route delegating to the unified timetable & events calendar implementation.
 */
@Composable
fun CalendarScreen(container: AppContainer, me: Me, nav: NavHostController) {
    com.vidyalayaa.app.ui.timetable.CalendarScreen(container, me, nav)
}
