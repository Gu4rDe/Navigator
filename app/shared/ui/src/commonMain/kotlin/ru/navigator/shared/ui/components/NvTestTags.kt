package ru.navigator.shared.ui.components

/** Стабильные testTag для instrumented UI-тестов. */
@Suppress("MayBeConstant")
object NvTestTags {
    val WelcomeAllow = "welcome_allow"
    val WelcomeSkip = "welcome_skip"
    val LocationExact = "location_exact"
    val LocationApproximate = "location_approximate"
    val LocationNone = "location_none"

    val MapSearch = "map_search"
    val MapSurface = "map_surface"
    val MapRecenter = "map_recenter"
    val MapZoomIn = "map_zoom_in"
    val MapZoomOut = "map_zoom_out"
    val MapNorthUp = "map_north_up"
    val MapBuildRoute = "map_build_route"
    val MapEventMarker = "map_event_marker"
    val MapEventButton = "map_event_button"
    val MapStatusButton = "map_status_button"
    val MapSettingsButton = "map_settings_button"

    val SearchField = "search_field"
    val SearchClear = "search_clear"
    val SearchHome = "search_home"
    val SearchWork = "search_work"
    val SearchHistoryFirst = "search_history_first"
    val SearchResultFirst = "search_result_first"

    val PointRouteHere = "point_route_here"
    val PointSave = "point_save"
    val PointOnMap = "point_on_map"
    val PointRecalculate = "point_recalculate"

    val BuildEndpointsCard = "build_endpoints_card"
    val BuildSwap = "build_swap"
    val BuildAvoidTolls = "build_avoid_tolls"
    val BuildAvoidTraffic = "build_avoid_traffic"
    val BuildExcludeUnknown = "build_exclude_unknown"
    val BuildTraining = "build_training"
    val BuildTravelWalk = "build_travel_walk"
    val BuildDeparture = "build_departure"
    val BuildSubmit = "build_submit"

    val PreviewOption0 = "preview_option_0"
    val PreviewOption1 = "preview_option_1"
    val PreviewOption2 = "preview_option_2"
    val PreviewHeader = "preview_header"
    val PreviewStart = "preview_start"
    val PreviewSimulate = "preview_simulate"

    val GuidanceMute = "guidance_mute"
    val GuidanceZoomIn = "guidance_zoom_in"
    val GuidanceZoomOut = "guidance_zoom_out"
    val GuidanceFinish = "guidance_finish"

    val ArrivalToMap = "arrival_to_map"
    val ArrivalReverse = "arrival_reverse"
    val ArrivalRate = "arrival_rate"

    val EventRecalculate = "event_recalculate"
    val EventOnMap = "event_on_map"

    val SettingsLanguage = "settings_language"
    val SettingsUnits = "settings_units"
    val SettingsAutoRecalculate = "settings_auto_recalculate"
    val SettingsWarning = "settings_warning"
    val SettingsMapTheme = "settings_map_theme"
    val SettingsSimulation = "settings_simulation"
    val SettingsReset = "settings_reset"
    val SettingsOfflineMaps = "settings_offline_maps"
    val SettingsScroll = "settings_scroll"
    val StatusScroll = "status_scroll"
    val OfflineSearch = "offline_search"
    val OfflinePlaceResult = "offline_place_result"
    val OfflineDownload = "offline_download"
    val OfflinePause = "offline_pause"
    val OfflineResume = "offline_resume"
    val OfflineDelete = "offline_delete"

    val StatusPlay = "status_play"
    val StatusPause = "status_pause"
    val StatusSpeed2 = "status_speed_2"
    val StatusScenarioStale = "status_scenario_stale"
    val StatusScenarioArrival = "status_scenario_arrival"

    val AboutMapData = "about_map_data"
    val DialogConfirm = "dialog_confirm"
    val DialogOption0 = "dialog_option_0"
    val DialogOption1 = "dialog_option_1"
    val DialogRatingSubmit = "dialog_rating_submit"

    fun dialogOption(index: Int): String = "dialog_option_$index"

    fun ratingStar(star: Int): String = "dialog_rating_star_$star"
}
